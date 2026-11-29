package com.telemedicine.notification.service;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import java.util.Properties;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class EmailServiceTest {
    @Test void createsAndSendsHtmlMessage() throws Exception {
        JavaMailSender sender = mock(JavaMailSender.class);
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(sender.createMimeMessage()).thenReturn(message);
        EmailService service = new EmailService(sender, new EmailTemplateService(), "sender@example.com");
        service.sendHtml("recipient@example.com", "Welcome", "Hello <patient>");
        verify(sender).send(message);
        message.writeTo(new java.io.ByteArrayOutputStream());
    }

    @Test void reportsSmtpTransportFailure() {
        JavaMailSender sender = mock(JavaMailSender.class);
        when(sender.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        doThrow(new MailSendException("SMTP unavailable")).when(sender).send(any(MimeMessage.class));
        EmailService service = new EmailService(sender, new EmailTemplateService(), "sender@example.com");
        assertThrows(EmailService.EmailDeliveryException.class,
                () -> service.sendHtml("recipient@example.com", "Subject", "Body"));
    }
}
