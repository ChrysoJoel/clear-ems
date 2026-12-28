# Architecture and API

The React shell uses one same-origin fetch client. Spring Security protects REST endpoints with a server-side session, HttpOnly cookies, CSRF and authority checks. Accounts stores a BCrypt digest and revision. A revision mismatch invalidates the session on subsequent requests. The preview uses only the fictional dataset in model.js. Preview mode has no authenticated principal and no staff endpoints.

Employee, department and leave services use Spring Data JPA and Hibernate. Operations and Accounts use parameterized JdbcTemplate queries inside Spring transactions. Employee row locks serialize punch and leave changes. Leave decisions also use optimistic versioning. Approval totals are computed from committed approvals, with no second mutable balance counter. Cancelled requests use the legacy rejected storage value with a cancellation flag, surfaced as CANCELLED. Manager changes serialize against the policy row to reject cycles. Foreign keys restrict hard deletion.

## HTTP contract

Preserve the cookie jar. GET /api/auth/csrf returns a token. Send it as X-CSRF-TOKEN on every unsafe request. POST /api/auth/login with username and password as JSON. Refresh CSRF after login. GET /api/auth/me returns the role and linked employee ID. POST /api/logout ends the session. Basic authentication has been retired. Set local Postman variables and run the first three requests in order. Do not synchronize secrets.

- Public POST /api/auth/forgot and /api/auth/reset require CSRF. Reset accepts token and password.
- Personal /api/self routes include profile, password, attendance, punch/in, punch/out, leaves, leaves/{id}/cancel, notices, read/{id} and policy. A read ID of zero marks all.
- Staff /api/employees supports page, size (max 100), search, departmentId, active, sort and direction. DELETE here deactivates. PUT /api/employees/{id}/manager sets managerId. Staff can read /api/dashboard and manage /api/departments, /api/leaves and /api/attendance subject to method restrictions.
- Admin /api/admin routes include accounts, accounts/{employeeId}, invite/{employeeId}, erase/{employeeId}, events and policy. Only admin can DELETE.
- Reports derive from authorized API results in the browser. No public export URL exists. The directory fetches successive API pages for charts and cross-page search. Attendance and leave history are currently unbounded.
