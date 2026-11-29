package com.telemedicine.auth.verification;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class OtpEmailClient {
    private final DiscoveryClient discovery;
    private final RestClient http;
    private final String fallbackUrl;
    private final String internalApiKey;

    public OtpEmailClient(DiscoveryClient discovery, RestClient.Builder builder,
            @Value("${notification.service-url:http://localhost:8087}") String fallbackUrl,
            @Value("${notification.internal-api-key:}") String internalApiKey) {
        this.discovery = discovery;
        this.http = builder.build();
        this.fallbackUrl = fallbackUrl;
        this.internalApiKey = internalApiKey;
    }

    public void send(String recipient, String subject, String text) {
        if (internalApiKey == null || internalApiKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Internal notification delivery is not configured");
        }
        String base = discovery.getInstances("notification-service").stream().findFirst()
                .map(ServiceInstance::getUri).map(Object::toString).orElse(fallbackUrl);
        try {
            http.post().uri(base + "/api/notifications/internal/email")
                    .header("X-Internal-Api-Key", internalApiKey)
                    .body(Map.of("recipientEmail", recipient, "subject", subject, "message", text))
                    .retrieve().toBodilessEntity();
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Notification Service could not deliver the verification email");
        }
    }
}
