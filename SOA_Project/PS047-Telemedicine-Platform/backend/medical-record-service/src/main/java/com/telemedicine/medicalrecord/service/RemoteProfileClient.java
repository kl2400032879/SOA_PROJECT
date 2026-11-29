package com.telemedicine.medicalrecord.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.util.Map;

@Component
public class RemoteProfileClient {
    private final RestClient client;
    private final DiscoveryClient discovery;
    private final Map<String, String> fallback;
    public RemoteProfileClient(RestClient.Builder builder, DiscoveryClient discovery,
            @Value("${services.patient-url}") String patient,
            @Value("${services.practitioner-url}") String practitioner,
            @Value("${services.appointment-url}") String appointment) {
        this.client = builder.build(); this.discovery = discovery;
        this.fallback = Map.of("PATIENT-SERVICE", patient, "PRACTITIONER-SERVICE", practitioner,
                "APPOINTMENT-SERVICE", appointment);
    }
    @SuppressWarnings("unchecked")
    public Map<String, Object> get(String serviceId, String path, String authorization) {
        ServiceInstance instance = discovery.getInstances(serviceId).stream().findFirst().orElse(null);
        String base = instance == null ? fallback.get(serviceId) : instance.getUri().toString();
        var request = client.get().uri(base + path);
        if (authorization != null) request.header("Authorization", authorization);
        return (Map<String, Object>) request.retrieve().body(Map.class);
    }
    public boolean owns(String serviceId, Long id, String subject, String authorization) {
        String path = "PATIENT-SERVICE".equals(serviceId) ? "/api/patients/" + id : "/api/practitioners/" + id;
        try {
            Object email = get(serviceId, path, authorization).get("email");
            return email instanceof String value && value.equalsIgnoreCase(subject);
        } catch (RuntimeException ex) { return false; }
    }
}
