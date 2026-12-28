import React, { useState } from "react";
import { ShieldCheck, Users, Contact, Eye, EyeOff, ArrowRight, Layers3, ArrowUpRight } from "lucide-react";
import { api } from "../services/api";
export const Brand = () => (
  <strong className="brand">
    <i>
      <Layers3 size={23} />
    </i>
    Clear EMS
  </strong>
);
const roles = [
  ["Administrator", ShieldCheck, "admin"],
  ["Human Resources", Users, "hr"],
  ["Employee", Contact, ""],
];
let token = location.hash.startsWith("#reset=") ? location.hash.slice(7) : "";
if (token) history.replaceState(null, "", location.pathname);
export default function Login({ enter, theme }) {
  const [mode, M] = useState(token ? "reset" : "login"),
    [role, R] = useState(0),
    [show, S] = useState(false),
    [busy, B] = useState(false),
    [error, E] = useState(""),
    [info, I] = useState("");
  async function submit(e) {
    e.preventDefault();
    const data = Object.fromEntries(new FormData(e.currentTarget));
    E("");
    I("");
    B(true);
    try {
      if (mode === "login") enter(await api.post("/auth/login", data));
      else {
        if (mode === "reset" && data.password !== data.repeat) throw Error("Passwords must match.");
        await api.post("/auth/" + mode, mode === "reset" ? { password: data.password, token } : data);
        token = "";
        I(
          mode === "reset"
            ? "Password saved. Sign in below."
            : "If email is configured, check your inbox. Otherwise ask your administrator for a private access link.",
        );
        M("login");
      }
    } catch (x) {
      E(x.message);
    } finally {
      B(false);
    }
  }
  return (
    <main className="login">
      <section className="intro">
        <Brand />
        <div>
          <small>PEOPLE OPERATIONS &nbsp; / &nbsp; 02</small>
          <h1>
            One place for
            <br />
            your <em>people.</em>
          </h1>
          <p>Manage your team, track time and plan leave in one connected workspace.</p>
        </div>
        <div className="art" aria-hidden="true">
          {Array.from({ length: 9 }, (_, i) => (
            <b key={i} style={{ "--i": i }} />
          ))}
        </div>
      </section>
      <section className="access">
        <div className="end">{theme}</div>
        <form onSubmit={submit}>
          <Brand />
          <h1>{{ login: "Welcome back", forgot: "Recover access", reset: "Set a password" }[mode]}</h1>
          <p className="muted">
            {mode === "login"
              ? "Select your workspace to sign in."
              : mode === "forgot"
                ? "Enter your account login to request a secure link."
                : "Use 12 or more characters, up to 72 bytes."}
          </p>
          {mode === "login" && (
            <div className="roles">
              {roles.map(([title, Icon], i) => (
                <button
                  type="button"
                  key={i}
                  aria-pressed={role === i}
                  onClick={() => {
                    R(i);
                    E("");
                  }}
                >
                  <Icon />
                  {title}
                </button>
              ))}
            </div>
          )}
          {mode !== "reset" && (
            <label>
              Username or work email
              <input
                key={role}
                autoComplete="username"
                name="username"
                required
                defaultValue={roles[role][2]}
                placeholder="you@company.com"
              />
            </label>
          )}
          {mode !== "forgot" && (
            <label>
              Password
              <div className="secret">
                <input
                  required
                  name="password"
                  autoComplete={mode === "reset" ? "new-password" : "current-password"}
                  minLength={mode === "reset" ? 12 : 1}
                  type={show ? "text" : "password"}
                />
                <button type="button" aria-label="Toggle password" onClick={() => S(!show)}>
                  {show ? <EyeOff /> : <Eye />}
                </button>
              </div>
            </label>
          )}
          {mode === "reset" && (
            <label>
              Confirm password
              <input type="password" name="repeat" autoComplete="new-password" required />
            </label>
          )}
          {error && <p role="alert">{error}</p>}
          {info && <p role="status">{info}</p>}
          <button className="primary wide" disabled={busy}>
            {busy
              ? "Please wait…"
              : mode === "login"
                ? "Sign in"
                : mode === "reset"
                  ? "Save password"
                  : "Send link"}
            <ArrowRight />
          </button>
          <button
            className="link"
            type="button"
            onClick={() => {
              token = "";
              M(mode === "login" ? "forgot" : "login");
              E("");
              I("");
            }}
          >
            {mode === "login" ? "Forgot password?" : "Back to sign in"}
          </button>
          {mode === "login" && (
            <button
              className="preview"
              type="button"
              onClick={() => enter({ demo: true, role: "ADMIN", username: "Recruiter" })}
            >
              <span>
                Recruiter Demo<small>Explore with fictional data · Read only</small>
              </span>
              <ArrowUpRight />
            </button>
          )}
        </form>
      </section>
    </main>
  );
}
