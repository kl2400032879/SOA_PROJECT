package com.telemedicine.appointment.dto;
import com.telemedicine.appointment.entity.Appointment.ConsultationType;
import jakarta.validation.constraints.*;
import java.time.*;
public record AppointmentRequest(@NotNull Long patientId, @NotNull Long practitionerId, @NotNull @FutureOrPresent LocalDate appointmentDate, @NotNull LocalTime startTime, @NotNull LocalTime endTime, @NotNull ConsultationType consultationType, @Size(max=255) String reason, @Size(max=255) String meetingLink) {}
