# Clear EMS 2.0

Spring Boot 3.5.16 / JDK 21 · React 19 / JavaScript · H2, MySQL or PostgreSQL · Flyway

## Start on Apple Silicon

From the project directory run `./run.sh`. The included local jar needs JDK 21. Rebuilding requires Maven 3.9, Node 22 and npm. Install missing tools with Homebrew if necessary. The script selects Java 21 using macOS java_home.

On first use choose distinct passwords for **admin** and **hr**. Use 12–72 ASCII characters per password. Go to http://127.0.0.1:8080 after startup. To use another port run `PORT=8090 ./run.sh`. Stop with Control-C. Restart with the same command. After source changes run `./run.sh --build`.

The launcher deliberately uses a separate file database in data/clear-ems-local and a private development mailbox. It never imports your former database. Use the direct jar or Docker for an explicitly configured database. Keep the entire data directory private. Do not include it in commits or shared archives.

## Access

| Entry | Sign in and capabilities |
| --- | --- |
| Administrator | admin or an assigned account. All staff tools, account and role controls, policy, audit, deactivation and guarded permanent deletion. |
| Human Resources | hr or assigned account. Manage employees, teams, reporting lines, attendance, leave and reports including salaries. No role assignment, account deletion or department deletion. |
| Employee | Work email after activation. Own profile, phone, salary, punches, leave, notices and password only. |
| Recruiter Demo | Select the demo option without signing in. Switch preview roles and take the tour. Fictional records are generated in the browser. No demo backend account exists. |

Role cards only suggest a login. The database determines access. Bootstrap accounts are independent of employee records. Use Accounts to assign or disable linked users. The two bootstrap logins have fixed roles. Change their passwords under Settings.

Create a department and then an active employee. An invitation is generated automatically. In local mode open the newest matching file in **data/outbox** privately and open its link in a signed-out browser or private window. Set the password and sign in with the work email. For older imported records use Accounts → Create access link. Forgot password uses the same process. Each new link replaces the previous one, expires after 30 minutes and works once. Delete expired local mail files securely. Never put links in chat, logs or shared folders.

## Operations

Use Cmd+K or Ctrl+K to jump to employees or sections. Click metrics to drill down. Approvals charge inclusive calendar days against the employee's yearly allowance. Split requests across calendar years. Only pending requests can be cancelled. Rejections require feedback. Attendance uses organization time, initially Asia/Kolkata. Shifts must end the same day. Absence is inferred for active employees without a punch or approved leave on eligible dates, including weekends. Configure policies in Settings. Export authorized data from Reports. Use Print / PDF and the system Save as PDF destination. Report date ranges use joining, work or leave start date.

## Build and verify

```sh
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
(cd frontend && npm ci && npm test && npm run build)
(cd backend && mvn clean verify)
docker compose config --quiet
docker build -t clear-ems:local .
```

Maven packages frontend/dist as Spring static resources. Build the UI first. In development start Spring on 8080 and Vite via `cd frontend && npm run dev`. Set APP_ORIGIN to the browser origin. Spring reads process environment. Compose reads .env. Never source untrusted environment files.

See [architecture and API](docs/API.md), [deployment and rollback](docs/DEPLOYMENT.md), [verification](docs/VERIFICATION.md), [walkthrough](docs/WALKTHROUGH.md) and [remaining work](IMPLEMENTATION_STATUS.md).

## Live portal

[Clear EMS on Render](https://clear-ems.onrender.com) serves the React build and the same-origin Java API. Choose Administrator, Human Resources or Employee and use the assigned account. Recruiter Demo runs entirely on fictional browser data. A free instance may need about a minute on first access after inactivity.

The production profile uses Neon PostgreSQL with a separate Flyway migration location (db/pg), secure cookies and no development mailbox. Set SPRING_PROFILES_ACTIVE=production, LIVE_JDBC_URL (JDBC with sslmode=verify-full and Java trust roots), LIVE_DB_USER, LIVE_DB_PASSWORD, APP_ORIGIN, COOKIE_SECURE=true, APP_DEMO_ONLY=false. Leave the bootstrap password variables unset after provisioning. In Accounts, choose Create access link and deliver it privately to the verified recipient. Links expire after 30 minutes. Without SMTP, administrators manage employee resets. Use Settings to rotate signed-in passwords.

Deploy only after Verify Clear EMS passes. Back up via a private Neon branch before schema changes. Restore into a separate branch and check data before switching the service. Never run the previous Basic-auth demo against live employee data. See docs/DEPLOYMENT.md for local alternatives.

## Import employees together

Sign in as Admin or HR. Open **Employees → Import employees**. Download the Excel or CSV template, or paste cells directly. Only the first worksheet is read. Limit each batch to 1,000 employees and each file to 2 MB.

| First Name | Last Name | Email | Department | Job Title | Salary | Joining Date | Status |
|---|---|---|---|---|---|---|---|
| Maya | Patel | maya@example.test | Engineering | Analyst | 48000 | 2025-04-01 | Active |

Create departments before importing. Use a unique work email, an existing department name, a plain monthly INR amount, an Excel date or YYYY-MM-DD, and Active or Inactive. Include all eight columns. Headers are optional for paste in the order above. Use values rather than formulas.

**Preview import** checks every row without writing. Correct flagged rows in the source and preview again. **Confirm import** revalidates and creates all records in one transaction. Existing employees are never updated. Each record receives an employee ID and a linked Employee login with no initial password. An administrator can distribute single-use links from Accounts. No bulk emails are sent. Use History to review the last 30 completed batches.
