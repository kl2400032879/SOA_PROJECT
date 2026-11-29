package com.telemedicine.notificationservice.controller;

import com.telemedicine.notificationservice.dto.InternalEmailRequest;
import com.telemedicine.notificationservice.service.EmailService;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/notifications/internal")
public class InternalEmailController {
    private final EmailService emailService;
    private final byte[] apiKey;

    public InternalEmailController(EmailService emailService,
            @Value("${notification.internal-api-key:}") String apiKey) {
        this.emailService = emailService;
        this.apiKey = apiKey.getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping("/email")
    public ResponseEntity<Void> send(@RequestHeader(name = "X-Internal-Api-Key", required = false) String supplied,
            @Valid @RequestBody InternalEmailRequest request) {
        if (apiKey.length < 32 || supplied == null || !MessageDigest.isEqual(apiKey,
                supplied.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid internal service credentials");
        }
        emailService.sendTransactionalEmail(request.recipientEmail(), request.subject(), request.message());
        return ResponseEntity.noContent().build();
    }
}
