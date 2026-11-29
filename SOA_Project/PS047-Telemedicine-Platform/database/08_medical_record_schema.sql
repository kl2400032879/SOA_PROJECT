USE telemedicine_medical_record_db;
CREATE TABLE IF NOT EXISTS medical_records (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  patient_id BIGINT NOT NULL,
  practitioner_id BIGINT NOT NULL,
  appointment_id BIGINT NOT NULL UNIQUE,
  diagnosis VARCHAR(2000) NOT NULL,
  symptoms TEXT NOT NULL,
  medical_history TEXT,
  treatment_plan TEXT NOT NULL,
  doctor_notes TEXT,
  prescription_reference BIGINT,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_medical_record_patient (patient_id),
  INDEX idx_medical_record_appointment (appointment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE IF NOT EXISTS medical_record_history (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  record_id BIGINT NOT NULL,
  changed_by VARCHAR(255) NOT NULL,
  diagnosis_snapshot VARCHAR(2000) NOT NULL,
  symptoms_snapshot TEXT NOT NULL,
  medical_history_snapshot TEXT,
  treatment_plan_snapshot TEXT NOT NULL,
  doctor_notes_snapshot TEXT,
  changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_record_history_record (record_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
