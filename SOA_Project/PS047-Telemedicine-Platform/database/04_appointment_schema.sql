-- ========================================================
-- PS047 - Multi-Vendor Telemedicine Platform
-- Appointment Schema: 04_appointment_schema.sql
-- Database: telemedicine_appointment_db
-- ========================================================

USE telemedicine_appointment_db;

CREATE TABLE IF NOT EXISTS appointments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    practitioner_id BIGINT NOT NULL,
    appointment_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    consultation_type VARCHAR(20) NOT NULL DEFAULT 'ONLINE', -- ONLINE, IN_PERSON
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',          -- PENDING, CONFIRMED, CANCELLED, COMPLETED, REJECTED
    reason VARCHAR(255),
    meeting_link VARCHAR(255),
    consultation_details TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_appt_patient (patient_id),
    INDEX idx_appt_practitioner (practitioner_id),
    INDEX idx_appt_date_status (appointment_date, status),
    CONSTRAINT uq_practitioner_booking UNIQUE (practitioner_id, appointment_date, start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
