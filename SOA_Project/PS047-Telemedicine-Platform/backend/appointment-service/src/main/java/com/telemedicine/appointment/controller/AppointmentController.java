package com.telemedicine.appointment.controller;

import com.telemedicine.appointment.dto.AppointmentRequest;
import com.telemedicine.appointment.dto.AppointmentResponse;
import com.telemedicine.appointment.entity.Appointment.AppointmentStatus;
import com.telemedicine.appointment.service.AppointmentService;
import com.telemedicine.appointment.service.AppointmentNotificationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService service;
    private final AppointmentNotificationService notifications;

    @Autowired
    public AppointmentController(AppointmentService service, AppointmentNotificationService notifications) {
        this.service = service; this.notifications = notifications;
    }

    public AppointmentController(AppointmentService service) { this.service = service; this.notifications = null; }

    // Book a new appointment
    @PostMapping
    public ResponseEntity<AppointmentResponse> book(
            @Valid @RequestBody AppointmentRequest request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            Authentication authentication) {

        String role = role(authentication);
        if (!"PATIENT".equals(role) && !"ADMIN".equals(role)) throw forbidden();
        if ("PATIENT".equals(role)) service.requireProfileOwner("patient", request.patientId(), authentication.getName(), authorization);

        AppointmentResponse created = service.book(request, authorization);
        notifyBooked(created, authorization);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // Get all appointments
    @GetMapping
    public List<AppointmentResponse> all(Authentication authentication) {
        if (!"ADMIN".equals(role(authentication))) throw forbidden();
        return service.all();
    }

    // Get appointment by ID
    @GetMapping("/{id}")
    public AppointmentResponse one(@PathVariable Long id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            Authentication authentication) {
        AppointmentResponse appointment = service.one(id);
        service.requireAppointmentParty(appointment, authentication.getName(), role(authentication), authorization);
        return appointment;
    }

    // Get appointments by patient ID
    @GetMapping("/patient/{id}")
    public List<AppointmentResponse> patient(@PathVariable Long id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            Authentication authentication) {
        String role = role(authentication);
        if ("PATIENT".equals(role)) service.requireProfileOwner("patient", id, authentication.getName(), authorization);
        else if (!"ADMIN".equals(role) && !"PRACTITIONER".equals(role)) throw forbidden();
        List<AppointmentResponse> matches = service.patient(id);
        if ("PRACTITIONER".equals(role)) {
            matches = matches.stream().filter(a -> service.isProfileOwner("practitioner", a.practitionerId(),
                    authentication.getName(), authorization)).toList();
        }
        return matches;
    }

    // Get appointments by practitioner ID
    @GetMapping("/practitioner/{id}")
    public List<AppointmentResponse> practitioner(@PathVariable Long id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            Authentication authentication) {
        String role = role(authentication);
        if ("PRACTITIONER".equals(role)) service.requireProfileOwner("practitioner", id, authentication.getName(), authorization);
        else if (!"ADMIN".equals(role)) throw forbidden();
        return service.practitioner(id);
    }

    // Confirm an appointment
    @PutMapping("/{id}/confirm")
    public AppointmentResponse confirm(@PathVariable Long id, @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization, Authentication authentication) {
        AppointmentResponse existing = service.one(id);
        if (!"PRACTITIONER".equals(role(authentication)) && !"ADMIN".equals(role(authentication))) throw forbidden();
        service.requireAppointmentParty(existing, authentication.getName(), role(authentication), authorization);
        AppointmentResponse response = service.status(
                id,
                AppointmentStatus.CONFIRMED,
                null
        );
        notifyStatus(response, "CONFIRMED", authorization);
        return response;
    }

    // Cancel an appointment
    @PutMapping("/{id}/cancel")
    public AppointmentResponse cancel(@PathVariable Long id, @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization, Authentication authentication) {
        AppointmentResponse existing = service.one(id);
        service.requireAppointmentParty(existing, authentication.getName(), role(authentication), authorization);
        AppointmentResponse response = service.status(
                id,
                AppointmentStatus.CANCELLED,
                null
        );
        notifyStatus(response, "CANCELLED", authorization);
        return response;
    }

    // Complete an appointment and save consultation details
    @PutMapping("/{id}/complete")
    public AppointmentResponse complete(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            Authentication authentication) {
        AppointmentResponse existing = service.one(id);
        if (!"PRACTITIONER".equals(role(authentication)) && !"ADMIN".equals(role(authentication))) throw forbidden();
        service.requireAppointmentParty(existing, authentication.getName(), role(authentication), authorization);

        String consultationDetails =
                body == null ? null : body.get("consultationDetails");

        AppointmentResponse response = service.status(
                id,
                AppointmentStatus.COMPLETED,
                consultationDetails
        );
        notifyStatus(response, "COMPLETED", authorization);
        return response;
    }

    // Reschedule an appointment
    @PutMapping("/{id}/reschedule")
    public AppointmentResponse reschedule(
            @PathVariable Long id,
            @Valid @RequestBody AppointmentRequest request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            Authentication authentication) {

        AppointmentResponse existing = service.one(id);
        String role = role(authentication);
        if (!"PATIENT".equals(role) && !"ADMIN".equals(role)) throw forbidden();
        service.requireAppointmentParty(existing, authentication.getName(), role, authorization);
        if ("PATIENT".equals(role)) service.requireProfileOwner("patient", request.patientId(), authentication.getName(), authorization);

        AppointmentResponse response = service.reschedule(id, request, authorization);
        if (notifications != null) notifications.rescheduled(response, authorization);
        return response;
    }

    private void notifyBooked(AppointmentResponse response, String authorization) {
        if (notifications != null) notifications.booked(response, authorization);
    }
    private void notifyStatus(AppointmentResponse response, String status, String authorization) {
        if (notifications != null) notifications.status(response, status, authorization);
    }

    private String role(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        return authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_")).map(authority -> authority.substring(5))
                .findFirst().orElseThrow(() -> forbidden());
    }

    private ResponseStatusException forbidden() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not allowed to perform this appointment action");
    }
}
