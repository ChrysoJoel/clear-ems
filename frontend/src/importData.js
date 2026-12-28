import Papa from "papaparse";
export const headers = [
  "First Name",
  "Last Name",
  "Email",
  "Department",
  "Job Title",
  "Salary",
  "Joining Date",
  "Status",
];
export const keys = [
  "firstName",
  "lastName",
  "email",
  "department",
  "jobTitle",
  "salary",
  "joiningDate",
  "status",
];
const clean = (v) => (v instanceof Date ? v.toISOString().slice(0, 10) : String(v ?? "").trim());
const canonical = (v) => clean(v).toLowerCase().replace(/[ _-]/g, "");
export function parseText(text) {
  if (text.length > 2097152) throw Error("Limit the input to 2 MB.");
  const result = Papa.parse(text.trim().replace(/^\uFEFF/, ""), {
    delimitersToGuess: [",", "\t", ";"],
    skipEmptyLines: false,
  });
  if (result.errors.length)
    throw Error("Check the delimiters and quotation marks. Use CSV or paste spreadsheet cells.");
  return result.data;
}
export function records(matrix) {
  if (!matrix.length) throw Error("No data found.");
  const first = matrix[0].map(canonical);
  const columns = headers.map((h) => first.indexOf(canonical(h)));
  const hasHeader = columns.filter((i) => i >= 0).length >= 2;
  if (hasHeader && (columns.includes(-1) || first.length !== 8))
    throw Error("Use all eight template headings exactly once.");
  const rows = [];
  matrix.forEach((cells, i) => {
    if (hasHeader && !i) return;
    if (!cells.some((x) => clean(x))) return;
    if (cells.length !== 8) throw Error("Row " + (i + 1) + " needs eight columns. Check the template.");
    const row = Object.fromEntries(keys.map((k, j) => [k, clean(cells[hasHeader ? columns[j] : j])]));
    rows.push({ line: i + 1, row });
  });
  if (!rows.length || rows.length > 1000) throw Error("Enter between 1 and 1,000 employees.");
  return rows;
}
export async function template() {
  const write = (await import("write-excel-file/universal-single-thread")).default;
  return write(
    [
      headers.map((value) => ({
        value,
        type: String,
        fontWeight: "bold",
        backgroundColor: "#5143CE",
        textColor: "#FFFFFF",
      })),
    ],
    { columns: [18, 18, 34, 23, 26, 16, 22, 16].map((width) => ({ width })), stickyRowsCount: 1 },
  ).toBlob();
}
export async function readFile(file) {
  if (file.size > 2097152) throw Error("Use a file under 2 MB.");
  if (/\.csv$/i.test(file.name)) return parseText(await file.text());
  if (!/\.xlsx$/i.test(file.name)) throw Error("Choose an .xlsx or .csv file.");
  const { readSheet } = await import("read-excel-file/universal-single-thread");
  try {
    return await readSheet(await file.arrayBuffer());
  } catch {
    throw Error("Cannot read this workbook. Save as an unprotected .xlsx file or CSV.");
  }
}
