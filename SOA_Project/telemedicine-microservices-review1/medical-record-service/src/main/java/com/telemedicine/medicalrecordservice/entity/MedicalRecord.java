package com.telemedicine.medicalrecordservice.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "medical_records", indexes = {
        @Index(name = "idx_medical_records_patient_created", columnList = "patient_id,created_at"),
        @Index(name = "idx_medical_records_appointment", columnList = "appointment_id")
})
public class MedicalRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "patient_id", nullable = false)
    private Long patientId;
    @Column(name = "patient_email", nullable = false, length = 254)
    private String patientEmail;
    @Column(name = "practitioner_id", nullable = false)
    private Long practitionerId;
    @Column(name = "appointment_id", nullable = false, unique = true)
    private Long appointmentId;
    @Column(nullable = false, length = 2000)
    private String diagnosis;
    @Column(columnDefinition = "TEXT")
    private String symptoms;
    @Column(columnDefinition = "TEXT")
    private String prescription;
    @Column(name = "treatment_plan", columnDefinition = "TEXT")
    private String treatmentPlan;
    @Column(columnDefinition = "TEXT")
    private String notes;
    @ElementCollection
    @CollectionTable(name = "medical_record_lab_reports", joinColumns = @JoinColumn(name = "medical_record_id"))
    @Column(name = "reference", nullable = false, length = 2048)
    private List<String> laboratoryReportReferences = new ArrayList<>();
    @ElementCollection
    @CollectionTable(name = "medical_record_documents", joinColumns = @JoinColumn(name = "medical_record_id"))
    @Column(name = "reference", nullable = false, length = 2048)
    private List<String> documentReferences = new ArrayList<>();
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist void onCreate() { createdAt = updatedAt = LocalDateTime.now(); }
    @PreUpdate void onUpdate() { updatedAt = LocalDateTime.now(); }
    public Long getId() { return id; }
    public Long getPatientId() { return patientId; }
    public void setPatientId(Long value) { patientId = value; }
    public String getPatientEmail() { return patientEmail; }
    public void setPatientEmail(String value) { patientEmail = value; }
    public Long getPractitionerId() { return practitionerId; }
    public void setPractitionerId(Long value) { practitionerId = value; }
    public Long getAppointmentId() { return appointmentId; }
    public void setAppointmentId(Long value) { appointmentId = value; }
    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String value) { diagnosis = value; }
    public String getSymptoms() { return symptoms; }
    public void setSymptoms(String value) { symptoms = value; }
    public String getPrescription() { return prescription; }
    public void setPrescription(String value) { prescription = value; }
    public String getTreatmentPlan() { return treatmentPlan; }
    public void setTreatmentPlan(String value) { treatmentPlan = value; }
    public String getNotes() { return notes; }
    public void setNotes(String value) { notes = value; }
    public List<String> getLaboratoryReportReferences() { return laboratoryReportReferences; }
    public void setLaboratoryReportReferences(List<String> value) { laboratoryReportReferences = value == null ? new ArrayList<>() : new ArrayList<>(value); }
    public List<String> getDocumentReferences() { return documentReferences; }
    public void setDocumentReferences(List<String> value) { documentReferences = value == null ? new ArrayList<>() : new ArrayList<>(value); }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
