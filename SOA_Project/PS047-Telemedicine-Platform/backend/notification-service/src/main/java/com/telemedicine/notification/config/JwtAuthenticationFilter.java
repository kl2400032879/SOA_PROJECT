package com.telemedicine.notification.config;
import io.jsonwebtoken.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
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
import java.util.Set;
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private static final Set<String> ROLES = Set.of("PATIENT", "PRACTITIONER", "ADMIN");
    private final String secret;
    public JwtAuthenticationFilter(@Value("${jwt.secret}") String secret) { this.secret = secret; }
    @Override protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.equals("/error") || path.startsWith("/internal/") || path.startsWith("/actuator") || path.startsWith("/v3/api-docs")
                || path.startsWith("/swagger-ui") || path.equals("/swagger-ui.html") || "OPTIONS".equals(request.getMethod());
    }
    @Override protected void doFilterInternal(@NonNull HttpServletRequest req, @NonNull HttpServletResponse res,
            @NonNull FilterChain chain) throws ServletException, IOException {
        String header = req.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) { res.sendError(401, "Bearer token required"); return; }
        try {
            Claims claims = Jwts.parser().verifyWith(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"))
                    .build().parseSignedClaims(header.substring(7)).getPayload();
            String role = claims.get("role", String.class);
            if (claims.getSubject() == null || !ROLES.contains(role)) throw new JwtException("Invalid claims");
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                    claims.getSubject(), null, Set.of(new SimpleGrantedAuthority("ROLE_" + role))));
            chain.doFilter(req, res);
        } catch (JwtException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext(); res.sendError(401, "Invalid or expired bearer token");
        }
    }
}
