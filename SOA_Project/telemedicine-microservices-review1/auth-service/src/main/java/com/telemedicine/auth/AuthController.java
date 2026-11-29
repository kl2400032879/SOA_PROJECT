package com.telemedicine.auth;

import com.telemedicine.auth.dto.AuthResponse;
import com.telemedicine.auth.dto.AuthenticatedUserResponse;
import com.telemedicine.auth.dto.CaptchaResponse;
import com.telemedicine.auth.dto.EmailVerificationRequest;
import com.telemedicine.auth.dto.EmailOtpResendRequest;
import com.telemedicine.auth.dto.LoginRequest;
import com.telemedicine.auth.dto.PractitionerAccountRequest;
import com.telemedicine.auth.dto.PasswordResetCompleteRequest;
import com.telemedicine.auth.dto.PasswordResetStartRequest;
import com.telemedicine.auth.dto.RegisterRequest;
import com.telemedicine.auth.dto.RegisterResponse;
import com.telemedicine.auth.dto.VerificationStartedResponse;
import com.telemedicine.auth.captcha.CaptchaService;
import com.telemedicine.auth.service.AuthService;
import com.telemedicine.auth.verification.EmailOtpService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Register patient accounts and obtain JWT access tokens")
public class AuthController {
    private final AuthService authService;
    private final CaptchaService captchaService;
    private final EmailOtpService otpService;
    public AuthController(AuthService authService, CaptchaService captchaService, EmailOtpService otpService) {
        this.authService = authService;
        this.captchaService = captchaService;
        this.otpService = otpService;
    }

    @GetMapping("/captcha")
    @Operation(summary = "Get a server-generated CAPTCHA image")
    public CaptchaResponse captcha(HttpServletRequest request) {
        return captchaService.create(request.getRemoteAddr());
    }

    @PostMapping("/register")
    @Operation(summary = "Register a patient account", description = "Passwords are stored using BCrypt. Public registration creates PATIENT accounts only.")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        captchaService.verify(request.captchaId(), request.captchaAnswer());
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/admin/practitioners")
    @Operation(summary = "Create a practitioner login (ADMIN only)")
    public ResponseEntity<RegisterResponse> createPractitioner(@Valid @RequestBody PractitionerAccountRequest request,
            Authentication authentication) {
        boolean admin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        if (!admin) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Administrator role required");
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.createPractitionerAccount(request));
    }

    @PostMapping("/register/start")
    @Operation(summary = "Start patient registration and email a one-time code")
    public VerificationStartedResponse startRegistration(@Valid @RequestBody RegisterRequest request) {
        captchaService.verify(request.captchaId(), request.captchaAnswer());
        return otpService.startRegistration(request);
    }

    @PostMapping("/register/resend")
    @Operation(summary = "Resend a registration email OTP after its cooldown")
    public VerificationStartedResponse resendRegistration(@Valid @RequestBody EmailOtpResendRequest request) {
        captchaService.verify(request.captchaId(), request.captchaAnswer());
        return otpService.resendRegistration(request.email());
    }

    @PostMapping("/register/verify")
    @Operation(summary = "Verify registration email OTP and finish registration")
    public AuthResponse verifyRegistration(@Valid @RequestBody EmailVerificationRequest request) {
        return otpService.verifyRegistration(request.email(), request.otp());
    }

    @PostMapping("/login")
    @Operation(summary = "Log in and receive a JWT bearer token")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        captchaService.verify(request.captchaId(), request.captchaAnswer());
        return authService.login(request);
    }

    @PostMapping("/password-reset/start")
    @Operation(summary = "Request a password-reset code")
    public VerificationStartedResponse startPasswordReset(@Valid @RequestBody PasswordResetStartRequest request) {
        captchaService.verify(request.captchaId(), request.captchaAnswer());
        return otpService.startPasswordReset(request.email());
    }

    @PostMapping("/password-reset/complete")
    @Operation(summary = "Verify reset OTP and set a new password")
    public ResponseEntity<Void> completePasswordReset(@Valid @RequestBody PasswordResetCompleteRequest request) {
        otpService.completePasswordReset(request.email(), request.otp(), request.newPassword());
        return ResponseEntity.noContent().build();
    }

    @org.springframework.web.bind.annotation.GetMapping("/me")
    @Operation(summary = "Return the authenticated account", security = @SecurityRequirement(name = "bearerAuth"))
    public AuthenticatedUserResponse currentUser(Authentication authentication) {
        Long userId = ((Number) authentication.getDetails()).longValue();
        String role = authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_")).findFirst().orElse("ROLE_PATIENT").substring(5);
        return new AuthenticatedUserResponse(userId, authentication.getName(), role);
    }
}
