package com.telemedicine.notificationservice.service;

import com.telemedicine.notificationservice.dto.NotificationRequest;
import com.telemedicine.notificationservice.dto.NotificationResponse;
import com.telemedicine.notificationservice.entity.Notification;
import com.telemedicine.notificationservice.repository.NotificationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final NotificationRepository repository;
    private final EmailService emailService;

    public NotificationService(NotificationRepository repository, EmailService emailService) {
        this.repository = repository;
        this.emailService = emailService;
    }

    @Transactional
    public NotificationResponse createInApp(NotificationRequest request, String ownerEmail) {
        Notification n = new Notification();
        n.setRecipientEmail(ownerEmail.toLowerCase());
        n.setTitle(request.title().trim());
        n.setMessage(request.message().trim());
        n.setNotificationType(request.notificationType().trim());
        n.setStatus(Notification.Status.IN_APP);
        return NotificationResponse.from(repository.save(n));
    }

    @Transactional
    public NotificationResponse sendTestEmail(String recipient) {
        Notification n = new Notification();
        n.setRecipientEmail(recipient.trim().toLowerCase());
        n.setTitle("Telemedicine notification SMTP test");
        n.setMessage("SMTP test email. No medical information is included.");
        n.setNotificationType("EMAIL_TEST");
        n.setStatus(Notification.Status.PENDING);
        n = repository.saveAndFlush(n);
        try {
            log.info("Invoking EmailService for test-email notification id={}", n.getId());
            emailService.sendTestEmail(n.getRecipientEmail());
            n.setStatus(Notification.Status.SENT);
            n.setSentAt(LocalDateTime.now());
        } catch (EmailService.EmailDeliveryException ex) {
            n.setStatus(Notification.Status.FAILED);
            log.warn("Test-email notification id={} failed; persisted with FAILED status", n.getId());
        }
        return NotificationResponse.from(repository.save(n));
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listOwn(String email) {
        return repository.findByRecipientEmailIgnoreCaseOrderByCreatedAtDesc(email).stream()
                .map(NotificationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public NotificationResponse getOwn(Long id, String email) {
        return NotificationResponse.from(owned(id, email));
    }

    @Transactional
    public void deleteOwn(Long id, String email) {
        repository.delete(owned(id, email));
    }

    private Notification owned(Long id, String email) {
        return repository.findByIdAndRecipientEmailIgnoreCase(id, email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
    }
}
