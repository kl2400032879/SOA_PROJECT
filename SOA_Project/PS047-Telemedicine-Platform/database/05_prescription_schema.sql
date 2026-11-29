-- ========================================================
-- PS047 - Multi-Vendor Telemedicine Platform
-- Prescription Schema: 05_prescription_schema.sql
-- Database: telemedicine_prescription_db
-- ========================================================

USE telemedicine_prescription_db;

CREATE TABLE IF NOT EXISTS prescriptions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    appointment_id BIGINT NOT NULL UNIQUE,
    patient_id BIGINT NOT NULL,
    practitioner_id BIGINT NOT NULL,
    diagnosis TEXT NOT NULL,
    treatment_instructions TEXT NOT NULL,
    prescribed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_presc_patient (patient_id),
    INDEX idx_presc_practitioner (practitioner_id),
    INDEX idx_presc_appointment (appointment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS prescription_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    prescription_id BIGINT NOT NULL,
    medication_name VARCHAR(100) NOT NULL,
    dosage VARCHAR(50) NOT NULL,
    frequency VARCHAR(50) NOT NULL,
    duration VARCHAR(50) NOT NULL,
    notes VARCHAR(255),
    CONSTRAINT fk_prescription_item FOREIGN KEY (prescription_id) REFERENCES prescriptions (id) ON DELETE CASCADE,
    INDEX idx_item_prescription (prescription_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
