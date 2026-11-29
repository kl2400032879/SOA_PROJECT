package com.telemedicine.medicalrecordservice.repository;

import com.telemedicine.medicalrecordservice.entity.MedicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {
    List<MedicalRecord> findByPatientIdOrderByCreatedAtDesc(Long patientId);
    List<MedicalRecord> findByPractitionerIdOrderByCreatedAtDesc(Long practitionerId);
    List<MedicalRecord> findByPatientIdAndPractitionerIdOrderByCreatedAtDesc(Long patientId, Long practitionerId);
    List<MedicalRecord> findByPatientIdAndPatientEmailIgnoreCaseOrderByCreatedAtDesc(Long patientId, String patientEmail);
    Optional<MedicalRecord> findByAppointmentId(Long appointmentId);
}
