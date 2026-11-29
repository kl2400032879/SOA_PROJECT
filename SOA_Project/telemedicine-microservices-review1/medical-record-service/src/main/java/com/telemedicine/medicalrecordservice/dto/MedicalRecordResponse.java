package com.telemedicine.medicalrecordservice.dto;

import com.telemedicine.medicalrecordservice.entity.MedicalRecord;
import java.time.LocalDateTime;

public record MedicalRecordResponse(Long id, Long patientId, String patientEmail, Long practitionerId,
        Long appointmentId, String diagnosis, String symptoms, String prescription, String treatmentPlan, String notes,
        java.util.List<String> laboratoryReportReferences, java.util.List<String> documentReferences,
        LocalDateTime createdAt, LocalDateTime updatedAt) {
    public static MedicalRecordResponse from(MedicalRecord r) {
        return new MedicalRecordResponse(r.getId(), r.getPatientId(), r.getPatientEmail(), r.getPractitionerId(),
                r.getAppointmentId(), r.getDiagnosis(), r.getSymptoms(), r.getPrescription(), r.getTreatmentPlan(), r.getNotes(),
                r.getLaboratoryReportReferences(), r.getDocumentReferences(),
                r.getCreatedAt(), r.getUpdatedAt());
    }
}
