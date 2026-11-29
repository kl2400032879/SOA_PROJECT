package com.telemedicine.notification.dto;
import com.telemedicine.notification.entity.Notification.Type;
import com.telemedicine.notification.entity.Notification.Channel;
import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
public record NotificationRequest(@NotNull Long userId, @NotBlank @Email String recipientEmail,
        @NotBlank @Size(max = 180) String title, @NotBlank @Size(max = 1000) String message,
        @NotNull @JsonProperty("notificationType") @JsonAlias("type") Type type,
        @JsonProperty("notificationChannel") @JsonAlias("channel") Channel channel) {
    public NotificationRequest(Long userId, String recipientEmail, String title, String message, Type type) {
        this(userId, recipientEmail, title, message, type, Channel.IN_APP);
    }
    public Channel effectiveChannel() { return channel == null ? Channel.IN_APP : channel; }
}
