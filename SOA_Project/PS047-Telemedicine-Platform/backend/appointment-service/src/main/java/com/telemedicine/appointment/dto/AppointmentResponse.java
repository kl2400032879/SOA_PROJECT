package com.telemedicine.appointment.dto;
import com.telemedicine.appointment.entity.Appointment.*; import java.time.*;
public record AppointmentResponse(Long id, Long patientId, Long practitionerId, LocalDate appointmentDate, LocalTime startTime, LocalTime endTime, ConsultationType consultationType, AppointmentStatus status, String reason, String meetingLink, String consultationDetails) {}
