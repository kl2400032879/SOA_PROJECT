package com.telemedicine.practitioner.service;

import com.telemedicine.practitioner.dto.AvailabilityRequest;
import com.telemedicine.practitioner.dto.AvailabilityResponse;

import java.util.List;

public interface AvailabilityService {
    AvailabilityResponse createAvailability(Long practitionerId, AvailabilityRequest request);
    List<AvailabilityResponse> getPractitionerAvailability(Long practitionerId);
    List<AvailabilityResponse> getAvailableSlots(Long practitionerId);
    AvailabilityResponse updateSlotStatus(Long slotId, String status);
}
