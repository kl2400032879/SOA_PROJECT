package com.telemedicine.notification.dto;
import com.telemedicine.notification.entity.Notification.Type;
import com.telemedicine.notification.entity.Notification.Channel;
import com.telemedicine.notification.entity.Notification.DeliveryStatus;
import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonProperty;
public record NotificationResponse(Long id, Long userId, String title, String message,
        @JsonProperty("notificationType") Type type,
        @JsonProperty("notificationChannel") Channel channel, DeliveryStatus deliveryStatus,
        @JsonProperty("isRead") boolean read, LocalDateTime createdAt, LocalDateTime sentAt) { }
