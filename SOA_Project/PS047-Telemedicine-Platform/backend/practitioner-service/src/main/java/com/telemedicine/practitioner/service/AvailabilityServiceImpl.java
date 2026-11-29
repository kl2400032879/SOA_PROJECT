package com.telemedicine.practitioner.service;

import com.telemedicine.practitioner.dto.AvailabilityRequest;
import com.telemedicine.practitioner.dto.AvailabilityResponse;
import com.telemedicine.practitioner.entity.PractitionerAvailability;
import com.telemedicine.practitioner.exception.InvalidAvailabilityException;
import com.telemedicine.practitioner.exception.PractitionerNotFoundException;
import com.telemedicine.practitioner.mapper.PractitionerMapper;
import com.telemedicine.practitioner.repository.AvailabilityRepository;
import com.telemedicine.practitioner.repository.PractitionerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@Transactional
public class AvailabilityServiceImpl implements AvailabilityService {

    private final AvailabilityRepository availabilityRepository;
    private final PractitionerRepository practitionerRepository;
    private final PractitionerMapper practitionerMapper;

    public AvailabilityServiceImpl(AvailabilityRepository availabilityRepository,
                                   PractitionerRepository practitionerRepository,
                                   PractitionerMapper practitionerMapper) {
        this.availabilityRepository = availabilityRepository;
        this.practitionerRepository = practitionerRepository;
        this.practitionerMapper = practitionerMapper;
    }

    @Override
    public AvailabilityResponse createAvailability(Long practitionerId, AvailabilityRequest request) {
        if (request == null || request.getAvailableDate() == null
                || request.getStartTime() == null || request.getEndTime() == null) {
            throw new InvalidAvailabilityException("Availability date, start time, and end time are required");
        }

        if (!practitionerRepository.existsById(practitionerId)) {
            throw new PractitionerNotFoundException("Practitioner not found with ID: " + practitionerId);
        }

        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new InvalidAvailabilityException("Slot end time must be after start time");
        }

        if (availabilityRepository.existsByPractitionerIdAndAvailableDateAndStartTime(
                practitionerId, request.getAvailableDate(), request.getStartTime())) {
            throw new InvalidAvailabilityException("An availability slot already exists for this practitioner at this date and time");
        }

        PractitionerAvailability availability = practitionerMapper.toAvailabilityEntity(practitionerId, request);
        PractitionerAvailability saved = availabilityRepository.save(availability);
        return practitionerMapper.toAvailabilityResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AvailabilityResponse> getPractitionerAvailability(Long practitionerId) {
        if (!practitionerRepository.existsById(practitionerId)) {
            throw new PractitionerNotFoundException("Practitioner not found with ID: " + practitionerId);
        }
        return availabilityRepository.findByPractitionerId(practitionerId).stream()
                .map(practitionerMapper::toAvailabilityResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AvailabilityResponse> getAvailableSlots(Long practitionerId) {
        if (!practitionerRepository.existsById(practitionerId)) {
            throw new PractitionerNotFoundException("Practitioner not found with ID: " + practitionerId);
        }
        return availabilityRepository.findByPractitionerIdAndSlotStatus(practitionerId, "AVAILABLE").stream()
                .map(practitionerMapper::toAvailabilityResponse)
                .collect(Collectors.toList());
    }

    @Override
    public AvailabilityResponse updateSlotStatus(Long slotId, String status) {
        String normalizedStatus = status == null
            ? ""
            : status.trim().toUpperCase(Locale.ROOT);
        if (!normalizedStatus.equals("AVAILABLE")
            && !normalizedStatus.equals("BOOKED")
            && !normalizedStatus.equals("CANCELLED")) {
            throw new InvalidAvailabilityException(
                "Slot status must be AVAILABLE, BOOKED, or CANCELLED");
        }

        PractitionerAvailability availability = availabilityRepository.findById(slotId)
                .orElseThrow(() -> new InvalidAvailabilityException("Availability slot not found with ID: " + slotId));
        availability.setSlotStatus(normalizedStatus);
        PractitionerAvailability updated = availabilityRepository.save(availability);
        return practitionerMapper.toAvailabilityResponse(updated);
    }
}
