package com.telemedicine.patient.service;

import com.telemedicine.patient.dto.PatientRequest;
import com.telemedicine.patient.dto.PatientResponse;
import com.telemedicine.patient.entity.Patient;
import com.telemedicine.patient.exception.DuplicateEmailException;
import com.telemedicine.patient.exception.PatientNotFoundException;
import com.telemedicine.patient.mapper.PatientMapper;
import com.telemedicine.patient.repository.PatientRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Spy
    private PatientMapper patientMapper = new PatientMapper();

    @InjectMocks
    private PatientServiceImpl patientService;

    private Patient patient;
    private PatientRequest patientRequest;

    @BeforeEach
    void setUp() {
        patient = Patient.builder()
                .id(1L)
                .fullName("John Doe")
                .email("john.doe@example.com")
                .phone("9998887776")
                .dateOfBirth(LocalDate.of(1990, 1, 1))
                .gender("Male")
                .address("123 Health Ave")
                .passwordHash("hashedPwd")
                .build();

        patientRequest = PatientRequest.builder()
                .fullName("John Doe")
                .email("john.doe@example.com")
                .phone("9998887776")
                .dateOfBirth(LocalDate.of(1990, 1, 1))
                .gender("Male")
                .address("123 Health Ave")
                .password("password123")
                .build();
    }

    @Test
    void testCreatePatient_Success() {
        when(patientRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashedPwd");
        when(patientRepository.save(any(Patient.class))).thenReturn(patient);

        PatientResponse response = patientService.createPatient(patientRequest);

        assertNotNull(response);
        assertEquals("John Doe", response.getFullName());
        assertEquals("john.doe@example.com", response.getEmail());
        verify(patientRepository, times(1)).save(any(Patient.class));
    }

    @Test
    void testCreatePatient_DuplicateEmail() {
        when(patientRepository.existsByEmail("john.doe@example.com")).thenReturn(true);

        assertThrows(DuplicateEmailException.class, () -> patientService.createPatient(patientRequest));
        verify(patientRepository, never()).save(any(Patient.class));
    }

    @Test
    void testGetPatientById_Success() {
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));

        PatientResponse response = patientService.getPatientById(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("John Doe", response.getFullName());
    }

    @Test
    void testGetPatientById_NotFound() {
        when(patientRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(PatientNotFoundException.class, () -> patientService.getPatientById(99L));
    }

    @Test
    void testUpdatePatient_Success() {
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
        when(patientRepository.existsByEmailAndIdNot(anyString(), anyLong())).thenReturn(false);
        when(patientRepository.save(any(Patient.class))).thenReturn(patient);

        PatientResponse response = patientService.updatePatient(1L, patientRequest);

        assertNotNull(response);
        assertEquals("John Doe", response.getFullName());
        verify(patientRepository, times(1)).save(any(Patient.class));
    }

    @Test
    void testDeletePatient_Success() {
        when(patientRepository.existsById(1L)).thenReturn(true);

        patientService.deletePatient(1L);

        verify(patientRepository).deleteById(1L);
    }

    @Test
    void testDeletePatient_NotFound() {
        when(patientRepository.existsById(99L)).thenReturn(false);

        assertThrows(PatientNotFoundException.class, () -> patientService.deletePatient(99L));
        verify(patientRepository, never()).deleteById(anyLong());
    }
}
