package com.telemedicine.notification.service;

import org.springframework.stereotype.Component;

@Component
public class EmailTemplateService {
    public String render(String title, String message) {
        return "<!doctype html><html><body style='margin:0;background:#f3f7fa;font-family:Arial,sans-serif;color:#17324d'>"
                + "<table role='presentation' width='100%' cellpadding='0' cellspacing='0'><tr><td align='center' style='padding:32px 12px'>"
                + "<table role='presentation' width='600' style='max-width:600px;background:#fff;border-radius:12px;overflow:hidden'>"
                + "<tr><td style='background:#087e8b;color:#fff;padding:22px 28px;font-size:20px;font-weight:bold'>Multi-Vendor Telemedicine</td></tr>"
                + "<tr><td style='padding:28px'><h1 style='font-size:22px;margin:0 0 16px'>" + escape(title)
                + "</h1><p style='font-size:15px;line-height:1.7;white-space:pre-line'>" + escape(message)
                + "</p><p style='font-size:13px;color:#718692;margin-top:28px'>Sign in to your account for more information. Please do not reply to this automated message.</p></td></tr>"
                + "</table></td></tr></table></body></html>";
    }

    private String escape(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
