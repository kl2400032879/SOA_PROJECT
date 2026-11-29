package com.telemedicine.appointment.config;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {
    private static final String SECRET =
            "dev-only-shared-jwt-secret-change-this-in-production-0123456789abcdef";

    @AfterEach
    void clearSecurityState() {
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    @Test
    void convertsPatientClaimToRolePatientAuthority() throws Exception {
        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token("PATIENT"));
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);

        new JwtAuthenticationFilter(SECRET).doFilter(request, response, chain);

        var authentication =
                org.springframework.security.core.context.SecurityContextHolder
                        .getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals("test-user", authentication.getName());
        assertTrue(authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_PATIENT")));
        verify(chain).doFilter(request, response);
    }

    @Test
    void rejectsInvalidTokenAsUnauthorized() throws Exception {
        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer invalid");
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);

        new JwtAuthenticationFilter(SECRET).doFilter(request, response, chain);

        assertNull(org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication());
        assertEquals(401, response.getStatus());
        verifyNoInteractions(chain);
    }

    @Test
    void leavesRequestUnauthenticatedWhenTokenIsMissing() throws Exception {
        var request = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);

        new JwtAuthenticationFilter(SECRET).doFilter(request, response, chain);

        assertNull(org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication());
        verify(chain).doFilter(request, response);
    }

    private String token(String role) {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder().subject("test-user").claim("role", role).signWith(key).compact();
    }
}
