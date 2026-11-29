-- ========================================================
-- PS047 - Multi-Vendor Telemedicine Platform
-- Practitioner Schema: 03_practitioner_schema.sql
-- Database: telemedicine_practitioner_db
-- ========================================================

USE telemedicine_practitioner_db;

CREATE TABLE IF NOT EXISTS practitioners (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL,
    specialization VARCHAR(100) NOT NULL,
    qualification VARCHAR(100) NOT NULL,
    license_number VARCHAR(50) NOT NULL UNIQUE,
    experience_years INT NOT NULL,
    consultation_fee DECIMAL(10, 2) NOT NULL DEFAULT 500.00,
    vendor_name VARCHAR(100) NOT NULL,
    available BOOLEAN NOT NULL DEFAULT TRUE,
    password_hash VARCHAR(255) DEFAULT '$2a$10$wT0l0y8H0uXvH8wD1o5sCeXN8Qk4sX9H0jQ5O6yU5cW.K.G.O7u6q',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_practitioner_email (email),
    INDEX idx_practitioner_specialization (specialization),
    INDEX idx_practitioner_vendor (vendor_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS practitioner_availability (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    practitioner_id BIGINT NOT NULL,
    available_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    slot_status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_practitioner_avail FOREIGN KEY (practitioner_id) REFERENCES practitioners (id) ON DELETE CASCADE,
    CONSTRAINT uq_practitioner_slot UNIQUE (practitioner_id, available_date, start_time),
    INDEX idx_avail_date_status (available_date, slot_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
