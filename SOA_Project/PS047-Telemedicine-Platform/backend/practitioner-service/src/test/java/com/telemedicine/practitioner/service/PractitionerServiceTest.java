package com.telemedicine.practitioner.service;

import com.telemedicine.practitioner.dto.AvailabilityRequest;
import com.telemedicine.practitioner.dto.AvailabilityResponse;
import com.telemedicine.practitioner.dto.PractitionerRequest;
import com.telemedicine.practitioner.dto.PractitionerResponse;
import com.telemedicine.practitioner.entity.Practitioner;
import com.telemedicine.practitioner.entity.PractitionerAvailability;
import com.telemedicine.practitioner.exception.DuplicatePractitionerException;
import com.telemedicine.practitioner.exception.InvalidAvailabilityException;
import com.telemedicine.practitioner.exception.PractitionerNotFoundException;
import com.telemedicine.practitioner.mapper.PractitionerMapper;
import com.telemedicine.practitioner.repository.AvailabilityRepository;
import com.telemedicine.practitioner.repository.PractitionerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PractitionerServiceTest {

    @Mock
    private PractitionerRepository practitionerRepository;

    @Mock
    private AvailabilityRepository availabilityRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Spy
    private PractitionerMapper practitionerMapper = new PractitionerMapper();

    @InjectMocks
    private PractitionerServiceImpl practitionerService;

    private AvailabilityServiceImpl availabilityService;

    private Practitioner practitioner;
    private PractitionerRequest practitionerRequest;

    @BeforeEach
    void setUp() {
        availabilityService = new AvailabilityServiceImpl(availabilityRepository, practitionerRepository, practitionerMapper);

        practitioner = Practitioner.builder()
                .id(1L)
                .fullName("Dr. Arvind Swaminathan")
                .email("arvind@telemed.com")
                .phone("9123456780")
                .specialization("Cardiology")
                .qualification("MBBS, MD")
                .licenseNumber("LIC-12345")
                .experienceYears(10)
                .consultationFee(BigDecimal.valueOf(800.00))
                .vendorName("Apollo Telehealth")
                .available(true)
                .passwordHash("hashedPwd")
                .build();

        practitionerRequest = PractitionerRequest.builder()
                .fullName("Dr. Arvind Swaminathan")
                .email("arvind@telemed.com")
                .phone("9123456780")
                .specialization("Cardiology")
                .qualification("MBBS, MD")
                .licenseNumber("LIC-12345")
                .experienceYears(10)
                .consultationFee(BigDecimal.valueOf(800.00))
                .vendorName("Apollo Telehealth")
                .available(true)
                .password("password123")
                .build();
    }

    @Test
    void testCreatePractitioner_Success() {
        when(practitionerRepository.existsByEmail(anyString())).thenReturn(false);
        when(practitionerRepository.existsByLicenseNumber(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashedPwd");
        when(practitionerRepository.save(any(Practitioner.class))).thenReturn(practitioner);

        PractitionerResponse response = practitionerService.createPractitioner(practitionerRequest);

        assertNotNull(response);
        assertEquals("Dr. Arvind Swaminathan", response.getFullName());
        assertEquals("Cardiology", response.getSpecialization());
        verify(practitionerRepository, times(1)).save(any(Practitioner.class));
    }

    @Test
    void testCreatePractitioner_DuplicateEmail() {
        when(practitionerRepository.existsByEmail("arvind@telemed.com")).thenReturn(true);

        assertThrows(DuplicatePractitionerException.class, () -> practitionerService.createPractitioner(practitionerRequest));
        verify(practitionerRepository, never()).save(any(Practitioner.class));
    }

    @Test
    void testGetPractitionersBySpecialization() {
        when(practitionerRepository.findBySpecializationIgnoreCase("Cardiology")).thenReturn(List.of(practitioner));

        List<PractitionerResponse> list = practitionerService.getPractitionersBySpecialization("Cardiology");

        assertFalse(list.isEmpty());
        assertEquals("Cardiology", list.get(0).getSpecialization());
    }

    @Test
    void testCreateAvailability_Success() {
        AvailabilityRequest availReq = AvailabilityRequest.builder()
                .availableDate(LocalDate.of(2026, 10, 1))
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(9, 30))
                .slotStatus("AVAILABLE")
                .build();

        PractitionerAvailability slot = PractitionerAvailability.builder()
                .id(10L)
                .practitionerId(1L)
                .availableDate(LocalDate.of(2026, 10, 1))
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(9, 30))
                .slotStatus("AVAILABLE")
                .build();

        when(practitionerRepository.existsById(1L)).thenReturn(true);
        when(availabilityRepository.existsByPractitionerIdAndAvailableDateAndStartTime(anyLong(), any(), any())).thenReturn(false);
        when(availabilityRepository.save(any(PractitionerAvailability.class))).thenReturn(slot);

        AvailabilityResponse resp = availabilityService.createAvailability(1L, availReq);
        assertNotNull(resp);
        assertEquals("AVAILABLE", resp.getSlotStatus());
    }

    @Test
    void testCreateAvailability_InvalidTime() {
        AvailabilityRequest invalidReq = AvailabilityRequest.builder()
                .availableDate(LocalDate.of(2026, 10, 1))
                .startTime(LocalTime.of(10, 0))
                .endTime(LocalTime.of(9, 0)) // End time before start time
                .build();

        when(practitionerRepository.existsById(1L)).thenReturn(true);

        assertThrows(InvalidAvailabilityException.class, () -> availabilityService.createAvailability(1L, invalidReq));
    }
}
