package com.telemedicine.appointment.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.telemedicine.appointment.dto.AppointmentRequest;
import com.telemedicine.appointment.dto.AppointmentResponse;
import com.telemedicine.appointment.entity.Appointment.AppointmentStatus;
import com.telemedicine.appointment.entity.Appointment.ConsultationType;
import com.telemedicine.appointment.service.AppointmentNotificationService;
import com.telemedicine.appointment.service.AppointmentService;
import com.telemedicine.appointment.config.SecurityConfig;
import com.telemedicine.appointment.config.JwtAuthenticationFilter;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Date;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.mockito.ArgumentCaptor;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AppointmentController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class AppointmentControllerTest {
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockitoBean AppointmentService service;
    @MockitoBean AppointmentNotificationService notifications;
    @Value("${jwt.secret}") String jwtSecret;

    private String patientToken() {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        Instant now = Instant.now();
        return "Bearer " + Jwts.builder().subject("patient@example.com").claim("role", "PATIENT")
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(600))).signWith(key).compact();
    }

    @Test
    void createsAppointmentAndForwardsAuthorizationHeader() throws Exception {
        AppointmentRequest request = request();
        when(service.book(any(AppointmentRequest.class), any(String.class))).thenReturn(response());

        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", patientToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.status").value("PENDING"));
        ArgumentCaptor<String> authorization = ArgumentCaptor.forClass(String.class);
        verify(service).book(any(AppointmentRequest.class), authorization.capture());
        assertTrue(authorization.getValue().startsWith("Bearer "));
    }

    @Test
    void rejectsInvalidAppointmentPayload() throws Exception {
        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", patientToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsRequestsWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/appointments/12")).andExpect(status().isUnauthorized());
    }

    @Test
    void retrievesAppointmentById() throws Exception {
        when(service.one(12L)).thenReturn(response());

        mockMvc.perform(get("/api/appointments/12").header("Authorization", patientToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientId").value(1))
                .andExpect(jsonPath("$.practitionerId").value(2));
    }

    private AppointmentRequest request() {
        return new AppointmentRequest(1L, 2L, LocalDate.now().plusDays(1), LocalTime.of(9, 0),
                LocalTime.of(9, 30), ConsultationType.ONLINE, "Review", "https://meet.example/test");
    }

    private AppointmentResponse response() {
        return new AppointmentResponse(12L, 1L, 2L, LocalDate.now().plusDays(1), LocalTime.of(9, 0),
                LocalTime.of(9, 30), ConsultationType.ONLINE, AppointmentStatus.PENDING,
                "Review", "https://meet.example/test", null);
    }
}
