-- ========================================================
-- PS047 - Multi-Vendor Telemedicine Platform
-- Patient Schema: 02_patient_schema.sql
-- Database: telemedicine_patient_db
-- ========================================================

USE telemedicine_patient_db;

CREATE TABLE IF NOT EXISTS patients (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL,
    date_of_birth DATE,
    gender VARCHAR(20),
    address VARCHAR(255),
    password_hash VARCHAR(255) DEFAULT '$2a$10$wT0l0y8H0uXvH8wD1o5sCeXN8Qk4sX9H0jQ5O6yU5cW.K.G.O7u6q', -- Default bcrypt for testing
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_patient_email (email),
    INDEX idx_patient_phone (phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
