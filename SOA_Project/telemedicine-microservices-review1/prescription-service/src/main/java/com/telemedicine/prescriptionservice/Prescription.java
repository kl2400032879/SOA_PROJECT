package com.telemedicine.prescriptionservice;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "prescriptions")
public class Prescription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long consultationId;
    private Long patientId;
    private Long practitionerId;
    private String date;
    private String diagnosis;
    private String medicines;

    // Getters and Setters

    public Long getId() {
        return id;
    }

    public void setId(Long v) {
        id = v;
    }

    public Long getConsultationId() {
        return consultationId;
    }

    public void setConsultationId(Long v) {
        consultationId = v;
    }

    public Long getPatientId() {
        return patientId;
    }

    public void setPatientId(Long v) {
        patientId = v;
    }

    public Long getPractitionerId() {
        return practitionerId;
    }

    public void setPractitionerId(Long v) {
        practitionerId = v;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String v) {
        date = v;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public void setDiagnosis(String v) {
        diagnosis = v;
    }

    public String getMedicines() {
        return medicines;
    }

    public void setMedicines(String v) {
        medicines = v;
    }
}