package com.telemedicine.medicalrecordservice.controller;

import com.telemedicine.medicalrecordservice.dto.MedicalRecordRequest;
import com.telemedicine.medicalrecordservice.dto.MedicalRecordResponse;
import com.telemedicine.medicalrecordservice.service.MedicalRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/medical-records")
@Tag(name = "Medical Records", description = "Protected patient history and clinical record management")
public class MedicalRecordController {
    private final MedicalRecordService service;
    public MedicalRecordController(MedicalRecordService service) { this.service = service; }

    @GetMapping @Operation(summary = "List all records (ADMIN only)")
    public List<MedicalRecordResponse> all(Authentication auth) { requireAdmin(auth); return service.all(); }

    @PostMapping @Operation(summary = "Create a medical record (owning PRACTITIONER or ADMIN)")
    public ResponseEntity<MedicalRecordResponse> create(@Valid @RequestBody MedicalRecordRequest request, Authentication auth) {
        requirePractitionerOrAdmin(auth);
        requirePractitionerOwns(auth, request.practitionerId());
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @GetMapping("/{id}") @Operation(summary = "Get a record (owning PATIENT, owning PRACTITIONER, or ADMIN)")
    public MedicalRecordResponse get(@PathVariable("id") Long id, Authentication auth) {
        MedicalRecordResponse record = service.get(id);
        if (isAdmin(auth)) return record;
        if (isPatient(auth) && belongsToPatient(auth, record.patientId())) return record;
        if (isPractitioner(auth) && belongsToPractitioner(auth, record.practitionerId())) return record;
        deny();
        return record;
    }

    @GetMapping("/patient/{patientId}") @Operation(summary = "Get patient history (patient self, assigned practitioner records, or ADMIN)")
    public List<MedicalRecordResponse> byPatient(@PathVariable("patientId") Long patientId, Authentication auth) {
        if (isAdmin(auth)) return service.byPatient(patientId);
        if (isPatient(auth)) {
            if (!belongsToPatient(auth, patientId)) deny();
            return service.byPatient(patientId);
        }
        if (isPractitioner(auth)) {
            Long ownId = practitionerIdFor(auth);
            return service.byPatientAndPractitioner(patientId, ownId);
        }
        deny();
        return List.of();
    }

    @GetMapping({"/doctor/{doctorId}", "/practitioner/{doctorId}"})
    @Operation(summary = "Get records created by a practitioner (self or ADMIN)")
    public List<MedicalRecordResponse> byDoctor(@PathVariable("doctorId") Long doctorId, Authentication auth) {
        if (isAdmin(auth)) return service.byPractitioner(doctorId);
        if (isPractitioner(auth) && belongsToPractitioner(auth, doctorId)) return service.byPractitioner(doctorId);
        deny();
        return List.of();
    }

    @PutMapping("/{id}") @Operation(summary = "Update clinical fields (owning PRACTITIONER or ADMIN)")
    public MedicalRecordResponse update(@PathVariable("id") Long id, @Valid @RequestBody MedicalRecordRequest request, Authentication auth) {
        requirePractitionerOrAdmin(auth);
        MedicalRecordResponse current = service.get(id);
        if (!isAdmin(auth) && !belongsToPractitioner(auth, current.practitionerId())) deny();
        requirePractitionerOwns(auth, request.practitionerId());
        return service.update(id, request);
    }

    @DeleteMapping("/{id}") @Operation(summary = "Delete a record (ADMIN only)")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id, Authentication auth) {
        requireAdmin(auth); service.delete(id); return ResponseEntity.noContent().build();
    }

    private boolean hasRole(Authentication a, String role) { return a != null && a.getAuthorities().stream().anyMatch(x -> x.getAuthority().equals("ROLE_" + role)); }
    private boolean isAdmin(Authentication a) { return hasRole(a, "ADMIN"); }
    private boolean isPatient(Authentication a) { return hasRole(a, "PATIENT"); }
    private boolean isPractitioner(Authentication a) { return hasRole(a, "PRACTITIONER"); }
    private void requireAdmin(Authentication a) { if (!isAdmin(a)) deny(); }
    private void requirePractitionerOrAdmin(Authentication a) { if (!isPractitioner(a) && !isAdmin(a)) deny(); }
    private long accountId(Authentication a) {
        if (a != null && a.getDetails() instanceof Number id) return id.longValue();
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "JWT has no account ID claim; log in again");
    }
    private boolean belongsToPatient(Authentication a, Long patientId) {
        Map<?, ?> patient = service.patientProfile(patientId);
        return service.profileUserId(patient, "Patient") == accountId(a);
    }
    private boolean belongsToPractitioner(Authentication a, Long practitionerId) {
        Map<?, ?> practitioner = service.practitionerProfile(practitionerId);
        return service.profileUserId(practitioner, "Practitioner") == accountId(a);
    }
    private Long practitionerIdFor(Authentication a) {
        return service.practitionerIdForUser(accountId(a));
    }
    private void requirePractitionerOwns(Authentication a, Long practitionerId) { if (isPractitioner(a) && !belongsToPractitioner(a, practitionerId)) deny(); }
    private void deny() { throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account is not authorized to access this medical record"); }
}
