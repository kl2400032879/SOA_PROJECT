package com.telemedicine.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class GatewayAuthControllerTest {
    @Test
    void retriesLoginOnAStaleAuthInstance() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        DiscoveryClient discovery = mock(DiscoveryClient.class);
        ServiceInstance stale = instance("http://auth-stale:8085");
        ServiceInstance live = instance("http://auth-live:8085");
        when(discovery.getInstances("AUTH-SERVICE")).thenReturn(List.of(stale, live));
        server.expect(requestTo("http://auth-stale:8085/api/auth/login"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
        server.expect(requestTo("http://auth-live:8085/api/auth/login"))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"accessToken\":\"test-token\",\"role\":\"PATIENT\"}"));

        var response = new AuthController(builder, discovery)
                .login(new AuthController.LoginRequest("patient", null, "password"));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("{\"accessToken\":\"test-token\",\"role\":\"PATIENT\"}", response.getBody());
        server.verify();
    }

    private ServiceInstance instance(String url) {
        ServiceInstance instance = mock(ServiceInstance.class);
        when(instance.getUri()).thenReturn(URI.create(url));
        return instance;
    }
}
