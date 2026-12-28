import React, { useState, useEffect } from "react";
import {
  LayoutDashboard,
  Users,
  Building2,
  CalendarDays,
  Clock3,
  ChartColumn,
  Shield,
  Settings,
  History,
  Bell,
  Search,
  Menu,
  Moon,
  Sun,
  LogOut,
  ChevronRight,
  UserRound,
  Network,
} from "lucide-react";
import Login, { Brand } from "./pages/Login";
import Dashboard from "./pages/Dashboard";
import Employees, { Profile, Org } from "./pages/Employees";
import Departments from "./pages/Departments";
import Leaves, { Attendance } from "./pages/Leaves";
import { Reports, Accounts, Audit, Preferences, Notifications } from "./pages/Tools";
import { api, load } from "./services/api";
import { Context, Modal } from "./components/UI";
import { preview, date, name } from "./model";
const pages = {
  Overview: [Dashboard, LayoutDashboard],
  Employees: [Employees, Users],
  Departments: [Departments, Building2],
  Hierarchy: [Org, Network],
  Profile: [Profile, UserRound],
  Attendance: [Attendance, Clock3],
  Leave: [Leaves, CalendarDays],
  Reports: [Reports, ChartColumn],
  Accounts: [Accounts, Shield],
  Audit: [Audit, History],
  Settings: [Preferences, Settings],
  Notifications: [Notifications, Bell],
};
export default function App() {
  const [user, U] = useState(),
    [dark, D] = useState(localStorage.theme === "dark");
  useEffect(() => {
    document.documentElement.dataset.theme = localStorage.theme = dark ? "dark" : "light";
  }, [dark]);
  useEffect(() => {
    const clear = () => U(null);
    window.addEventListener("expired", clear);
    api.get("/auth/session").then(U).catch(clear);
    return () => window.removeEventListener("expired", clear);
  }, []);
  const theme = (
    <button aria-label="Toggle theme" onClick={() => D(!dark)}>
      {dark ? <Sun /> : <Moon />}
    </button>
  );
  if (user === undefined) return <div className="skeleton" />;
  return user ? (
    <Workspace key={user.role} user={user} enter={U} theme={theme} />
  ) : (
    <Login enter={U} theme={theme} />
  );
}
function Workspace({ user, enter, theme }) {
  const { demo, role } = user,
    own = role === "EMPLOYEE",
    admin = role === "ADMIN";
  const [data, A] = useState(null),
    [error, E] = useState(""),
    [busy, B] = useState(false),
    [rev, R] = useState(0),
    [loadedRevision, loaded] = useState(-1),
    [leaving, setLeaving] = useState(false),
    [route, G] = useState(["Overview", {}]),
    [collapsed, C] = useState(false),
    [mobile, M] = useState(false),
    [query, Q] = useState(null),
    [toast, T] = useState(""),
    [tour, H] = useState(-1);
  const [page, filter] = route,
    [Page] = pages[page];
  function go(p, f = {}) {
    G([p, f]);
    Q(null);
    M(false);
    window.scrollTo(0, 0);
  }
  const links = Object.keys(pages).filter(
    (p) =>
      ![
        "Notifications",
        ...(own ? ["Employees", "Departments", "Hierarchy", "Reports"] : ["Profile"]),
        ...(!admin || demo ? ["Accounts"] : []),
        ...(!admin ? ["Audit"] : []),
      ].includes(p),
  );
  useEffect(() => {
    let live = true;
    E("");
    (demo ? Promise.resolve(preview(role)) : load(user))
      .then((x) => {
        if (live) A(x);
      })
      .catch((e) => live && E(e.message))
      .finally(() => { if (live) loaded(rev); });
    return () => {
      live = false;
    };
  }, [rev]);
  useEffect(() => {
    function key(e) {
      if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === "k") {
        e.preventDefault();
        Q("");
      }
      if (e.key === "Escape") M(false);
    }
    window.addEventListener("keydown", key);
    return () => window.removeEventListener("keydown", key);
  }, []);
  useEffect(() => {
    let t = setTimeout(() => T(""), 4500);
    return () => clearTimeout(t);
  }, [toast]);
  async function run(fn) {
    if (busy || demo) return;
    B(true);
    try {
      const result = await fn();
      R((n) => n + 1);
      T(typeof result === "string" ? result : "Changes saved");
    } catch (e) {
      T(e.message);
      if (document.querySelector("dialog")) alert(e.message);
    } finally {
      B(false);
    }
  }
  async function exit() {
    setLeaving(true);
    if (!demo) await api.post("/logout").catch(() => location.reload());
    enter(null);
  }
  const steps = [
    ["Overview", "Select a metric to open the matching records."],
    ["Attendance", "Choose a calendar day to explore shift details."],
    ["Leave", "Filter applications and inspect upcoming leave."],
  ];
  const today = data && date(data.policy.zone);
  return (
    <Context.Provider
      value={{ ...data, go, user, role, own, admin, demo, filter, run, busy, today, theme, exit }}
    >
      <div className={"shell " + (collapsed ? "mini " : "") + (mobile ? "open" : "")}>
        <aside>
          <Brand />
          <small>WORKSPACE</small>
          {links.map((p) => {
            let Icon = pages[p][1];
            return (
              <button key={p} title={p} aria-current={p === page ? "page" : undefined} onClick={() => go(p)}>
                <Icon />
                <span>{p}</span>
              </button>
            );
          })}
          <footer>
            <b>{user.username}</b>
            <small>{role} · v2.0</small>
            <button title="Sign out" disabled={busy || loadedRevision !== rev || leaving} onClick={exit}>
              <LogOut />
              <span>Sign out</span>
            </button>
          </footer>
        </aside>
        {mobile && <button className="shade" aria-label="Close menu" onClick={() => M(false)} />}
        <main>
          <header>
            <button
              aria-label="Menu"
              onClick={() => (matchMedia("(max-width:800px)").matches ? M(!mobile) : C(!collapsed))}
            >
              <Menu />
            </button>
            <span className="crumb">
              {data?.policy.organization} <ChevronRight />
            </span>
            {page}
            <div className="actions">
              <button aria-label="Search" onClick={() => Q("")}>
                <Search />
                <span className="crumb">Search &nbsp; ⌘ K</span>
              </button>
              {theme}
              <button aria-label="Notifications" onClick={() => go("Notifications")}>
                <Bell />
                {data?.notices.filter((n) => !n.seen).length || ""}
              </button>
            </div>
          </header>
          <article>
            {demo && (
              <div className="banner">
                Recruiter Demo · Read only
                <select
                  aria-label="Preview role"
                  value={role}
                  onChange={(e) => enter({ ...user, role: e.target.value })}
                >
                  {["ADMIN", "HR", "EMPLOYEE"].map((r) => (
                    <option key={r}>{r}</option>
                  ))}
                </select>
                <button
                  onClick={() => {
                    H(0);
                    go("Overview");
                  }}
                >
                  Take tour
                </button>
              </div>
            )}
            {tour >= 0 && (
              <div className="banner">
                {steps[tour][1]}
                <button
                  onClick={() => {
                    if (tour < 2) {
                      go(steps[tour + 1][0]);
                      H(tour + 1);
                    } else H(-1);
                  }}
                >
                  {tour < 2 ? "Next" : "Finish"}
                </button>
              </div>
            )}
            {error ? (
              <p role="alert">
                {error} <button onClick={() => R(rev + 1)}>Retry</button>
              </p>
            ) : !data ? (
              <div className="skeleton" />
            ) : (
              <div className="screen" key={page + JSON.stringify(filter) + rev}>
                {page !== "Overview" && <h1>{page}</h1>}
                <Page />
              </div>
            )}
          </article>
        </main>
      </div>
      {toast && (
        <div className="toast" role="status">
          {toast}
        </div>
      )}
      {query !== null && (
        <Modal title="Search workspace" close={() => Q(null)}>
          <input
            autoFocus
            placeholder="Pages or employees"
            value={query}
            onChange={(e) => Q(e.target.value)}
          />
          {links
            .filter((p) => p.toLowerCase().includes(query.toLowerCase()))
            .map((p) => (
              <button className="wide" key={p} onClick={() => go(p)}>
                {p}
              </button>
            ))}
          {data?.people
            .filter((p) => (name(p) + p.employeeCode + p.email).toLowerCase().includes(query.toLowerCase()))
            .slice(0, 8)
            .map((p) => (
              <button className="wide" key={p.id} onClick={() => go("Profile", { id: p.id })}>
                {name(p)} · {p.employeeCode}
              </button>
            ))}
        </Modal>
      )}
    </Context.Provider>
  );
}
