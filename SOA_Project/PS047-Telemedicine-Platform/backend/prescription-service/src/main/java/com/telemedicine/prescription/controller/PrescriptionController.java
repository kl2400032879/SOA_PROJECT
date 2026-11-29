package com.telemedicine.prescription.controller;
import com.telemedicine.prescription.dto.*;
import com.telemedicine.prescription.service.PrescriptionService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/api/prescriptions")
public class PrescriptionController {
    private final PrescriptionService service;

    public PrescriptionController(PrescriptionService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<PrescriptionResponse> create(@Valid @RequestBody PrescriptionRequest request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization, Authentication authentication) {
        String role = role(authentication);
        if (!"PRACTITIONER".equals(role) && !"ADMIN".equals(role)) throw forbidden();
        if ("PRACTITIONER".equals(role)) service.requireProfileOwner("practitioner-service", request.practitionerId(), authentication.getName(), authorization);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request, authorization));
    }

    @GetMapping("/{id}")
    public PrescriptionResponse one(@PathVariable Long id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            Authentication authentication) {
        PrescriptionResponse value = service.one(id);
        service.requirePrescriptionAccess(value, authentication.getName(), role(authentication), authorization);
        return value;
    }

    @GetMapping("/patient/{id}")
    public List<PrescriptionResponse> patient(@PathVariable Long id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            Authentication authentication) {
        String role = role(authentication);
        if ("PATIENT".equals(role)) service.requireProfileOwner("patient-service", id, authentication.getName(), authorization);
        else if (!"ADMIN".equals(role)) throw forbidden();
        return service.patient(id);
    }

    @GetMapping("/appointment/{id}")
    public PrescriptionResponse appointment(@PathVariable Long id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            Authentication authentication) {
        PrescriptionResponse value = service.appointment(id);
        service.requirePrescriptionAccess(value, authentication.getName(), role(authentication), authorization);
        return value;
    }

    @PutMapping("/{id}")
    public PrescriptionResponse update(@PathVariable Long id, @Valid @RequestBody PrescriptionRequest request,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            Authentication authentication) {
        String role = role(authentication);
        if (!"PRACTITIONER".equals(role) && !"ADMIN".equals(role)) throw forbidden();
        service.requirePrescriptionAccess(service.one(id), authentication.getName(), role, authorization);
        if ("PRACTITIONER".equals(role)) service.requireProfileOwner("practitioner-service", request.practitionerId(), authentication.getName(), authorization);
        return service.update(id, request, authorization);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            Authentication authentication) {
        String role = role(authentication);
        if (!"ADMIN".equals(role)) throw forbidden();
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private String role(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        return authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_")).map(authority -> authority.substring(5))
                .findFirst().orElseThrow(this::forbidden);
    }

    private ResponseStatusException forbidden() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not allowed to perform this prescription action");
    }
}
