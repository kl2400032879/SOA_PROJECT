package com.telemedicine.practitioner.controller;

import com.telemedicine.practitioner.dto.PractitionerRequest;
import com.telemedicine.practitioner.dto.PractitionerResponse;
import com.telemedicine.practitioner.service.PractitionerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;

@RestController
@RequestMapping("/api/practitioners")
@Tag(name = "Practitioner Controller", description = "Endpoints for managing medical practitioners and provider profiles")
public class PractitionerController {

    private final PractitionerService practitionerService;

    public PractitionerController(PractitionerService practitionerService) {
        this.practitionerService = practitionerService;
    }

    @PostMapping
    @Operation(summary = "Register a new practitioner", description = "Creates a new multi-vendor healthcare practitioner record")
    @ApiResponse(responseCode = "201", description = "Practitioner registered successfully")
    @ApiResponse(responseCode = "400", description = "Invalid payload")
    @ApiResponse(responseCode = "409", description = "Email or license number conflict")
    public ResponseEntity<PractitionerResponse> createPractitioner(@Valid @RequestBody PractitionerRequest request, Authentication authentication) {
        String role = role(authentication);
        if (!"ADMIN".equals(role) && (!"PRACTITIONER".equals(role) || !request.getEmail().equalsIgnoreCase(authentication.getName()))) throw forbidden();
        PractitionerResponse response = practitionerService.createPractitioner(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping
    @Operation(summary = "Get all practitioners", description = "Retrieves all registered practitioners")
    @ApiResponse(responseCode = "200", description = "Practitioners retrieved")
    public ResponseEntity<List<PractitionerResponse>> getAllPractitioners() {
        return ResponseEntity.ok(practitionerService.getAllPractitioners());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get practitioner by ID", description = "Retrieves a single practitioner profile")
    @ApiResponse(responseCode = "200", description = "Practitioner found")
    @ApiResponse(responseCode = "404", description = "Practitioner not found")
    public ResponseEntity<PractitionerResponse> getPractitionerById(@PathVariable Long id) {
        return ResponseEntity.ok(practitionerService.getPractitionerById(id));
    }

    @GetMapping("/specialization/{name}")
    @Operation(summary = "Find practitioners by specialization", description = "Retrieves practitioners matching a clinical specialty")
    @ApiResponse(responseCode = "200", description = "Practitioners retrieved")
    public ResponseEntity<List<PractitionerResponse>> getPractitionersBySpecialization(@PathVariable String name) {
        return ResponseEntity.ok(practitionerService.getPractitionersBySpecialization(name));
    }

    @GetMapping("/search")
    @Operation(summary = "Search practitioners by name", description = "Filters practitioners by doctor name")
    @ApiResponse(responseCode = "200", description = "Search results retrieved")
    public ResponseEntity<List<PractitionerResponse>> searchPractitionersByName(@RequestParam String name) {
        return ResponseEntity.ok(practitionerService.searchPractitionersByName(name));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update practitioner profile", description = "Updates practitioner profile details")
    @ApiResponse(responseCode = "200", description = "Practitioner updated successfully")
    @ApiResponse(responseCode = "404", description = "Practitioner not found")
    public ResponseEntity<PractitionerResponse> updatePractitioner(@PathVariable Long id, @Valid @RequestBody PractitionerRequest request, Authentication authentication) {
        String role = role(authentication);
        if (!"ADMIN".equals(role)) {
            PractitionerResponse existing = practitionerService.getPractitionerById(id);
            if (!"PRACTITIONER".equals(role) || !existing.getEmail().equalsIgnoreCase(authentication.getName())
                    || !request.getEmail().equalsIgnoreCase(authentication.getName())) throw forbidden();
        }
        return ResponseEntity.ok(practitionerService.updatePractitioner(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete practitioner", description = "Deletes a practitioner profile by ID")
    @ApiResponse(responseCode = "204", description = "Practitioner deleted")
    @ApiResponse(responseCode = "404", description = "Practitioner not found")
    public ResponseEntity<Void> deletePractitioner(@PathVariable Long id, Authentication authentication) {
        if (!"ADMIN".equals(role(authentication))) throw forbidden();
        practitionerService.deletePractitioner(id);
        return ResponseEntity.noContent().build();
    }

    private String role(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        return authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_")).map(authority -> authority.substring(5))
                .findFirst().orElseThrow(this::forbidden);
    }

    private ResponseStatusException forbidden() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not allowed to manage this practitioner profile");
    }
}
