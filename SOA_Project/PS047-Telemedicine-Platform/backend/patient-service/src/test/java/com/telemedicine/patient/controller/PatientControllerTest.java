package com.telemedicine.patient.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.telemedicine.patient.config.SecurityConfig;
import com.telemedicine.patient.dto.PatientRequest;
import com.telemedicine.patient.dto.PatientResponse;
import com.telemedicine.patient.service.PatientService;
import com.telemedicine.patient.service.AppointmentAccessClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PatientController.class)
@Import(SecurityConfig.class)
@WithMockUser(username = "alice@example.com", roles = "PATIENT")
class PatientControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PatientService patientService;

    @MockitoBean
    private AppointmentAccessClient appointmentAccess;


    @Autowired
    private ObjectMapper objectMapper;

    private PatientResponse patientResponse;
    private PatientRequest patientRequest;

    @BeforeEach
    void setUp() {
        patientResponse = PatientResponse.builder()
                .id(1L)
                .fullName("Alice Smith")
                .email("alice@example.com")
                .phone("9876543210")
                .dateOfBirth(LocalDate.of(1995, 5, 20))
                .gender("Female")
                .address("456 Clinic Road")
                .build();

        patientRequest = PatientRequest.builder()
                .fullName("Alice Smith")
                .email("alice@example.com")
                .phone("9876543210")
                .dateOfBirth(LocalDate.of(1995, 5, 20))
                .gender("Female")
                .address("456 Clinic Road")
                .password("securePass123")
                .build();
    }

    @Test
    void testCreatePatient_Success() throws Exception {
        when(patientService.createPatient(any(PatientRequest.class))).thenReturn(patientResponse);

        mockMvc.perform(post("/api/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(patientRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.fullName").value("Alice Smith"))
                .andExpect(jsonPath("$.email").value("alice@example.com"));
    }

    @Test
    @WithMockUser(username = "doctor@example.com", roles = "PRACTITIONER")
    void testCreatePatient_RejectsPractitionerRole() throws Exception {
        mockMvc.perform(post("/api/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(patientRequest)))
                .andExpect(status().isForbidden());
    }

    @Test
    void testCreatePatient_RejectsDifferentAccountEmail() throws Exception {
        PatientRequest request = PatientRequest.builder().fullName("Alice Smith").email("other@example.com")
                .phone("9876543210").build();
        mockMvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void testCreatePatient_ValidationFailure() throws Exception {
        PatientRequest invalidRequest = PatientRequest.builder()
                .fullName("") // Blank name
                .email("not-an-email")
                .build();

        mockMvc.perform(post("/api/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testGetPatientById_Success() throws Exception {
        when(patientService.getPatientById(1L)).thenReturn(patientResponse);

        mockMvc.perform(get("/api/patients/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.fullName").value("Alice Smith"));
    }

    @Test
    void testGetAllPatients_Success() throws Exception {
        when(patientService.getAllPatients()).thenReturn(List.of(patientResponse));
        when(patientService.getPatientByEmail("alice@example.com")).thenReturn(patientResponse);

        mockMvc.perform(get("/api/patients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void testSwaggerCorsPreflightIsAllowed() throws Exception {
        mockMvc.perform(options("/api/patients")
                        .header("Origin", "http://localhost:8091")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "Authorization, Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:8091"))
                .andExpect(header().exists("Access-Control-Allow-Methods"))
                .andExpect(header().exists("Access-Control-Allow-Headers"));
    }

    @Test
    @WithMockUser(username = "other@example.com", roles = "PATIENT")
    void testGetPatientById_RejectsDifferentOwner() throws Exception {
        when(patientService.getPatientById(1L)).thenReturn(patientResponse);

        mockMvc.perform(get("/api/patients/1"))
                .andExpect(status().isForbidden());
    }
}
