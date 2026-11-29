package com.telemedicine.notificationservice.service;

import org.springframework.stereotype.Component;

@Component
public class EmailTemplateService {
    public String testMessage() {
        return "<html><body style='font-family:Arial,sans-serif;color:#17324d'>"
                + "<h2>Telemedicine notification email test</h2>"
                + "<p>Your SMTP configuration successfully delivered this test message.</p>"
                + "<p style='color:#718692'>This message contains no patient or medical information.</p></body></html>";
    }

    public String render(String title, String message) {
        return "<html><body style='font-family:Arial,sans-serif;color:#17324d'>"
                + "<h2>" + escape(title) + "</h2><p style='white-space:pre-line'>" + escape(message)
                + "</p><p style='color:#718692'>Sign in to the telemedicine platform for more information.</p></body></html>";
    }

    private String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
