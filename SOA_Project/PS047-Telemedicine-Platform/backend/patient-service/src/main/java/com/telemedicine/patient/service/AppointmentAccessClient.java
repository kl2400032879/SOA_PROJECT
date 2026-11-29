package com.telemedicine.patient.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
public class AppointmentAccessClient {
    private final RestClient restClient;
    private final DiscoveryClient discoveryClient;
    private final String fallbackUrl;

    public AppointmentAccessClient(RestClient.Builder builder, DiscoveryClient discoveryClient,
            @Value("${services.appointment-service.url:http://localhost:8083}") String fallbackUrl) {
        this.restClient = builder.build();
        this.discoveryClient = discoveryClient;
        this.fallbackUrl = fallbackUrl;
    }

    public boolean practitionerHasAppointment(Long patientId, String authorization) {
        if (authorization == null || authorization.isBlank()) return false;
        try {
            ServiceInstance instance = discoveryClient.getInstances("APPOINTMENT-SERVICE").stream().findFirst().orElse(null);
            String baseUrl = instance == null ? fallbackUrl : instance.getUri().toString();
            List<?> appointments = restClient.get().uri(baseUrl + "/api/appointments/patient/" + patientId)
                    .header("Authorization", authorization).retrieve().body(List.class);
            return appointments != null && !appointments.isEmpty();
        } catch (RuntimeException ex) {
            return false;
        }
    }
}
