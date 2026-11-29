package com.telemedicine.practitioner.mapper;

import com.telemedicine.practitioner.dto.AvailabilityRequest;
import com.telemedicine.practitioner.dto.AvailabilityResponse;
import com.telemedicine.practitioner.dto.PractitionerRequest;
import com.telemedicine.practitioner.dto.PractitionerResponse;
import com.telemedicine.practitioner.entity.Practitioner;
import com.telemedicine.practitioner.entity.PractitionerAvailability;

import org.springframework.stereotype.Component;

@Component
public class PractitionerMapper {

    // ==========================================
    // Convert PractitionerRequest to Entity
    // ==========================================
    public Practitioner toEntity(PractitionerRequest request) {

        if (request == null) {
            return null;
        }

        return Practitioner.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .phone(request.getPhone())
                .specialization(request.getSpecialization())
                .qualification(request.getQualification())
                .licenseNumber(request.getLicenseNumber())
                .experienceYears(request.getExperienceYears())
                .consultationFee(request.getConsultationFee())
                .vendorName(request.getVendorName())
                .available(
                        request.getAvailable() != null
                                ? request.getAvailable()
                                : true
                )
                .build();
    }

    // ==========================================
    // Convert Practitioner Entity to Response
    // ==========================================
    public PractitionerResponse toResponse(Practitioner practitioner) {

        if (practitioner == null) {
            return null;
        }

        return PractitionerResponse.builder()
                .id(practitioner.getId())
                .fullName(practitioner.getFullName())
                .email(practitioner.getEmail())
                .phone(practitioner.getPhone())
                .specialization(practitioner.getSpecialization())
                .qualification(practitioner.getQualification())
                .licenseNumber(practitioner.getLicenseNumber())
                .experienceYears(practitioner.getExperienceYears())
                .consultationFee(practitioner.getConsultationFee())
                .vendorName(practitioner.getVendorName())
                .available(practitioner.getAvailable())
                .createdAt(practitioner.getCreatedAt())
                .updatedAt(practitioner.getUpdatedAt())
                .build();
    }

    // ==========================================
    // Update Existing Practitioner Entity
    // ==========================================
    public void updateEntityFromRequest(
            PractitionerRequest request,
            Practitioner practitioner) {

        if (request == null || practitioner == null) {
            return;
        }

        if (request.getFullName() != null) {
            practitioner.setFullName(request.getFullName());
        }

        if (request.getEmail() != null) {
            practitioner.setEmail(request.getEmail());
        }

        if (request.getPhone() != null) {
            practitioner.setPhone(request.getPhone());
        }

        if (request.getSpecialization() != null) {
            practitioner.setSpecialization(request.getSpecialization());
        }

        if (request.getQualification() != null) {
            practitioner.setQualification(request.getQualification());
        }

        if (request.getLicenseNumber() != null) {
            practitioner.setLicenseNumber(request.getLicenseNumber());
        }

        if (request.getExperienceYears() != null) {
            practitioner.setExperienceYears(request.getExperienceYears());
        }

        if (request.getConsultationFee() != null) {
            practitioner.setConsultationFee(request.getConsultationFee());
        }

        if (request.getVendorName() != null) {
            practitioner.setVendorName(request.getVendorName());
        }

        if (request.getAvailable() != null) {
            practitioner.setAvailable(request.getAvailable());
        }
    }

    // ==========================================
    // Convert AvailabilityRequest to Entity
    // ==========================================
    public PractitionerAvailability toAvailabilityEntity(
            Long practitionerId,
            AvailabilityRequest request) {

        if (request == null) {
            return null;
        }

        return PractitionerAvailability.builder()
                .practitionerId(practitionerId)
                .availableDate(request.getAvailableDate())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .slotStatus(
                        request.getSlotStatus() != null
                                ? request.getSlotStatus()
                                : "AVAILABLE"
                )
                .build();
    }

    // ==========================================
    // Convert Availability Entity to Response
    // ==========================================
    public AvailabilityResponse toAvailabilityResponse(
            PractitionerAvailability availability) {

        if (availability == null) {
            return null;
        }

        return AvailabilityResponse.builder()
                .id(availability.getId())
                .practitionerId(availability.getPractitionerId())
                .availableDate(availability.getAvailableDate())
                .startTime(availability.getStartTime())
                .endTime(availability.getEndTime())
                .slotStatus(availability.getSlotStatus())
                .createdAt(availability.getCreatedAt())
                .updatedAt(availability.getUpdatedAt())
                .build();
    }
}