package com.telemedicine.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class SeedUsers {
    @Bean
    CommandLineRunner seedUsersRunner(UserRepository users, PasswordEncoder encoder,
                                @Value("${auth.seed.patient.username}") String patientUsername,
                                @Value("${auth.seed.patient.password}") String patientPassword,
                                @Value("${auth.seed.patient.email:}") String patientEmail,
                                @Value("${auth.seed.practitioner.username}") String practitionerUsername,
                                @Value("${auth.seed.practitioner.password}") String practitionerPassword,
                                @Value("${auth.seed.practitioner.email:}") String practitionerEmail,
                                @Value("${auth.seed.admin.username}") String adminUsername,
                                @Value("${auth.seed.admin.password}") String adminPassword,
                                @Value("${auth.seed.admin.email:}") String adminEmail) {
        return args -> {
            seed(users, encoder, patientUsername, patientEmail, patientPassword, Role.PATIENT);
            seed(users, encoder, practitionerUsername, practitionerEmail, practitionerPassword, Role.PRACTITIONER);
            seed(users, encoder, adminUsername, adminEmail, adminPassword, Role.ADMIN);
        };
    }

    private void seed(UserRepository users, PasswordEncoder encoder, String username, String email, String password, Role role) {
        String accountEmail = email == null || email.isBlank()
                ? (username.contains("@") ? username : null) : email.trim().toLowerCase();
        User user = users.findByUsername(username).orElse(null);
        if (user == null) {
            users.save(new User(username, accountEmail, encoder.encode(password), role));
        } else if (user.getEmail() == null && accountEmail != null) {
            user.setEmail(accountEmail);
            users.save(user);
        }
    }
}
