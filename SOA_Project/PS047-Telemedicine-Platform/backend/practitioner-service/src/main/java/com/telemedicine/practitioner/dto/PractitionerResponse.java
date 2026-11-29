package com.telemedicine.practitioner.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PractitionerResponse {
    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private String specialization;
    private String qualification;
    private String licenseNumber;
    private Integer experienceYears;
    private BigDecimal consultationFee;
    private String vendorName;
    private Boolean available;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
