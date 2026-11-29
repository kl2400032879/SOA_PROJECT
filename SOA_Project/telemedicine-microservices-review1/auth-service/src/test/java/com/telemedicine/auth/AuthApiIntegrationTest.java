package com.telemedicine.auth;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.telemedicine.auth.security.JwtTokenService;
import com.telemedicine.auth.captcha.CaptchaService;
import com.telemedicine.auth.verification.OtpEmailClient;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.mockito.Mockito.*;
import org.mockito.ArgumentCaptor;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired JwtTokenService tokenService;
    @MockBean CaptchaService captchaService;
    @MockBean OtpEmailClient emailClient;

    @org.junit.jupiter.api.BeforeEach void allowTestCaptchaAndCaptureEmail() {
        doNothing().when(captchaService).verify(anyString(), anyString());
    }

    @Test void registerLoginAndUseBearerTokenOnProtectedEndpoint() throws Exception {
        String email = "auth-test-" + UUID.randomUUID() + "@example.test";
        String password = "correct-horse-battery-42";
        String registration = objectMapper.writeValueAsString(java.util.Map.of(
                "name", "Integration Patient", "email", email, "password", password, "role", "PATIENT",
                "age", 30, "gender", "Female", "phone", "5551112222", "address", "Example address",
                "captchaId", "test-id", "captchaAnswer", "ABCDE"));

        mvc.perform(post("/api/auth/register/start").contentType(MediaType.APPLICATION_JSON).content(registration))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maskedEmail").isNotEmpty());
        ArgumentCaptor<String> emailBody = ArgumentCaptor.forClass(String.class);
        verify(emailClient).send(eq(email), anyString(), emailBody.capture());
        java.util.regex.Matcher otpMatcher = java.util.regex.Pattern.compile("(?<!\\d)(\\d{6})(?!\\d)").matcher(emailBody.getValue());
        org.junit.jupiter.api.Assertions.assertTrue(otpMatcher.find(), "OTP must be included in the internal email request");
        String otp = otpMatcher.group(1);
        mvc.perform(post("/api/auth/register/verify").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of("email", email, "otp", otp))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("PATIENT"));
        User persisted = users.findByEmailIgnoreCase(email).orElseThrow();
        org.junit.jupiter.api.Assertions.assertTrue(passwordEncoder.matches(password, persisted.getPassword()));
        org.junit.jupiter.api.Assertions.assertNotEquals(password, persisted.getPassword());

        String login = objectMapper.writeValueAsString(java.util.Map.of("email", email, "password", password,
                "captchaId", "test-id", "captchaAnswer", "ABCDE"));
        String response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("PATIENT"))
                .andExpect(jsonPath("$.message").value("Login successful"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(response);
        String token = json.get("token").asText();
        var claims = tokenService.validateAndParse(token);
        Jwts.parser().verifyWith(new SecretKeySpec(
                "test-only-secret-key-at-least-thirty-two-bytes-long".getBytes(StandardCharsets.UTF_8), "HmacSHA256"))
                .build().parseSignedClaims(token);
        org.junit.jupiter.api.Assertions.assertEquals(persisted.getId().longValue(), ((Number) claims.get("userId")).longValue());
        org.junit.jupiter.api.Assertions.assertTrue(claims.getExpiration().after(new Date()));

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(persisted.getId()))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("PATIENT"));
    }

    @Test void protectedEndpointRejectsMissingAndExpiredTokens() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());

        String expired = Jwts.builder().subject("expired@example.test").claim("role", "PATIENT")
                .claim("userId", 1L).issuedAt(Date.from(Instant.now().minusSeconds(120)))
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor("test-only-secret-key-at-least-thirty-two-bytes-long".getBytes(StandardCharsets.UTF_8)))
                .compact();
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + expired))
                .andExpect(status().isUnauthorized());
    }

    @Test void loginSwaggerSchemaUsesTypedRequestDto() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(content().string(containsString("LoginRequest")))
                .andExpect(content().string(containsString("RegisterRequest")))
                .andExpect(content().string(not(containsString("additionalProp1"))));
    }

    @Test void invalidCredentialsAndAdminSelfRegistrationAreRejected() throws Exception {
        String login = objectMapper.writeValueAsString(java.util.Map.of("email", "missing@example.test", "password", "a-valid-password",
                "captchaId", "test-id", "captchaAnswer", "ABCDE"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login))
                .andExpect(status().isUnauthorized());
        String registration = objectMapper.writeValueAsString(java.util.Map.of(
                "name", "No Admin", "email", "admin-test@example.test", "password", "a-valid-password", "role", "ADMIN",
                "captchaId", "test-id", "captchaAnswer", "ABCDE"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(registration))
                .andExpect(status().isBadRequest());
    }

    @Test void practitionerProvisioningRequiresAdminJwt() throws Exception {
        User admin = new User();
        admin.setName("Integration Admin"); admin.setEmail("admin-" + UUID.randomUUID() + "@example.test");
        admin.setPassword(passwordEncoder.encode("admin-password-123")); admin.setRole("ADMIN");
        admin = users.saveAndFlush(admin);
        String adminToken = tokenService.generateToken(admin);
        String body = objectMapper.writeValueAsString(java.util.Map.of("name", "Dr Verified", "email", "doctor-" + UUID.randomUUID() + "@example.test", "password", "doctor-password-123"));
        mvc.perform(post("/api/auth/admin/practitioners").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("PRACTITIONER"));
        User patient = new User(); patient.setName("Patient"); patient.setEmail("patient-" + UUID.randomUUID() + "@example.test");
        patient.setPassword(passwordEncoder.encode("patient-password-123")); patient.setRole("PATIENT"); patient = users.saveAndFlush(patient);
        String patientToken = tokenService.generateToken(patient);
        mvc.perform(post("/api/auth/admin/practitioners").header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
    }
}
