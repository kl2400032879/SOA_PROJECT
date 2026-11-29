package com.telemedicine.appointment.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.util.Map;

@Component
public class NotificationClient {
    private final RestClient client; private final DiscoveryClient discovery; private final String fallback; private final String token;
    public NotificationClient(RestClient.Builder builder, DiscoveryClient discovery,
            @Value("${services.notification-url:http://localhost:8087}") String fallback,
            @Value("${internal.service-token:}") String token) {
        this.client = builder.build(); this.discovery = discovery; this.fallback = fallback; this.token = token;
    }
    public void send(Long userId, String email, String title, String message, String type) {
        if (email == null || email.isBlank() || token.isBlank()) return;
        try { ServiceInstance instance = discovery.getInstances("NOTIFICATION-SERVICE").stream().findFirst().orElse(null);
            String base = instance == null ? fallback : instance.getUri().toString();
            client.post().uri(base + "/internal/notifications").header("X-Internal-Service-Token", token)
                .body(Map.of("userId", userId, "recipientEmail", email, "title", title, "message", message, "type", type))
                .retrieve().toBodilessEntity(); } catch (RuntimeException ignored) { }
    }
}
