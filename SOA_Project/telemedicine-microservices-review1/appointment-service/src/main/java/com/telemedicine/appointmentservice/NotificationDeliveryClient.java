package com.telemedicine.appointmentservice;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class NotificationDeliveryClient {
    private final DiscoveryClient discovery;
    private final RestClient http;
    private final String fallbackUrl;
    private final String apiKey;

    public NotificationDeliveryClient(DiscoveryClient discovery, RestClient.Builder builder,
            @Value("${notification.service-url:http://localhost:8087}") String fallbackUrl,
            @Value("${notification.internal-api-key:}") String apiKey) {
        this.discovery = discovery; this.http = builder.build(); this.fallbackUrl = fallbackUrl; this.apiKey = apiKey;
    }

    public void sendAppointmentReminder(String to, String subject, String message) {
        if (apiKey.getBytes(StandardCharsets.UTF_8).length < 32) throw new IllegalStateException("Internal notification credentials are not configured");
        String base = discovery.getInstances("notification-service").stream().findFirst()
                .map(ServiceInstance::getUri).map(Object::toString).orElse(fallbackUrl);
        http.post().uri(base + "/api/notifications/internal/email")
                .header("X-Internal-Api-Key", apiKey)
                .body(Map.of("recipientEmail", to, "subject", subject, "message", message))
                .retrieve().toBodilessEntity();
    }
}
