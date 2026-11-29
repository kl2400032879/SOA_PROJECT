package com.telemedicine.gateway;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.http.HttpMethod;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class JwtGatewayFilterTest {
    private static final String SECRET =
            "dev-only-shared-jwt-secret-change-this-in-production-0123456789abcdef";

    @Test
    void allowsPatientToCreateAppointment() {
        var chain = mock(org.springframework.cloud.gateway.filter.GatewayFilterChain.class);
        when(chain.filter(ArgumentMatchers.any(ServerWebExchange.class))).thenReturn(Mono.empty());
        var exchange = exchange(HttpMethod.POST, "/api/appointments", token("PATIENT"));

        new JwtGatewayFilter(SECRET).filter(exchange, chain).block();

        assertEquals(null, exchange.getResponse().getStatusCode());
        verify(chain).filter(ArgumentMatchers.any(ServerWebExchange.class));
    }

    @Test
    void rejectsPractitionerCreatingAppointment() {
        var chain = mock(org.springframework.cloud.gateway.filter.GatewayFilterChain.class);
        var exchange = exchange(HttpMethod.POST, "/api/appointments", token("PRACTITIONER"));

        new JwtGatewayFilter(SECRET).filter(exchange, chain).block();

        assertEquals(403, exchange.getResponse().getStatusCode().value());
        verifyNoInteractions(chain);
    }

    @Test
    void allowsPatientToRescheduleAppointment() {
        var chain = mock(org.springframework.cloud.gateway.filter.GatewayFilterChain.class);
        when(chain.filter(ArgumentMatchers.any(ServerWebExchange.class))).thenReturn(Mono.empty());
        var exchange = exchange(HttpMethod.PUT, "/api/appointments/42/reschedule", token("PATIENT"));

        new JwtGatewayFilter(SECRET).filter(exchange, chain).block();

        assertEquals(null, exchange.getResponse().getStatusCode());
        verify(chain).filter(ArgumentMatchers.any(ServerWebExchange.class));
    }

    @Test
    void rejectsMissingToken() {
        var chain = mock(org.springframework.cloud.gateway.filter.GatewayFilterChain.class);
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/appointments").build());

        new JwtGatewayFilter(SECRET).filter(exchange, chain).block();

        assertEquals(401, exchange.getResponse().getStatusCode().value());
        verifyNoInteractions(chain);
    }

    @Test
    void allowsPublicLoginWithoutToken() {
        var chain = mock(org.springframework.cloud.gateway.filter.GatewayFilterChain.class);
        when(chain.filter(ArgumentMatchers.any(ServerWebExchange.class))).thenReturn(Mono.empty());
        var exchange = MockServerWebExchange.from(MockServerHttpRequest
                .post("/api/auth/login").build());

        new JwtGatewayFilter(SECRET).filter(exchange, chain).block();

        assertEquals(null, exchange.getResponse().getStatusCode());
        verify(chain).filter(ArgumentMatchers.any(ServerWebExchange.class));
    }

    @Test
    void allowsPatientToCreatePatientProfile() {
        var chain = mock(org.springframework.cloud.gateway.filter.GatewayFilterChain.class);
        when(chain.filter(ArgumentMatchers.any(ServerWebExchange.class))).thenReturn(Mono.empty());
        var exchange = exchange(HttpMethod.POST, "/api/patients", token("PATIENT"));

        new JwtGatewayFilter(SECRET).filter(exchange, chain).block();

        assertEquals(null, exchange.getResponse().getStatusCode());
        verify(chain).filter(ArgumentMatchers.any(ServerWebExchange.class));
    }

    @Test
    void rejectsPractitionerCreatingPatientProfile() {
        var chain = mock(org.springframework.cloud.gateway.filter.GatewayFilterChain.class);
        var exchange = exchange(HttpMethod.POST, "/api/patients", token("PRACTITIONER"));

        new JwtGatewayFilter(SECRET).filter(exchange, chain).block();

        assertEquals(403, exchange.getResponse().getStatusCode().value());
        verifyNoInteractions(chain);
    }

    @Test
    void rejectsInvalidToken() {
        var chain = mock(org.springframework.cloud.gateway.filter.GatewayFilterChain.class);
        var exchange = exchange(HttpMethod.POST, "/api/appointments", "not-a-jwt");

        new JwtGatewayFilter(SECRET).filter(exchange, chain).block();

        assertEquals(401, exchange.getResponse().getStatusCode().value());
        verifyNoInteractions(chain);
    }

    @Test
    void rejectsExpiredToken() {
        var chain = mock(org.springframework.cloud.gateway.filter.GatewayFilterChain.class);
        var exchange = exchange(HttpMethod.GET, "/api/patients", expiredToken());

        new JwtGatewayFilter(SECRET).filter(exchange, chain).block();

        assertEquals(401, exchange.getResponse().getStatusCode().value());
        verifyNoInteractions(chain);
    }

    @Test
    void forwardsAuthorizationAndAuthenticatedClaims() {
        var chain = mock(org.springframework.cloud.gateway.filter.GatewayFilterChain.class);
        var exchange = exchange(HttpMethod.GET, "/api/patients", token("PATIENT"));

        when(chain.filter(ArgumentMatchers.any(ServerWebExchange.class)))
                .thenAnswer(invocation -> {
                    ServerWebExchange forwarded = invocation.getArgument(0);
                    assertEquals("Bearer " + exchange.getRequest().getHeaders().getFirst("Authorization").substring(7),
                            forwarded.getRequest().getHeaders().getFirst("Authorization"));
                    assertEquals("test-user",
                            forwarded.getRequest().getHeaders().getFirst("X-Authenticated-User"));
                    assertEquals("PATIENT",
                            forwarded.getRequest().getHeaders().getFirst("X-User-Role"));
                    return Mono.empty();
                });

        new JwtGatewayFilter(SECRET).filter(exchange, chain).block();

        verify(chain).filter(ArgumentMatchers.any(ServerWebExchange.class));
    }

    private ServerWebExchange exchange(HttpMethod method, String path, String token) {
        return MockServerWebExchange.from(MockServerHttpRequest
                .method(method, path)
                .header("Authorization", "Bearer " + token)
                .build());
    }

    private String token(String role) {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder().subject("test-user").claim("role", role).signWith(key).compact();
    }

    private String expiredToken() {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject("test-user")
                .claim("role", "PATIENT")
                .expiration(new Date(System.currentTimeMillis() - 1_000))
                .signWith(key)
                .compact();
    }
}
