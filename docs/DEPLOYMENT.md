# Deployment, migration and recovery

## Configuration

The local run.sh chooses a private H2 path and development mailbox. For other environments use the jar or Docker directly. Start from .env.example for Compose and never commit filled values.

| Variable | Use |
| --- | --- |
| ADMIN_PASSWORD, HR_PASSWORD | Initial bootstrap secrets for admin and hr. Choose separate random values of 12+ characters, max 72 UTF-8 bytes. Only inserts missing bootstrap accounts. Remove after initialization. |
| APP_DEMO_ONLY | Set true to disable all database logins for public recruiter preview. Use a dedicated empty, disposable database. |
| APP_ORIGIN | Exact external browser origin, e.g. https://hr.example.org without trailing slash. Used for emailed reset links. |
| COOKIE_SECURE | Set true behind HTTPS. Local HTTP uses false. |
| PORT | HTTP listener, defaults to 8080. Use the platform-provided value on Render. |
| DB_URL, DB_USER, DB_PASSWORD | Direct jar or container JDBC settings. Default H2 file under ./data is for development. Use an isolated MySQL schema and TLS with certificate verification for remote connections. |
| DB_ROOT_PASSWORD | Only for the local Compose MySQL service. The application must not use root. |
| SPRING_MAIL_HOST, SPRING_MAIL_PORT, SPRING_MAIL_USERNAME, SPRING_MAIL_PASSWORD, MAIL_FROM | Configure authenticated SMTP with required STARTTLS, normally port 587. |
| ADMIN_EMAIL, HR_EMAIL | Password recovery addresses for the two bootstrap accounts. |
| LOCAL_OUTBOX | Optional absolute private directory for development only. Leave unset in production. Without SMTP or a mailbox, links cannot be delivered. |

## Local containers

Use a new Compose project name for isolation. With a private .env containing bootstrap credentials and mail settings, run `docker compose -p clear2local up --build`. For a new MySQL 8.4 volume, set both database passwords and run `docker compose -p clear2mysql -f compose.yaml -f compose.mysql.yaml up --build`. Use the same project name and file flags with down to stop. Never use down -v on data you need.

## Staging and production gates

1. Restore an encrypted backup into an isolated staging database. Confirm the existing departments, employees and leave_requests mappings match V1 and check for case-insensitive duplicate email addresses. Confirm employee emails are verified before enabling password recovery. Stop writers during cutover.
2. Start one instance against the copy. Hibernate DDL is off. Flyway baselines an existing unversioned schema at 0, creates absent V1 tables and runs V2. V2 preserves IDs, adds employee contact and manager fields, adds leave category, cancellation and feedback, creates accounts, punches, policy, events and notices, and backfills inactive or unactivated employee logins. Legacy leave defaults to Casual. Inspect flyway_schema_history, compare all original row counts and relationships, then rerun the smoke checks. No production database has been migrated here.
3. Validate SMTP, trusted TLS termination, cookie behavior, backup restoration, session expiry, payroll access, concurrency and realistic load. Configure upstream request limits. Keep a single replica with in-memory sessions unless adding shared session storage. Use a narrowly scoped migration account and remove DDL privileges after migration.
4. For Render choose the repository root Dockerfile, configure the variables above as service secrets, use /actuator/health, and supply an external persistent MySQL database for staff use. For public previews use APP_DEMO_ONLY=true without staff credentials and a dedicated ephemeral H2 database. Do not use a production connection for a preview.
5. Roll back by stopping new writes, capturing a fresh snapshot, restoring the pre-upgrade backup into a separate database, and pointing the previous application image at that restored copy. Reconcile post-cutover writes before reopening. MySQL DDL may commit partially. Do not delete migration history, use Flyway clean or roll back to a public build that exposes real records.
