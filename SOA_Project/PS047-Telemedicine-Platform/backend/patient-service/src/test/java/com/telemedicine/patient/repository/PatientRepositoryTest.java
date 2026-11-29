package com.telemedicine.patient.repository;

import com.telemedicine.patient.entity.Patient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect")
class PatientRepositoryTest {

    @Autowired
    private PatientRepository patientRepository;

    @Test
    void testSaveAndFindByEmail() {
        Patient patient = Patient.builder()
                .fullName("Test Patient")
                .email("test.unique." + System.currentTimeMillis() + "@telemed.com")
                .phone("1122334455")
                .dateOfBirth(LocalDate.of(2000, 1, 1))
                .gender("Male")
                .address("Test City")
                .build();

        Patient saved = patientRepository.save(patient);
        assertNotNull(saved.getId());

        Optional<Patient> found = patientRepository.findByEmail(patient.getEmail());
        assertTrue(found.isPresent());
        assertEquals("Test Patient", found.get().getFullName());
    }

    @Test
    void testExistsByEmail() {
        String uniqueEmail = "check.exists." + System.currentTimeMillis() + "@telemed.com";
        assertFalse(patientRepository.existsByEmail(uniqueEmail));

        Patient patient = Patient.builder()
                .fullName("Check Patient")
                .email(uniqueEmail)
                .phone("9988776655")
                .build();
        patientRepository.save(patient);

        assertTrue(patientRepository.existsByEmail(uniqueEmail));
    }
}
