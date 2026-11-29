package com.telemedicine.notificationservice.dto;

import com.telemedicine.notificationservice.entity.Notification;
import java.time.LocalDateTime;

public record NotificationResponse(Long id, String recipientEmail, String title, String message,
        String notificationType, Notification.Status status, LocalDateTime createdAt, LocalDateTime sentAt,
        String deliveryError) {
    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getRecipientEmail(), n.getTitle(), n.getMessage(),
                n.getNotificationType(), n.getStatus(), n.getCreatedAt(), n.getSentAt(),
                n.getStatus() == Notification.Status.FAILED
                        ? "SMTP delivery failed; check Notification Service logs for sanitized provider details."
                        : null);
    }
}
