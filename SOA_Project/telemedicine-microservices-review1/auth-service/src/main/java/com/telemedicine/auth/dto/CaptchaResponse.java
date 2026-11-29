package com.telemedicine.auth.dto;

public record CaptchaResponse(String captchaId, String imageDataUri, long expiresInSeconds) { }
