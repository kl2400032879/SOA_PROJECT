package com.telemedicine.medicalrecord.repository;

import com.telemedicine.medicalrecord.entity.MedicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {
    List<MedicalRecord> findByPatientIdOrderByCreatedAtDesc(Long patientId);
    List<MedicalRecord> findByAppointmentIdOrderByCreatedAtDesc(Long appointmentId);
    List<MedicalRecord> findByPractitionerIdOrderByCreatedAtDesc(Long practitionerId);
    boolean existsByAppointmentId(Long appointmentId);
}
