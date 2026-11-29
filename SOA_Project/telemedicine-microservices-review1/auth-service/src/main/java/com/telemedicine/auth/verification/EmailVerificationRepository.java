package com.telemedicine.auth.verification;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailVerificationRepository extends JpaRepository<EmailVerification, Long> {
    Optional<EmailVerification> findTopByEmailIgnoreCaseAndPurposeAndConsumedFalseOrderByCreatedAtDesc(
            String email, EmailVerification.Purpose purpose);
    void deleteByEmailIgnoreCaseAndPurposeAndConsumedFalse(String email, EmailVerification.Purpose purpose);
}
