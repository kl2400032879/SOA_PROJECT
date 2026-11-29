package com.telemedicine.auth.dto;

public record AuthResponse(String token, String tokenType, String email, String role, String message) {
    @Override public String toString() {
        return "AuthResponse[token=[REDACTED], tokenType=" + tokenType + ", email=" + email
                + ", role=" + role + ", message=" + message + "]";
    }
}
