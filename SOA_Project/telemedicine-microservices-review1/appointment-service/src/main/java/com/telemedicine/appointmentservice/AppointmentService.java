package com.telemedicine.appointmentservice;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AppointmentService {
    private static final List<String> STATUSES = List.of("SCHEDULED", "CONFIRMED", "CANCELLED", "COMPLETED", "RESCHEDULED");
    private final AppointmentRepository repository;
    private final PractitionerAvailabilityClient availability;
    private final ParticipantProfileClient profiles;

    public AppointmentService(AppointmentRepository repository, PractitionerAvailabilityClient availability, ParticipantProfileClient profiles) { this.repository = repository; this.availability=availability; this.profiles=profiles; }

    @Transactional(readOnly = true) public List<Appointment> all() { return repository.findAll(); }
    @Transactional(readOnly = true) public List<Appointment> forPatient(Long patientId) { return repository.findByPatientId(patientId); }
    @Transactional(readOnly = true) public List<Appointment> forPractitioner(Long practitionerId) { return repository.findByPractitionerId(practitionerId); }
    @Transactional(readOnly = true) public Appointment get(Long id) { return repository.findById(id).orElseThrow(() -> notFound(id)); }

    @Transactional
    public Appointment create(AppointmentRequest request, Long accountId, String role, String accountEmail) {
        Appointment appointment = fromRequest(request);
        if ("PATIENT".equals(role)) {
            Long ownPatientId = profiles.patientId(accountId);
            if (!ownPatientId.equals(request.patientId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Patients can only book for their own profile");
            if (!"SCHEDULED".equals(appointment.getStatus())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Patients can only create appointments with SCHEDULED status");
            }
            appointment.setPatientEmail(accountEmail);
        } else if (!"ADMIN".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only a patient or administrator can create an appointment");
        }
        validate(appointment, true);
        return repository.save(appointment);
    }

    @Transactional
    public Appointment update(Long id, AppointmentRequest request, Long accountId, String role) {
        Appointment current = get(id);
        Appointment appointment = fromRequest(request);
        if ("PATIENT".equals(role)) {
            Long ownPatientId = profiles.patientId(accountId);
            if (!ownPatientId.equals(current.getPatientId()) || !"CANCELLED".equals(appointment.getStatus())
                    || !current.getPatientId().equals(request.patientId()) || !current.getPractitionerId().equals(request.practitionerId())
                    || !current.getAppointmentDate().equals(request.appointmentDate()) || !current.getAppointmentTime().equals(request.appointmentTime())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Patients may only cancel their own appointment");
            }
            appointment.setPatientEmail(current.getPatientEmail());
            appointment.setReminderSent(current.isReminderSent());
            appointment.setId(id);
            return repository.save(appointment);
        }
        if ("PRACTITIONER".equals(role)) {
            Long ownPractitionerId = profiles.practitionerId(accountId);
            if (!ownPractitionerId.equals(current.getPractitionerId()) || !current.getPatientId().equals(request.patientId())
                    || !current.getPractitionerId().equals(request.practitionerId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Practitioners may only manage their own appointments");
            }
            if (!List.of("CONFIRMED", "COMPLETED", "CANCELLED", "RESCHEDULED").contains(appointment.getStatus())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported practitioner appointment status change");
            }
            appointment.setPatientEmail(current.getPatientEmail());
            appointment.setReminderSent(current.isReminderSent());
        } else if (!"ADMIN".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Appointment update is not allowed for this role");
        }
        appointment.setId(id);
        validate(appointment, false);
        return repository.save(appointment);
    }

    @Transactional public void delete(Long id) { repository.delete(get(id)); }

    @Transactional(readOnly = true)
    public List<Appointment> reminderCandidates() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime cutoff = now.plusHours(24);
        return repository.findAll().stream().filter(a -> !a.isReminderSent() && a.getPatientEmail() != null
                && !a.getPatientEmail().isBlank() && !"CANCELLED".equalsIgnoreCase(a.getStatus()))
                .filter(a -> {
                    try { LocalDateTime slot = LocalDate.parse(a.getAppointmentDate()).atTime(LocalTime.parse(a.getAppointmentTime()));
                        return !slot.isBefore(now) && !slot.isAfter(cutoff); }
                    catch (RuntimeException ignored) { return false; }
                }).toList();
    }

    @Transactional public void markReminderSent(Long id) { Appointment a = get(id); a.setReminderSent(true); }

    private Appointment fromRequest(AppointmentRequest request) {
        Appointment appointment = new Appointment();
        appointment.setPatientId(request.patientId());
        appointment.setPractitionerId(request.practitionerId());
        appointment.setAppointmentDate(request.appointmentDate());
        appointment.setAppointmentTime(request.appointmentTime());
        appointment.setPatientEmail(request.patientEmail() == null ? null : request.patientEmail().trim().toLowerCase(Locale.ROOT));
        String status = request.status() == null || request.status().isBlank() ? "SCHEDULED" : request.status().trim().toUpperCase(Locale.ROOT);
        if (!STATUSES.contains(status)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported appointment status");
        appointment.setStatus(status);
        return appointment;
    }

    private void validate(Appointment a, boolean creating) {
        LocalDate date;
        LocalTime time;
        try { date = LocalDate.parse(a.getAppointmentDate()); time = LocalTime.parse(a.getAppointmentTime()); }
        catch (RuntimeException ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment date/time is invalid; use yyyy-MM-dd and HH:mm"); }
        if (creating && !date.atTime(time).isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointments must be scheduled in the future");
        }
        if (!"CANCELLED".equals(a.getStatus())) availability.requireAvailable(a.getPractitionerId(), date, time);
        if (!"CANCELLED".equals(a.getStatus()) && (repository.hasPractitionerConflict(a.getPractitionerId(), a.getAppointmentDate(), a.getAppointmentTime(), a.getId())
                || repository.hasPatientConflict(a.getPatientId(), a.getAppointmentDate(), a.getAppointmentTime(), a.getId()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The patient or practitioner already has an appointment at this time");
        }
    }

    private ResponseStatusException notFound(Long id) { return new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment " + id + " was not found"); }
}
