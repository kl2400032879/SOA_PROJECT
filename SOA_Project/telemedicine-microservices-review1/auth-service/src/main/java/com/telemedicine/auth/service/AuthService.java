package com.telemedicine.auth.service;

import com.telemedicine.auth.User;
import com.telemedicine.auth.UserRepository;
import com.telemedicine.auth.dto.AuthResponse;
import com.telemedicine.auth.dto.LoginRequest;
import com.telemedicine.auth.dto.RegisterRequest;
import com.telemedicine.auth.dto.RegisterResponse;
import com.telemedicine.auth.dto.PractitionerAccountRequest;
import com.telemedicine.auth.security.JwtTokenService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService tokens;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtTokenService tokens) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        validateBcryptLength(request.password());
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.findByEmailIgnoreCase(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }
        String role = request.role() == null || request.role().isBlank()
                ? "PATIENT" : request.role().trim().toUpperCase(Locale.ROOT);
        // Public self-registration must not grant privileged clinical or admin roles.
        if (!"PATIENT".equals(role)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Public registration supports the PATIENT role only");
        }
        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(role);
        User saved = users.save(user);
        return new RegisterResponse(saved.getId(), saved.getEmail(), saved.getRole(), "Registration successful");
    }

    @Transactional
    public RegisterResponse createPractitionerAccount(PractitionerAccountRequest request) {
        validateBcryptLength(request.password());
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.findByEmailIgnoreCase(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }
        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole("PRACTITIONER");
        User saved = users.save(user);
        return new RegisterResponse(saved.getId(), saved.getEmail(), saved.getRole(), "Practitioner account created");
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        validateBcryptLength(request.password());
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        User user = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> invalidCredentials());
        if (!passwordMatchesAndUpgrade(user, request.password())) throw invalidCredentials();
        if (user.getRole() == null || user.getRole().isBlank() || user.getId() == null) {
            throw invalidCredentials();
        }
        String role = user.getRole().trim().toUpperCase(Locale.ROOT);
        if (!role.matches("PATIENT|PRACTITIONER|ADMIN")) throw invalidCredentials();
        user.setRole(role);
        String token = tokens.generateToken(user);
        return new AuthResponse(token, "Bearer", user.getEmail(), role, "Login successful");
    }

    private boolean passwordMatchesAndUpgrade(User user, String rawPassword) {
        String stored = user.getPassword();
        if (stored == null) return false;
        if (stored.startsWith("$2") && passwordEncoder.matches(rawPassword, stored)) return true;
        // Upgrade accounts created before BCrypt was introduced after a successful login.
        if (!stored.startsWith("$2") && MessageDigest.isEqual(
                stored.getBytes(StandardCharsets.UTF_8), rawPassword.getBytes(StandardCharsets.UTF_8))) {
            user.setPassword(passwordEncoder.encode(rawPassword));
            users.save(user);
            return true;
        }
        return false;
    }

    private ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
    }

    private void validateBcryptLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be no more than 72 UTF-8 bytes");
        }
    }
}
