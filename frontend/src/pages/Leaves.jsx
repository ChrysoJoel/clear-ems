import React, { useState } from "react";
import { useApp, Calendar, Form, Input, Table, Modal } from "../components/UI";
import { Status } from "../components/Common";
import { name, days, covers, balance } from "../model";
import { api } from "../services/api";
import { Clock } from "./Dashboard";
export function Attendance() {
  const { punches, people, today, filter, own, policy, demo, leaves } = useApp();
  const [day, D] = useState(filter.day || today),
    [mode, M] = useState(filter.present ? "Checked in" : "All"),
    [correction, C] = useState(null);
  const time = (t) => (t ? new Date(t).toLocaleTimeString("en-IN", { timeZone: policy.zone }) : "—");
  const rows = people
    .map((p) => {
      let r = punches.find((x) => x.employee_id === p.id && x.work_day === day);
      let status = r
        ? r.late
          ? "Late"
          : "Present"
        : leaves.some((l) => l.employeeId === p.id && covers(l, day))
          ? "On leave"
          : day <= today && p.active && day >= p.joiningDate
            ? "Absent"
            : "—";
      return [
        name(p),
        status,
        time(r?.arrived),
        time(r?.departed),
        r?.departed ? ((r.departed - r.arrived) / 36e5).toFixed(2) : "—",
        !own && !demo && <button onClick={() => C(p)}>Correct</button>,
      ];
    })
    .filter(
      (r) => mode === "All" || mode === r[1] || (mode === "Checked in" && ["Late", "Present"].includes(r[1])),
    );
  return (
    <>
      <section className="panel">
        <Clock />
      </section>
      <Calendar day={day} set={D} markers={(d) => punches.filter((r) => r.work_day === d).length} />
      <section className="panel">
        <div className="row">
          <h2>
            {day} · {policy.zone}
          </h2>
          <select aria-label="Attendance status" value={mode} onChange={(e) => M(e.target.value)}>
            {["All", "Checked in", "Present", "Late", "Absent", "On leave"].map((x) => (
              <option key={x}>{x}</option>
            ))}
          </select>
        </div>
        <Table heads={["Employee", "Status", "In", "Out", "Hours", ""]} rows={rows} />
      </section>
      {correction && (
        <Modal title={"Correct · " + name(correction)} close={() => C(null)}>
          <Form submit={(v) => api.put("/attendance/" + correction.id, { ...v, day })}>
            <Input title="Arrival" id="start" type="time" />
            <Input title="Departure" id="finish" type="time" />
          </Form>
        </Modal>
      )}
    </>
  );
}
export default function Leaves() {
  const { go, user, own, people, today, filter, leaves, demo, run, policy } = useApp();
  const [day, D] = useState(filter.day || today),
    [only, O] = useState(!!filter.day),
    [status, S] = useState(filter.status || ""),
    [add, A] = useState(filter.add),
    [start, B] = useState(today),
    [end, E] = useState(today);
  const matches = (l, d) => l.startDate <= d && l.endDate >= d;
  const rows = leaves.filter(
    (l) =>
      (!filter.id || l.id === filter.id) &&
      (!filter.category || l.category === filter.category) &&
      (!status || l.status === status) &&
      (!only || matches(l, day)),
  );
  function decide(id, status) {
    const feedback = status === "REJECTED" ? prompt("Reason for rejection") : null;
    if (status === "REJECTED" ? !feedback : !confirm("Approve this leave?")) return;
    run(() => api.patch("/leaves/" + id + "/decision", { status, feedback }));
  }
  return (
    <>
      {own && (
        <section className="panel">
          {Object.entries(balance(leaves, policy, today))
            .map(([k, n]) => k + " · " + n + " days")
            .join("   /   ")}
        </section>
      )}
      <div className="row">
        <select aria-label="Leave status" value={status} onChange={(e) => S(e.target.value)}>
          <option value="">All statuses</option>
          {["PENDING", "APPROVED", "REJECTED", "CANCELLED"].map((s) => (
            <option key={s}>{s}</option>
          ))}
        </select>
        {!demo && (
          <button className="primary" onClick={() => A(true)}>
            Request leave
          </button>
        )}
      </div>
      <Calendar
        day={day}
        set={(d) => {
          D(d);
          O(true);
        }}
        markers={(d) => leaves.filter((l) => matches(l, d)).length}
      />
      {only && <button onClick={() => O(false)}>Showing {day} · Clear date ×</button>}
      <section className="panel">
        <Table
          heads={["Employee", "Category", "Dates", "Reason", "Status", "Review"]}
          rows={rows.map((l) => [
            l.employeeName,
            l.category,
            l.startDate + " → " + l.endDate,
            l.reason,
            <>
              <Status value={l.status} />
              <small>{l.feedback}</small>
            </>,
            !demo &&
              l.status === "PENDING" &&
              (l.employeeId === user.employeeId ? (
                <button
                  onClick={() =>
                    confirm("Cancel request?") && run(() => api.post("/self/leaves/" + l.id + "/cancel"))
                  }
                >
                  Cancel
                </button>
              ) : (
                !own && (
                  <>
                    <button onClick={() => decide(l.id, "APPROVED")}>Approve</button>
                    <button className="danger" onClick={() => decide(l.id, "REJECTED")}>
                      Reject
                    </button>
                  </>
                )
              )),
          ])}
        />
      </section>
      {add && !demo && (
        <Modal title="Request leave" close={() => A(false)}>
          <Form
            label="Submit request"
            submit={async (v) => {
              await api.post(own ? "/self/leaves" : "/leaves", v);
              A(false);
              go("Leave");
            }}
          >
            <Input
              title="Employee"
              id="employeeId"
              options={people.filter((p) => p.active).map((p) => [p.id, name(p)])}
            />
            <Input title="Category" id="category" options={["Casual", "Sick", "Earned"]} />
            <Input
              title="Start"
              type="date"
              id="startDate"
              value={start}
              onChange={(e) => B(e.target.value)}
            />
            <Input
              title="End"
              type="date"
              id="endDate"
              min={start}
              value={end}
              onChange={(e) => E(e.target.value)}
            />
            <Input title="Reason" id="reason" maxLength={250} />
            <p>{Math.max(0, days({ startDate: start, endDate: end }) || 0)} calendar days</p>
          </Form>
        </Modal>
      )}
    </>
  );
}
