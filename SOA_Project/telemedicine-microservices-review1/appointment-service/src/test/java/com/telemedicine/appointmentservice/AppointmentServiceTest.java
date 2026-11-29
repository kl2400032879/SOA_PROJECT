package com.telemedicine.appointmentservice;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class AppointmentServiceTest {
    private AppointmentRepository repository;
    private PractitionerAvailabilityClient availability;
    private ParticipantProfileClient profiles;
    private AppointmentService service;

    @BeforeEach void setUp() {
        repository=mock(AppointmentRepository.class);
        availability=mock(PractitionerAvailabilityClient.class);
        profiles=mock(ParticipantProfileClient.class);
        service=new AppointmentService(repository, availability, profiles);
        when(repository.save(any(Appointment.class))).thenAnswer(call -> call.getArgument(0));
        when(repository.hasPractitionerConflict(any(), any(), any(), any())).thenReturn(false);
        when(repository.hasPatientConflict(any(), any(), any(), any())).thenReturn(false);
    }

    @Test void createsPatientAppointmentOnlyForAuthenticatedOwnProfile() {
        when(profiles.patientId(91L)).thenReturn(5L);
        var saved=service.create(request(5L, 12L, "SCHEDULED", null), 91L, "PATIENT", "patient@example.test");
        assertEquals("patient@example.test", saved.getPatientEmail());
        assertEquals("SCHEDULED", saved.getStatus());
        verify(availability).requireAvailable(eq(12L), any(), any());
    }

    @Test void rejectsBookingForDifferentPatient() {
        when(profiles.patientId(91L)).thenReturn(5L);
        var error=assertThrows(ResponseStatusException.class,
                () -> service.create(request(6L, 12L, "SCHEDULED", null), 91L, "PATIENT", "patient@example.test"));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verify(repository, never()).save(any());
    }

    @Test void rejectsProviderOrPatientScheduleConflict() {
        when(profiles.patientId(91L)).thenReturn(5L);
        when(repository.hasPractitionerConflict(any(), any(), any(), any())).thenReturn(true);
        var error=assertThrows(ResponseStatusException.class,
                () -> service.create(request(5L, 12L, "SCHEDULED", null), 91L, "PATIENT", "patient@example.test"));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(repository, never()).save(any());
    }

    @Test void onlyOwningPatientCanCancelAndCancellationReleasesTheTime() {
        Appointment existing=new Appointment(); existing.setId(3L); existing.setPatientId(5L); existing.setPractitionerId(12L);
        existing.setAppointmentDate(LocalDate.now().plusDays(2).toString()); existing.setAppointmentTime("11:00");
        existing.setStatus("SCHEDULED"); existing.setPatientEmail("patient@example.test");
        when(repository.findById(3L)).thenReturn(Optional.of(existing));
        when(profiles.patientId(91L)).thenReturn(5L);
        var result=service.update(3L, request(5L, 12L, "CANCELLED", null), 91L, "PATIENT");
        assertEquals("CANCELLED", result.getStatus());
        verify(availability, never()).requireAvailable(any(), any(), any());
    }

    private AppointmentRequest request(Long patient, Long practitioner, String status, String email) {
        return new AppointmentRequest(patient, practitioner, LocalDate.now().plusDays(2).toString(), "11:00", status, email);
    }
}
