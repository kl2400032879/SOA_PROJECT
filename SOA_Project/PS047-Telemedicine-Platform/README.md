# PS047 Telemedicine Platform

A Spring Boot 3 / Java 21 telemedicine backend split into independently deployable services, with Eureka discovery, a Spring Cloud Gateway, MySQL persistence, JWT authentication, and a lightweight Vite frontend.

## Architecture

| Component | Port | Responsibility | Database |
|---|---:|---|---|
| Service Registry | 8761 | Eureka registry and dashboard | — |
| API Gateway | 8080 | Routing, CORS, JWT verification, role and method checks | — |
| Auth Service | 8085 | Registration, login, BCrypt hashes, signed JWTs | `telemedicine_auth_db` |
| Patient Service | 8081 | Patient profile CRUD | `telemedicine_patient_db` |
| Practitioner Service | 8082 | Practitioner CRUD and availability | `telemedicine_practitioner_db` |
| Appointment Service | 8083 | Booking, rescheduling, status and consultation details | `telemedicine_appointment_db` |
| Prescription Service | 8084 | Prescription and medication item CRUD | `telemedicine_prescription_db` |
| Medical Record Service | 8086 | Patient records, practitioner access, revision history | `telemedicine_medical_record_db` |
| Notification Service | 8087 | In-app notifications and read state | `telemedicine_notification_db` |
| Frontend | 5173 | Browser client | — |

The gateway routes all clinical and notification APIs to Eureka service IDs using `lb://`. The services persist their own data; cross-service identifiers are validated over HTTP instead of using cross-database JPA relationships. Appointment booking uses a transaction and a database uniqueness constraint to prevent conflicting reservations. Medical-record edits create immutable history snapshots. Patient record reads and notification reads are scoped to the authenticated profile email. Practitioner record access is scoped to the signed-in practitioner profile. Registration, booking/status changes, prescription creation, and medical-record creation send generic in-app notifications through a token-protected internal endpoint; notification failures do not break care workflows.

## Requirements

- Java 21 and Maven 3.9+
- Docker Desktop with Compose, for the full stack
- MySQL 8.4, if running services outside Docker
- Node.js is not required to build the frontend image; for local frontend work use the installed npm version

## Run with Docker Compose

1. Copy `.env.example` to `.env` and replace the database password, JWT secret, internal notification service token, and seed account passwords. Use separate random secrets of at least 32 bytes. Never commit `.env`.
2. Build the Spring Boot executable JARs first (the backend Dockerfiles package these artifacts into their images), then build and start the stack:

   ```powershell
   mvn -f backend/pom.xml -DskipTests package
   docker compose up --build
   ```

3. Open the frontend at `http://localhost:5173`, Eureka at `http://localhost:8761`, and the gateway at `http://localhost:8080`.
4. Stop services with `Ctrl+C`, or run `docker compose down`. Persistent MySQL data lives in the `mysql-data` volume. To reset the local database, remove that volume with `docker compose down -v` (this deletes its data).

Compose waits for MySQL health before starting data services. Checked-in SQL scripts create databases and tables with `IF NOT EXISTS`; existing tables are not dropped. JPA updates entity schemas on startup.

## Build and test

From the repository root:

```powershell
mvn -f backend/pom.xml clean verify
```

This builds all nine Maven modules and runs their automated unit, web-layer, security-filter, and repository tests. Database integration behavior that requires a running MySQL server is not verified by the Maven unit-test suite; use a disposable Compose database for end-to-end CRUD checks.

For local service development, start MySQL and Eureka first, set the variables from `.env.example` in the shell, and run each module with `mvn -f backend/<module>/pom.xml spring-boot:run`. Keep the database and JWT variables consistent across services.

## API overview

All application requests below go through port 8080. Send `Authorization: Bearer <accessToken>` for protected routes. Swagger UI and OpenAPI docs are available on each service at `/swagger-ui.html` and `/v3/api-docs`.

| Method | Path | Purpose | Access |
|---|---|---|---|
| POST | `/api/auth/register` | Register a patient account | Public |
| POST | `/api/auth/login` | Authenticate by username or email | Public |
| GET, POST, PUT, DELETE | `/api/patients[/{id}]` | List, create, update, delete patients | Patient profile scoped to JWT email; practitioner access requires an assigned appointment; admin may list all |
| GET, POST, PUT, DELETE | `/api/practitioners[/{id}]` | List, create, update, delete practitioners | Practitioner can create/update only own profile; delete is admin-only |
| GET, POST | `/api/appointments[/{id}]` | List/read and book appointments | Patient/practitioner access is scoped to their own side of the appointment; admin may list all |
| PUT | `/api/appointments/{id}/confirm`, `/cancel`, `/complete`, `/reschedule` | Update appointment workflow | Authenticated; role/method checked at gateway |
| GET, POST, PUT, DELETE | `/api/prescriptions[/{id}]` | Read, create, update, delete prescriptions | Patients see their own prescriptions; practitioners see prescriptions they issued; delete is admin-only |
| GET | `/api/prescriptions/patient/{id}`, `/appointment/{id}` | Find prescriptions by related identifier | Patient profile ownership or prescription party authorization is enforced |
| GET, POST, PUT, DELETE | `/api/medical-records[/{id}]` | Read/create/update records; deletion is admin-only | Patient/record owner or authorized practitioner |
| GET | `/api/medical-records/patient/{id}`, `/appointment/{id}`, `/practitioner/{id}` | Find records and record history | Patient/practitioner profile ownership enforced |
| POST | `/api/notifications` | Create an in-app notification | Admin; services use a protected internal endpoint |
| POST | `/api/notifications/send-email` | Persist and send an HTML email | Admin only; delivery status is returned and persisted |
| POST | `/api/notifications/{id}/retry` | Retry a failed email delivery | Owning recipient only; sent deliveries cannot be resent through this route |
| GET | `/api/notifications/user/{userId}`, `/user/{userId}/history`, `/user/{userId}/unread-count`, `/{id}` | List, history, unread count, or retrieve notifications | JWT recipient email and user ID must match stored notification |
| PUT | `/api/notifications/{id}/read`, `/user/{userId}/read-all` | Mark one/all as read | Recipient only |
| DELETE | `/api/notifications/{id}` | Delete a notification | Recipient only |

Responses use `201 Created` for successful creation, `204 No Content` for deletion, `400` for invalid requests, `401` for missing/invalid authentication, `403` for disallowed roles, `404` for missing resources, and `409` for duplicate records or booked slots. DTO validation and service exception handlers provide structured errors where implemented. See [docs/08_API_Documentation.md](docs/08_API_Documentation.md) for route details.

## Database and security notes

Each service uses Spring Data JPA and its own MySQL schema. Checked-in SQL defines new record/history/notification tables; appointment booking is transactional. Passwords are stored using BCrypt. Auth issues HMAC-signed JWTs with role and user ID claims; the gateway and the new services verify tokens and roles. CORS is configured at the gateway for the configured frontend origin. Set `SERVICE_NOTIFICATION_TOKEN` to a separate random value shared by notification-producing services and Notification Service; it is never sent to the browser.

Notification Service supports persisted in-app notifications and SMTP email delivery. Set `MAIL_USERNAME` to the Gmail sender address and `MAIL_PASSWORD` to a Google App Password in `.env` (never commit real credentials); SMTP uses `smtp.gmail.com:587` with authentication and STARTTLS. Leave them blank to run in-app notifications without mail; attempted email events are persisted as `FAILED` until SMTP is configured. Service-generated registration, appointment, prescription, and medical-record notifications request email delivery while notification failure is isolated from the originating operation. `POST /api/notifications/send-email` is admin-only; internal services send events through the token-protected `/internal/notifications` endpoint. Delivery status and sent timestamp are persisted on each notification.

To verify real SMTP delivery, configure `MAIL_USERNAME` and a Gmail App Password in `.env`, restart the stack, log in as an admin to get a JWT, then send `POST /api/notifications/send-email` through the gateway with `Authorization: Bearer <token>` and JSON such as `{"userId":1,"recipientEmail":"your-verified-address@example.com","title":"SMTP check","message":"This is a delivery test.","notificationType":"PATIENT_REGISTRATION"}`. Check the response for `deliveryStatus: SENT` and a non-null `sentAt`; a `FAILED` status means SMTP did not confirm sending. Never put the app password in a request or frontend code.

The default JWT key in service configuration is for local development only. Set `JWT_SECRET` and seed account passwords before running the application. The seeded development accounts are configurable with `AUTH_*` environment variables. Do not use sample credentials or this project as-is to process real patient data.

## Team workflow and contribution records

See [CONTRIBUTING.md](CONTRIBUTING.md) for the branch, commit, review, and contribution log format. This supplied workspace currently has no committed project history, so historical individual contributions cannot be reconstructed from Git; record each contributor and work item as the team makes changes rather than inventing past commits.

## Scope

The consultation workflow stores appointment details and a meeting link; it does not implement live video calling. Add and configure a conferencing provider before representing the platform as offering live consultations.
