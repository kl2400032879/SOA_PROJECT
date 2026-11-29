package com.telemedicine.medicalrecord.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "medical_records", uniqueConstraints = @UniqueConstraint(name = "uq_medical_record_appointment", columnNames = "appointment_id"), indexes = {
        @Index(name = "idx_medical_record_patient", columnList = "patient_id"),
        @Index(name = "idx_medical_record_appointment", columnList = "appointment_id")
})
public class MedicalRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "patient_id", nullable = false) private Long patientId;
    @Column(name = "practitioner_id", nullable = false) private Long practitionerId;
    @Column(name = "appointment_id", nullable = false) private Long appointmentId;
    @Column(nullable = false, length = 2000) private String diagnosis;
    @Column(nullable = false, columnDefinition = "TEXT") private String symptoms;
    @Column(name = "medical_history", columnDefinition = "TEXT") private String medicalHistory;
    @Column(name = "treatment_plan", nullable = false, columnDefinition = "TEXT") private String treatmentPlan;
    @Column(name = "doctor_notes", columnDefinition = "TEXT") private String doctorNotes;
    @Column(name = "prescription_reference") private Long prescriptionReference;
    @Column(name = "created_at", nullable = false, updatable = false) private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false) private LocalDateTime updatedAt;

    @PrePersist void onCreate() { createdAt = updatedAt = LocalDateTime.now(); }
    @PreUpdate void onUpdate() { updatedAt = LocalDateTime.now(); }
    public Long getId() { return id; } public Long getPatientId() { return patientId; }
    public Long getPractitionerId() { return practitionerId; } public Long getAppointmentId() { return appointmentId; }
    public String getDiagnosis() { return diagnosis; } public String getSymptoms() { return symptoms; }
    public String getMedicalHistory() { return medicalHistory; } public String getTreatmentPlan() { return treatmentPlan; }
    public String getDoctorNotes() { return doctorNotes; } public Long getPrescriptionReference() { return prescriptionReference; }
    public LocalDateTime getCreatedAt() { return createdAt; } public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setPatientId(Long v) { patientId = v; } public void setPractitionerId(Long v) { practitionerId = v; }
    public void setAppointmentId(Long v) { appointmentId = v; } public void setDiagnosis(String v) { diagnosis = v; }
    public void setSymptoms(String v) { symptoms = v; } public void setMedicalHistory(String v) { medicalHistory = v; }
    public void setTreatmentPlan(String v) { treatmentPlan = v; } public void setDoctorNotes(String v) { doctorNotes = v; }
    public void setPrescriptionReference(Long v) { prescriptionReference = v; }
}
