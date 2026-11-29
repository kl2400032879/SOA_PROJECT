package com.telemedicine.practitioner.repository;

import com.telemedicine.practitioner.entity.Practitioner;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class PractitionerRepositoryTest {

    @Autowired
    private PractitionerRepository practitionerRepository;

    @Test
    void testSaveAndFindByEmail() {
        String uniqueSuffix = String.valueOf(System.currentTimeMillis());
        Practitioner practitioner = Practitioner.builder()
                .fullName("Dr. Test Doctor")
                .email("doctor." + uniqueSuffix + "@telemed.com")
                .phone("9887766554")
                .specialization("Pediatrics")
                .qualification("MBBS, DCH")
                .licenseNumber("LIC-" + uniqueSuffix)
                .experienceYears(8)
                .consultationFee(BigDecimal.valueOf(500.00))
                .vendorName("Max Healthcare")
                .available(true)
                .build();

        Practitioner saved = practitionerRepository.save(practitioner);
        assertNotNull(saved.getId());

        Optional<Practitioner> found = practitionerRepository.findByEmail(practitioner.getEmail());
        assertTrue(found.isPresent());
        assertEquals("Pediatrics", found.get().getSpecialization());
    }

    @Test
    void testFindBySpecialization() {
        String uniqueSuffix = String.valueOf(System.currentTimeMillis());
        Practitioner practitioner = Practitioner.builder()
                .fullName("Dr. Special Doctor")
                .email("special." + uniqueSuffix + "@telemed.com")
                .phone("9887766555")
                .specialization("Neurology")
                .qualification("MBBS, DM")
                .licenseNumber("LIC-NEURO-" + uniqueSuffix)
                .experienceYears(15)
                .consultationFee(BigDecimal.valueOf(1000.00))
                .vendorName("Apollo")
                .available(true)
                .build();

        practitionerRepository.save(practitioner);

        List<Practitioner> list = practitionerRepository.findBySpecializationIgnoreCase("Neurology");
        assertFalse(list.isEmpty());
    }
}
