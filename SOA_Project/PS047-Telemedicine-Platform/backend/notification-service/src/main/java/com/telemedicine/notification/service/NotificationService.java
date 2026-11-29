package com.telemedicine.notification.service;
import com.telemedicine.notification.dto.*;
import com.telemedicine.notification.entity.Notification;
import com.telemedicine.notification.repository.NotificationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.time.LocalDateTime;
@Service
public class NotificationService {
    private final NotificationRepository repository;
    private final EmailService emailService;
    public NotificationService(NotificationRepository repository, EmailService emailService) {
        this.repository = repository; this.emailService = emailService;
    }
    @Transactional public NotificationResponse create(NotificationRequest request) {
        Notification n = new Notification(); n.setUserId(request.userId()); n.setRecipientEmail(request.recipientEmail().trim().toLowerCase());
        n.setTitle(request.title().trim()); n.setMessage(request.message().trim()); n.setType(request.type()); n.setRead(false);
        n.setChannel(request.effectiveChannel()); n.setDeliveryStatus(Notification.DeliveryStatus.PENDING);
        Notification saved = repository.save(n);
        return deliver(saved);
    }
    @Transactional(readOnly = true) public List<NotificationResponse> byUser(Long userId, String email) {
        return history(userId, email);
    }
    @Transactional(readOnly = true) public NotificationResponse get(Long id, String email) { return map(owned(id, email)); }
    @Transactional public NotificationResponse markRead(Long id, String email) { Notification n = owned(id, email); n.setRead(true); return map(repository.save(n)); }
    @Transactional public NotificationResponse retryEmail(Long id, String email) {
        Notification n = owned(id, email);
        if (n.getDeliveryStatus() != Notification.DeliveryStatus.FAILED
                || n.getChannel() == Notification.Channel.IN_APP) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only failed email notifications can be retried");
        }
        n.setDeliveryStatus(Notification.DeliveryStatus.PENDING);
        repository.save(n);
        return deliver(n);
    }
    @Transactional public int markAllRead(Long userId, String email) {
        List<Notification> list = repository.findByRecipientEmailIgnoreCaseOrderByCreatedAtDesc(email);
        list.forEach(n -> n.setRead(true)); repository.saveAll(list); return list.size();
    }
    @Transactional(readOnly = true) public long unreadCount(Long userId, String email) {
        return repository.countByRecipientEmailIgnoreCaseAndReadFalse(email);
    }
    @Transactional(readOnly = true) public List<NotificationResponse> history(Long userId, String email) {
        return repository.findByRecipientEmailIgnoreCaseOrderByCreatedAtDesc(email).stream().map(this::map).toList();
    }
    @Transactional public void delete(Long id, String email) { repository.delete(owned(id, email)); }
    private Notification owned(Long id, String email) {
        Notification n = repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        if (!n.getRecipientEmail().equalsIgnoreCase(email)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Notification belongs to another user");
        return n;
    }
    private NotificationResponse map(Notification n) { return new NotificationResponse(n.getId(), n.getUserId(), n.getTitle(), n.getMessage(), n.getType(), n.getChannel(), n.getDeliveryStatus(), n.isRead(), n.getCreatedAt(), n.getSentAt()); }
    private NotificationResponse deliver(Notification notification) {
        if (notification.getChannel() == Notification.Channel.IN_APP) {
            notification.setDeliveryStatus(Notification.DeliveryStatus.SENT);
            notification.setSentAt(LocalDateTime.now());
        } else {
            try {
                emailService.sendHtml(notification.getRecipientEmail(), notification.getTitle(), notification.getMessage());
                notification.setDeliveryStatus(Notification.DeliveryStatus.SENT);
                notification.setSentAt(LocalDateTime.now());
            } catch (RuntimeException ex) {
                notification.setDeliveryStatus(Notification.DeliveryStatus.FAILED);
            }
        }
        return map(repository.save(notification));
    }
}
