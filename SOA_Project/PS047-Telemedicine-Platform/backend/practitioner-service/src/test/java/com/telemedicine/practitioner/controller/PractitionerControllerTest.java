package com.telemedicine.practitioner.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.telemedicine.practitioner.config.SecurityConfig;
import com.telemedicine.practitioner.dto.PractitionerRequest;
import com.telemedicine.practitioner.dto.PractitionerResponse;
import com.telemedicine.practitioner.service.PractitionerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PractitionerController.class)
@Import(SecurityConfig.class)
@WithMockUser(username = "arvind@telemed.com", roles = "PRACTITIONER")
class PractitionerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PractitionerService practitionerService;

    @Autowired
    private ObjectMapper objectMapper;

    private PractitionerResponse practitionerResponse;
    private PractitionerRequest practitionerRequest;

    @BeforeEach
    void setUp() {
        practitionerResponse = PractitionerResponse.builder()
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
                .build();
    }

    @Test
    void testCreatePractitioner_Success() throws Exception {
        when(practitionerService.createPractitioner(any(PractitionerRequest.class))).thenReturn(practitionerResponse);

        mockMvc.perform(post("/api/practitioners")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(practitionerRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.fullName").value("Dr. Arvind Swaminathan"))
                .andExpect(jsonPath("$.specialization").value("Cardiology"));
    }

    @Test
    void testGetAllPractitioners_Success() throws Exception {
        when(practitionerService.getAllPractitioners()).thenReturn(List.of(practitionerResponse));

        mockMvc.perform(get("/api/practitioners"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void testGetPractitionersBySpecialization_Success() throws Exception {
        when(practitionerService.getPractitionersBySpecialization("Cardiology")).thenReturn(List.of(practitionerResponse));

        mockMvc.perform(get("/api/practitioners/specialization/Cardiology"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].specialization").value("Cardiology"));
    }

    @Test
    @WithMockUser(username = "different@example.com", roles = "PRACTITIONER")
    void practitionerCannotUpdateAnotherPractitionerProfile() throws Exception {
        when(practitionerService.getPractitionerById(1L)).thenReturn(practitionerResponse);

        mockMvc.perform(put("/api/practitioners/1").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(practitionerRequest)))
                .andExpect(status().isForbidden());
    }
}
