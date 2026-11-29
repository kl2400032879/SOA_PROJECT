# Evaluation checklist

Statuses reflect only artifacts and commands verified in this workspace. A successful compile does not establish that a live integration works.

| Area | Status | Evidence and remaining work |
|---|---|---|
| End-to-end product and smart appointments | PARTIAL | Registration OTP/JWT, patient profiles, practitioner availability, booking, conflict checks, appointment reminders, records and notifications are implemented. Live multi-service booking and reminder email were not exercised against MySQL/Eureka/SMTP. |
| REST and validation | PARTIAL | Typed request DTO validation and status/error handling exist in Auth and Appointment; all ten Maven modules compile/test. Several legacy CRUD services have no automated tests or complete service-level validation demonstrated. |
| Security | PARTIAL | JWT and Gateway role/ownership checks, BCrypt, public auth flow and Swagger bearer auth are implemented. Legacy service ports and CRUD endpoints need a full service-side authorization audit; do not expose those ports directly. |
| Database | PARTIAL | Compose MySQL is healthy and Spring services initialized MySQL connections/schemas at startup; Auth integration tests also use H2. Persistent CRUD workflows were not exercised through the deployed APIs. |
| Frontend | PARTIAL | React/Vite production build and Compose frontend health check pass; frontend and Auth CAPTCHA endpoints return HTTP 200. Full authenticated browser workflows and screenshots were not verified. |
| Container deployment | PASS | All 11 images built; 12 containers (MySQL, Eureka, 9 application services including Gateway and frontend) are healthy. All nine Eureka client applications registered UP. Host conflicts required published ports 8762 and 8089. |
| Terraform/cloud | PARTIAL | AWS EC2/IAM/SSM/network templates exist. Terraform CLI is unavailable, so validation was not run; no cloud account/deployment URL was available. |
| Documentation/demo | PARTIAL | README and architecture/API/database/feature/contribution docs exist. Demo needs live evidence and completed team records. |
| Team/Git history | NOT VERIFIED | This checkout has no project-local `.git`; actual branches, commit quality and team contributions cannot be assessed or fabricated. |

## Verification completed

- `mvn -B test` passed in all ten service directories: Auth (12 tests), Appointment (4), Medical Record (3); Gateway, Patient, Practitioner, Consultation, Prescription, Notification and Eureka had no tests to run in this invocation.
- `npm run build` passed (`tsc -b` and Vite production build). Vite reports the main JS bundle at about 510 kB and emits a non-fatal chunk-size warning.
- `docker compose config --quiet` passed; `docker compose up --build -d` built and launched the full stack.
- MySQL, Eureka, all app containers and frontend passed Docker health checks. Eureka showed API Gateway and all eight microservices registered `UP`.
- Live smoke checks: frontend, Gateway Swagger, Eureka and Auth CAPTCHA returned HTTP 200; protected medical-records GET without JWT returned HTTP 401; frontend-origin CORS preflight returned HTTP 200; all eight aggregated OpenAPI documents returned HTTP 200.
- SMTP delivery, authenticated booking/CRUD end-to-end scenarios and a cloud deployment were not verified. Terraform and AWS CLI are not installed, and AWS credentials are unavailable.

## Release gates to reach a defensible Level 5

1. Complete live authenticated workflows (captcha, registration, login, booking, record CRUD) and send a test email with the configured SMTP credentials.
2. Add integration coverage for each legacy CRUD service and authorization/validation behavior at the service boundary.
3. For public cloud hosting, configure an AWS account/CLI credentials and Terraform, validate/review the plan, then deploy in an authorized account.
4. Capture real browser screenshots and a live workflow recording after backend restart.
5. Connect the project to its intended Git repository and fill contribution evidence from actual commit/branch history.
