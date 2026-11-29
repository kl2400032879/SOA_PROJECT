package com.telemedicine.practitioner.controller;

import com.telemedicine.practitioner.dto.AvailabilityRequest;
import com.telemedicine.practitioner.dto.AvailabilityResponse;
import com.telemedicine.practitioner.service.AvailabilityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/practitioners")
@Tag(name = "Availability Controller", description = "Endpoints for managing practitioner consultation availability and booking slots")
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    public AvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @PostMapping("/{id}/availability")
    @Operation(summary = "Create availability slot", description = "Adds a new consultation time window for a practitioner")
    @ApiResponse(responseCode = "201", description = "Availability created")
    @ApiResponse(responseCode = "400", description = "Invalid time slot")
    @ApiResponse(responseCode = "404", description = "Practitioner not found")
    public ResponseEntity<AvailabilityResponse> createAvailability(
            @PathVariable Long id,
            @Valid @RequestBody AvailabilityRequest request) {
        AvailabilityResponse response = availabilityService.createAvailability(id, request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/{id}/availability")
    @Operation(summary = "Get practitioner availability", description = "Lists all schedule entries for a practitioner")
    @ApiResponse(responseCode = "200", description = "Availability list retrieved")
    public ResponseEntity<List<AvailabilityResponse>> getPractitionerAvailability(@PathVariable Long id) {
        return ResponseEntity.ok(availabilityService.getPractitionerAvailability(id));
    }

    @GetMapping("/{id}/availability/slots")
    @Operation(summary = "Get available booking slots", description = "Lists only AVAILABLE slots for a practitioner")
    @ApiResponse(responseCode = "200", description = "Available slots retrieved")
    public ResponseEntity<List<AvailabilityResponse>> getAvailableSlots(@PathVariable Long id) {
        return ResponseEntity.ok(availabilityService.getAvailableSlots(id));
    }

    @PutMapping("/availability/slots/{slotId}/status")
    @Operation(summary = "Update slot status", description = "Updates slot status (AVAILABLE, BOOKED, CANCELLED)")
    @ApiResponse(responseCode = "200", description = "Slot status updated")
    public ResponseEntity<AvailabilityResponse> updateSlotStatus(
            @PathVariable Long slotId,
            @RequestParam String status) {
        return ResponseEntity.ok(availabilityService.updateSlotStatus(slotId, status));
    }
}
