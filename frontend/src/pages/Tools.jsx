import React, { useState } from "react";
import { useApp, Table, Input, Form, Export } from "../components/UI";
import { name } from "../model";
import { api } from "../services/api";
import { Bars } from "./Dashboard";
export function Reports() {
  const { people, depts, punches, leaves } = useApp();
  const [kind, K] = useState("Employees"),
    [from, F] = useState(""),
    [to, T] = useState(""),
    [group, G] = useState("");
  const inRange = (d) => (!from || d >= from) && (!to || d <= to);
  const staff = people.filter((p) => inRange(p.joiningDate));
  const rows =
    kind === "Employees"
      ? staff.map((p) => ({
          Team: p.departmentName,
          ID: p.employeeCode,
          Name: name(p),
          Joined: p.joiningDate,
          Role: p.jobTitle,
          Salary: p.salary,
        }))
      : kind === "Departments"
        ? depts.map((d) => ({ Team: d.name, Joined: staff.filter((p) => p.departmentId === d.id).length }))
        : kind === "Attendance"
          ? punches
              .filter((p) => inRange(p.work_day))
              .map((p) => ({
                Status: p.late ? "Late" : "Present",
                Employee: name(people.find((x) => x.id === p.employee_id)),
                Date: p.work_day,
                Hours: p.departed ? ((p.departed - p.arrived) / 36e5).toFixed(2) : "Open",
              }))
          : leaves
              .filter((l) => inRange(l.startDate))
              .map((l) => ({
                Status: l.status,
                Employee: l.employeeName,
                Type: l.category,
                Start: l.startDate,
                End: l.endDate,
              }));
  const first = (x) => Object.values(x)[0],
    visible = rows.filter((r) => !group || first(r) === group);
  return (
    <section className="panel report">
      <h2>
        {kind} · {from || "Beginning"} → {to || "Latest"}
      </h2>
      <div className="actions" onChange={() => G("")}>
        <select aria-label="Report" onChange={(e) => K(e.target.value)}>
          {["Employees", "Departments", "Attendance", "Leave"].map((k) => (
            <option key={k}>{k}</option>
          ))}
        </select>
        <Input title="From" type="date" onChange={(e) => F(e.target.value)} />
        <Input title="Through" type="date" min={from} onChange={(e) => T(e.target.value)} />
        <Export rows={visible} title={kind} />
      </div>
      <Bars
        items={[...new Set(rows.map(first))].map((k) => [
          k,
          kind === "Departments"
            ? rows.find((r) => r.Team === k).Joined
            : rows.filter((r) => first(r) === k).length,
          () => G(group === k ? "" : k),
        ])}
      />
      {group && <button onClick={() => G("")}>Clear filter ×</button>}
      <Table heads={Object.keys(rows[0] || {})} rows={visible.map(Object.values)} />
    </section>
  );
}
export function Audit({ short }) {
  const { events } = useApp();
  return (
    <Table
      heads={["Time", "User", "Event"]}
      rows={events
        .slice(0, short ? 4 : 200)
        .map((x) => [new Date(x.happened).toLocaleString(), x.actor, x.action_name])}
    />
  );
}
export function Notifications() {
  const { notices, run, demo } = useApp();
  const mark = (id) => run(() => api.post("/self/read/" + id));
  return (
    <>
      {!demo && notices.some((n) => !n.seen) && <button onClick={() => mark(0)}>Mark all read</button>}
      {notices.map((n) => (
        <div className="panel row" key={n.id}>
          <span>
            {n.body}
            <small>{new Date(n.created).toLocaleString()}</small>
          </span>
          {!demo && !n.seen && <button onClick={() => mark(n.id)}>Mark read</button>}
        </div>
      ))}
      {!notices.length && <p>No notifications yet.</p>}
    </>
  );
}
export function Accounts() {
  const { accounts, run, user } = useApp();
  return (
    <section className="panel">
      <Table
        heads={["Login", "Activation", "Access", "Actions"]}
        rows={accounts.map((x) => {
          const url = "/admin/accounts/" + x.employee_id;
          const update = (role, enabled) =>
            confirm("Change permissions for " + x.login + "?") && run(() => api.put(url, { role, enabled }));
          const locked = !x.employee_id || x.employee_id === user.employeeId;
          return [
            x.login,
            x.enabled ? (x.activated ? "Active" : "Invited") : "Disabled",
            locked ? (
              x.authority
            ) : (
              <select
                aria-label={"Role for " + x.login}
                value={x.authority}
                onChange={(e) => update(e.target.value, !!x.enabled)}
              >
                {["EMPLOYEE", "HR", "ADMIN"].map((r) => (
                  <option key={r}>{r}</option>
                ))}
              </select>
            ),
            !locked && (
              <>
                <button onClick={() => update(x.authority, !x.enabled)}>
                  {x.enabled ? "Disable" : "Enable"}
                </button>
                {!!x.enabled && (
                  <button onClick={() => confirm("Replace any previous link for "+x.login+"?") && run(async () => {
                    const result = await api.post("/admin/link/" + x.employee_id);
                    window.prompt("Copy privately. Single use, expires in 30 minutes. Open signed out.", result.link);
                  })}>
                    Create access link
                  </button>
                )}
              </>
            ),
          ];
        })}
      />
    </section>
  );
}
export function Preferences() {
  const { admin, demo, policy, theme, exit, user } = useApp();
  return (
    <>
      <section className="panel row">
        {user.username} · {user.role}
        {theme}
      </section>
      {!demo && (
        <section className="panel">
          <h2>Change password</h2>
          <Form
            submit={async (v) => {
              await api.post("/self/password", v);
              await exit();
            }}
            label="Save and sign out"
          >
            <Input id="current" title="Current password" type="password" />
            <Input id="password" title="New password" type="password" minLength={12} />
          </Form>
        </section>
      )}
      {admin && !demo && (
        <section className="panel">
          <h2>Organization & annual allowances</h2>
          <Form submit={(v) => api.put("/admin/policy", v)}>
            {["organization", "zone", "cutoff", "casual", "sick", "earned"].map((id, i) => (
              <Input
                key={id}
                id={id}
                value={policy[id]}
                title={
                  ["Organization", "Time zone", "Late after", "Casual days", "Sick days", "Earned days"][i]
                }
                type={i === 2 ? "time" : i > 2 ? "number" : "text"}
                min={i > 2 ? 0 : undefined}
                max={i > 2 ? 366 : undefined}
              />
            ))}
          </Form>
        </section>
      )}
    </>
  );
}
