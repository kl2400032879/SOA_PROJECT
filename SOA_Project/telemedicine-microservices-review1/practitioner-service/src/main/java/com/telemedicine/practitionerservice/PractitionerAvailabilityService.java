package com.telemedicine.practitionerservice;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PractitionerAvailabilityService {
    private final PractitionerRepository practitioners;
    private final ObjectMapper json;
    public PractitionerAvailabilityService(PractitionerRepository practitioners, ObjectMapper json) { this.practitioners = practitioners; this.json = json; }

    @Transactional
    public List<AvailabilitySlot> update(Long userId, AvailabilityRequest request) {
        validate(request.weeklyAvailability());
        Practitioner practitioner = practitioners.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Practitioner profile not found"));
        try { practitioner.setAvailability(json.writeValueAsString(request.weeklyAvailability())); }
        catch (JsonProcessingException e) { throw new IllegalStateException("Unable to store practitioner availability", e); }
        practitioners.save(practitioner);
        return request.weeklyAvailability();
    }

    @Transactional(readOnly = true)
    public List<AvailabilitySlot> get(Long practitionerId) {
        Practitioner practitioner = practitioners.findById(practitionerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Practitioner profile not found"));
        String stored = practitioner.getAvailability();
        if (stored == null || stored.isBlank()) return List.of();
        try { return json.readValue(stored, new TypeReference<>() { }); }
        catch (JsonProcessingException e) { return List.of(); }
    }

    public AvailabilityForDateResponse forDate(Long practitionerId, LocalDate date) {
        return get(practitionerId).stream().filter(slot -> slot.dayOfWeek() == date.getDayOfWeek()).findFirst()
                .map(slot -> new AvailabilityForDateResponse(true, slot.startTime(), slot.endTime()))
                .orElseGet(() -> new AvailabilityForDateResponse(false, null, null));
    }

    private void validate(List<AvailabilitySlot> slots) {
        Set<java.time.DayOfWeek> days = new HashSet<>();
        for (AvailabilitySlot slot : slots) {
            if (slot == null || slot.dayOfWeek() == null || slot.startTime() == null || slot.endTime() == null
                    || !slot.startTime().isBefore(slot.endTime()) || !days.add(slot.dayOfWeek())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide one valid non-overlapping time range for each available weekday");
            }
        }
    }
}
