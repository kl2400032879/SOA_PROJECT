# Deployment

Create `.env` from `.env.example`, build backend jars with Maven, then run `docker compose up --build`. Do not commit `.env`. Verify health through Eureka and Gateway `/actuator/health`.
