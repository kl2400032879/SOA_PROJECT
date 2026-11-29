package com.telemedicine.notification.service;

import com.telemedicine.notification.dto.NotificationRequest;
import com.telemedicine.notification.entity.Notification;
import com.telemedicine.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NotificationServiceTest {
    @Test void createsListsAndMarksOwnNotificationRead() {
        NotificationRepository repo = mock(NotificationRepository.class);
        EmailService email = mock(EmailService.class);
        when(repo.save(any(Notification.class))).thenAnswer(call -> call.getArgument(0));
        NotificationService service = new NotificationService(repo, email);
        var created = service.create(new NotificationRequest(4L, "patient@example.com", "Appointment booked",
                "Sign in to view details.", Notification.Type.APPOINTMENT_BOOKED));
        Notification row = new Notification(); row.setUserId(4L); row.setRecipientEmail("patient@example.com");
        row.setTitle("Title"); row.setMessage("Message"); row.setType(Notification.Type.APPOINTMENT_BOOKED);
        when(repo.findById(5L)).thenReturn(Optional.of(row));
        when(repo.findByRecipientEmailIgnoreCaseOrderByCreatedAtDesc("patient@example.com")).thenReturn(List.of(row));

        assertEquals(4L, created.userId());
        assertEquals(1, service.byUser(4L, "patient@example.com").size());
        assertTrue(service.markRead(5L, "patient@example.com").read());
        assertEquals(Notification.DeliveryStatus.SENT, created.deliveryStatus());
        verify(email, never()).sendHtml(anyString(), anyString(), anyString());
    }

    @Test void refusesNotificationReadByDifferentRecipient() {
        NotificationRepository repo = mock(NotificationRepository.class);
        Notification row = new Notification(); row.setUserId(4L); row.setRecipientEmail("patient@example.com");
        when(repo.findById(5L)).thenReturn(Optional.of(row));
        assertThrows(ResponseStatusException.class, () -> new NotificationService(repo, mock(EmailService.class)).get(5L, "other@example.com"));
    }

    @Test void emailIsMarkedSentOnlyAfterMailSenderReturnsSuccessfully() {
        NotificationRepository repo = mock(NotificationRepository.class);
        EmailService email = mock(EmailService.class);
        when(repo.save(any(Notification.class))).thenAnswer(call -> call.getArgument(0));
        var service = new NotificationService(repo, email);
        var request = new NotificationRequest(4L, "patient@example.com", "Welcome", "Hello", Notification.Type.PATIENT_REGISTRATION,
                Notification.Channel.EMAIL);
        doThrow(new EmailService.EmailDeliveryException("SMTP failed", new IllegalStateException())).when(email)
                .sendHtml(anyString(), anyString(), anyString());
        assertEquals(Notification.DeliveryStatus.FAILED, service.create(request).deliveryStatus());
        verify(email).sendHtml("patient@example.com", "Welcome", "Hello");
    }

    @Test void emailSuccessIsPersistedAsSent() {
        NotificationRepository repo = mock(NotificationRepository.class);
        EmailService email = mock(EmailService.class);
        when(repo.save(any(Notification.class))).thenAnswer(call -> call.getArgument(0));
        var request = new NotificationRequest(4L, "patient@example.com", "Welcome", "Hello", Notification.Type.PATIENT_REGISTRATION,
                Notification.Channel.BOTH);
        var response = new NotificationService(repo, email).create(request);
        assertEquals(Notification.DeliveryStatus.SENT, response.deliveryStatus());
        assertNotNull(response.sentAt());
        verify(email).sendHtml("patient@example.com", "Welcome", "Hello");
    }
}
