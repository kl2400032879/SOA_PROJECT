# Database design

Spring Data JPA entities persist to MySQL. `spring.jpa.hibernate.ddl-auto=update` remains enabled in the existing local configuration. A production environment should replace schema auto-update with versioned Flyway/Liquibase migrations before deployment.

| Database | Main entity/table | Key fields and relationships |
|---|---|---|
| `telemedicine_db` | Auth `users` | unique email, BCrypt password hash, role; OTP state in `auth_email_verifications` with hashed code, expiry, attempts and pending registration data |
| `telemedicine_db` | `patients` | patient profile and `userId` linking to Auth by external ID |
| `telemedicine_db` | `practitioners` | provider profile and external `userId`; `availability` contains weekly slot JSON saved by the availability API |
| `telemedicine_db` | `appointments` | patient/practitioner IDs, ISO date/time, status, optional patient email and reminder-sent flag |
| `telemedicine_db` | consultations | appointment ID, meeting link, schedule and notes |
| `telemedicine_db` | prescriptions | consultation, patient and practitioner external IDs; diagnosis and medicine details |
| `telemedicine_review1_notification_db` | notifications | recipient, subject/message, type, send status and timestamps |
| `telemedicine_review1_medical_record_db` | medical records | patient/practitioner/appointment IDs, diagnosis, treatment and document references |

No foreign keys span microservice database boundaries. Services validate external IDs through HTTP clients when the corresponding integration exists. Report/document fields are references only; uploaded binary files are not stored by these APIs.

Compose initializes the two isolated schemas using `database/docker-init/01-create-service-databases.sql`; the shared schema is created by the MySQL container environment. Local services default to `telemedicine_db` as documented in their `application.properties`/`application.yml`.
