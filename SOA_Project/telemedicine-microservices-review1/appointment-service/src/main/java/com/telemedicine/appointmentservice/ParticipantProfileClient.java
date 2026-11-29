package com.telemedicine.appointmentservice;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ParticipantProfileClient {
    private final DiscoveryClient discovery;
    private final RestClient http;
    private final String patientFallback;
    private final String practitionerFallback;
    public ParticipantProfileClient(DiscoveryClient discovery, RestClient.Builder builder,
            @Value("${patient.service-url:http://localhost:8082}") String patientFallback,
            @Value("${practitioner.service-url:http://localhost:8083}") String practitionerFallback) {
        this.discovery=discovery; this.http=builder.build(); this.patientFallback=patientFallback; this.practitionerFallback=practitionerFallback;
    }
    public Long patientId(Long userId) { return profileId("patient-service", patientFallback, "/api/patients/user/", userId); }
    public Long practitionerId(Long userId) { return profileId("practitioner-service", practitionerFallback, "/api/practitioners/user/", userId); }
    private Long profileId(String service, String fallback, String path, Long userId) {
        String base=discovery.getInstances(service).stream().findFirst().map(ServiceInstance::getUri).map(Object::toString).orElse(fallback);
        try {
            Map<?,?> profile=http.get().uri(base+path+userId).retrieve().body(Map.class);
            if (profile == null || !(profile.get("id") instanceof Number id)) throw new IllegalStateException("Profile response has no id");
            return id.longValue();
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Unable to verify the account profile with its service");
        }
    }
}
