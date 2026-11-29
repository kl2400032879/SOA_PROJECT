# API guide

Use `http://localhost:8089/swagger-ui/index.html` for the deployed Docker Compose Gateway (the manual Gateway default is `http://localhost:8080/swagger-ui/index.html`). Service docs are available at `/swagger-ui/index.html` on each service port, but the Gateway is the supported browser entry point for JWT role checks and trusted identity headers. Use the Authorize dialog with the complete `Bearer <token>` value.

## Authentication

- `GET /api/auth/captcha` returns `captchaId` and `imageDataUri`.
- `POST /api/auth/register/start` accepts name, email, password, role PATIENT, optional profile fields, `captchaId`, `captchaAnswer`; it sends a server-generated email OTP.
- `POST /api/auth/register/resend` accepts email plus a fresh CAPTCHA after the resend cooldown.
- `POST /api/auth/register/verify` accepts email and six-digit OTP; returns a signed token only on successful verification.
- `POST /api/auth/login` accepts email/password and CAPTCHA; returns token, tokenType, email, role, message.
- `GET /api/auth/me` requires a valid Bearer JWT.
- `POST /api/auth/password-reset/start` accepts email and CAPTCHA; `POST /api/auth/password-reset/complete` accepts email, OTP and new password.

## Profiles and appointments

- Patient self-profile: `GET/POST/PUT /api/patients/me`.
- Practitioner self-profile: `GET/PUT /api/practitioners/me`.
- Practitioner weekly schedule: `GET/PUT /api/practitioners/me/availability`; JSON shape: `{"weeklyAvailability":[{"dayOfWeek":"MONDAY","startTime":"09:00","endTime":"17:00"}]}`. Empty list clears availability. A date query is available at `GET /api/practitioners/{id}/availability?date=yyyy-MM-dd`.
- Patient appointment list: `GET /api/appointments/patient/{patientId}`; practitioner list: `GET /api/appointments/practitioner/{practitionerId}`. The Gateway confirms the profile ID belongs to the authenticated account. `GET /api/appointments` is ADMIN only.
- `POST /api/appointments` requires a future ISO date, time, patient/practitioner IDs and optional email. Patient booking identity and email are taken from Gateway headers, not trusted from the body. The practitioner must have published hours and both patient/provider must be free for that 30-minute slot.
- `PUT /api/appointments/{id}` lets the owning patient cancel their own visit, the assigned practitioner manage status, or an ADMIN update. `DELETE /api/appointments/{id}` is ADMIN only.

## Notifications and medical records

- Notifications: `POST/GET /api/notifications`, `GET/DELETE /api/notifications/{id}` for the authenticated account; `POST /api/notifications/test-email` is admin or local loopback according to service configuration.
- Records: `GET /api/medical-records/patient/{patientId}`, `GET /api/medical-records/practitioner/{id}`, `GET /api/medical-records/{id}`, plus practitioner/admin create/update and admin delete/list as enforced by Medical Record Service.
- Appointment reminder and Auth OTP email use the internal `POST /api/notifications/internal/email` API with an environment-provided internal key; it is not a public UI endpoint.

Input errors use HTTP 400, conflicts 409, missing resources 404, missing/expired JWT 401, role/ownership failures 403, and unavailable downstream services 503/502 depending on the caller. Check each OpenAPI schema for the full DTO fields.
