# Viva preparation

## Architecture and APIs

**Why microservices?** Auth, patient, practitioner, appointment, consultation, prescription, notification and record data have separate service boundaries. They deploy independently and communicate through HTTP, with external IDs across database boundaries.

**What does Eureka do?** It is the service registry. Clients register names and the Gateway routes `lb://SERVICE-NAME` requests to instances. It is discovery, not a health guarantee or security boundary.

**What does the Gateway do?** It is the browser entry point, routes by path, validates JWT signatures/expiry, applies role/ownership checks implemented there and configures frontend CORS. Sensitive services also need service-side auth if exposed outside a private network.

**How is the JWT made?** Auth verifies a database password hash with BCrypt, then signs an HS256 token with externalized `JWT_SECRET`. Claims include account ID/role and expiration; Gateway checks signature and expiration before forwarding.

**Why BCrypt?** It salts and slows password hashing to reduce offline guessing risk. Raw passwords are not persisted; the login response never returns them.

**How do OTPs work?** CAPTCHA is generated/verified by Auth; registration/reset OTPs are random six-digit values, BCrypt-hashed in the verification table, time-limited and attempt-limited. Auth sends only via an internal-key-protected Notification endpoint.

**How are records related across microservices?** Patient/practitioner/appointment IDs are stored as scalar IDs. The services validate references over HTTP instead of making cross-database JPA relationships.

**What is the new appointment feature?** It stores a weekly practitioner schedule, checks availability again at booking time, rejects overlapping patient/provider reservations and sends reminders through Notification Service.

## Spring, persistence, and tests

**What does Spring Data JPA provide?** Repository interfaces map entity operations and custom queries to MySQL without hand-written persistence for each CRUD method.

**Why `@Transactional`?** It groups state changes such as verification consumption and appointment create/update into database transactions and defines rollback behavior.

**How are errors returned?** Request DTO Bean Validation checks shape; services return meaningful 400/404/409/503 errors; controllers don't turn delivery failures into fake success.

**What do the tests prove?** Auth H2 integration tests cover registration OTP, BCrypt, JWT issuance/use, expiration and Swagger schema. Mockito tests cover isolated auth/appointment rules. They do not prove live SMTP, live MySQL, or cloud behavior.

## React and security

**How does React call APIs?** A centralized Axios client reads `VITE_API_BASE_URL`, attaches the session Bearer token and maps server failures to readable errors. React Router protects page navigation by role; backend/Gateway policies remain authoritative.

**Why sessionStorage?** The existing backend is token-response based and does not set HttpOnly cookies. Session storage limits persistence to the browser session; XSS defense and CSP are still important.

**Is CAPTCHA only frontend validation?** No. Auth issues a server-side challenge and consumes it during validation; the frontend only displays the challenge image and submits the answer.

## Docker, Terraform, and limitations

**How does Compose work?** It builds each Spring service, shares a MySQL network and waits for MySQL/Eureka health before dependent services start. Email and signing keys enter through local environment configuration.

**What does Terraform create?** The AWS template creates an encrypted EC2 host, an SSM instance role and restricted ingress rules. It does not deploy an application or produce a verified URL until an AWS account, CIDRs, Docker bundle and user-provided configuration are supplied.

**What is not proven?** Live SMTP delivery, cloud deployment, complete service-side authorization on every legacy endpoint, actual GitHub contribution history, and screenshots require separate verification.
