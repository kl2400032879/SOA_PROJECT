package com.telemedicine.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordResetStartRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank String captchaId,
        @NotBlank @Size(max = 12) String captchaAnswer) { }
