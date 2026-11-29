package com.telemedicine.appointmentservice;

import java.time.LocalDate;
import java.time.LocalTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Component
public class PractitionerAvailabilityClient {
    private final DiscoveryClient discovery;
    private final RestClient http;
    private final String fallbackUrl;
    public PractitionerAvailabilityClient(DiscoveryClient discovery, RestClient.Builder builder,
            @Value("${practitioner.service-url:http://localhost:8083}") String fallbackUrl) {
        this.discovery=discovery; this.http=builder.build(); this.fallbackUrl=fallbackUrl;
    }
    public void requireAvailable(Long practitionerId, LocalDate date, LocalTime time) {
        String base=discovery.getInstances("practitioner-service").stream().findFirst()
                .map(ServiceInstance::getUri).map(Object::toString).orElse(fallbackUrl);
        Availability availability;
        try {
            availability=http.get().uri(base+"/api/practitioners/{id}/availability?date={date}", practitionerId, date)
                    .retrieve().body(Availability.class);
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Practitioner availability could not be checked; retry after service recovery");
        }
        if (availability == null || !availability.available() || availability.startTime() == null || availability.endTime() == null
                || time.isBefore(availability.startTime())
                || time.plusMinutes(30).isAfter(availability.endTime())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The practitioner is not available for this 30-minute appointment slot");
        }
    }
    private record Availability(boolean available, LocalTime startTime, LocalTime endTime) { }
}
