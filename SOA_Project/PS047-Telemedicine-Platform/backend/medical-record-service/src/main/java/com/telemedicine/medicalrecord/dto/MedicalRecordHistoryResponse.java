package com.telemedicine.medicalrecord.dto;
import java.time.LocalDateTime;
public record MedicalRecordHistoryResponse(Long id, Long recordId, String changedBy, String diagnosis,
        String symptoms, String medicalHistory, String treatmentPlan, String doctorNotes, LocalDateTime changedAt) { }
