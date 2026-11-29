package com.telemedicine.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import jakarta.validation.Validation;

import java.util.Optional;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthControllerTest {
    private static final String SECRET = "dev-only-shared-jwt-secret-change-this-in-production-0123456789abcdef";
    private final UserRepository users = mock(UserRepository.class);
    private final AuthController controller =
            new AuthController(users, new BCryptPasswordEncoder(),
                    SECRET,
                    86_400_000L);

    @Test
    void registersWithBcryptAndPatientRole() {
        when(users.existsByUsername("new-user")).thenReturn(false);
        when(users.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var response = controller.register(new AuthController.RegistrationRequest("new-user", "secret"));

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        verify(users).save(argThat(user -> user.getRole() == Role.PATIENT
                && user.getPasswordHash().startsWith("$2")));
    }

    @Test
    void rejectsInvalidPassword() {
        when(users.findByUsername("patient"))
                .thenReturn(Optional.of(new User("patient", new BCryptPasswordEncoder().encode("secret"), Role.PATIENT)));

        var response = controller.login(new AuthController.LoginRequest("patient", "wrong"));

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    @Test
    void logsInWithRegisteredEmailAndReturnsRole() {
        when(users.findByEmail("patient@example.com"))
                .thenReturn(Optional.of(new User("patient", "patient@example.com",
                        new BCryptPasswordEncoder().encode("secret"), Role.PATIENT)));

        var response = controller.login(new AuthController.LoginRequest("patient@example.com", "secret"));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        var token = (AuthController.TokenResponse) response.getBody();
        assertNotNull(token);
        assertEquals("patient@example.com", token.email());
        assertEquals("PATIENT", token.role());
        assertTrue(token.accessToken().split("\\.").length == 3);

        Claims claims = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .build()
                .parseSignedClaims(token.accessToken())
                .getPayload();
        assertEquals("patient@example.com", claims.getSubject());
        assertEquals("PATIENT", claims.get("role", String.class));
        assertNotNull(claims.getIssuedAt());
        assertTrue(claims.getExpiration().after(new Date()));
    }

    @Test
    void rejectsDuplicateEmailRegistration() {
        when(users.existsByUsername("new-user")).thenReturn(false);
        when(users.existsByEmail("patient@example.com")).thenReturn(true);

        var response = controller.register(new AuthController.RegistrationRequest(
                "new-user", "secret", "patient@example.com"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        verify(users, never()).save(any());
    }

    @Test
    void registrationRequestRejectsBlankRequiredFields() {
        var validator = Validation.buildDefaultValidatorFactory().getValidator();
        var violations = validator.validate(new AuthController.RegistrationRequest(" ", " "));

        assertEquals(2, violations.size());
    }
}
