
package com.telemedicine.notificationservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import java.net.InetAddress;

@Configuration
public class SecurityConfig {

    @Value("${notification.test-email.public-enabled:false}")
    private boolean publicTestEmailEnabled;

    @Bean
    SecurityFilterChain notificationSecurity(
            HttpSecurity http,
            JwtAuthenticationFilter jwt) throws Exception {

        return http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> {})
                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    auth
                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/info",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**"
                        ).permitAll();
                    auth.requestMatchers(HttpMethod.POST, "/api/notifications/internal/email").permitAll();

                    if (publicTestEmailEnabled) {
                        auth.requestMatchers(HttpMethod.POST, "/api/notifications/test-email")
                                .access((authentication, context) -> new AuthorizationDecision(
                                        isAdmin(authentication.get()) || isLoopback(context.getRequest().getRemoteAddr())));
                    } else {
                        auth.requestMatchers(HttpMethod.POST, "/api/notifications/test-email").hasRole("ADMIN");
                    }
                    auth.anyRequest().authenticated();
                })
                .addFilterBefore(
                        jwt,
                        UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    private boolean isAdmin(org.springframework.security.core.Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }

    private boolean isLoopback(String remoteAddress) {
        try { return InetAddress.getByName(remoteAddress).isLoopbackAddress(); }
        catch (Exception ignored) { return false; }
    }
}
