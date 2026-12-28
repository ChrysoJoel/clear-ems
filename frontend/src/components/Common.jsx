import React from "react";
export function Notice({ error, message }) {
  return error ? (
    <div role="alert" className="notice error">
      {error}
    </div>
  ) : message ? (
    <div role="status" className="notice success">
      {message}
    </div>
  ) : null;
}
export function Status({ value }) {
  return <span className={`status ${String(value).toLowerCase()}`}>{value}</span>;
}
export function Field({ label, children }) {
  return (
    <label className="field">
      <span>{label}</span>
      {children}
    </label>
  );
}
export function Empty({ text = "No records found." }) {
  return <p className="empty">{text}</p>;
}
export const money = (value) =>
  new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 2 }).format(
    value,
  );
export const today = () => new Date().toLocaleDateString("en-CA");
