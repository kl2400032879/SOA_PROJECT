package com.telemedicine.medicalrecord.config;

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
                .authorizeHttpRequests(a -> a.requestMatchers("/error", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/actuator/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/medical-records/**").hasAnyRole("PATIENT", "PRACTITIONER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/medical-records").hasAnyRole("PRACTITIONER", "ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/medical-records/**").hasAnyRole("PRACTITIONER", "ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/medical-records/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .addFilterBefore(jwt, UsernamePasswordAuthenticationFilter.class).build();
    }
}
