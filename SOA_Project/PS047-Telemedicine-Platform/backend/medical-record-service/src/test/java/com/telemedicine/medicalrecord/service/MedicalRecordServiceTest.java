package com.telemedicine.medicalrecord.service;

import com.telemedicine.medicalrecord.dto.MedicalRecordRequest;
import com.telemedicine.medicalrecord.entity.MedicalRecord;
import com.telemedicine.medicalrecord.repository.MedicalRecordHistoryRepository;
import com.telemedicine.medicalrecord.repository.MedicalRecordRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MedicalRecordServiceTest {
    @Test void createsAndAuditsRecordAfterValidatingAppointmentAndPractitioner() {
        MedicalRecordRepository records = mock(MedicalRecordRepository.class);
        MedicalRecordHistoryRepository history = mock(MedicalRecordHistoryRepository.class);
        RemoteProfileClient remote = mock(RemoteProfileClient.class);
        NotificationClient notifications = mock(NotificationClient.class);
        String auth = "Bearer token";
        when(remote.owns("PRACTITIONER-SERVICE", 7L, "doctor@example.com", auth)).thenReturn(true);
        when(remote.get(eq("PATIENT-SERVICE"), anyString(), eq(auth))).thenReturn(Map.<String, Object>of("email", "patient@example.com"));
        when(remote.get(eq("PRACTITIONER-SERVICE"), anyString(), eq(auth))).thenReturn(Map.<String, Object>of("email", "doctor@example.com"));
        when(remote.get(eq("APPOINTMENT-SERVICE"), anyString(), eq(auth))).thenReturn(Map.<String, Object>of("patientId", 3, "practitionerId", 7));
        when(records.existsByAppointmentId(9L)).thenReturn(false);
        when(records.save(any(MedicalRecord.class))).thenAnswer(call -> call.getArgument(0));
        MedicalRecordService service = new MedicalRecordService(records, history, remote, notifications);

        var result = service.create(new MedicalRecordRequest(3L, 7L, 9L, "Diagnosis", "Symptoms", null,
                "Treatment", "Notes", null), "doctor@example.com", "PRACTITIONER", auth);

        assertEquals(3L, result.patientId());
        assertEquals("Diagnosis", result.diagnosis());
        verify(history).save(any());
        verify(notifications).send(3L, "patient@example.com", "Medical Record Updated",
                "Your medical record was updated. Sign in to your account to view your care history.", "MEDICAL_RECORD_CREATED");
    }

    @Test void deniesPatientWhenProfileEmailDoesNotMatchRecordOwner() {
        MedicalRecordRepository records = mock(MedicalRecordRepository.class);
        RemoteProfileClient remote = mock(RemoteProfileClient.class);
        MedicalRecord record = new MedicalRecord();
        record.setPatientId(3L); record.setPractitionerId(7L);
        when(records.findById(11L)).thenReturn(Optional.of(record));
        when(remote.owns("PATIENT-SERVICE", 3L, "other@example.com", "Bearer token")).thenReturn(false);
        MedicalRecordService service = new MedicalRecordService(records, mock(MedicalRecordHistoryRepository.class), remote, mock(NotificationClient.class));

        assertThrows(ResponseStatusException.class, () -> service.get(11L, "other@example.com", "PATIENT", "Bearer token"));
    }
}
