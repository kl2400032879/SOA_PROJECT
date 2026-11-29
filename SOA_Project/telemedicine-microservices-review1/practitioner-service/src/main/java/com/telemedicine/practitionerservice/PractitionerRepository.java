package com.telemedicine.practitionerservice;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface PractitionerRepository extends JpaRepository<Practitioner,Long>{
 Optional<Practitioner> findByUserId(Long userId);
}
