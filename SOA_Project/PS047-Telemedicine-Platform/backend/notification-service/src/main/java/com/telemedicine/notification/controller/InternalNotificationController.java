package com.telemedicine.notification.controller;
import com.telemedicine.notification.dto.*;
import com.telemedicine.notification.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import com.telemedicine.notification.entity.Notification;
@RestController
@RequestMapping("/internal/notifications")
public class InternalNotificationController {
    private final NotificationService service;
    private final String serviceToken;
    public InternalNotificationController(NotificationService service, @Value("${internal.service-token}") String serviceToken) {
        this.service = service; this.serviceToken = serviceToken;
    }
    @PostMapping public ResponseEntity<?> create(@Valid @RequestBody NotificationRequest request, HttpServletRequest http) {
        String supplied = http.getHeader("X-Internal-Service-Token");
        if (serviceToken.isBlank() || supplied == null || !MessageDigest.isEqual(serviceToken.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8)))
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        NotificationRequest withEmail = new NotificationRequest(request.userId(), request.recipientEmail(), request.title(),
                request.message(), request.type(), request.effectiveChannel() == Notification.Channel.IN_APP
                ? Notification.Channel.BOTH : request.effectiveChannel());
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(withEmail));
    }
}
