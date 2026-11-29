-- ========================================================
-- PS047 - Multi-Vendor Telemedicine Platform
-- Database Creation Script: 01_create_databases.sql
-- ========================================================

CREATE DATABASE IF NOT EXISTS telemedicine_patient_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS telemedicine_auth_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS telemedicine_practitioner_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS telemedicine_appointment_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS telemedicine_prescription_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS telemedicine_medical_record_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS telemedicine_notification_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

SELECT schema_name AS 'Database Created' 
FROM information_schema.schemata 
WHERE schema_name IN (
    'telemedicine_patient_db',
    'telemedicine_practitioner_db',
    'telemedicine_appointment_db',
    'telemedicine_prescription_db'
    ,'telemedicine_medical_record_db'
    ,'telemedicine_notification_db'
);
