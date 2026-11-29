package com.telemedicine.appointmentservice;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {
    private final AppointmentService service;
    public AppointmentController(AppointmentService service) { this.service = service; }

    @GetMapping public List<Appointment> all() { return service.all(); }
    @GetMapping("/patient/{patientId}") public List<Appointment> byPatient(@PathVariable Long patientId) { return service.forPatient(patientId); }
    @GetMapping("/practitioner/{practitionerId}") public List<Appointment> byPractitioner(@PathVariable Long practitionerId) { return service.forPractitioner(practitionerId); }
    @GetMapping("/{id}") public Appointment one(@PathVariable Long id) { return service.get(id); }
    @PostMapping public ResponseEntity<Appointment> create(@Valid @RequestBody AppointmentRequest request,
            @RequestHeader("X-Authenticated-User-Id") Long accountId,
            @RequestHeader("X-Authenticated-User-Role") String role,
            @RequestHeader("X-Authenticated-User-Email") String email) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request, accountId, role, email));
    }
    @PutMapping("/{id}") public Appointment update(@PathVariable Long id, @Valid @RequestBody AppointmentRequest request,
            @RequestHeader("X-Authenticated-User-Id") Long accountId,
            @RequestHeader("X-Authenticated-User-Role") String role) {
        return service.update(id, request, accountId, role);
    }
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id); return ResponseEntity.noContent().build();
    }
}
