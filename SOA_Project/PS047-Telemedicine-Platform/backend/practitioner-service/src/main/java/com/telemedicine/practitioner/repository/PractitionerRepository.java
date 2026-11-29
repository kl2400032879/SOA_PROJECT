package com.telemedicine.practitioner.repository;

import com.telemedicine.practitioner.entity.Practitioner;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PractitionerRepository extends JpaRepository<Practitioner, Long> {
    Optional<Practitioner> findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsByEmailAndIdNot(String email, Long id);
    boolean existsByLicenseNumber(String licenseNumber);
    boolean existsByLicenseNumberAndIdNot(String licenseNumber, Long id);
    List<Practitioner> findBySpecializationIgnoreCase(String specialization);
    List<Practitioner> findByFullNameContainingIgnoreCase(String name);
    List<Practitioner> findByVendorNameIgnoreCase(String vendorName);
}
