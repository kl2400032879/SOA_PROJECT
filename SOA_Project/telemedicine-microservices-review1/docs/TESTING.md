# Build and verification

Run from the microservices project root in PowerShell. Java 17+, Maven 3.9+, Node/npm, and Docker Compose are needed for these commands.

```powershell
$services = @('eureka-server','auth-service','patient-service','practitioner-service','appointment-service','consultation-service','prescription-service','medical-record-service','notification-service','api-gateway')
foreach ($service in $services) { Push-Location $service; mvn -B test; if ($LASTEXITCODE -ne 0) { throw "$service failed" }; Pop-Location }
Push-Location frontend
npm ci
npm run build
Pop-Location
docker compose config --quiet
```

For a local Docker integration run, configure `.env` from `.env.example` with unique strong `DB_PASSWORD`, `JWT_SECRET`, and `INTERNAL_API_KEY` values. SMTP variables may be left unset if email delivery is not being tested.

```powershell
docker compose up --build
```

After startup, inspect Eureka at `http://localhost:8762`, Gateway Swagger at `http://localhost:8089/swagger-ui/index.html`, and the frontend at `http://localhost:3000`. Verify registration/OTP only after SMTP is configured. Login, authorize with the returned Bearer token, create a profile, set practitioner availability, book an available future slot, and verify the record/notification workflows. Use logs to diagnose failures. A successful Maven build or Compose syntax check alone does not demonstrate these live workflows.
