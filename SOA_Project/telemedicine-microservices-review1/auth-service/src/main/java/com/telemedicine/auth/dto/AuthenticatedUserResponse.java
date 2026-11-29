package com.telemedicine.auth.dto;

public record AuthenticatedUserResponse(Long userId, String email, String role) { }
