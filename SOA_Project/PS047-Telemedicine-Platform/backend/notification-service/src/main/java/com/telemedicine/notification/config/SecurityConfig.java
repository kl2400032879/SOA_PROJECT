package com.telemedicine.notification.config;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
@Configuration
public class SecurityConfig {
    @Bean SecurityFilterChain security(HttpSecurity http, JwtAuthenticationFilter jwt) throws Exception {
        return http.csrf(c -> c.disable()).cors(c -> {}).sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a.requestMatchers("/internal/**", "/error", "/actuator/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/notifications/**").hasAnyRole("PATIENT", "PRACTITIONER", "ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/notifications/**").hasAnyRole("PATIENT", "PRACTITIONER", "ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/notifications/**").hasAnyRole("PATIENT", "PRACTITIONER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/notifications/*/retry").hasAnyRole("PATIENT", "PRACTITIONER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/notifications/send-email").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/notifications").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .addFilterBefore(jwt, UsernamePasswordAuthenticationFilter.class).build();
    }
}
