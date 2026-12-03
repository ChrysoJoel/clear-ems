# API reference

Base URL: `http://localhost:8080/api`. Authentication: HTTP Basic. Use local admin/HR credentials for modifications and demo credentials for GET. All request bodies use JSON.

| Method | Path | Purpose | Status |
|---|---|---|---|
| GET | /auth/me | Verify credentials and role | 200 |
| GET | /dashboard | Counts and department statistics | 200 |
| GET | /employees | List/search/filter/page | 200 |
| GET | /employees/{id} | Employee details | 200 |
| POST | /employees | Create | 201 |
| PUT | /employees/{id} | Replace editable fields | 200 |
| DELETE | /employees/{id} | Deactivate (admin) | 204 |
| GET | /departments | List | 200 |
| POST | /departments | Create | 201 |
| PUT | /departments/{id} | Rename | 200 |
| DELETE | /departments/{id} | Delete unused (admin) | 204 |
| GET | /leaves | List requests | 200 |
| POST | /leaves | Submit | 201 |
| PATCH | /leaves/{id}/decision | Approve or reject | 200 |

Example `GET /employees?search=EMP-00001&page=0&size=8&sort=id&direction=asc`. Optional filters `departmentId` and `active`.

```json
{"firstName":"Alex","lastName":"Sample","email":"alex@example.test","jobTitle":"Developer","salary":50000,"joiningDate":"2025-01-01","departmentId":1,"active":true}
```

Get department IDs from `GET /departments` first. Use the numeric `id` in paths; `employeeCode` is the human-facing identifier.

Department body: `{"name":"Operations"}`. Leave body: `{"employeeId":1,"startDate":"2027-01-10","endDate":"2027-01-12","reason":"Personal"}`. Decision: `{"status":"APPROVED"}`.

Import `postman/Clear EMS.postman_collection.json`. Replace collection variables `employeeId`, `departmentId` and `leaveId` with actual response IDs. For requests that modify data, use a local database and change sample email values on repeated runs. No real employee data should be used.
