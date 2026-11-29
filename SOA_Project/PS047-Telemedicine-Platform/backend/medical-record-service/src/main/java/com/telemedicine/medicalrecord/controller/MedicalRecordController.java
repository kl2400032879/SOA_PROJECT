package com.telemedicine.medicalrecord.controller;

import com.telemedicine.medicalrecord.dto.*;
import com.telemedicine.medicalrecord.service.MedicalRecordService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/medical-records")
public class MedicalRecordController {
    private final MedicalRecordService service;
    public MedicalRecordController(MedicalRecordService service) { this.service = service; }
    @PostMapping
    public ResponseEntity<MedicalRecordResponse> create(@Valid @RequestBody MedicalRecordRequest request,
            Authentication auth, HttpServletRequest http) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request, auth.getName(), role(http), bearer(http)));
    }
    @GetMapping("/{id}")
    public MedicalRecordResponse get(@PathVariable Long id, Authentication auth, HttpServletRequest http) {
        return service.get(id, auth.getName(), role(http), bearer(http));
    }
    @GetMapping("/patient/{patientId}")
    public List<MedicalRecordResponse> byPatient(@PathVariable Long patientId, Authentication auth, HttpServletRequest http) {
        return service.byPatient(patientId, auth.getName(), role(http), bearer(http));
    }
    @GetMapping("/appointment/{appointmentId}")
    public List<MedicalRecordResponse> byAppointment(@PathVariable Long appointmentId, Authentication auth, HttpServletRequest http) {
        return service.byAppointment(appointmentId, auth.getName(), role(http), bearer(http));
    }
    @GetMapping("/practitioner/{practitionerId}")
    public List<MedicalRecordResponse> byPractitioner(@PathVariable Long practitionerId, Authentication auth, HttpServletRequest http) {
        return service.byPractitioner(practitionerId, auth.getName(), role(http), bearer(http));
    }
    @GetMapping("/{id}/history")
    public List<MedicalRecordHistoryResponse> history(@PathVariable Long id, Authentication auth, HttpServletRequest http) {
        return service.history(id, auth.getName(), role(http), bearer(http));
    }
    @PutMapping("/{id}")
    public MedicalRecordResponse update(@PathVariable Long id, @Valid @RequestBody MedicalRecordRequest request,
            Authentication auth, HttpServletRequest http) {
        return service.update(id, request, auth.getName(), role(http), bearer(http));
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) { service.delete(id); return ResponseEntity.noContent().build(); }
    private String role(HttpServletRequest request) { return (String) request.getAttribute("jwt.role"); }
    private String bearer(HttpServletRequest request) { return request.getHeader(HttpHeaders.AUTHORIZATION); }
}
