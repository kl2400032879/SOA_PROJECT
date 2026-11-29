package com.telemedicine.notification.service;

import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class EmailService {
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private final JavaMailSender mailSender;
    private final EmailTemplateService templates;
    private final String from;

    public EmailService(JavaMailSender mailSender, EmailTemplateService templates,
            @Value("${spring.mail.username:}") String from) {
        this.mailSender = mailSender;
        this.templates = templates;
        this.from = from;
    }

    public void sendHtml(String recipient, String subject, String message) {
        try {
            MimeMessage mime = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mime, "UTF-8");
            if (!from.isBlank()) helper.setFrom(from);
            helper.setTo(recipient);
            helper.setSubject(subject);
            helper.setText(templates.render(subject, message), true);
            mailSender.send(mime);
            log.info("Notification email delivered to {}", mask(recipient));
        } catch (MailException | jakarta.mail.MessagingException ex) {
            log.warn("Notification email delivery failed for {}: {}", mask(recipient), ex.getMessage());
            throw new EmailDeliveryException("Email delivery failed", ex);
        }
    }

    private String mask(String address) {
        int at = address == null ? -1 : address.indexOf('@');
        return at < 1 ? "[invalid-recipient]" : address.substring(0, 1) + "***" + address.substring(at);
    }

    public static class EmailDeliveryException extends RuntimeException {
        public EmailDeliveryException(String message, Throwable cause) { super(message, cause); }
    }
}
