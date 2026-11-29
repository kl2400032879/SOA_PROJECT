package com.telemedicine.medicalrecord.repository;

import com.telemedicine.medicalrecord.entity.MedicalRecordHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MedicalRecordHistoryRepository extends JpaRepository<MedicalRecordHistory, Long> {
    List<MedicalRecordHistory> findByRecordIdOrderByChangedAtDesc(Long recordId);
}
