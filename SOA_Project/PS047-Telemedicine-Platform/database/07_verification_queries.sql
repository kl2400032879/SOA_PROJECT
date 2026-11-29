-- ========================================================
-- PS047 - Multi-Vendor Telemedicine Platform
-- Database Verification Queries: 07_verification_queries.sql
-- ========================================================

-- Verify Patient Service Database
USE telemedicine_patient_db;
SELECT 'PATIENTS COUNT' AS Metric, COUNT(*) AS Total FROM patients;
SELECT id, full_name, email, phone, date_of_birth, gender FROM patients;

-- Verify Practitioner Service Database
USE telemedicine_practitioner_db;
SELECT 'PRACTITIONERS COUNT' AS Metric, COUNT(*) AS Total FROM practitioners;
SELECT id, full_name, specialization, vendor_name, consultation_fee, available FROM practitioners;
SELECT 'AVAILABILITY SLOTS COUNT' AS Metric, COUNT(*) AS Total FROM practitioner_availability;
SELECT id, practitioner_id, available_date, start_time, end_time, slot_status FROM practitioner_availability;

-- Verify Appointment Service Database
USE telemedicine_appointment_db;
SELECT 'APPOINTMENTS COUNT' AS Metric, COUNT(*) AS Total FROM appointments;
SELECT id, patient_id, practitioner_id, appointment_date, start_time, status, consultation_type FROM appointments;

-- Verify Prescription Service Database
USE telemedicine_prescription_db;
SELECT 'PRESCRIPTIONS COUNT' AS Metric, COUNT(*) AS Total FROM prescriptions;
SELECT id, appointment_id, patient_id, practitioner_id, diagnosis, prescribed_at FROM prescriptions;
SELECT 'PRESCRIPTION ITEMS COUNT' AS Metric, COUNT(*) AS Total FROM prescription_items;
SELECT id, prescription_id, medication_name, dosage, frequency, duration FROM prescription_items;
