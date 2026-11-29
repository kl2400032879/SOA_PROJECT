package com.telemedicine.auth.dto;

public record VerificationStartedResponse(String maskedEmail, long expiresInSeconds,
        long resendAfterSeconds, String message) { }
