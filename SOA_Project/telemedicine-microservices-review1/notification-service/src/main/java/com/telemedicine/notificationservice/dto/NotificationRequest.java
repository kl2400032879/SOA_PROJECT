package com.telemedicine.notificationservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NotificationRequest(
        @NotBlank @Email @Size(max = 254) String recipientEmail,
        @NotBlank @Size(max = 180) String title,
        @NotBlank @Size(max = 4000) String message,
        @NotBlank @Size(max = 40) String notificationType) { }
