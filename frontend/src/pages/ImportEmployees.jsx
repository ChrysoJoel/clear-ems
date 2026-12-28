import React, { useState } from "react";
import { Download, FileSpreadsheet, Upload, History } from "lucide-react";
import { api } from "../services/api";
import { Modal, Table, useApp } from "../components/UI";
import { headers, keys, parseText, records, readFile, template } from "../importData";
const base = "/employees/import";
function download(blob, ext) {
  const a = document.createElement("a");
  a.href = URL.createObjectURL(blob);
  a.download = "Clear-EMS-employees." + ext;
  a.click();
  setTimeout(() => URL.revokeObjectURL(a.href), 5000);
}
export default function ImportEmployees({ close }) {
  const { run, go, depts } = useApp();
  const [text, setText] = useState(""),
    [file, setFile] = useState(null),
    [items, show] = useState([]),
    [errors, report] = useState([]),
    [pending, wait] = useState(false),
    [error, warn] = useState(""),
    [history, past] = useState(null),
    [only, filter] = useState(false);
  const bad = errors.filter((e) => e.length).length;
  async function task(fn) {
    if (pending) return;
    wait(true);
    warn("");
    try {
      await fn();
    } catch (e) {
      warn(e.message);
    } finally {
      wait(false);
    }
  }
  function review() {
    task(async () => {
      const batch = records(file ? await readFile(file) : parseText(text));
      const result = await api.post(base + "/preview", { rows: batch.map((x) => x.row) });
      report(result.errors);
      show(batch);
      filter(false);
    });
  }
  function confirm() {
    task(async () => {
      const result = await api.post(base, { rows: items.map((x) => x.row) });
      if (!result.created) {
        report(result.errors);
        warn("Data changed. Check the flagged rows. Nothing was imported.");
        return;
      }
      close();
      go("Employees");
      await run(async () => result.created + " employees imported. Manage access links in Accounts.");
    });
  }
  return (
    <Modal
      title="Import employees"
      close={() => {
        if (!pending) close();
      }}
    >
      <div className="bulk">
        {error && <p role="alert">{error}</p>}
        {history ? (
          <>
            <button onClick={() => past(null)}>← Back to import</button>
            <h2>Recent imports</h2>
            <Table
              heads={["Date", "Imported by", "Result"]}
              rows={history.map((x) => [new Date(x.happened).toLocaleString(), x.actor, x.action_name])}
            />
          </>
        ) : items.length ? (
          <>
            <div className="row">
              <h2>
                {items.length} employees · {bad ? bad + " to fix" : "Ready to import"}
              </h2>
              {bad > 0 && (
                <button onClick={() => filter(!only)}>{only ? "Show all" : "Show errors only"}</button>
              )}
            </div>
            <p>
              {bad
                ? "Correct the source and preview again. No records have been saved."
                : "Each person gets a new Employee account. An administrator can create activation links in Accounts."}
            </p>
            <Table
              heads={["Row", "Validation", ...headers]}
              rows={items.flatMap(({ line, row }, i) =>
                only && !errors[i].length
                  ? []
                  : [
                      [
                        line,
                        errors[i].length ? (
                          <span role="alert">{errors[i].join(" · ")}</span>
                        ) : (
                          <span className="status active">Ready</span>
                        ),
                        ...keys.map((k) => row[k]),
                      ],
                    ],
              )}
            />
            <div className="row">
              <button disabled={pending} onClick={() => show([])}>
                ← Change data
              </button>
              <button className="primary" disabled={pending || bad > 0} onClick={confirm}>
                {pending ? "Importing…" : "Confirm import (" + items.length + ")"}
              </button>
            </div>
          </>
        ) : (
          <>
            <p>Add up to 1,000 employees in one batch. Existing records are never overwritten.</p>
            <div className="actions">
              <button disabled={pending} onClick={() => task(async () => download(await template(), "xlsx"))}>
                <Download />
                Excel template
              </button>
              <button
                onClick={() => download(new Blob([headers.join(",") + "\r\n"], { type: "text/csv" }), "csv")}
              >
                <Download />
                CSV template
              </button>
              <button
                disabled={pending}
                onClick={() =>
                  task(async () =>
                    past(
                      (await api.get(base + "/history")).map((x) =>
                        Object.fromEntries(Object.entries(x).map(([k, v]) => [k.toLowerCase(), v])),
                      ),
                    ),
                  )
                }
              >
                <History />
                History
              </button>
            </div>
            <label className="filedrop">
              <FileSpreadsheet />
              Choose Excel or CSV · first sheet only · 2 MB
              <input
                disabled={pending}
                type="file"
                className="bulk-file"
                accept=".csv,.xlsx"
                onChange={(e) => {
                  setFile(e.target.files[0] || null);
                  e.target.value = "";
                  setText("");
                  warn("");
                }}
              />
              {file?.name || "Select file…"}
            </label>
            <label>
              Or paste cells from Excel or Google Sheets
              <textarea
                disabled={pending}
                rows={5}
                value={text}
                placeholder={headers.join("  ·  ")}
                onChange={(e) => {
                  setText(e.target.value);
                  setFile(null);
                  warn("");
                }}
              />
            </label>
            <small>
              Column order without headings: {headers.join(" · ")}. Use numeric INR salaries, YYYY-MM-DD dates
              and Active or Inactive.
            </small>
            <details>
              <summary>Available departments ({depts.length})</summary>
              {depts.map((x) => x.name).join(" · ") || "Create a department before importing."}
            </details>
            <button
              className="primary wide"
              disabled={pending || (!file && !text.trim()) || !depts.length}
              onClick={review}
            >
              <Upload />
              {pending ? "Please wait…" : "Preview import"}
            </button>
          </>
        )}
      </div>
    </Modal>
  );
}
