package com.telemedicine.auth.verification;

import com.telemedicine.auth.User;
import com.telemedicine.auth.UserRepository;
import com.telemedicine.auth.dto.AuthResponse;
import com.telemedicine.auth.dto.RegisterRequest;
import com.telemedicine.auth.dto.VerificationStartedResponse;
import com.telemedicine.auth.security.JwtTokenService;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EmailOtpService {
    private static final int OTP_TTL_MINUTES = 5;
    private static final int RESEND_DELAY_SECONDS = 60;
    private static final int MAX_ATTEMPTS = 5;
    private final SecureRandom random = new SecureRandom();
    private final EmailVerificationRepository verifications;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService tokens;
    private final OtpEmailClient emailClient;

    public EmailOtpService(EmailVerificationRepository verifications, UserRepository users,
            PasswordEncoder passwordEncoder, JwtTokenService tokens, OtpEmailClient emailClient) {
        this.verifications = verifications;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.emailClient = emailClient;
    }

    @Transactional
    public VerificationStartedResponse startRegistration(RegisterRequest request) {
        String email = normalize(request.email());
        if (users.findByEmailIgnoreCase(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }
        EmailVerification.Purpose purpose = EmailVerification.Purpose.REGISTRATION;
        enforceResendDelay(email, purpose);
        verifications.deleteByEmailIgnoreCaseAndPurposeAndConsumedFalse(email, purpose);
        String code = newCode();
        LocalDateTime now = LocalDateTime.now();
        EmailVerification verification = new EmailVerification();
        verification.setEmail(email);
        verification.setPurpose(purpose);
        verification.setCodeHash(passwordEncoder.encode(code));
        verification.setExpiresAt(now.plusMinutes(OTP_TTL_MINUTES));
        verification.setName(request.name().trim());
        verification.setPasswordHash(passwordEncoder.encode(request.password()));
        verification.setAge(request.age());
        verification.setGender(clean(request.gender()));
        verification.setPhone(clean(request.phone()));
        verification.setAddress(clean(request.address()));
        verifications.saveAndFlush(verification);
        try {
            emailClient.send(email, "Verify your Telemedicine account", registrationMessage(code));
        } catch (RuntimeException exception) {
            verification.setConsumed(true);
            verifications.save(verification);
            throw exception;
        }
        return new VerificationStartedResponse(mask(email), OTP_TTL_MINUTES * 60,
                RESEND_DELAY_SECONDS, "If delivery succeeds, a verification code has been sent to your email.");
    }

    @Transactional
    public VerificationStartedResponse resendRegistration(String rawEmail) {
        String email = normalize(rawEmail);
        EmailVerification prior = verifications
                .findTopByEmailIgnoreCaseAndPurposeAndConsumedFalseOrderByCreatedAtDesc(
                        email, EmailVerification.Purpose.REGISTRATION)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Start registration again before requesting another code"));
        enforceResendDelay(email, EmailVerification.Purpose.REGISTRATION);
        if (users.findByEmailIgnoreCase(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }
        String code = newCode();
        EmailVerification next = new EmailVerification();
        next.setEmail(email);
        next.setPurpose(EmailVerification.Purpose.REGISTRATION);
        next.setCodeHash(passwordEncoder.encode(code));
        next.setExpiresAt(LocalDateTime.now().plusMinutes(OTP_TTL_MINUTES));
        next.setName(prior.getName());
        next.setPasswordHash(prior.getPasswordHash());
        next.setAge(prior.getAge());
        next.setGender(prior.getGender());
        next.setPhone(prior.getPhone());
        next.setAddress(prior.getAddress());
        prior.setConsumed(true);
        verifications.save(prior);
        verifications.saveAndFlush(next);
        try {
            emailClient.send(email, "Verify your Telemedicine account", registrationMessage(code));
        } catch (RuntimeException exception) {
            next.setConsumed(true);
            verifications.save(next);
            throw exception;
        }
        return new VerificationStartedResponse(mask(email), OTP_TTL_MINUTES * 60,
                RESEND_DELAY_SECONDS, "If delivery succeeds, a new verification code has been sent to your email.");
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public AuthResponse verifyRegistration(String rawEmail, String code) {
        String email = normalize(rawEmail);
        EmailVerification verification = active(email, EmailVerification.Purpose.REGISTRATION);
        validateCode(verification, code);
        if (users.findByEmailIgnoreCase(email).isPresent()) {
            verification.setConsumed(true);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }
        User user = new User();
        user.setName(verification.getName());
        user.setEmail(email);
        user.setPassword(verification.getPasswordHash());
        user.setRole("PATIENT");
        User saved = users.save(user);
        verification.setConsumed(true);
        return new AuthResponse(tokens.generateToken(saved), "Bearer", saved.getEmail(), saved.getRole(), "Email verified; registration successful");
    }

    @Transactional
    public VerificationStartedResponse startPasswordReset(String rawEmail) {
        String email = normalize(rawEmail);
        String message = "If this email belongs to an account, a password reset code has been sent.";
        if (users.findByEmailIgnoreCase(email).isEmpty()) {
            return new VerificationStartedResponse(mask(email), OTP_TTL_MINUTES * 60, RESEND_DELAY_SECONDS, message);
        }
        EmailVerification.Purpose purpose = EmailVerification.Purpose.PASSWORD_RESET;
        if (isResendCoolingDown(email, purpose)) {
            return new VerificationStartedResponse(mask(email), OTP_TTL_MINUTES * 60, RESEND_DELAY_SECONDS, message);
        }
        verifications.deleteByEmailIgnoreCaseAndPurposeAndConsumedFalse(email, purpose);
        String code = newCode();
        EmailVerification verification = new EmailVerification();
        verification.setEmail(email);
        verification.setPurpose(purpose);
        verification.setCodeHash(passwordEncoder.encode(code));
        verification.setExpiresAt(LocalDateTime.now().plusMinutes(OTP_TTL_MINUTES));
        verifications.saveAndFlush(verification);
        try {
            emailClient.send(email, "Reset your Telemedicine password", resetMessage(code));
        } catch (RuntimeException exception) {
            verification.setConsumed(true);
            verifications.save(verification);
            throw exception;
        }
        return new VerificationStartedResponse(mask(email), OTP_TTL_MINUTES * 60, RESEND_DELAY_SECONDS, message);
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public void completePasswordReset(String rawEmail, String code, String newPassword) {
        String email = normalize(rawEmail);
        EmailVerification verification = active(email, EmailVerification.Purpose.PASSWORD_RESET);
        validateCode(verification, code);
        User user = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired verification code"));
        user.setPassword(passwordEncoder.encode(newPassword));
        users.save(user);
        verification.setConsumed(true);
    }

    private EmailVerification active(String email, EmailVerification.Purpose purpose) {
        return verifications.findTopByEmailIgnoreCaseAndPurposeAndConsumedFalseOrderByCreatedAtDesc(email, purpose)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired verification code"));
    }

    private void validateCode(EmailVerification verification, String code) {
        if (verification.getAttempts() >= MAX_ATTEMPTS || verification.getExpiresAt().isBefore(LocalDateTime.now())) {
            verification.setConsumed(true);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired verification code");
        }
        if (code == null || !passwordEncoder.matches(code.trim(), verification.getCodeHash())) {
            verification.setAttempts(verification.getAttempts() + 1);
            if (verification.getAttempts() >= MAX_ATTEMPTS) verification.setConsumed(true);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired verification code");
        }
    }

    private void enforceResendDelay(String email, EmailVerification.Purpose purpose) {
        if (isResendCoolingDown(email, purpose)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Wait before requesting another verification code");
        }
    }

    private boolean isResendCoolingDown(String email, EmailVerification.Purpose purpose) {
        return verifications.findTopByEmailIgnoreCaseAndPurposeAndConsumedFalseOrderByCreatedAtDesc(email, purpose)
                .filter(existing -> existing.getCreatedAt().plusSeconds(RESEND_DELAY_SECONDS).isAfter(LocalDateTime.now()))
                .isPresent();
    }

    private String newCode() { return String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000)); }
    private String normalize(String email) { return email.trim().toLowerCase(Locale.ROOT); }
    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private String mask(String email) {
        int at = email.indexOf('@');
        return at <= 0 ? "***" : email.charAt(0) + "***" + email.substring(at);
    }
    private String registrationMessage(String code) {
        return "Your Telemedicine verification code is " + code + ". It expires in five minutes. If you did not request this, ignore this email.";
    }
    private String resetMessage(String code) {
        return "Your Telemedicine password reset code is " + code + ". It expires in five minutes. If you did not request this, ignore this email.";
    }
}
