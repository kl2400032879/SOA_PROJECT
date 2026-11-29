package com.telemedicine.medicalrecord.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MedicalRecordRequest(@NotNull Long patientId, @NotNull Long practitionerId,
        @NotNull Long appointmentId, @NotBlank @Size(max = 2000) String diagnosis,
        @NotBlank @Size(max = 4000) String symptoms, @Size(max = 4000) String medicalHistory,
        @NotBlank @Size(max = 4000) String treatmentPlan, @Size(max = 4000) String doctorNotes,
        Long prescriptionReference) { }
