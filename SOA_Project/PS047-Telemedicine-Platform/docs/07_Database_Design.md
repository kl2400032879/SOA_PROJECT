# Database design

Each service owns its database. SQL scripts in `database/` define indexes and unique constraints. `appointments` enforces unique practitioner/date/start-time reservations; `prescriptions.appointment_id` is unique.
