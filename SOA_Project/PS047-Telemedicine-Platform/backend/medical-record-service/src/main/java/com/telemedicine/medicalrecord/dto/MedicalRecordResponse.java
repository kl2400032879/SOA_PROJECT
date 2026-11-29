package com.telemedicine.medicalrecord.dto;

import java.time.LocalDateTime;

public record MedicalRecordResponse(Long id, Long patientId, Long practitionerId, Long appointmentId,
        String diagnosis, String symptoms, String medicalHistory, String treatmentPlan, String doctorNotes,
        Long prescriptionReference, LocalDateTime createdAt, LocalDateTime updatedAt) { }
