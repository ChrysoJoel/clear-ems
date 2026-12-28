import React, { useEffect, useRef, useState, useContext, createContext } from "react";
import { X, Download, Printer } from "lucide-react";
import { csv, shift } from "../model";
export const Context = createContext(null);
export const useApp = () => useContext(Context);
export function Modal({ title, close, children }) {
  const ref = useRef();
  useEffect(() => {
    ref.current.showModal();
  }, []);
  return (
    <dialog ref={ref} aria-label={title} onCancel={close}>
      <div className="row">
        <h2>{title}</h2>
        <button aria-label="Close" onClick={close}>
          <X />
        </button>
      </div>
      {children}
    </dialog>
  );
}
export function Form({ children, submit, label = "Save", initial = {} }) {
  const { run, busy } = useApp();
  return (
    <form
      onSubmit={(e) => {
        e.preventDefault();
        const f = e.currentTarget;
        run(async () => {
          await submit({ ...initial, ...Object.fromEntries(new FormData(f)) });
          f.reset();
        });
      }}
    >
      <div className="fields">{children}</div>
      <button disabled={busy} className="primary">
        {label}
      </button>
    </form>
  );
}
export function Input({ title, id, type = "text", options, value, ...props }) {
  const common = { name: id, defaultValue: value, required: true, ...props };
  return (
    <label>
      {title}
      {options ? (
        <select {...common}>
          {options.map((x) =>
            Array.isArray(x) ? (
              <option key={x[0]} value={x[0]}>
                {x[1]}
              </option>
            ) : (
              <option key={x}>{x}</option>
            ),
          )}
        </select>
      ) : (
        <input type={type} {...common} />
      )}
    </label>
  );
}
export const Avatar = ({ p }) => (
  <i className={"avatar a" + (p.id % 4)}>
    {p.firstName[0]}
    {p.lastName[0]}
  </i>
);
export function Table({ heads, rows }) {
  if (!rows.length) return <p className="empty">No records to show.</p>;
  return (
    <div className="scroll">
      <table>
        <thead>
          <tr>
            {heads.map((x) => (
              <th key={x}>{x}</th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map((r, i) => (
            <tr key={i}>
              {r.map((x, j) => (
                <td key={j}>{x}</td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
export function Export({ rows, title }) {
  const { demo } = useApp();
  if (!rows.length || demo) return null;
  function save() {
    const link = document.createElement("a");
    link.href = URL.createObjectURL(new Blob([csv(rows)], { type: "text/csv;charset=utf-8" }));
    link.download = title + ".csv";
    link.click();
    setTimeout(() => URL.revokeObjectURL(link.href), 1000);
  }
  return (
    <div className="actions">
      <button onClick={save}>
        <Download />
        CSV
      </button>
      <button onClick={() => window.print()}>
        <Printer />
        Print / PDF
      </button>
    </div>
  );
}
export function Calendar({ day, set, markers }) {
  const start = day.slice(0, 7) + "-01",
    offset = (new Date(start).getUTCDay() + 6) % 7;
  return (
    <section className="panel">
      <input
        aria-label="Calendar month"
        type="month"
        value={day.slice(0, 7)}
        onChange={(e) => e.target.value && set(e.target.value + "-01")}
      />
      <div className="calendar">
        {["Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"].map((x) => (
          <small key={x}>{x}</small>
        ))}
        {Array.from({ length: 42 }, (_, i) => {
          let d = shift(start, i - offset),
            n = markers(d);
          return d.slice(0, 7) === start.slice(0, 7) ? (
            <button key={i} aria-pressed={d === day} onClick={() => set(d)}>
              {Number(d.slice(-2))}
              {n > 0 && <b>{n}</b>}
            </button>
          ) : (
            <span key={i} />
          );
        })}
      </div>
    </section>
  );
}
