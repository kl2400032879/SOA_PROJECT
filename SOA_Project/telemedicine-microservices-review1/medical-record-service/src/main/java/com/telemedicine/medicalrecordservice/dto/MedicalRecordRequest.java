package com.telemedicine.medicalrecordservice.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record MedicalRecordRequest(
        @NotNull @Positive Long patientId,
        @Size(max = 254) String patientEmail,
        @JsonAlias("doctorId") @NotNull @Positive Long practitionerId,
        @NotNull @Positive Long appointmentId,
        @NotBlank @Size(max = 2000) String diagnosis,
        @Size(max = 4000) String symptoms,
        @Size(max = 4000) String prescription,
        @JsonAlias({"treatment", "treatmentDetails"}) @Size(max = 4000) String treatmentPlan,
        @Size(max = 4000) String notes,
        @Size(max = 30) List<@NotBlank @Size(max = 2048) String> laboratoryReportReferences,
        @Size(max = 30) List<@NotBlank @Size(max = 2048) String> documentReferences) { }
