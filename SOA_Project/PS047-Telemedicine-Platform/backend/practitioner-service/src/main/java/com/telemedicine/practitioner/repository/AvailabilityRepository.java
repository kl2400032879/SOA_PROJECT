package com.telemedicine.practitioner.repository;

import com.telemedicine.practitioner.entity.PractitionerAvailability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AvailabilityRepository extends JpaRepository<PractitionerAvailability, Long> {
    List<PractitionerAvailability> findByPractitionerId(Long practitionerId);
    List<PractitionerAvailability> findByPractitionerIdAndSlotStatus(Long practitionerId, String slotStatus);
    List<PractitionerAvailability> findByPractitionerIdAndAvailableDate(Long practitionerId, LocalDate availableDate);
    Optional<PractitionerAvailability> findByPractitionerIdAndAvailableDateAndStartTime(Long practitionerId, LocalDate date, LocalTime startTime);
    boolean existsByPractitionerIdAndAvailableDateAndStartTime(Long practitionerId, LocalDate date, LocalTime startTime);
}
