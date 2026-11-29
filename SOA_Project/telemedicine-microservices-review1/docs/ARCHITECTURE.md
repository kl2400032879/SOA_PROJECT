# Architecture

The project is a local-first Spring Cloud microservice system. The browser calls the API Gateway; the Gateway validates the shared HMAC JWT and routes to registered services through Eureka. Services own their persistence models. Medical records and appointment participant IDs are identifiers across databases, not cross-database JPA relations.

```mermaid
flowchart LR
  UI[React + Vite Carewell UI] -->|Bearer JWT / CORS| GW[API Gateway :8080]
  GW --> E[Eureka :8761]
  GW --> A[Auth :8081]
  GW --> P[Patient :8082]
  GW --> D[Practitioner :8083]
  GW --> AP[Appointment :8084]
  GW --> C[Consultation :8085]
  GW --> RX[Prescription :8086]
  GW --> N[Notification :8087]
  GW --> MR[Medical Record :8088]
  A -->|internal key, OTP mail| N
  AP -->|internal key, reminders| N
  AP --> D
  MR --> P
  MR --> D
  MR --> AP
  A --> DB[(MySQL)]
  P --> DB
  D --> DB
  AP --> DB
  C --> DB
  RX --> DB
  N --> DB
  MR --> DB
```

The local services use `telemedicine_db`; Notification and Medical Record use isolated databases. Compose initializes all three schemas in one MySQL container. JWT secrets and internal notification keys are shared via environment configuration and never stored in the source tree.

## Service ownership

| Service | Port | Main data / responsibility |
|---|---:|---|
| Eureka Server | 8761 | Discovery registry |
| API Gateway | 8080 | routing, JWT verification, role and scoped-read checks, CORS, aggregated OpenAPI |
| Auth Service | 8081 | users, BCrypt passwords, login JWT, CAPTCHA, email OTP registration/reset |
| Patient Service | 8082 | patient profile CRUD and authenticated `/me` operations |
| Practitioner Service | 8083 | practitioner directory and weekly availability |
| Appointment Service | 8084 | booking, slot/conflict checks, status and reminder scheduling |
| Consultation Service | 8085 | consultation records |
| Prescription Service | 8086 | prescriptions |
| Notification Service | 8087 | in-app notifications and internal SMTP delivery |
| Medical Record Service | 8088 | protected clinical records |

## JWT request path

Auth signs tokens with HS256 and includes the account email, numeric `userId`, role, issue time and expiration. The Gateway validates the signature and expiry, rejects requests without Bearer credentials, and overwrites forwarded `X-Authenticated-*` headers so clients cannot spoof the account identity. Self-profile reads/writes and scoped appointment reads use those identity claims. The front end stores the token in `sessionStorage` because the current backend returns a bearer token and does not provide an HttpOnly cookie flow.
