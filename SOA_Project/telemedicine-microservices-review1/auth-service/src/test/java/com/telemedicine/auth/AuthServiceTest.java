package com.telemedicine.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.telemedicine.auth.dto.LoginRequest;
import com.telemedicine.auth.dto.RegisterRequest;
import com.telemedicine.auth.dto.PractitionerAccountRequest;
import com.telemedicine.auth.security.JwtTokenService;
import com.telemedicine.auth.service.AuthService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

class AuthServiceTest {
    private static final String SECRET = "this-is-a-test-secret-that-is-long-enough-32-bytes";
    private UserRepository users;
    private BCryptPasswordEncoder encoder;
    private JwtTokenService tokens;
    private AuthService auth;

    @BeforeEach void setUp() {
        users = mock(UserRepository.class);
        encoder = new BCryptPasswordEncoder();
        tokens = new JwtTokenService(SECRET, 60_000);
        auth = new AuthService(users, encoder, tokens);
        when(users.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            if (user.getId() == null) user.setId(17L);
            return user;
        });
    }

    @Test void registrationStoresBcryptHashAndDefaultsToPatient() {
        when(users.findByEmailIgnoreCase("patient@example.com")).thenReturn(Optional.empty());

        var response = auth.register(new RegisterRequest("Patient", "Patient@Example.com", "strong-pass-123", null,
                30, "Female", "5551112222", "Example address", "test-captcha", "ABCDE"));

        assertEquals("patient@example.com", response.email());
        assertEquals("PATIENT", response.role());
        verify(users).save(argThat(user -> encoder.matches("strong-pass-123", user.getPassword())
                && !"strong-pass-123".equals(user.getPassword())));
    }

    @Test void loginIssuesSignedTokenWithIdentityAndExpiration() {
        User user = user("patient@example.com", encoder.encode("strong-pass-123"));
        when(users.findByEmailIgnoreCase("patient@example.com")).thenReturn(Optional.of(user));

        var response = auth.login(new LoginRequest("patient@example.com", "strong-pass-123", "test-captcha", "ABCDE"));
        var claims = tokens.validateAndParse(response.token());

        assertEquals("Bearer", response.tokenType());
        assertEquals("patient@example.com", claims.getSubject());
        assertEquals("PATIENT", claims.get("role", String.class));
        assertEquals(17L, ((Number) claims.get("userId")).longValue());
        assertTrue(claims.getExpiration().after(new Date()));
    }

    @Test void administratorProvisioningCreatesBcryptPractitionerAccount() {
        when(users.findByEmailIgnoreCase("doctor@example.com")).thenReturn(Optional.empty());
        var response=auth.createPractitionerAccount(new PractitionerAccountRequest("Dr Example", "Doctor@Example.com", "safe-password-123"));
        assertEquals("PRACTITIONER", response.role());
        assertEquals("doctor@example.com", response.email());
        verify(users).save(argThat(user -> "PRACTITIONER".equals(user.getRole())
                && encoder.matches("safe-password-123", user.getPassword())));
    }

    @Test void successfulLegacyLoginUpgradesPlaintextPasswordToBcrypt() {
        User user = user("legacy@example.com", "old-plaintext-password");
        when(users.findByEmailIgnoreCase("legacy@example.com")).thenReturn(Optional.of(user));

        assertEquals("Bearer", auth.login(new LoginRequest("legacy@example.com", "old-plaintext-password", "test-captcha", "ABCDE")).tokenType());
        assertTrue(encoder.matches("old-plaintext-password", user.getPassword()));
        assertNotEquals("old-plaintext-password", user.getPassword());
    }

    @Test void incorrectPasswordReturnsUnauthorized() {
        when(users.findByEmailIgnoreCase("patient@example.com"))
                .thenReturn(Optional.of(user("patient@example.com", encoder.encode("real-password"))));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> auth.login(new LoginRequest("patient@example.com", "wrong-password", "test-captcha", "ABCDE")));
        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
    }

    @Test void expiredTokensAreRejected() {
        User user = user("patient@example.com", "unused");
        String expired = Jwts.builder().subject(user.getEmail()).claim("role", user.getRole())
                .claim("userId", user.getId()).issuedAt(Date.from(Instant.now().minusSeconds(30)))
                .expiration(Date.from(Instant.now().minusSeconds(1)))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8))).compact();

        assertThrows(JwtException.class, () -> tokens.validateAndParse(expired));
    }

    @Test void authDtosDoNotIncludePasswordsOrTokensInTheirStringRepresentations() {
        var login = new LoginRequest("patient@example.com", "do-not-log-this-password", "test-captcha", "ABCDE");
        var registration = new RegisterRequest("Patient", "patient@example.com", "do-not-log-this-password", "PATIENT",
                20, "Other", "", "", "test-captcha", "ABCDE");
        var response = new com.telemedicine.auth.dto.AuthResponse("do-not-log-this-token", "Bearer",
                "patient@example.com", "PATIENT", "Login successful");
        assertFalse(login.toString().contains("do-not-log-this-password"));
        assertFalse(registration.toString().contains("do-not-log-this-password"));
        assertFalse(response.toString().contains("do-not-log-this-token"));
    }

    private User user(String email, String password) {
        User user = new User();
        user.setId(17L);
        user.setEmail(email);
        user.setPassword(password);
        user.setRole("PATIENT");
        return user;
    }
}
