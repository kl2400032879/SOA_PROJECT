package com.telemedicine.medicalrecordservice.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.telemedicine.medicalrecordservice.dto.MedicalRecordRequest;
import com.telemedicine.medicalrecordservice.entity.MedicalRecord;
import com.telemedicine.medicalrecordservice.repository.MedicalRecordRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class MedicalRecordServiceTest {
    private MedicalRecordRepository repository;
    private ServiceReferenceClient references;
    private MedicalRecordService service;

    @BeforeEach void setUp() {
        repository = mock(MedicalRecordRepository.class);
        references = mock(ServiceReferenceClient.class);
        service = new MedicalRecordService(repository, references);
    }

    @Test void createValidatesReferencesAndPersistsClinicalFields() {
        MedicalRecordRequest request = request(10L, 20L, 30L);
        doReturn(Map.of("id", 10L)).when(references).patient(10L);
        doReturn(Map.of("id", 20L)).when(references).practitioner(20L);
        doReturn(Map.of("patientId", 10L, "practitionerId", 20L)).when(references).appointment(30L);
        when(references.number(anyMap(), eq("patientId"))).thenReturn(10L);
        when(references.number(anyMap(), eq("practitionerId"))).thenReturn(20L);
        when(repository.findByAppointmentId(30L)).thenReturn(Optional.empty());
        when(repository.save(any(MedicalRecord.class))).thenAnswer(call -> call.getArgument(0));

        var response = service.create(request);

        assertEquals(10L, response.patientId());
        assertEquals(20L, response.practitionerId());
        assertEquals("Paracetamol", response.prescription());
        assertEquals(List.of("lab://report-1"), response.laboratoryReportReferences());
        verify(references).patient(10L);
        verify(references).practitioner(20L);
        verify(references).appointment(30L);
    }

    @Test void createRejectsAppointmentWhoseParticipantsDoNotMatch() {
        doReturn(Map.of("id", 10L)).when(references).patient(10L);
        doReturn(Map.of("id", 20L)).when(references).practitioner(20L);
        doReturn(Map.of("patientId", 999L, "practitionerId", 20L)).when(references).appointment(30L);
        when(references.number(anyMap(), eq("patientId"))).thenReturn(999L);
        when(references.number(anyMap(), eq("practitionerId"))).thenReturn(20L);
        assertThrows(ResponseStatusException.class, () -> service.create(request(10L, 20L, 30L)));
        verify(repository, never()).save(any());
    }

    @Test void createRejectsDuplicateAppointment() {
        doReturn(Map.of("id", 10L)).when(references).patient(10L);
        doReturn(Map.of("id", 20L)).when(references).practitioner(20L);
        doReturn(Map.of("patientId", 10L, "practitionerId", 20L)).when(references).appointment(30L);
        when(references.number(anyMap(), eq("patientId"))).thenReturn(10L);
        when(references.number(anyMap(), eq("practitionerId"))).thenReturn(20L);
        when(repository.findByAppointmentId(30L)).thenReturn(Optional.of(new MedicalRecord()));
        assertThrows(ResponseStatusException.class, () -> service.create(request(10L, 20L, 30L)));
        verify(repository, never()).save(any());
    }

    private MedicalRecordRequest request(Long patientId, Long practitionerId, Long appointmentId) {
        return new MedicalRecordRequest(patientId, null, practitionerId, appointmentId, "Fever", "Headache",
                "Paracetamol", "Rest", "Review", List.of("lab://report-1"), List.of("doc://note-1"));
    }
}
