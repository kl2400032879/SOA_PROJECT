package com.telemedicine.notification.repository;
import com.telemedicine.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserIdAndRecipientEmailIgnoreCaseOrderByCreatedAtDesc(Long userId, String email);
    List<Notification> findByRecipientEmailIgnoreCaseOrderByCreatedAtDesc(String email);
    long countByUserIdAndRecipientEmailIgnoreCaseAndReadFalse(Long userId, String email);
    long countByRecipientEmailIgnoreCaseAndReadFalse(String email);
}
