package com.telemedicine.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @Size(max = 32) String role,
        @jakarta.validation.constraints.PositiveOrZero Integer age,
        @Size(max = 32) String gender,
        @Size(max = 32) String phone,
        @Size(max = 500) String address,
        @NotBlank String captchaId,
        @NotBlank @Size(max = 12) String captchaAnswer) {
    @Override public String toString() {
        return "RegisterRequest[name=" + name + ", email=" + email + ", password=[REDACTED], role=" + role + "]";
    }
}
