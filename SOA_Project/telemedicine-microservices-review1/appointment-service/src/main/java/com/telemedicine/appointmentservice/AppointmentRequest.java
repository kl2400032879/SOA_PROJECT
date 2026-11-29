package com.telemedicine.appointmentservice;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AppointmentRequest(
        @NotNull @Positive Long patientId,
        @NotNull @Positive Long practitionerId,
        @NotBlank @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}", message = "appointmentDate must use yyyy-MM-dd") String appointmentDate,
        @NotBlank @Pattern(regexp = "\\d{2}:\\d{2}(:\\d{2})?", message = "appointmentTime must use HH:mm") String appointmentTime,
        @Size(max = 20) String status,
        @Email @Size(max = 254) String patientEmail) { }
