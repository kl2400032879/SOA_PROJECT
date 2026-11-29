package com.telemedicine.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import jakarta.annotation.Nonnull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Set;

@Component
public class JwtGatewayFilter implements GlobalFilter, Ordered {
    private static final Set<String> VALID_ROLES = Set.of("PATIENT", "PRACTITIONER", "ADMIN");
    private final String secret;

    public JwtGatewayFilter(@Value("${jwt.secret}") String secret) {
        this.secret = secret;
    }

    @Override
    public int getOrder() {
        return -1;
    }

    @Override
    public Mono<Void> filter(@Nonnull ServerWebExchange exchange, @Nonnull GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        if (exchange.getRequest().getMethod() == HttpMethod.OPTIONS
                || path.startsWith("/actuator")
                || path.equals("/auth/token")
                || path.equals("/auth/login")
                || path.equals("/auth/register")
                || path.equals("/api/auth/login")
                || path.equals("/api/auth/register")) {
            return chain.filter(exchange);
        }

        String authorization = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return reject(exchange, HttpStatus.UNAUTHORIZED);
        }

        try {
            Claims claims = Jwts.parser()
                    .verifyWith(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"))
                    .build()
                    .parseSignedClaims(authorization.substring(7))
                    .getPayload();
            String role = claims.get("role", String.class);
            if (claims.getSubject() == null || claims.getSubject().isBlank()
                    || !VALID_ROLES.contains(role)
                    || !isAllowed(exchange.getRequest().getMethod(), path, role)) {
                return reject(exchange, HttpStatus.FORBIDDEN);
            }

            ServerHttpRequest request = exchange.getRequest().mutate()
                    .header("X-Authenticated-User", claims.getSubject())
                    .header("X-User-Role", role)
                    .build();
            return chain.filter(exchange.mutate().request(request).build());
        } catch (JwtException | IllegalArgumentException exception) {
            return reject(exchange, HttpStatus.UNAUTHORIZED);
        }
    }

    private boolean isAllowed(HttpMethod method, String path, String role) {
        if ("ADMIN".equals(role)) {
            return true;
        }
        if (path.startsWith("/api/patients")) {
            return method == HttpMethod.GET || ("PATIENT".equals(role) && method == HttpMethod.POST);
        }
        if (path.startsWith("/api/practitioners")) {
            return method == HttpMethod.GET || ("PRACTITIONER".equals(role)
                    && (method == HttpMethod.POST || method == HttpMethod.PUT));
        }
        if (path.startsWith("/api/appointments")) {
            return method == HttpMethod.GET || ("PATIENT".equals(role) && method == HttpMethod.POST)
                    || (method == HttpMethod.PUT && ("PRACTITIONER".equals(role)
                    || ("PATIENT".equals(role) && path.matches("/api/appointments/\\d+/(reschedule|cancel)"))));
        }
        if (path.startsWith("/api/prescriptions")) {
            return method == HttpMethod.GET || ("PRACTITIONER".equals(role)
                    && (method == HttpMethod.POST || method == HttpMethod.PUT));
        }
        if (path.startsWith("/api/medical-records")) {
            return method == HttpMethod.GET || ("PRACTITIONER".equals(role)
                    && (method == HttpMethod.POST || method == HttpMethod.PUT))
                    || ("ADMIN".equals(role) && method == HttpMethod.DELETE);
        }
        if (path.startsWith("/api/notifications")) {
            return method == HttpMethod.GET || method == HttpMethod.PUT || method == HttpMethod.DELETE
                    || ("ADMIN".equals(role) && method == HttpMethod.POST);
        }
        return false;
    }

    private Mono<Void> reject(ServerWebExchange exchange, HttpStatus status) {
        exchange.getResponse().setStatusCode(status);
        return exchange.getResponse().setComplete();
    }
}
