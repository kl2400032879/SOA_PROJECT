package com.telemedicine.medicalrecordservice.service;

import com.telemedicine.medicalrecordservice.dto.MedicalRecordRequest;
import com.telemedicine.medicalrecordservice.dto.MedicalRecordResponse;
import com.telemedicine.medicalrecordservice.entity.MedicalRecord;
import com.telemedicine.medicalrecordservice.repository.MedicalRecordRepository;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MedicalRecordService {
    private final MedicalRecordRepository repository;
    private final ServiceReferenceClient references;
    public MedicalRecordService(MedicalRecordRepository repository, ServiceReferenceClient references) {
        this.repository = repository;
        this.references = references;
    }

    @Transactional
    public MedicalRecordResponse create(MedicalRecordRequest request) {
        validateReferences(request);
        if (repository.findByAppointmentId(request.appointmentId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A medical record already exists for this appointment");
        }
        MedicalRecord record = new MedicalRecord();
        apply(record, request);
        return MedicalRecordResponse.from(repository.save(record));
    }

    @Transactional(readOnly = true)
    public List<MedicalRecordResponse> all() { return repository.findAll().stream().map(MedicalRecordResponse::from).toList(); }
    @Transactional(readOnly = true)
    public MedicalRecordResponse get(Long id) { return MedicalRecordResponse.from(find(id)); }
    @Transactional(readOnly = true)
    public List<MedicalRecordResponse> byPatient(Long id) {
        references.patient(id);
        return repository.findByPatientIdOrderByCreatedAtDesc(id).stream().map(MedicalRecordResponse::from).toList();
    }
    @Transactional(readOnly = true)
    public List<MedicalRecordResponse> byPractitioner(Long id) {
        references.practitioner(id);
        return repository.findByPractitionerIdOrderByCreatedAtDesc(id).stream().map(MedicalRecordResponse::from).toList();
    }
    @Transactional(readOnly = true)
    public List<MedicalRecordResponse> byPatientAndPractitioner(Long patientId, Long practitionerId) {
        references.patient(patientId);
        return repository.findByPatientIdAndPractitionerIdOrderByCreatedAtDesc(patientId, practitionerId)
                .stream().map(MedicalRecordResponse::from).toList();
    }

    @Transactional
    public MedicalRecordResponse update(Long id, MedicalRecordRequest request) {
        MedicalRecord record = find(id);
        if (!record.getAppointmentId().equals(request.appointmentId()) || !record.getPatientId().equals(request.patientId())
                || !record.getPractitionerId().equals(request.practitionerId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Patient, practitioner, and appointment links cannot be changed");
        }
        apply(record, request);
        return MedicalRecordResponse.from(repository.save(record));
    }
    @Transactional
    public void delete(Long id) { repository.delete(find(id)); }

    public Map<?, ?> patientProfile(Long id) { return references.patient(id); }
    public Map<?, ?> practitionerProfile(Long id) { return references.practitioner(id); }
    public long profileUserId(Map<?, ?> profile, String type) { return references.userId(profile, type); }
    public long practitionerIdForUser(long userId) { return references.practitionerIdForUser(userId); }

    private void validateReferences(MedicalRecordRequest r) {
        references.patient(r.patientId());
        references.practitioner(r.practitionerId());
        Map<?, ?> appointment = references.appointment(r.appointmentId());
        if (references.number(appointment, "patientId") != r.patientId()
                || references.number(appointment, "practitionerId") != r.practitionerId()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment does not belong to the supplied patient and practitioner");
        }
    }
    private MedicalRecord find(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medical record not found"));
    }
    private void apply(MedicalRecord record, MedicalRecordRequest request) {
        record.setPatientId(request.patientId());
        // Older schema revisions require this column; it is informational only and never used for ownership checks.
        record.setPatientEmail(request.patientEmail() == null || request.patientEmail().isBlank() ? "" : request.patientEmail().trim().toLowerCase());
        record.setPractitionerId(request.practitionerId());
        record.setAppointmentId(request.appointmentId());
        record.setDiagnosis(request.diagnosis().trim());
        record.setSymptoms(request.symptoms());
        record.setPrescription(request.prescription());
        record.setTreatmentPlan(request.treatmentPlan());
        record.setNotes(request.notes());
        record.setLaboratoryReportReferences(request.laboratoryReportReferences());
        record.setDocumentReferences(request.documentReferences());
    }
}
