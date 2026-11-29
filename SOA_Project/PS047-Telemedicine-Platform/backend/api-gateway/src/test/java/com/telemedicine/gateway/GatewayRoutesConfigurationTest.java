package com.telemedicine.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.env.PropertySource;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GatewayRoutesConfigurationTest {
    @Test
    void configuredClinicalRoutesTargetTheirEurekaServices() throws IOException {
        List<PropertySource<?>> sources = new YamlPropertySourceLoader()
                .load("gateway-routes", new ClassPathResource("application.yml"));
        PropertySource<?> properties = sources.get(0);

        assertRoute(properties, 0, "patients", "lb://PATIENT-SERVICE", "Path=/api/patients/**");
        assertRoute(properties, 1, "practitioners", "lb://PRACTITIONER-SERVICE", "Path=/api/practitioners/**");
        assertRoute(properties, 2, "appointments", "lb://APPOINTMENT-SERVICE", "Path=/api/appointments/**");
        assertRoute(properties, 3, "prescriptions", "lb://PRESCRIPTION-SERVICE", "Path=/api/prescriptions/**");
        assertRoute(properties, 4, "medical-records", "lb://MEDICAL-RECORD-SERVICE", "Path=/api/medical-records/**");
        assertRoute(properties, 5, "notifications", "lb://NOTIFICATION-SERVICE", "Path=/api/notifications/**");
    }

    private void assertRoute(PropertySource<?> properties, int index, String id, String uri, String predicate) {
        String prefix = "spring.cloud.gateway.server.webflux.routes[" + index + "].";
        assertEquals(id, properties.getProperty(prefix + "id"));
        assertEquals(uri, properties.getProperty(prefix + "uri"));
        assertEquals(predicate, properties.getProperty(prefix + "predicates[0]"));
    }
}
