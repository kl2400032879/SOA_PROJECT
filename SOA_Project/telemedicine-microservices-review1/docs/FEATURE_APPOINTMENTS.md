# Smart appointments and follow-up

The appointment workflow uses the existing Practitioner, Appointment and Notification services.

1. A practitioner publishes at most one weekly time range per weekday through the self-availability API.
2. A patient selects a practitioner/date; the UI fetches that date's published window.
3. The Appointment Service rechecks the availability server-side and reserves a 30-minute slot only if neither practitioner nor patient already has a non-cancelled appointment at that exact date/time.
4. Appointments carry explicit `SCHEDULED`, `CONFIRMED`, `CANCELLED`, `COMPLETED` or `RESCHEDULED` status. Patient cancellation and assigned-practitioner status updates are role/account constrained by Gateway and Appointment Service.
5. A scheduled worker checks upcoming appointments within 24 hours. It sends a reminder through Notification Service's key-protected email API and marks the reminder sent only after the mail sender returns successfully. Failed sends remain retryable and the service logs only appointment ID and exception type.
6. Patient and practitioner appointment-history APIs are scoped; Gateway resolves the caller's own profile and denies attempts to read another profile's list.

Reminder delivery requires all of: Appointment, Notification and Eureka running; the same `INTERNAL_API_KEY` in Appointment/Notification; patient email on the booking; and working SMTP settings. Unit tests verify identity matching and slot conflicts. Live SMTP delivery and a full MySQL/Eureka workflow require deployment-specific smoke tests and must not be assumed from unit-test results.

Follow-up is represented by creating a future appointment linked to the same patient and practitioner; the current model does not add a separate follow-up entity or a recurring care-plan workflow.
