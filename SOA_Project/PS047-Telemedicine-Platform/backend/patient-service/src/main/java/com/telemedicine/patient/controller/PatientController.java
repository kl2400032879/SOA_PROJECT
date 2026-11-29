package com.telemedicine.patient.controller;

import com.telemedicine.patient.dto.PatientRequest;
import com.telemedicine.patient.dto.PatientResponse;
import com.telemedicine.patient.service.PatientService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import com.telemedicine.patient.service.AppointmentAccessClient;

import java.util.List;

@RestController
@RequestMapping("/api/patients")
@Tag(name = "Patient Controller", description = "Endpoints for managing patient profiles and registrations")
public class PatientController {

    private final PatientService patientService;
    private final AppointmentAccessClient appointmentAccess;

    @Autowired
    public PatientController(PatientService patientService, AppointmentAccessClient appointmentAccess) {
        this.patientService = patientService;
        this.appointmentAccess = appointmentAccess;
    }

    public PatientController(PatientService patientService) {
        this(patientService, null);
    }

    @PostMapping
    @Operation(summary = "Register a new patient", description = "Creates a new patient profile with encrypted credentials")
    @ApiResponse(responseCode = "201", description = "Patient registered successfully")
    @ApiResponse(responseCode = "400", description = "Validation error in request payload")
    @ApiResponse(responseCode = "409", description = "Email already exists")
    public ResponseEntity<PatientResponse> createPatient(@Valid @RequestBody PatientRequest request, Authentication authentication) {
        if (hasRole(authentication, "PATIENT") && !request.getEmail().equalsIgnoreCase(authentication.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You may create only your own patient profile");
        }
        PatientResponse response = patientService.createPatient(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping
    @Operation(summary = "List all patients", description = "Retrieves all registered patient profiles")
    @ApiResponse(responseCode = "200", description = "Patients retrieved successfully")
    public ResponseEntity<List<PatientResponse>> getAllPatients(Authentication authentication) {
        if (hasRole(authentication, "PATIENT")) {
            return ResponseEntity.ok(List.of(patientService.getPatientByEmail(authentication.getName())));
        }
        if (!hasRole(authentication, "ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only administrators may list all patient profiles");
        }
        return ResponseEntity.ok(patientService.getAllPatients());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get patient by ID", description = "Retrieves a specific patient profile by ID")
    @ApiResponse(responseCode = "200", description = "Patient found")
    @ApiResponse(responseCode = "404", description = "Patient not found")
    public ResponseEntity<PatientResponse> getPatientById(@PathVariable Long id, Authentication authentication,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        PatientResponse response = patientService.getPatientById(id);
        assertOwnerOrPrivileged(response, authentication, authorization);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/email/{email}")
    @Operation(summary = "Get patient by email", description = "Retrieves a specific patient profile by email")
    @ApiResponse(responseCode = "200", description = "Patient found")
    @ApiResponse(responseCode = "404", description = "Patient not found")
    public ResponseEntity<PatientResponse> getPatientByEmail(@PathVariable String email, Authentication authentication,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        PatientResponse response = patientService.getPatientByEmail(email);
        assertOwnerOrPrivileged(response, authentication, authorization);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update patient profile", description = "Updates an existing patient profile")
    @ApiResponse(responseCode = "200", description = "Patient updated successfully")
    @ApiResponse(responseCode = "404", description = "Patient not found")
    public ResponseEntity<PatientResponse> updatePatient(@PathVariable Long id, @Valid @RequestBody PatientRequest request,
            Authentication authentication,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        PatientResponse existing = patientService.getPatientById(id);
        assertOwnerOrPrivileged(existing, authentication, authorization);
        if (hasRole(authentication, "PATIENT") && !request.getEmail().equalsIgnoreCase(authentication.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Profile email must match the authenticated account");
        }
        return ResponseEntity.ok(patientService.updatePatient(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete patient", description = "Deletes a patient profile by ID")
    @ApiResponse(responseCode = "204", description = "Patient deleted successfully")
    @ApiResponse(responseCode = "404", description = "Patient not found")
    public ResponseEntity<Void> deletePatient(@PathVariable Long id) {
        patientService.deletePatient(id);
        return ResponseEntity.noContent().build();
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_" + role));
    }

    private void assertOwnerOrPrivileged(PatientResponse patient, Authentication authentication, String authorization) {
        if (hasRole(authentication, "ADMIN")) {
            return;
        }
        if (hasRole(authentication, "PATIENT") && patient.getEmail().equalsIgnoreCase(authentication.getName())) {
            return;
        }
        if (hasRole(authentication, "PRACTITIONER") && appointmentAccess != null
                && appointmentAccess.practitionerHasAppointment(patient.getId(), authorization)) {
            return;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You may access only your own patient record or a patient assigned to you");
    }
}
