package com.telemedicine.medicalrecord.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "medical_record_history", indexes = @Index(name = "idx_record_history_record", columnList = "record_id"))
public class MedicalRecordHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "record_id", nullable = false) private Long recordId;
    @Column(name = "changed_by", nullable = false) private String changedBy;
    @Column(name = "diagnosis_snapshot", nullable = false, length = 2000) private String diagnosis;
    @Column(name = "symptoms_snapshot", nullable = false, columnDefinition = "TEXT") private String symptoms;
    @Column(name = "medical_history_snapshot", columnDefinition = "TEXT") private String medicalHistory;
    @Column(name = "treatment_plan_snapshot", nullable = false, columnDefinition = "TEXT") private String treatmentPlan;
    @Column(name = "doctor_notes_snapshot", columnDefinition = "TEXT") private String doctorNotes;
    @Column(name = "changed_at", nullable = false) private LocalDateTime changedAt;
    protected MedicalRecordHistory() { }
    public MedicalRecordHistory(Long recordId, String changedBy, String diagnosis, String symptoms,
            String medicalHistory, String treatmentPlan, String doctorNotes) {
        this.recordId = recordId; this.changedBy = changedBy; this.diagnosis = diagnosis;
        this.symptoms = symptoms; this.medicalHistory = medicalHistory; this.treatmentPlan = treatmentPlan;
        this.doctorNotes = doctorNotes; this.changedAt = LocalDateTime.now();
    }
    public Long getId() { return id; } public Long getRecordId() { return recordId; }
    public String getChangedBy() { return changedBy; } public String getDiagnosis() { return diagnosis; }
    public String getSymptoms() { return symptoms; } public String getMedicalHistory() { return medicalHistory; }
    public String getTreatmentPlan() { return treatmentPlan; } public String getDoctorNotes() { return doctorNotes; }
    public LocalDateTime getChangedAt() { return changedAt; }
}
