# Source inventory relative to original checkout

## Added

- `IMPLEMENTATION_STATUS.md`
- `backend/src/main/java/com/clearems/controller/Operations.java`
- `backend/src/main/java/com/clearems/security/Accounts.java`
- `backend/src/main/resources/db/migration/V1__baseline.sql`
- `backend/src/main/resources/db/migration/V2__operations.sql`
- `backend/src/test/java/com/clearems/DemoTest.java`
- `backend/src/test/java/com/clearems/MigrationTest.java`
- `docs/CHANGES.md`
- `frontend/package-lock.json`
- `frontend/src/components/UI.jsx`
- `frontend/src/model.js`
- `frontend/src/model.test.js`
- `frontend/src/pages/Tools.jsx`
- `run.sh`

## Modified

- `.env.example`
- `.github/workflows/ci.yml`
- `Dockerfile`
- `README.md`
- `backend/pom.xml`
- `backend/src/main/java/com/clearems/EmsApplication.java`
- `backend/src/main/java/com/clearems/controller/AuthController.java`
- `backend/src/main/java/com/clearems/controller/DashboardController.java`
- `backend/src/main/java/com/clearems/controller/DepartmentController.java`
- `backend/src/main/java/com/clearems/controller/EmployeeController.java`
- `backend/src/main/java/com/clearems/controller/LeaveController.java`
- `backend/src/main/java/com/clearems/dto/DashboardResponse.java`
- `backend/src/main/java/com/clearems/dto/DepartmentRequest.java`
- `backend/src/main/java/com/clearems/dto/EmployeeRequest.java`
- `backend/src/main/java/com/clearems/dto/EmployeeResponse.java`
- `backend/src/main/java/com/clearems/dto/LeaveDecision.java`
- `backend/src/main/java/com/clearems/dto/LeaveForm.java`
- `backend/src/main/java/com/clearems/dto/LeaveResponse.java`
- `backend/src/main/java/com/clearems/dto/PageResponse.java`
- `backend/src/main/java/com/clearems/entity/Department.java`
- `backend/src/main/java/com/clearems/entity/Employee.java`
- `backend/src/main/java/com/clearems/entity/LeaveRequest.java`
- `backend/src/main/java/com/clearems/entity/LeaveStatus.java`
- `backend/src/main/java/com/clearems/exception/ConflictException.java`
- `backend/src/main/java/com/clearems/exception/GlobalExceptionHandler.java`
- `backend/src/main/java/com/clearems/exception/NotFoundException.java`
- `backend/src/main/java/com/clearems/repository/DepartmentRepository.java`
- `backend/src/main/java/com/clearems/repository/EmployeeRepository.java`
- `backend/src/main/java/com/clearems/repository/LeaveRepository.java`
- `backend/src/main/java/com/clearems/security/SecurityConfig.java`
- `backend/src/main/java/com/clearems/service/DashboardService.java`
- `backend/src/main/java/com/clearems/service/DepartmentService.java`
- `backend/src/main/java/com/clearems/service/EmployeeService.java`
- `backend/src/main/java/com/clearems/service/LeaveService.java`
- `backend/src/main/resources/application.yml`
- `backend/src/test/java/com/clearems/ApiIntegrationTest.java`
- `backend/src/test/java/com/clearems/service/EmployeeServiceTest.java`
- `backend/src/test/resources/application.yml`
- `compose.yaml`
- `docs/API.md`
- `docs/DEPLOYMENT.md`
- `docs/VERIFICATION.md`
- `docs/WALKTHROUGH.md`
- `frontend/index.html`
- `frontend/package.json`
- `frontend/src/App.jsx`
- `frontend/src/components/Common.jsx`
- `frontend/src/main.jsx`
- `frontend/src/pages/Dashboard.jsx`
- `frontend/src/pages/Departments.jsx`
- `frontend/src/pages/Employees.jsx`
- `frontend/src/pages/Leaves.jsx`
- `frontend/src/pages/Login.jsx`
- `frontend/src/services/api.js`
- `frontend/src/styles.css`
- `frontend/vite.config.js`
- `postman/Clear EMS.postman_collection.json`

## Retired from upgrade

- `backend/src/main/java/com/clearems/config/DemoData.java`
