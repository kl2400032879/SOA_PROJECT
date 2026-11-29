# Multi-Vendor Telemedicine & Virtual Consultation Engine

## Services
Eureka 8761
Gateway 8080
Auth 8081
Patient 8082
Practitioner 8083
Appointment 8084
Consultation 8085
Prescription 8086
Notification 8087
Medical Record 8088

## Requirements
Java 17, Maven, MySQL.

The React frontend requires Node.js 20.19+ (or 22.12+) and npm.

Set `DB_USERNAME` and `DB_PASSWORD` environment variables for the services. Notification Service and Medical Record Service use isolated schemas named `telemedicine_review1_notification_db` and `telemedicine_review1_medical_record_db` to keep them separate from existing project databases.

Set `JWT_SECRET` to the same secret used by Auth Service, API Gateway, Notification Service and Medical Record Service. It must be at least 32 UTF-8 bytes. JWT access tokens expire after `JWT_EXPIRATION_MS` (default 3,600,000 ms / one hour). Newly registered passwords are BCrypt hashes; existing plaintext accounts are upgraded to BCrypt after a successful login. Public self-registration creates PATIENT accounts only. Gmail sending additionally requires `MAIL_USERNAME` and `MAIL_PASSWORD` (Google App Password) for Notification Service. Credentials are read only from the environment.

Email registration/reset OTP delivery also requires a private `INTERNAL_API_KEY` shared by Auth Service and Notification Service. The local `.env` contains a generated key; `.env` is ignored by Git. Configure a strong private value in `.env` on another machine before starting those two services.

## Docker Compose deployment

The full stack is deployed using `docker compose up --build -d`. In this checkout, existing local Java processes occupy host ports 8761 and 8080, so Compose publishes Eureka on `http://localhost:8762`, Gateway/aggregated Swagger on `http://localhost:8089`, and the frontend on `http://localhost:3000`. Internal containers still communicate on Eureka 8761 and Gateway 8080. Check service status with `docker compose ps` and logs with `docker compose logs -f <service>`; stop this Compose stack with `docker compose down` (the database volume is retained).

## AWS demo deployment

Terraform for a single EC2 host in Mumbai and Windows AWS CLI IAM Identity Center setup are documented in [docs/AWS_DEPLOYMENT.md](docs/AWS_DEPLOYMENT.md). The AWS configuration exposes only the frontend on HTTP port 80 to a configured IPv4 `/32`; the frontend proxies Gateway APIs and Swagger internally. Terraform plans and local validation do not launch infrastructure. Do not run `terraform apply` until you have reviewed the current cost estimate and explicitly approved it. This HTTP-only deployment is restricted demo setup and is not suitable for real patient data.

## Manual Spring Boot start order
1. MySQL
2. eureka-server
3. auth-service
4. patient-service
5. practitioner-service
6. appointment-service
7. consultation-service
8. prescription-service
9. api-gateway
10. notification-service
11. medical-record-service

Manual Eureka: http://localhost:8761
Manual Gateway: http://localhost:8080
Docker Eureka: http://localhost:8762
Docker Gateway and Swagger UI: http://localhost:8089/swagger-ui/index.html
Docker frontend: http://localhost:3000
Auth Swagger UI: http://localhost:8081/swagger-ui/index.html
Notification Swagger UI: http://localhost:8087/swagger-ui.html
Medical Record Swagger UI: http://localhost:8088/swagger-ui/index.html

Copy `.env.example` to `.env`, set the database password and one shared `JWT_SECRET`, and keep `.env` local (it is git-ignored). The auth service, gateway, and both new services read this same environment key. Start services from the project root in separate terminals; use the supplied PowerShell launch scripts for services that need values from `.env`:

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your-mysql-password"
$env:JWT_SECRET="the-same-secret-configured-in-auth-and-gateway"
./run-notification-service.ps1
```

Use another terminal with the same database/JWT environment values for medical records:

```powershell
./run-medical-record-service.ps1
```

Configure `MAIL_USERNAME` and `MAIL_PASSWORD` before starting Notification Service to send email. `POST /api/notifications/test-email` requires an ADMIN JWT by default. For local Swagger-only testing, set `NOTIFICATION_TEST_EMAIL_PUBLIC_ENABLED=true` in the local `.env`; this setting is false by default and should not be enabled in deployed environments. The request body is `{"recipientEmail":"you@example.com"}`. The response is `200` and `status: SENT` only after JavaMailSender returns successfully; failed delivery is persisted as `FAILED` and returns `502`.

New API routes through the gateway:

- `POST /api/notifications` create an in-app notification for the authenticated user's email; `GET /api/notifications` and `GET /api/notifications/{id}` list/read only the caller's notifications; `DELETE /api/notifications/{id}` delete an owned notification.
- `POST /api/notifications/test-email` send and persist a test email (ADMIN only).
- `GET /api/medical-records/{id}`: record owner PATIENT, record's PRACTITIONER, or ADMIN.
- `GET /api/medical-records/patient/{patientId}`: owning PATIENT, PRACTITIONER limited to records they authored, or ADMIN.
- `GET /api/medical-records/doctor/{doctorId}`: that PRACTITIONER or ADMIN. `/practitioner/{id}` is also accepted as an alias.
- `POST /api/medical-records` and `PUT /api/medical-records/{id}`: owning PRACTITIONER or ADMIN; the Patient, Practitioner and Appointment IDs are checked against registered services and appointment participants must match.
- `DELETE /api/medical-records/{id}` and `GET /api/medical-records`: ADMIN only.

Medical record request fields: required `patientId`, `practitionerId` (or `doctorId`), `appointmentId`, `diagnosis`; optional `patientEmail`, `symptoms`, `prescription`, `treatmentPlan` (or `treatment`), `notes`, `laboratoryReportReferences`, `documentReferences`. Records store external IDs rather than unsafe JPA relations to other services' databases. The two reference lists hold report/document references, not uploaded file contents. To override local integration URLs, set `PATIENT_SERVICE_URL`, `PRACTITIONER_SERVICE_URL` or `APPOINTMENT_SERVICE_URL`.

## Frontend

The `frontend/` folder is a responsive React + TypeScript + Vite healthcare UI. It uses the API Gateway rather than calling individual services from the browser. The frontend base URL is configured with `VITE_API_BASE_URL` (copy `frontend/.env.example` to `frontend/.env.local` to override it). Authentication tokens are kept in `sessionStorage`, attached as Bearer tokens, and cleared when expired or rejected. The backend currently issues bearer tokens rather than HttpOnly cookies.

Run the frontend in its own terminal:

```powershell
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. Run a production build with `npm run build`.

The UI includes the Carewell landing page, CAPTCHA-protected login, patient registration with email OTP verification and resend, password reset by email OTP, PATIENT/PRACTITIONER/ADMIN role-gated dashboard routes, profile, appointments, medical records, notifications, access-denied and not-found pages. Backend roles use `PRACTITIONER`; the UI labels that role as Doctor. Email OTP requires Auth Service to reach Notification Service with the same `INTERNAL_API_KEY`, and Notification Service needs valid `MAIL_USERNAME`/`MAIL_PASSWORD` environment configuration. Phone/SMS OTP, document upload, notification read/unread, and user/role administration are not exposed by the existing backend APIs, so those actions are not presented as working features.

Auth APIs used by the frontend (directly or through Gateway): `GET /api/auth/captcha`, `POST /api/auth/register/start`, `POST /api/auth/register/resend`, `POST /api/auth/register/verify`, `POST /api/auth/login`, `GET /api/auth/me`, `POST /api/auth/password-reset/start`, and `POST /api/auth/password-reset/complete`. Registration/login/reset requests include a CAPTCHA id and answer; registration and reset OTPs are six-digit email codes, expire after five minutes, and are rate-limited. CAPTCHA verification is server-side and single-use.

The gateway permits the Vite development origin (`localhost:5173`) for CORS. Profile self-lookups are available at `GET /api/patients/user/{userId}` and `GET /api/practitioners/user/{userId}`; Gateway checks those paths against the JWT role and account id. Existing general list endpoints for appointments and service data are broader than user-scoped APIs, so role UI checks cannot replace backend authorization on those existing routes. Do not expose service ports publicly; use the Gateway and add service-side policies before production deployment.

Appointments can be listed using `GET /api/appointments/patient/{patientId}` or `GET /api/appointments/practitioner/{practitionerId}`. Through the Gateway, the caller must have the corresponding role and the requested profile must belong to their JWT account. `GET /api/appointments` is reserved for ADMIN. Keep clients on the Gateway so its identity check is applied.

Example create request (use IDs that exist in Patient, Practitioner and Appointment services; call with a PRACTITIONER/ADMIN bearer token):

```json
{
  "patientId": 101,
  "doctorId": 201,
  "appointmentId": 301,
  "diagnosis": "Fever",
  "symptoms": "Headache and body pains",
  "prescription": "Paracetamol",
  "treatment": "Medication and rest",
  "notes": "Review after 3 days",
  "laboratoryReportReferences": [],
  "documentReferences": []
}
```

Medical Record returns 201 on create, 200 on reads/updates, and 204 on successful deletion. Validation/reference failures return 400, duplicate appointment records return 409, missing records return 404, missing/invalid JWT returns 401, and ownership/role denial returns 403. Swagger uses the Bearer JWT Authorize control. Login again after deployment to obtain a token containing the account ID used to validate profile ownership.

## Postman flow
Public patient registration now uses `GET /api/auth/captcha`, `POST /api/auth/register/start`, then `POST /api/auth/register/verify` with the emailed OTP. Login requires a fresh CAPTCHA as well as the credentials (`captchaId`, `captchaAnswer`); the response includes the JWT token, type, email and role. Use `Authorization: Bearer <token>` in Swagger's **Authorize** dialog or through the API Gateway. `GET /api/auth/me` verifies the current token.

After registration and login, create the patient's profile with `POST /api/patients/me` using the Bearer token and profile fields (name, age, gender, phone, address). Practitioner accounts are provisioned by an administrator at `POST /api/auth/admin/practitioners`; create the corresponding profile through admin `POST /api/practitioners`. Patients should book with status `SCHEDULED` and a slot exposed by the practitioner's availability API.

POST /api/appointments
{
 "patientId":1,"practitionerId":1,"appointmentDate":"2026-09-25",
 "appointmentTime":"10:30","status":"CONFIRMED"
}

POST /api/consultations
{
 "appointmentId":1,"meetingLink":"https://meet.example.com/consult-1",
 "startTime":"2026-09-25T10:30:00","endTime":"2026-09-25T11:00:00",
 "status":"COMPLETED","notes":"Patient evaluated successfully"
}

POST /api/prescriptions
{
 "consultationId":1,"patientId":1,"practitionerId":1,
 "date":"2026-09-25","diagnosis":"Common cold",
 "medicines":"Paracetamol 500mg - twice daily for 3 days"
}

Security and validation are implemented across the authentication and gateway paths, but production readiness still requires a full service-boundary authorization audit, HTTPS/secret-management deployment, live integration verification, and tested database migrations. See [the evidence-based checklist](RUBRIC_CHECKLIST.md) and [test instructions](docs/TESTING.md) for verified coverage and outstanding release gates.
