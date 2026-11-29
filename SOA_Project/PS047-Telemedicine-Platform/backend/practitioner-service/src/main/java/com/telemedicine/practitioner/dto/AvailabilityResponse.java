package com.telemedicine.practitioner.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AvailabilityResponse {
    private Long id;
    private Long practitionerId;
    private LocalDate availableDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private String slotStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
