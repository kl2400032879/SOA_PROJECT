package com.telemedicine.notification.repository;

import com.telemedicine.notification.entity.Notification;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class NotificationRepositoryTest {
    @Autowired NotificationRepository repository;

    @Test void storesNotificationAndCountsUnreadByUserAndRecipient() {
        Notification row = new Notification();
        row.setUserId(19L);
        row.setRecipientEmail("patient@example.com");
        row.setTitle("Appointment confirmed");
        row.setMessage("Sign in to view the appointment details.");
        row.setType(Notification.Type.APPOINTMENT_CONFIRMED);
        row.setChannel(Notification.Channel.BOTH);
        row.setDeliveryStatus(Notification.DeliveryStatus.SENT);
        Notification saved = repository.saveAndFlush(row);

        assertNotNull(saved.getId());
        assertEquals(1, repository.countByUserIdAndRecipientEmailIgnoreCaseAndReadFalse(19L, "PATIENT@example.com"));
        assertEquals(Notification.Channel.BOTH, repository.findById(saved.getId()).orElseThrow().getChannel());
    }
}
