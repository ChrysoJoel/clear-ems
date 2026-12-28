import test from "node:test";
import assert from "node:assert/strict";
import { balance, days, preview, covers, csv, date, shift } from "./model.js";
test("inclusive leave duration and balance", () => {
  const l = { startDate: "2028-02-28", endDate: "2028-03-01", status: "APPROVED", category: "Sick" };
  assert.equal(days(l), 3);
  assert.ok(covers(l, l.endDate));
  assert.equal(balance([l, { ...l, status: "PENDING" }], { sick: 10 }, l.startDate).Sick, 7);
});
test("Kolkata midnight and date arithmetic", () => {
  assert.equal(date("Asia/Kolkata", new Date("2026-04-01T19:00Z")), "2026-04-02");
  assert.equal(shift("2026-01-01", -1), "2025-12-31");
});
test("demo scopes records and has no accounts", () => {
  const e = preview("EMPLOYEE");
  assert.equal(e.people.length, 1);
  assert.ok(e.punches.every((x) => x.employee_id === 1));
  assert.ok(e.leaves.every((x) => x.employeeId === 1));
  assert.equal(preview("ADMIN").accounts.length, 0);
});
test("spreadsheet formulas and quotes escaped", () => {
  assert.equal(csv([{ Name: '=A"1' }]), '"Name"\r\n"\'=A""1"');
});
