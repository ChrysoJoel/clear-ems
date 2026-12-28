# Local verification record

The original application passed 5 backend tests before modification. The 2.0 tests use session cookies and CSRF in place of the retired Basic protocol. See README for repeatable commands.

| Check | Actual result |
| --- | --- |
| Maven clean verify, Java 21.0.10 | 10 passed, no failures, errors or skips. Six API tests, two employee unit tests, one demo-only security test and one migration test. |
| Account security | Staff sign-in, demo denial, employee restrictions, ownership, disabled session rejection, expired and reused reset tokens and CSRF denial exercised. |
| Management and time | Employee and department lifecycle, protected deletion, duplicate email, overlap, approval, rejection, duplicate clock-in/out and eight-hour correction exercised. |
| H2 upgrade | Disposable populated baseline retained employee relationship, backfilled unactivated login and repeated migration without applying changes. |
| MySQL 26.10.0 | Both SQL scripts executed on an empty, socket-only disposable instance. Eight application tables and Asia/Kolkata policy verified. No full JDBC workload against MySQL. |
| Node 22.14.0 | 4 model tests passed. Vite production bundle 229.97 kB JavaScript, 73.68 kB gzip. |
| Chrome via Playwright | Packaged login, all preview roles, search, theme toggle, mobile navigation, team and employee creation, local activation, employee clock-in/out, leave submission, HR approval, report CSV download and print to PDF. No console warnings or errors in the final run. |
| Layout | Dashboard viewport and document widths matched at 1440, 820 and 390 pixels. Mobile attendance opened. Screenshots reviewed. No full-device or screen-reader certification. |
| Restart | Stopped the packaged test server and started it again with the same private H2 file. Health UP, login HTTP 200, two fictional staff and one approved leave retained. |
| Docker | Compose base configuration validated. Local image built including tests. Isolated demo container returned health UP, served the UI and denied employee API access with HTTP 401. |
| External services | SMTP delivery, Render, production database and live rollback not exercised. |

The original employee form was replaced while retaining the employee API, filters, name/email/ID search, sorting, and deactivation. Tests used disposable data separate from the distributed application. Browser automation was run from a private scratch workspace and is not part of the npm suite.
