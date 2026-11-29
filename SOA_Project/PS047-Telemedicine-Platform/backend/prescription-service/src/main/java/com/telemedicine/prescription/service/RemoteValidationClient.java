package com.telemedicine.prescription.service;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class RemoteValidationClient {
    private final RestClient restClient;
    private final DiscoveryClient discoveryClient;
    private final Map<String, String> fallbackUrls = Map.of(
            "patient-service", "http://localhost:8081",
            "practitioner-service", "http://localhost:8082",
            "appointment-service", "http://localhost:8083");

    public RemoteValidationClient(RestClient.Builder builder, DiscoveryClient discoveryClient) {
        this.restClient = builder.build();
        this.discoveryClient = discoveryClient;
    }

    public boolean exists(String service, Long id, String authorization) {
        try {
            String serviceId = service.toUpperCase();
            ServiceInstance instance = discoveryClient.getInstances(serviceId).stream().findFirst().orElse(null);
            String baseUrl = instance == null ? fallbackUrls.get(service) : instance.getUri().toString();
            RestClient.RequestHeadersSpec<?> request = restClient.get()
                    .uri(baseUrl + resourcePath(service) + id);
            if (authorization != null) {
                request.header("Authorization", authorization);
            }
            return request.retrieve()
                    .toBodilessEntity()
                    .getStatusCode()
                    .is2xxSuccessful();
        } catch (RuntimeException exception) {
            return false;
        }
    }

    public String profileEmail(String service, Long id, String authorization) {
        try {
            ServiceInstance instance = discoveryClient.getInstances(service.toUpperCase()).stream().findFirst().orElse(null);
            String baseUrl = instance == null ? fallbackUrls.get(service) : instance.getUri().toString();
            RestClient.RequestHeadersSpec<?> request = restClient.get().uri(baseUrl + resourcePath(service) + id);
            if (authorization != null) request.header("Authorization", authorization);
            Map<?, ?> body = request.retrieve().body(Map.class);
            Object email = body == null ? null : body.get("email");
            return email instanceof String value ? value : null;
        } catch (RuntimeException ex) { return null; }
    }

    public Map<?, ?> appointmentDetails(Long appointmentId, String authorization) {
        try {
            ServiceInstance instance = discoveryClient.getInstances("APPOINTMENT-SERVICE").stream().findFirst().orElse(null);
            String baseUrl = instance == null ? fallbackUrls.get("appointment-service") : instance.getUri().toString();
            RestClient.RequestHeadersSpec<?> request = restClient.get().uri(baseUrl + "/api/appointments/" + appointmentId);
            if (authorization != null) request.header("Authorization", authorization);
            return request.retrieve().body(Map.class);
        } catch (RuntimeException ex) { return null; }
    }

    private String resourcePath(String service) {
        return switch (service) {
            case "patient-service" -> "/api/patients/";
            case "practitioner-service" -> "/api/practitioners/";
            case "appointment-service" -> "/api/appointments/";
            default -> throw new IllegalArgumentException("Unsupported validation service: " + service);
        };
    }
}
