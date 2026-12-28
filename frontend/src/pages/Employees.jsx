import React, { useState, useEffect } from "react";
import { useApp, Modal, Table, Form, Input, Avatar, Export } from "../components/UI";
import { money, Status } from "../components/Common";
import { name } from "../model";
import { api } from "../services/api";
const ImportEmployees = React.lazy(() => import("./ImportEmployees.jsx"));
export function Profile({ employee }) {
  const { own, people, filter, demo, go, admin, run } = useApp();
  const p = employee || people.find((x) => x.id === filter.id) || people[0];
  if (!p) return <p>Employee unavailable.</p>;
  return (
    <section className="panel">
      <Avatar p={p} />
      <h2>{name(p)}</h2>
      <p>
        {p.employeeCode} · {p.jobTitle} · {p.departmentName}
      </p>
      <p>
        {p.email} · {p.phone || "No phone"}
      </p>
      <p>
        Joined {p.joiningDate} · {money(p.salary)} / month
      </p>
      <Status value={p.active ? "Active" : "Inactive"} />
      {employee && <button onClick={() => go("Profile", { id: p.id })}>Open full profile ↗</button>}
      {own && !demo && (
        <Form submit={(v) => api.put("/self/profile", v)}>
          <Input id="phone" title="Phone" value={p.phone} required={false} maxLength={30} />
        </Form>
      )}
      {!own && !demo && (
        <>
          <Form
            label="Update reporting line"
            submit={(v) =>
              api.put("/employees/" + p.id + "/manager", { managerId: Number(v.managerId) || null })
            }
          >
            <Input
              title="Manager"
              id="managerId"
              value={p.managerId || ""}
              required={false}
              options={[
                [0, "No manager"],
                ...people.filter((x) => x.id !== p.id).map((x) => [x.id, name(x)]),
              ]}
            />
          </Form>
          <button onClick={() => go("Employees", { edit: p.id })}>Edit employee</button>
          {admin && (
            <button
              className="danger"
              onClick={() => {
                if (
                  confirm(
                    p.active
                      ? "Deactivate this employee?"
                      : "Permanently delete this inactive employee and account? Linked records block deletion.",
                  )
                )
                  run(async () => {
                    await api.remove((p.active ? "/employees/" : "/admin/erase/") + p.id);
                    go("Employees");
                  });
              }}
            >
              {p.active ? "Deactivate" : "Delete permanently"}
            </button>
          )}
        </>
      )}
    </section>
  );
}
export function Org() {
  const { people, go } = useApp();
  function tree(id) {
    return people
      .filter((p) => (p.managerId || 0) === id)
      .map((p) => (
        <details key={p.id} open>
          <summary>
            {name(p)} · {p.jobTitle}
          </summary>
          <button onClick={() => go("Profile", { id: p.id })}>View profile</button>
          {tree(p.id)}
        </details>
      ));
  }
  return <section className="panel">{people.length ? tree(0) : "No employees yet."}</section>;
}
export default function Employees() {
  const [importing, setImporting] = useState(false);
  const { people, depts, go, filter, demo, today } = useApp();
  const [q, Q] = useState(""),
    [term, T] = useState(""),
    [dept, D] = useState(filter.dept || ""),
    [status, S] = useState(filter.status || ""),
    [sort, O] = useState("id"),
    [dir, R] = useState(1),
    [page, P] = useState(0),
    [grid, G] = useState(false),
    [selected, A] = useState(null),
    [form, F] = useState(filter.add ? {} : people.find((p) => p.id === filter.edit));
  useEffect(() => {
    const t = setTimeout(() => T(q.toLowerCase()), 220);
    return () => clearTimeout(t);
  }, [q]);
  const rows = people
    .filter(
      (p) =>
        (name(p) + " " + p.email + " " + p.employeeCode + " " + p.jobTitle).toLowerCase().includes(term) &&
        (!dept || p.departmentId == dept) &&
        (!status || p.active === (status === "Active")) &&
        (!filter.since || (p.joiningDate >= filter.since && p.joiningDate <= filter.until)) &&
        (!filter.month || p.joiningDate.startsWith(filter.month)),
    )
    .sort((a, b) => dir * String(a[sort]).localeCompare(String(b[sort]), "en", { numeric: true }));
  const visible = rows.slice(page * 10, page * 10 + 10);
  const person = (p) => (
    <button onClick={() => A(p)}>
      <Avatar p={p} />
      <span>
        {name(p)}
        <small>{p.employeeCode}</small>
      </span>
    </button>
  );
  return (
    <>
      <div className="row">
        <Export
          title="Employees"
          rows={rows.map((p) => ({
            ID: p.employeeCode,
            Name: name(p),
            Email: p.email,
            Department: p.departmentName,
            Job: p.jobTitle,
            Joined: p.joiningDate,
            Salary: p.salary,
            Active: p.active,
          }))}
        />
        {!demo && <button onClick={() => setImporting(true)}>Import employees</button>}
        {!demo && importing && (
          <React.Suspense fallback={<span>Loading…</span>}>
            <ImportEmployees close={() => setImporting(false)} />
          </React.Suspense>
        )}
        {!demo && (
          <button className="primary" onClick={() => F({})}>
            Add employee
          </button>
        )}
      </div>
      <section className="panel">
        <div className="actions" onChange={() => P(0)}>
          <input
            aria-label="Search employees"
            placeholder="Search employees"
            value={q}
            onChange={(e) => Q(e.target.value)}
          />
          <select aria-label="Department" value={dept} onChange={(e) => D(e.target.value)}>
            <option value="">All teams</option>
            {depts.map((d) => (
              <option key={d.id} value={d.id}>
                {d.name}
              </option>
            ))}
          </select>
          <select aria-label="Status" value={status} onChange={(e) => S(e.target.value)}>
            <option value="">All statuses</option>
            <option>Active</option>
            <option>Inactive</option>
          </select>
          <select aria-label="Sort" onChange={(e) => O(e.target.value)}>
            {["id", "firstName", "lastName", "salary", "joiningDate"].map((x) => (
              <option key={x}>{x}</option>
            ))}
          </select>
          <button onClick={() => R(-dir)}>{dir === 1 ? "Ascending ↑" : "Descending ↓"}</button>
          <button onClick={() => G(!grid)}>{grid ? "Table" : "Grid"}</button>
        </div>
        <div className="printOnly">
          <Table
            heads={["ID", "Name", "Team", "Job", "Salary", "Status"]}
            rows={rows.map((p) => [
              p.employeeCode,
              name(p),
              p.departmentName,
              p.jobTitle,
              money(p.salary),
              p.active ? "Active" : "Inactive",
            ])}
          />
        </div>
        <div className="noPrint">
          {grid && visible.length ? (
            <div className="cards">
              {visible.map((p) => (
                <section className="panel" key={p.id}>
                  {person(p)}
                  <p>{p.jobTitle}</p>
                  {p.departmentName}
                </section>
              ))}
            </div>
          ) : (
            <Table
              heads={["Employee", "Team", "Role", "Salary", "Status"]}
              rows={visible.map((p) => [
                person(p),
                p.departmentName,
                p.jobTitle,
                money(p.salary),
                <Status value={p.active ? "Active" : "Inactive"} />,
              ])}
            />
          )}
        </div>
        <div className="row">
          {rows.length} records · Page {page + 1}
          <div>
            <button disabled={!page} onClick={() => P(page - 1)}>
              Previous
            </button>
            <button disabled={page * 10 + 10 >= rows.length} onClick={() => P(page + 1)}>
              Next
            </button>
          </div>
        </div>
      </section>
      {selected && (
        <Modal title="Employee details" close={() => A(null)}>
          <Profile employee={selected} />
        </Modal>
      )}
      {form && !demo && (
        <Modal title={form.id ? "Edit employee" : "New employee"} close={() => F(null)}>
          {!depts.length ? (
            <button onClick={() => go("Departments")}>Create a department first →</button>
          ) : (
            <Form
              label="Save employee"
              submit={async (v) => {
                v.active = v.active === "true";
                await (form.id ? api.put("/employees/" + form.id, v) : api.post("/employees", v));
                F(null);
                go("Employees");
              }}
            >
              {["firstName", "lastName", "email", "jobTitle", "salary", "joiningDate"].map((k, i) => (
                <Input
                  key={k}
                  id={k}
                  value={form[k]}
                  title={
                    ["First name", "Last name", "Work email", "Job title", "Salary (INR)", "Joining date"][i]
                  }
                  type={["text", "text", "email", "text", "number", "date"][i]}
                  maxLength={[80, 80, 160, 100][i]}
                  min={i === 4 ? 0 : undefined}
                  step={i === 4 ? 0.01 : undefined}
                  max={i === 5 ? today : undefined}
                />
              ))}
              <Input
                id="departmentId"
                title="Department"
                value={form.departmentId}
                options={depts.map((d) => [d.id, d.name])}
              />
              <Input
                id="active"
                title="Status"
                value={String(form.active ?? true)}
                options={[
                  ["true", "Active"],
                  ["false", "Inactive"],
                ]}
              />
            </Form>
          )}
        </Modal>
      )}
    </>
  );
}
