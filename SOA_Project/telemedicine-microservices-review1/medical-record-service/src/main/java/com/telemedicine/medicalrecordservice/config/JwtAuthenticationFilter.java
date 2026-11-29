package com.telemedicine.medicalrecordservice.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Date;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final byte[] secret;
    public JwtAuthenticationFilter(@Value("${jwt.secret}") String secret) { this.secret = secret.getBytes(StandardCharsets.UTF_8); }

    @Override protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/actuator/") || path.startsWith("/swagger-ui")
                || path.startsWith("/v3/api-docs") || "OPTIONS".equals(request.getMethod());
    }

    @Override protected void doFilterInternal(@NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response, @NonNull FilterChain chain)
            throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Bearer token required");
            return;
        }
        try {
            Claims claims = Jwts.parser().verifyWith(new SecretKeySpec(secret, "HmacSHA256"))
                    .build().parseSignedClaims(authorization.substring(7)).getPayload();
            String subject = claims.getSubject();
            String role = claims.get("role", String.class);
            Object userId = claims.get("userId");
            if (subject == null || subject.isBlank() || role == null || role.isBlank()
                    || !(userId instanceof Number) || claims.getExpiration() == null
                    || !claims.getExpiration().after(new Date())) throw new IllegalArgumentException("Missing or expired identity claims");
            if (role.startsWith("ROLE_")) role = role.substring(5);
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(subject, null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase())));
            authentication.setDetails(((Number) userId).longValue());
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (RuntimeException ex) {
            SecurityContextHolder.clearContext();
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid or expired bearer token");
            return;
        }
        chain.doFilter(request, response);
    }
}
