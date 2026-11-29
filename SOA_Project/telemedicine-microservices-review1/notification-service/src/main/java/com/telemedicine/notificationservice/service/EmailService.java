package com.telemedicine.notificationservice.service;

import jakarta.mail.MessagingException;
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
    private final JavaMailSender sender;
    private final EmailTemplateService templates;
    private final String from;

    public EmailService(JavaMailSender sender, EmailTemplateService templates,
            @Value("${spring.mail.username:}") String from) {
        this.sender = sender;
        this.templates = templates;
        this.from = from;
    }

    public void sendTestEmail(String recipient) {
        send(recipient, "Telemedicine notification SMTP test", templates.testMessage(), true);
    }

    public void sendNotification(String recipient, String subject, String body) {
        send(recipient, subject, templates.render(subject, body), true);
    }

    public void sendTransactionalEmail(String recipient, String subject, String text) {
        send(recipient, subject, text, false);
    }

    private void send(String recipient, String subject, String body, boolean html) {
        try {
            log.info("SMTP send starting for {}", mask(recipient));
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            if (!from.isBlank()) helper.setFrom(from);
            helper.setTo(recipient);
            helper.setSubject(subject);
            helper.setText(body, html);
            sender.send(message);
            log.info("Email sent successfully to {}", mask(recipient));
        } catch (MailException | MessagingException ex) {
            log.error("Email delivery failed to {}. exceptionType={} detail={}",
                    mask(recipient), ex.getClass().getSimpleName(), safeDetails(ex));
            throw new EmailDeliveryException("Email delivery failed", ex);
        }
    }

    private String safeDetails(Exception ex) {
        String detail = ex.getMessage();
        if (detail == null || detail.isBlank()) return "No provider detail supplied";
        detail = detail.replaceAll("(?i)(password|passwd|secret|credential|authorization|token)\\s*[:=]\\s*[^\\s,;]+", "$1=[REDACTED]");
        detail = detail.replaceAll("(?i)\\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}\\b", "[email]");
        return detail.length() > 240 ? detail.substring(0, 240) : detail;
    }

    private String mask(String email) {
        int at = email.indexOf('@');
        return at <= 0 ? "[invalid-recipient]" : email.charAt(0) + "***" + email.substring(at);
    }

    public static class EmailDeliveryException extends RuntimeException {
        public EmailDeliveryException(String message, Throwable cause) { super(message, cause); }
    }
}
