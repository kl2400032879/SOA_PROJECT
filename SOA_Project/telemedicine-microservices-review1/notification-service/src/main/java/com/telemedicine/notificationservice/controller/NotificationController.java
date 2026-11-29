
package com.telemedicine.notificationservice.controller;

import com.telemedicine.notificationservice.dto.NotificationRequest;
import com.telemedicine.notificationservice.dto.NotificationResponse;
import com.telemedicine.notificationservice.dto.TestEmailRequest;
import com.telemedicine.notificationservice.entity.Notification;
import com.telemedicine.notificationservice.service.NotificationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private static final Logger log = LoggerFactory.getLogger(NotificationController.class);

    private final NotificationService service;
    private final boolean publicTestEmailEnabled;

    public NotificationController(NotificationService service,
            @Value("${notification.test-email.public-enabled:false}") boolean publicTestEmailEnabled) {
        this.service = service;
        this.publicTestEmailEnabled = publicTestEmailEnabled;
    }

    // Create notification
    @PostMapping
    public ResponseEntity<NotificationResponse> create(
            @Valid @RequestBody NotificationRequest request,
            Authentication authentication) {

        if (!isAdmin(authentication)
                && !request.recipientEmail().equalsIgnoreCase(authentication.getName())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createInApp(request, request.recipientEmail()));
    }

    // Get all notifications for logged-in user
    @GetMapping
    public List<NotificationResponse> list(Authentication authentication) {
        return service.listOwn(authentication.getName());
    }

    // Get notification by ID
    @GetMapping("/{id}")
    public NotificationResponse get(
            @PathVariable Long id,
            Authentication authentication) {

        return service.getOwn(id, authentication.getName());
    }

    // Delete notification
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            Authentication authentication) {

        service.deleteOwn(id, authentication.getName());

        return ResponseEntity.noContent().build();
    }

    // TEST SMTP EMAIL
    @PostMapping("/test-email")
    public ResponseEntity<NotificationResponse> testEmail(
            @Valid @RequestBody TestEmailRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        log.info("Swagger test-email request received");

        if (!isAdmin(authentication) && !(publicTestEmailEnabled && isLoopback(httpRequest.getRemoteAddr()))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        log.info("Test-email recipient received: {}", mask(request.recipientEmail()));

        NotificationResponse result =
                service.sendTestEmail(request.recipientEmail());

        HttpStatus status = result.status() == Notification.Status.SENT
                ? HttpStatus.OK
                : HttpStatus.BAD_GATEWAY;

        return ResponseEntity.status(status).body(result);
    }

    private String mask(String email) {
        int at = email.indexOf('@');
        return at <= 0 ? "[invalid-recipient]" : email.charAt(0) + "***" + email.substring(at);
    }

    private boolean isLoopback(String remoteAddress) {
        try { return InetAddress.getByName(remoteAddress).isLoopbackAddress(); }
        catch (Exception ignored) { return false; }
    }

    // Check ADMIN role
    private boolean isAdmin(Authentication authentication) {

        return authentication != null
                && authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                authority.getAuthority().equals("ROLE_ADMIN"));
    }
}
