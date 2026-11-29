package com.telemedicine.medicalrecordservice.service;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

/** Reads authoritative profile/appointment data from the owning services. */
@Component
public class ServiceReferenceClient {
    private final DiscoveryClient discovery;
    private final RestClient http;
    private final String patientUrl;
    private final String practitionerUrl;
    private final String appointmentUrl;

    public ServiceReferenceClient(DiscoveryClient discovery, RestClient.Builder builder,
            @Value("${services.patient-url:http://localhost:8082}") String patientUrl,
            @Value("${services.practitioner-url:http://localhost:8083}") String practitionerUrl,
            @Value("${services.appointment-url:http://localhost:8084}") String appointmentUrl) {
        this.discovery = discovery;
        this.http = builder.build();
        this.patientUrl = patientUrl;
        this.practitionerUrl = practitionerUrl;
        this.appointmentUrl = appointmentUrl;
    }

    public Map<?, ?> patient(Long id) { return get("PATIENT-SERVICE", patientUrl, "/api/patients/" + id, "Patient", id); }
    public Map<?, ?> practitioner(Long id) { return get("PRACTITIONER-SERVICE", practitionerUrl, "/api/practitioners/" + id, "Practitioner", id); }
    public Map<?, ?> appointment(Long id) { return get("APPOINTMENT-SERVICE", appointmentUrl, "/api/appointments/" + id, "Appointment", id); }

    public long practitionerIdForUser(long userId) {
        String base = discovery.getInstances("PRACTITIONER-SERVICE").stream().findFirst().map(ServiceInstance::getUri)
                .map(Object::toString).orElse(practitionerUrl);
        try {
            java.util.List<?> profiles = http.get().uri(base + "/api/practitioners").retrieve().body(java.util.List.class);
            if (profiles != null) for (Object value : profiles) if (value instanceof Map<?, ?> profile
                    && profile.get("userId") instanceof Number owner && owner.longValue() == userId
                    && profile.get("id") instanceof Number id) return id.longValue();
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No practitioner profile belongs to this account");
        } catch (ResponseStatusException e) { throw e; }
        catch (RestClientException e) { throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Practitioner service is unavailable"); }
    }

    private Map<?, ?> get(String service, String fallback, String path, String label, Long id) {
        String base = discovery.getInstances(service).stream().findFirst().map(ServiceInstance::getUri)
                .map(Object::toString).orElse(fallback);
        try {
            Map<?, ?> body = http.get().uri(base + path).retrieve().body(Map.class);
            if (body == null) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, label + " service returned an empty response");
            return body;
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " ID " + id + " does not exist");
        } catch (ResponseStatusException e) {
            throw e;
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, label + " service is unavailable");
        }
    }

    public long userId(Map<?, ?> profile, String type) {
        Object value = profile.get("userId");
        if (value instanceof Number n) return n.longValue();
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, type + " profile has no account owner reference");
    }
    public long number(Map<?, ?> object, String key) {
        Object value = object.get(key);
        if (value instanceof Number n) return n.longValue();
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Referenced appointment has invalid " + key);
    }
}
