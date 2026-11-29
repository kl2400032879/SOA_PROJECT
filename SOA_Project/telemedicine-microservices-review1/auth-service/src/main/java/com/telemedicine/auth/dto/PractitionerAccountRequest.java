package com.telemedicine.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PractitionerAccountRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72) String password) {
    @Override public String toString() { return "PractitionerAccountRequest[name=" + name + ", email=" + email + ", password=[REDACTED]]"; }
}
