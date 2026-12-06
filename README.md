# Ndosi Final Assessment - API Project

Automated API tests (Java, Rest-Assured, JUnit 5, Maven) for the Ndosi Test API:
https://www.ndosiautomation.co.za/APIDEV (Development server, documented in Swagger)

## What is tested
| Step | Endpoint | Check |
|---|---|---|
| 1. Register a new user (group: **Do Not Use**) | `GET /groups`, `POST /register` | status 201; details are generated fresh each run, so they are always unique |
| 2. Pending user cannot log in | `POST /login` | status is not 200 |
| 3. Admin approves the new user | `POST /login` (admin), `GET /admin/users`, `PUT /admin/users/{id}/approve` | status 200 |
| 4. Admin makes the new user an admin | `PUT /admin/users/{id}/role` with `{"role": "admin"}` | status 200 |
| 5. Log in with the new user | `POST /login` | status 200, token returned, email matches |
| 6. Verify the admin role | login response, `GET /admin/users` | role is `admin`; the admin-only endpoint accepts the new token |

## Tech stack
| Purpose | Tool |
|---|---|
| Language | Java 17 |
| API testing | Rest-Assured 5 |
| Test runner | JUnit 5 |
| Build tool | Maven |
| Pipeline | GitHub Actions |

## Project structure
```
src/test/java/za/co/bella/api/
  TestUser.java            generates unique user details
  BaseApiTest.java         base URL, login helper, token handling
  UserLifecycleApiTest.java the six steps above
.github/workflows/api-tests.yml   the pipeline
```

## Admin credentials
The admin email and password are **not** stored in the code. They are read from two environment variables:
`ADMIN_EMAIL` and `ADMIN_PASSWORD`.

**Locally (Windows PowerShell):**
```powershell
$env:ADMIN_EMAIL="<admin email>"
$env:ADMIN_PASSWORD='<admin password>'
mvn test
```
**In GitHub:** Settings -> Secrets and variables -> Actions -> New repository secret, and add `ADMIN_EMAIL` and `ADMIN_PASSWORD`.

## Pipeline
- Runs on **every push**
- Runs **every day at 12 midnight (South African time)** - cron `0 22 * * *` (GitHub uses UTC)
- Can also be started manually (Actions tab -> API tests -> Run workflow)
- Uploads the test report as a downloadable artifact on every run

## Reports
- Test results: `target/surefire-reports/`
- HTML report: `target/site/surefire-report.html` (after `mvn surefire-report:report-only`)
