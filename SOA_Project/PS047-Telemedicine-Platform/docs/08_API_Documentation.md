# API documentation

Application routes are exposed at the API Gateway on port `8080`. Send `Authorization: Bearer <accessToken>` on protected routes. The gateway verifies the JWT signature, expiration, subject, and role, then applies role and HTTP method rules. Request DTO validation errors return `400`; missing resources return `404`; duplicate resources or appointment slots return `409`.

## Authentication

| Method | Path | Access | Result |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Creates a patient account (`201`) |
| POST | `/api/auth/login` | Public | Accepts `email` or `username` plus `password`; returns a bearer token (`200`) |

Login example:

```http
POST /api/auth/login
Content-Type: application/json

{"email":"<AUTH_ADMIN_USERNAME>","password":"<AUTH_ADMIN_PASSWORD>"}
```

The response includes `accessToken`, `tokenType`, `expiresIn`, `email`, and `role`. Account seed values are configured through `AUTH_PATIENT_*`, `AUTH_PRACTITIONER_*`, and `AUTH_ADMIN_*` environment variables.

## Patients

Base path: `/api/patients`.

| Method | Path | Access | Result |
|---|---|---|---|
| GET | `/api/patients` | Patient, practitioner, admin | Lists profiles |
| GET | `/api/patients/{id}` | Patient, practitioner, admin | Reads one profile |
| GET | `/api/patients/email/{email}` | Patient, practitioner, admin | Finds a profile by email |
| POST | `/api/patients` | Patient, admin | Creates a profile (`201`) |
| PUT | `/api/patients/{id}` | Patient, admin | Updates a profile |
| DELETE | `/api/patients/{id}` | Admin | Deletes a profile (`204`) |

## Practitioners and availability

Base path: `/api/practitioners`.

| Method | Path | Access | Result |
|---|---|---|---|
| GET | `/api/practitioners` | Patient, practitioner, admin | Lists practitioners |
| GET | `/api/practitioners/{id}` | Patient, practitioner, admin | Reads one practitioner |
| GET | `/api/practitioners/specialization/{name}` | Patient, practitioner, admin | Filters by specialty |
| GET | `/api/practitioners/search?name={name}` | Patient, practitioner, admin | Searches by name |
| POST | `/api/practitioners` | Practitioner, admin | Creates a profile (`201`) |
| PUT | `/api/practitioners/{id}` | Practitioner, admin | Updates a profile |
| DELETE | `/api/practitioners/{id}` | Admin | Deletes a profile (`204`) |
| POST | `/api/practitioners/{id}/availability` | Practitioner, admin | Creates availability |
| GET | `/api/practitioners/{id}/availability` | Authenticated | Lists availability |
| GET | `/api/practitioners/{id}/availability/slots` | Authenticated | Lists available slots |
| PUT | `/api/practitioners/availability/slots/{slotId}/status` | Practitioner, admin | Updates slot status |

## Appointments

Base path: `/api/appointments`.

| Method | Path | Access | Result |
|---|---|---|---|
| GET | `/api/appointments` | Patient, practitioner, admin | Lists appointments |
| GET | `/api/appointments/{id}` | Patient, practitioner, admin | Reads one appointment |
| GET | `/api/appointments/patient/{id}` | Authenticated | Lists a patient's appointments |
| GET | `/api/appointments/practitioner/{id}` | Authenticated | Lists a practitioner's appointments |
| POST | `/api/appointments` | Patient, admin | Books an appointment (`201`) |
| PUT | `/api/appointments/{id}/confirm` | Practitioner, admin | Confirms an appointment |
| PUT | `/api/appointments/{id}/cancel` | Practitioner, admin | Cancels an appointment |
| PUT | `/api/appointments/{id}/complete` | Practitioner, admin | Completes with consultation details |
| PUT | `/api/appointments/{id}/reschedule` | Patient, practitioner, admin | Reschedules an appointment |

Cancellation is the appointment removal workflow so the booking history and audit context remain available.

## Medical records

Base path: `/api/medical-records`. Practitioner profile email must match the JWT subject to create or update records. Patients can read a record only when the referenced patient profile email matches their JWT subject. Practitioners can read records they authored; admins can administer records. Deletion is admin-only. Cross-service patient, practitioner, and appointment references are validated through Eureka-discovered services.

| Method | Path | Access | Result |
|---|---|---|---|
| POST | `/api/medical-records` | Practitioner, admin | Creates a record and first history snapshot (`201`) |
| GET | `/api/medical-records/{id}` | Patient owner, authoring practitioner, admin | Reads a record |
| GET | `/api/medical-records/patient/{patientId}` | Patient owner, authorized practitioners, admin | Lists patient records |
| GET | `/api/medical-records/appointment/{appointmentId}` | Related patient/practitioner, admin | Finds records for an appointment |
| GET | `/api/medical-records/practitioner/{practitionerId}` | Practitioner owner, admin | Lists the practitioner's authored records |
| GET | `/api/medical-records/{id}/history` | Record owner, admin | Lists immutable snapshots, newest first |
| PUT | `/api/medical-records/{id}` | Authoring practitioner, admin | Updates a record and stores the previous version |
| DELETE | `/api/medical-records/{id}` | Admin | Deletes a record and its history (`204`) |

## Notifications

Base path: `/api/notifications`. Authenticated user reads and changes are additionally scoped by the JWT subject email, even when an ID is guessed. The request `userId` is the related patient/practitioner profile ID for activity notifications. Event producers use a private service endpoint protected by `SERVICE_NOTIFICATION_TOKEN`; it is not routed through the public gateway.

| Method | Path | Access | Result |
|---|---|---|---|
| GET | `/api/notifications/user/{userId}` | Recipient | Lists notifications newest first |
| GET | `/api/notifications/{id}` | Recipient | Reads one notification |
| PUT | `/api/notifications/{id}/read` | Recipient | Marks a notification as read |
| PUT | `/api/notifications/user/{userId}/read-all` | Recipient | Marks all notifications as read |
| DELETE | `/api/notifications/{id}` | Recipient | Deletes a notification (`204`) |
| POST | `/api/notifications` | Admin | Manually creates a notification (`201`) |

Appointment booking, confirmation, cancellation, rescheduling/completion, prescription creation, medical-record creation, and patient registration create generic in-app notices. Messages do not include diagnosis, treatment, or other clinical details. Notification delivery is best-effort so it does not fail the originating workflow.

## Prescriptions

Base path: `/api/prescriptions`.

| Method | Path | Access | Result |
|---|---|---|---|
| GET | `/api/prescriptions/{id}` | Patient, practitioner, admin | Reads one prescription |
| GET | `/api/prescriptions/patient/{id}` | Patient, practitioner, admin | Lists by patient |
| GET | `/api/prescriptions/appointment/{id}` | Patient, practitioner, admin | Reads by appointment |
| POST | `/api/prescriptions` | Practitioner, admin | Creates a prescription (`201`) |
| PUT | `/api/prescriptions/{id}` | Practitioner, admin | Updates a prescription |
| DELETE | `/api/prescriptions/{id}` | Admin | Deletes a prescription and its owned medication items (`204`) |

## Interactive API documentation

Each service provides Swagger UI at `/swagger-ui.html` and OpenAPI JSON at `/v3/api-docs` on its service port. Use the gateway for browser/client calls so gateway routing, token verification, and CORS rules apply.
