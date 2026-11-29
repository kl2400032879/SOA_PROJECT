package com.telemedicine.gateway;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;
import java.util.List;

@RestController
@RequestMapping({"/api/auth", "/auth"})
public class AuthController {
    private final RestClient restClient;
    private final DiscoveryClient discoveryClient;

    public AuthController(RestClient.Builder builder, DiscoveryClient discoveryClient) {
        this.restClient = builder.build();
        this.discoveryClient = discoveryClient;
    }

    @PostMapping({"/token", "/login"})
    public ResponseEntity<String> login(@RequestBody LoginRequest request) {
        String identifier = request.identifier();
        if (identifier == null || identifier.isBlank()
                || request.password() == null || request.password().isBlank()) {
            return ResponseEntity.badRequest()
                    .body("{\"error\":\"Login identifier and password are required\"}");
        }
        Map<String, String> authRequest = Map.of(
                "email", identifier,
                "password", request.password());
        return forward("/api/auth/login", authRequest, true);
    }

    @PostMapping("/register")
    public ResponseEntity<String> register(@RequestBody RegistrationRequest request) {
        return forward("/api/auth/register", request, false);
    }

    private ResponseEntity<String> forward(String path, Object body, boolean retryServerErrors) {
        try {
            List<ServiceInstance> instances = discoveryClient.getInstances("AUTH-SERVICE");
            if (instances.isEmpty()) {
                return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                        .body("{\"error\":\"Authentication service unavailable\"}");
            }
            for (ServiceInstance instance : instances) {
                try {
                    ResponseEntity<String> response = restClient.post()
                            .uri(instance.getUri() + path)
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(body)
                            .retrieve()
                            .toEntity(String.class);
                    return ResponseEntity.status(response.getStatusCode())
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(response.getBody());
                } catch (RestClientResponseException exception) {
                    if (retryServerErrors && exception.getStatusCode().is5xxServerError()) continue;
                    return ResponseEntity.status(exception.getStatusCode())
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(exception.getResponseBodyAsString());
                } catch (RestClientException exception) {
                    if (!retryServerErrors) {
                        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                                .body("{\"error\":\"Authentication service request failed\"}");
                    }
                }
            }
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("{\"error\":\"Authentication service unavailable\"}");
        } catch (RuntimeException exception) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("{\"error\":\"Authentication service unavailable\"}");
        }
    }

    public record LoginRequest(String username, String email, String password) {
        String identifier() {
            if (email != null && !email.isBlank()) {
                return email;
            }
            return username;
        }
    }
    public record RegistrationRequest(String username, String email, String password) {}
}
