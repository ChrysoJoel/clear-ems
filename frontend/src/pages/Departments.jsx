import React, { useState } from "react";
import { Building2 } from "lucide-react";
import { useApp, Form, Input } from "../components/UI";
import { api } from "../services/api";
export default function Departments() {
  const { depts, people, admin, demo, go, run } = useApp(),
    [edit, E] = useState({});
  return (
    <>
      {!demo && (
        <section className="panel">
          <Form
            key={edit.id || 0}
            label={edit.id ? "Update team" : "Create team"}
            submit={async (v) => {
              await (edit.id ? api.put("/departments/" + edit.id, v) : api.post("/departments", v));
              E({});
            }}
          >
            <Input title="Department name" id="name" value={edit.name} maxLength={80} />
          </Form>
          {edit.id && <button onClick={() => E({})}>Cancel</button>}
        </section>
      )}
      <div className="cards">
        {depts.map((d) => {
          let count = people.filter((p) => p.departmentId === d.id).length;
          return (
            <section className="panel" key={d.id}>
              <Building2 />
              <h2>{d.name}</h2>
              <button onClick={() => go("Employees", { dept: d.id })}>{count} employees →</button>
              {!demo && (
                <button
                  onClick={() => {
                    E(d);
                    window.scrollTo(0, 0);
                  }}
                >
                  Edit
                </button>
              )}
              {admin && !demo && (
                <button
                  className="danger"
                  disabled={!!count}
                  onClick={() =>
                    confirm("Delete empty department?") && run(() => api.remove("/departments/" + d.id))
                  }
                >
                  Delete
                </button>
              )}
            </section>
          );
        })}
      </div>
      {!depts.length && <p>No departments yet.</p>}
    </>
  );
}
