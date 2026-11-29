package com.telemedicine.auth;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Map;

@RestController
@RequestMapping({"/api/auth", "/auth"})
public class AuthController {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final SecretKey signingKey;
    private final long expirationMs;
    private final NotificationClient notifications;

    @Autowired
    public AuthController(UserRepository users, PasswordEncoder passwordEncoder,
                          @Value("${jwt.secret}") String secret,
                          @Value("${jwt.expiration-ms}") long expirationMs,
                          NotificationClient notifications) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
        this.notifications = notifications;
    }

    public AuthController(UserRepository users, PasswordEncoder passwordEncoder,
                          @Value("${jwt.secret}") String secret,
                          @Value("${jwt.expiration-ms}") long expirationMs) {
        this(users, passwordEncoder, secret, expirationMs, null);
    }

    @PostMapping("/register")
    @SecurityRequirements
    public ResponseEntity<?> register(@Valid @RequestBody RegistrationRequest request) {
        String email = request.email() == null || request.email().isBlank() ? null : request.email().trim().toLowerCase();
        if (users.existsByUsername(request.username()) || (email != null && users.existsByEmail(email))) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Username or email already exists"));
        }
        User user = users.save(new User(request.username(), email, passwordEncoder.encode(request.password()), Role.PATIENT));
        if (notifications != null && email != null) notifications.send(user.getId(), email,
                "Welcome to Multi-Vendor Telemedicine Platform", "Your registration was successful. Welcome to the platform. Sign in to manage your care.", "PATIENT_REGISTRATION");
        Map<String, Object> response = new java.util.LinkedHashMap<>();
        response.put("username", user.getUsername());
        if (user.getEmail() != null) {
            response.put("email", user.getEmail());
        }
        response.put("role", user.getRole());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    @SecurityRequirements
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        String identifier = request.email();
        User user = identifier != null && identifier.contains("@")
                ? users.findByEmail(identifier.trim().toLowerCase()).orElse(null)
                : users.findByUsername(identifier).orElseGet(() -> users.findByEmail(identifier).orElse(null));
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid email or password"));
        }
        Instant issuedAt = Instant.now();
        String subject = user.getEmail() == null || user.getEmail().isBlank() ? user.getUsername() : user.getEmail();
        String token = Jwts.builder().subject(subject).claim("email", subject).claim("userId", user.getId())
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(issuedAt.plus(expirationMs, ChronoUnit.MILLIS)))
                .signWith(signingKey).compact();
        return ResponseEntity.ok(new TokenResponse("Bearer", token, expirationMs / 1000, subject, user.getRole().name()));
    }

    public record RegistrationRequest(@NotBlank String username, @NotBlank String password, String email) {
        public RegistrationRequest(String username, String password) {
            this(username, password, null);
        }
    }
    public record LoginRequest(@JsonAlias({"email", "username"}) @NotBlank String email, @NotBlank String password) {}
    public record TokenResponse(String tokenType, String accessToken, long expiresIn, String email, String role) {}
}
