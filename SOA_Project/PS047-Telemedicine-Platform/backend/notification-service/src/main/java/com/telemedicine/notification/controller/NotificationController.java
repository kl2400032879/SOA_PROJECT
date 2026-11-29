package com.telemedicine.notification.controller;
import com.telemedicine.notification.dto.*;
import com.telemedicine.notification.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService service;
    public NotificationController(NotificationService service) { this.service = service; }
    @PostMapping public ResponseEntity<NotificationResponse> create(@Valid @RequestBody NotificationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }
    @PostMapping("/send-email") public ResponseEntity<NotificationResponse> sendEmail(@Valid @RequestBody NotificationRequest request) {
        NotificationRequest emailRequest = new NotificationRequest(request.userId(), request.recipientEmail(), request.title(),
                request.message(), request.type(), com.telemedicine.notification.entity.Notification.Channel.EMAIL);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(emailRequest));
    }
    @GetMapping("/user/{userId}") public List<NotificationResponse> list(@PathVariable Long userId, Authentication auth) {
        return service.byUser(userId, auth.getName());
    }
    @GetMapping("/user/{userId}/history") public List<NotificationResponse> history(@PathVariable Long userId, Authentication auth) {
        return service.history(userId, auth.getName());
    }
    @GetMapping("/user/{userId}/unread-count") public java.util.Map<String, Long> unreadCount(@PathVariable Long userId, Authentication auth) {
        return java.util.Map.of("unreadCount", service.unreadCount(userId, auth.getName()));
    }
    @GetMapping("/{id}") public NotificationResponse get(@PathVariable Long id, Authentication auth) { return service.get(id, auth.getName()); }
    @PutMapping("/{id}/read") public NotificationResponse read(@PathVariable Long id, Authentication auth) { return service.markRead(id, auth.getName()); }
    @PostMapping("/{id}/retry") public NotificationResponse retry(@PathVariable Long id, Authentication auth) {
        return service.retryEmail(id, auth.getName());
    }
    @PutMapping("/user/{userId}/read-all") public ResponseEntity<?> readAll(@PathVariable Long userId, Authentication auth) {
        return ResponseEntity.ok(java.util.Map.of("markedRead", service.markAllRead(userId, auth.getName())));
    }
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id, Authentication auth) {
        service.delete(id, auth.getName()); return ResponseEntity.noContent().build();
    }
}
