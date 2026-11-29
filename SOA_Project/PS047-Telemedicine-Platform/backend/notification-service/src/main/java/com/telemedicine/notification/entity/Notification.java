package com.telemedicine.notification.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notifications", indexes = {
        @Index(name = "idx_notification_user_created", columnList = "user_id,created_at"),
        @Index(name = "idx_notification_recipient_email", columnList = "recipient_email")
})
public class Notification {
    public enum Channel { IN_APP, EMAIL, BOTH }
    public enum DeliveryStatus { PENDING, SENT, FAILED }
    public enum Type { PATIENT_REGISTRATION, APPOINTMENT_BOOKED, APPOINTMENT_CONFIRMED,
        APPOINTMENT_CANCELLED, APPOINTMENT_UPDATED, PRESCRIPTION_GENERATED, MEDICAL_RECORD_CREATED, CONSULTATION_UPDATED }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(name = "recipient_email", nullable = false, length = 255) private String recipientEmail;
    @Column(nullable = false, length = 180) private String title;
    @Column(nullable = false, length = 1000) private String message;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 40) private Type type;
    @Enumerated(EnumType.STRING) @Column(name = "notification_channel", nullable = false, length = 20) private Channel channel = Channel.IN_APP;
    @Enumerated(EnumType.STRING) @Column(name = "delivery_status", nullable = false, length = 20) private DeliveryStatus deliveryStatus = DeliveryStatus.PENDING;
    @Column(name = "sent_at") private LocalDateTime sentAt;
    @Column(name = "is_read", nullable = false) private boolean read;
    @Column(name = "created_at", nullable = false, updatable = false) private LocalDateTime createdAt;
    @PrePersist void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(); }
    public Long getId() { return id; } public Long getUserId() { return userId; }
    public String getRecipientEmail() { return recipientEmail; } public String getTitle() { return title; }
    public String getMessage() { return message; } public Type getType() { return type; }
    public boolean isRead() { return read; } public LocalDateTime getCreatedAt() { return createdAt; }
    public Channel getChannel() { return channel; } public DeliveryStatus getDeliveryStatus() { return deliveryStatus; }
    public LocalDateTime getSentAt() { return sentAt; }
    public void setUserId(Long v) { userId = v; } public void setRecipientEmail(String v) { recipientEmail = v; }
    public void setTitle(String v) { title = v; } public void setMessage(String v) { message = v; }
    public void setType(Type v) { type = v; } public void setRead(boolean v) { read = v; }
    public void setChannel(Channel v) { channel = v; } public void setDeliveryStatus(DeliveryStatus v) { deliveryStatus = v; }
    public void setSentAt(LocalDateTime v) { sentAt = v; }
}
