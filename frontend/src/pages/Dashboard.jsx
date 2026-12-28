import React, { useEffect, useState } from "react";
import {
  Users,
  Building2,
  CalendarDays,
  Clock3,
  ArrowUpRight,
  UserPlus,
  CheckCircle,
  UserMinus,
  Sun,
} from "lucide-react";
import { useApp, Avatar } from "../components/UI";
import { name, shift, covers, balance } from "../model";
import { api } from "../services/api";
import { Audit, Notifications } from "./Tools";
export function Bars({ items }) {
  const max = Math.max(1, ...items.map((x) => x[1]));
  return (
    <div className="bars">
      {items.map(([label, n, click]) => (
        <button key={label} onClick={click}>
          <span>{label}</span>
          <i>
            <b style={{ width: (n / max) * 100 + "%" }} />
          </i>
          {n}
        </button>
      ))}
      {!items.length && <p>No data yet.</p>}
    </div>
  );
}
export function Clock() {
  const { policy, own, people, punches, today, demo, run, busy } = useApp();
  const [now, N] = useState(Date.now());
  useEffect(() => {
    let t = setInterval(() => N(Date.now()), 1000);
    return () => clearInterval(t);
  }, []);
  const record = punches.find((p) => p.work_day === today);
  return (
    <div>
      <strong>{new Date(now).toLocaleString("en-IN", { timeZone: policy.zone })}</strong>
      {own && (
        <div className="row">
          <span>
            {record ? (record.departed ? "Shift complete" : "Checked in") : "Not checked in"} ·{" "}
            {record
              ? ((record.departed || now) - record.arrived > 0
                  ? ((record.departed || now) - record.arrived) / 3600000
                  : 0
                ).toFixed(2)
              : 0}{" "}
            h
          </span>
          {!demo && !record?.departed && (
            <button
              className="primary"
              disabled={busy}
              onClick={() => run(() => api.post("/self/punch/" + (record ? "out" : "in")))}
            >
              Check {record ? "out" : "in"}
            </button>
          )}
        </div>
      )}
    </div>
  );
}
export default function Dashboard() {
  const { role, own, admin, people, policy, depts, leaves, punches, go, today, demo } = useApp();
  const active = people.filter((p) => p.active).length,
    pending = leaves.filter((l) => l.status === "PENDING"),
    upcoming = leaves
      .filter((l) => l.status === "APPROVED" && l.startDate >= today)
      .sort((a, b) => a.startDate.localeCompare(b.startDate));
  const present = (d) => punches.filter((p) => p.work_day === d).length;
  const metrics = own
    ? Object.entries(balance(leaves, policy, today)).map(([k, n]) => [
        k + " days",
        n,
        CalendarDays,
        "Leave",
        { category: k },
      ])
    : [
        ["Employees", people.length, Users, "Employees"],
        ["Checked in", present(today), Clock3, "Attendance", { present: true }],
        ["Pending leave", pending.length, CalendarDays, "Leave", { status: "PENDING" }],
        ["Departments", depts.length, Building2, "Departments"],
        ["Active", active, CheckCircle, "Employees", { status: "Active" }],
        ["Inactive", people.length - active, UserMinus, "Employees", { status: "Inactive" }],
        [
          "On leave today",
          leaves.filter((l) => covers(l, today)).length,
          Sun,
          "Leave",
          { day: today, status: "APPROVED" },
        ],
        [
          "Joined · 30 days",
          people.filter((p) => p.joiningDate >= shift(today, -29) && p.joiningDate <= today).length,
          UserPlus,
          "Employees",
          { since: shift(today, -29), until: today },
        ],
      ];
  return (
    <>
      <div className="row">
        <div>
          <small>
            {role} &nbsp; / &nbsp; {today}
          </small>
          <h1>
            {own ? "Welcome, " + people[0].firstName : admin ? "People overview" : "Workforce overview"}
          </h1>
        </div>
        {!demo && (
          <button
            className="primary"
            onClick={() => (own ? go("Leave", { add: true }) : go("Employees", { add: true }))}
          >
            {own ? "Request leave" : "Add employee"} <ArrowUpRight />
          </button>
        )}
      </div>
      {own && (
        <section className="panel row">
          <button onClick={() => go("Profile")}>
            <Avatar p={people[0]} />
            {name(people[0])} · {people[0].jobTitle}
          </button>
          <Clock />
        </section>
      )}
      <div className={"metrics " + (own ? "three" : "")}>
        {metrics.map(([k, n, Icon, page, filter]) => (
          <button key={k} onClick={() => go(page, filter)}>
            <Icon />
            <span>
              {k}
              <strong>{n}</strong>
            </span>
            <ArrowUpRight />
          </button>
        ))}
      </div>
      <div className="split">
        {!own && (
          <>
            <section className="panel">
              <h2>Attendance · last 7 days</h2>
              <div className="trend">
                {Array.from({ length: 7 }, (_, i) => {
                  let d = shift(today, i - 6),
                    n = present(d);
                  return (
                    <button key={d} onClick={() => go("Attendance", { day: d, present: true })}>
                      {n}
                      <i style={{ height: Math.max(2, (n / Math.max(people.length, 1)) * 120) }} />
                      {d.slice(5)}
                    </button>
                  );
                })}
              </div>
            </section>
            <section className="panel">
              <h2>Department distribution</h2>
              <Bars
                items={depts.map((d) => [
                  d.name,
                  people.filter((p) => p.departmentId === d.id).length,
                  () => go("Employees", { dept: d.id }),
                ])}
              />
            </section>
            <section className="panel">
              <h2>Hiring · monthly</h2>
              <Bars
                items={Array.from({ length: 6 }, (_, i) => {
                  let d = new Date(today);
                  d.setUTCDate(1);
                  d.setUTCMonth(d.getUTCMonth() + i - 5);
                  const m = d.toISOString().slice(0, 7);
                  return [
                    m,
                    people.filter((p) => p.joiningDate.startsWith(m)).length,
                    () => go("Employees", { month: m }),
                  ];
                })}
              />
            </section>
          </>
        )}
        {[
          [own ? "Recent applications" : "Needs review", own ? leaves : pending],
          ["Upcoming leave", upcoming],
        ].map(([title, list]) => (
          <section className="panel" key={title}>
            <h2>{title}</h2>
            {list.slice(0, 5).map((l) => (
              <button className="wide" key={l.id} onClick={() => go("Leave", { id: l.id })}>
                {own ? l.category : l.employeeName}
                <small>
                  {l.startDate} · {l.status}
                </small>
              </button>
            ))}
            {!list.length && <p className="empty">Nothing scheduled.</p>}
          </section>
        ))}
        {admin && (
          <section className="panel">
            <h2>Recent activity</h2>
            <Audit short />
          </section>
        )}
        {own && (
          <section className="panel">
            <h2>Notifications</h2>
            <Notifications />
          </section>
        )}
      </div>
    </>
  );
}
