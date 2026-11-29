package com.telemedicine.medicalrecord.service;

import com.telemedicine.medicalrecord.dto.*;
import com.telemedicine.medicalrecord.entity.*;
import com.telemedicine.medicalrecord.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;

@Service
public class MedicalRecordService {
    private final MedicalRecordRepository records;
    private final MedicalRecordHistoryRepository history;
    private final RemoteProfileClient remote;
    private final NotificationClient notifications;
    public MedicalRecordService(MedicalRecordRepository records, MedicalRecordHistoryRepository history,
            RemoteProfileClient remote, NotificationClient notifications) {
        this.records = records; this.history = history; this.remote = remote; this.notifications = notifications;
    }
    @Transactional
    public MedicalRecordResponse create(MedicalRecordRequest request, String subject, String role, String authorization) {
        ensureReferences(request, authorization);
        ensurePractitioner(request.practitionerId(), subject, role, authorization);
        if (records.existsByAppointmentId(request.appointmentId())) throw new ResponseStatusException(HttpStatus.CONFLICT, "A record already exists for this appointment");
        MedicalRecord record = new MedicalRecord(); apply(record, request); record = records.save(record);
        history.save(snapshot(record, subject));
        notifyPatient(record.getPatientId(), authorization);
        return map(record);
    }
    @Transactional
    public MedicalRecordResponse update(Long id, MedicalRecordRequest request, String subject, String role, String authorization) {
        MedicalRecord record = find(id); ensurePractitioner(record.getPractitionerId(), subject, role, authorization);
        if (!record.getPractitionerId().equals(request.practitionerId()) || !record.getPatientId().equals(request.patientId()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Record patient and practitioner cannot be changed");
        ensureReferences(request, authorization);
        history.save(snapshot(record, subject)); apply(record, request); MedicalRecord updated = records.saveAndFlush(record);
        notifyPatient(updated.getPatientId(), authorization); return map(updated);
    }

    private void notifyPatient(Long patientId, String authorization) {
        try {
            Object email = remote.get("PATIENT-SERVICE", "/api/patients/" + patientId, authorization).get("email");
            if (email instanceof String recipient) notifications.send(patientId, recipient,
                    "Medical Record Updated", "Your medical record was updated. Sign in to your account to view your care history.", "MEDICAL_RECORD_CREATED");
        } catch (RuntimeException ignored) { }
    }
    @Transactional(readOnly = true)
    public MedicalRecordResponse get(Long id, String subject, String role, String authorization) {
        MedicalRecord record = find(id); authorizeRead(record, subject, role, authorization); return map(record);
    }
    @Transactional(readOnly = true)
    public List<MedicalRecordResponse> byPatient(Long patientId, String subject, String role, String authorization) {
        if ("PATIENT".equals(role) && !remote.owns("PATIENT-SERVICE", patientId, subject, authorization)) deny();
        return records.findByPatientIdOrderByCreatedAtDesc(patientId).stream()
                .filter(r -> canRead(r, subject, role, authorization)).map(this::map).toList();
    }
    @Transactional(readOnly = true)
    public List<MedicalRecordResponse> byAppointment(Long appointmentId, String subject, String role, String authorization) {
        List<MedicalRecord> found = records.findByAppointmentIdOrderByCreatedAtDesc(appointmentId);
        found.forEach(r -> authorizeRead(r, subject, role, authorization)); return found.stream().map(this::map).toList();
    }
    @Transactional(readOnly = true)
    public List<MedicalRecordResponse> byPractitioner(Long practitionerId, String subject, String role, String authorization) {
        ensurePractitioner(practitionerId, subject, role, authorization);
        return records.findByPractitionerIdOrderByCreatedAtDesc(practitionerId).stream().map(this::map).toList();
    }
    @Transactional(readOnly = true)
    public List<MedicalRecordHistoryResponse> history(Long id, String subject, String role, String authorization) {
        authorizeRead(find(id), subject, role, authorization);
        return history.findByRecordIdOrderByChangedAtDesc(id).stream().map(h -> new MedicalRecordHistoryResponse(
                h.getId(), h.getRecordId(), h.getChangedBy(), h.getDiagnosis(), h.getSymptoms(), h.getMedicalHistory(),
                h.getTreatmentPlan(), h.getDoctorNotes(), h.getChangedAt())).toList();
    }
    @Transactional
    public void delete(Long id) { records.delete(find(id)); history.deleteAll(history.findByRecordIdOrderByChangedAtDesc(id)); }

    private boolean canRead(MedicalRecord r, String subject, String role, String authorization) {
        return "ADMIN".equals(role)
                || ("PATIENT".equals(role) && remote.owns("PATIENT-SERVICE", r.getPatientId(), subject, authorization))
                || ("PRACTITIONER".equals(role) && remote.owns("PRACTITIONER-SERVICE", r.getPractitionerId(), subject, authorization));
    }
    private void authorizeRead(MedicalRecord r, String subject, String role, String authorization) { if (!canRead(r, subject, role, authorization)) deny(); }
    private void ensurePractitioner(Long id, String subject, String role, String authorization) {
        if ("ADMIN".equals(role)) return;
        if (!"PRACTITIONER".equals(role) || !remote.owns("PRACTITIONER-SERVICE", id, subject, authorization)) deny();
    }
    private void ensureReferences(MedicalRecordRequest r, String authorization) {
        Map<?, ?> patient = remote.get("PATIENT-SERVICE", "/api/patients/" + r.patientId(), authorization);
        Map<?, ?> practitioner = remote.get("PRACTITIONER-SERVICE", "/api/practitioners/" + r.practitionerId(), authorization);
        Map<?, ?> appointment = remote.get("APPOINTMENT-SERVICE", "/api/appointments/" + r.appointmentId(), authorization);
        if (patient == null || practitioner == null || appointment == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Patient, practitioner, or appointment does not exist");
        if (!String.valueOf(appointment.get("patientId")).equals(String.valueOf(r.patientId()))
                || !String.valueOf(appointment.get("practitionerId")).equals(String.valueOf(r.practitionerId())))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment does not match this patient and practitioner");
    }
    private MedicalRecord find(Long id) { return records.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medical record not found")); }
    private void apply(MedicalRecord r, MedicalRecordRequest d) {
        r.setPatientId(d.patientId()); r.setPractitionerId(d.practitionerId()); r.setAppointmentId(d.appointmentId());
        r.setDiagnosis(d.diagnosis()); r.setSymptoms(d.symptoms()); r.setMedicalHistory(d.medicalHistory());
        r.setTreatmentPlan(d.treatmentPlan()); r.setDoctorNotes(d.doctorNotes()); r.setPrescriptionReference(d.prescriptionReference());
    }
    private MedicalRecordHistory snapshot(MedicalRecord r, String subject) {
        return new MedicalRecordHistory(r.getId(), subject, r.getDiagnosis(), r.getSymptoms(), r.getMedicalHistory(), r.getTreatmentPlan(), r.getDoctorNotes());
    }
    private MedicalRecordResponse map(MedicalRecord r) { return new MedicalRecordResponse(r.getId(), r.getPatientId(), r.getPractitionerId(), r.getAppointmentId(), r.getDiagnosis(), r.getSymptoms(), r.getMedicalHistory(), r.getTreatmentPlan(), r.getDoctorNotes(), r.getPrescriptionReference(), r.getCreatedAt(), r.getUpdatedAt()); }
    private void deny() { throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not authorized to access this medical record"); }
}
