# Clear EMS — Employee Management System

A smaller, understandable Java backend portfolio project. Manage employee records, departments and leave requests through a React JavaScript dashboard. This project is independent of Workforce Hub: it uses different database names and volumes.

## Start here (Mac, Docker Desktop)

1. Extract the ZIP. Open `clear-ems` in IntelliJ IDEA. Open its terminal.
2. Start Docker Desktop. Stop your old EMS if it is using port 8080 (do not delete its volumes).
3. Run:

```bash
docker compose up --build -d
```

4. Follow the startup logs:

```bash
docker compose logs -f app
```

5. Open http://localhost:8080 and choose **Explore recruiter demo** or sign in as admin. Health: http://localhost:8080/actuator/health.

| Account | Username | Password (local only) | Access |
| --- | --- | --- | --- |
| Admin | admin | local-admin-123 | All implemented operations |
| HR | hr | local-hr-123 | Read, create, edit and review leave; no DELETE |
| Demo | demo | demo-view | Read-only |

Default H2 database persists in a named Docker volume. No MySQL credentials or `.env` needed. The first startup seeds fictional records. `docker compose stop` stops the service; `docker compose up -d` restarts it. Do not use `down -v` unless you intend to delete this project's data.

## Run without Docker (for learning Java)

Use Java 21 LTS, Maven 3.9+, Node.js 22.12+ and npm. You can keep other JDK versions installed, but select Java 21 as the IntelliJ Project SDK and Maven runner JDK. `java -version` and `mvn -version` should show Java 21. Docker includes its own JDK.

Terminal 1:

```bash
cd backend
mvn spring-boot:run
```

Terminal 2 (from project root):

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. Vite proxies `/api` to port 8080. The backend-only startup does not serve the React page until the UI is built and copied into its static resources (Docker does this automatically).

## Package structure

```
backend/src/main/java/com/clearems/
  EmsApplication.java        # Spring Boot entry point
  entity/                    # Database table mappings
  dto/                       # Request validation and response data
  repository/                # JPA queries and database access
  service/                   # Business rules, transactions, DTO mapping
  controller/                # REST endpoints
  security/                  # Authentication and permissions
  exception/                 # Consistent HTTP errors
  config/                    # Fictional seed data
frontend/src/
  pages/                     # Login, dashboard, employees, departments, leave
  components/                # Reusable fields, messages and statuses
  services/                  # Central HTTP client
  App.jsx                    # Navigation and login state
  styles.css                 # Responsive dashboard design
```

## Technology decisions

Java 21, Spring Boot 3.5.16, Spring MVC, Spring Data JPA, Hibernate, Jakarta Validation, Spring Security, Maven, H2 (default), MySQL 8.4 (optional), React 19, JavaScript, Vite, CSS, JUnit, Mockito, MockMvc and Docker. No Lombok: getters and setters are visible. No JWT, Redis, Material UI or microservices in this first version: fewer moving parts. HTTP Basic is deliberately used for teaching security. Use HTTPS for any public deployment. The demo-only mode disables registration of privileged accounts; never use real employee data with demo access enabled. Credentials are not persisted in browser storage; reloading requires a new login.

## Main features

- Employee create/read/update/soft-delete; search by name, email or generated employee code; filters, pagination and sorting.
- Department CRUD, employee counts and protection against deleting assigned departments.
- Leave submission by HR/admin on behalf of employees, overlapping-date validation, pending/approved/rejected status, optimistic locking for decisions.
- Dashboard counts from actual API data. Fictional data and read-only recruiter login.
- Validation and meaningful 400/401/403/404/409 errors.

This is a learning/portfolio version, not a real HR production service. Employee self-service accounts, leave balances, attendance, payroll processing, JWT, Redis, database migrations and audit logs are intentionally not implemented. H2/MySQL schema is managed using Hibernate `update` for development; use versioned migrations and production-grade identity management before real deployment.

## Optional MySQL setup

From project root, copy `.env.example` to `.env`, change both DB passwords (use simple strong alphanumeric passwords for this exercise) and keep that file private. Run:

```bash
cp .env.example .env
# Edit .env before starting MySQL.
docker compose -f compose.yaml -f compose.mysql.yaml up --build -d
```

The MySQL service uses a **new** named volume and the same DB_PASSWORD for both the application and MySQL initialization. It is accessible only inside the Compose network. Switching between H2 and MySQL does not migrate records. If changing the password after a MySQL volume is initialized, update the MySQL account itself; environment variables alone do not change existing users. Do not delete data to troubleshoot credentials.

## Tests and verification

```bash
cd backend
mvn clean verify
```

The included tests exercise duplicate email rejection, invalid page size, unauthenticated access, demo write denial, employee creation, search, leave overlap, approval and admin-only DELETE. CI runs backend tests, frontend build and Docker build. Runtime tests have not been executed in the generation environment; see [verification](docs/VERIFICATION.md).

## Documentation

- [Understand the code](docs/WALKTHROUGH.md)
- [REST API and Postman](docs/API.md)
- [Public deployment](docs/DEPLOYMENT.md)
- [Verification status](docs/VERIFICATION.md)
