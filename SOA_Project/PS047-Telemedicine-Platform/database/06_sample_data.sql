-- ========================================================
-- PS047 - Multi-Vendor Telemedicine Platform
-- Sample Data Script: 06_sample_data.sql
-- ========================================================

-- 1. Insert Patients
USE telemedicine_patient_db;

INSERT INTO patients (id, full_name, email, phone, date_of_birth, gender, address, password_hash)
VALUES
(1, 'Gadamsetty Joshitha', 'joshi@telemed.com', '9876543210', '2004-05-15', 'Female', 'Hyderabad, Telangana, India', '$2a$10$wT0l0y8H0uXvH8wD1o5sCeXN8Qk4sX9H0jQ5O6yU5cW.K.G.O7u6q'),
(2, 'Potnuru Hyndavi', 'hyndavi@telemed.com', '9876543211', '2004-08-20', 'Female', 'Visakhapatnam, Andhra Pradesh, India', '$2a$10$wT0l0y8H0uXvH8wD1o5sCeXN8Qk4sX9H0jQ5O6yU5cW.K.G.O7u6q'),
(3, 'Cheedella Pallavi', 'pallavi@telemed.com', '9876543212', '2004-11-10', 'Female', 'Vijayawada, Andhra Pradesh, India', '$2a$10$wT0l0y8H0uXvH8wD1o5sCeXN8Qk4sX9H0jQ5O6yU5cW.K.G.O7u6q'),
(4, 'Rahul Sharma', 'rahul.sharma@example.com', '9876543213', '1995-03-25', 'Male', 'Bangalore, Karnataka, India', '$2a$10$wT0l0y8H0uXvH8wD1o5sCeXN8Qk4sX9H0jQ5O6yU5cW.K.G.O7u6q')
ON DUPLICATE KEY UPDATE full_name=VALUES(full_name);

-- 2. Insert Multi-Vendor Practitioners
USE telemedicine_practitioner_db;

INSERT INTO practitioners (id, full_name, email, phone, specialization, qualification, license_number, experience_years, consultation_fee, vendor_name, available, password_hash)
VALUES
(1, 'Dr. Arvind Swaminathan', 'arvind.apollo@telemed.com', '9123456780', 'Cardiology', 'MBBS, MD (Cardiology), DM', 'MED-AP-2015-8841', 12, 800.00, 'Apollo Telehealth', TRUE, '$2a$10$wT0l0y8H0uXvH8wD1o5sCeXN8Qk4sX9H0jQ5O6yU5cW.K.G.O7u6q'),
(2, 'Dr. Sunita Deshmukh', 'sunita.fortis@telemed.com', '9123456781', 'Dermatology', 'MBBS, DVD, MD (Dermatology)', 'MED-MH-2017-4321', 9, 650.00, 'Fortis Healthcare', TRUE, '$2a$10$wT0l0y8H0uXvH8wD1o5sCeXN8Qk4sX9H0jQ5O6yU5cW.K.G.O7u6q'),
(3, 'Dr. Rajesh Verma', 'rajesh.max@telemed.com', '9123456782', 'General Medicine', 'MBBS, MD (Internal Medicine)', 'MED-DL-2012-9902', 15, 500.00, 'Max Healthcare Network', TRUE, '$2a$10$wT0l0y8H0uXvH8wD1o5sCeXN8Qk4sX9H0jQ5O6yU5cW.K.G.O7u6q'),
(4, 'Dr. Priya Nambiar', 'priya.cloudnine@telemed.com', '9123456783', 'Pediatrics', 'MBBS, DCH, DNB (Pediatrics)', 'MED-KA-2018-1256', 7, 600.00, 'Cloudnine Clinics', TRUE, '$2a$10$wT0l0y8H0uXvH8wD1o5sCeXN8Qk4sX9H0jQ5O6yU5cW.K.G.O7u6q'),
(5, 'Dr. Vikramaditya Rao', 'vikram.care@telemed.com', '9123456784', 'Neurology', 'MBBS, MD, DM (Neurology)', 'MED-TS-2010-7714', 16, 1000.00, 'CARE Hospitals Virtual', TRUE, '$2a$10$wT0l0y8H0uXvH8wD1o5sCeXN8Qk4sX9H0jQ5O6yU5cW.K.G.O7u6q')
ON DUPLICATE KEY UPDATE full_name=VALUES(full_name);

-- 3. Insert Availability Slots
INSERT INTO practitioner_availability (id, practitioner_id, available_date, start_time, end_time, slot_status)
VALUES
(1, 1, '2026-10-01', '09:00:00', '09:30:00', 'BOOKED'),
(2, 1, '2026-10-01', '09:30:00', '10:00:00', 'AVAILABLE'),
(3, 1, '2026-10-01', '10:00:00', '10:30:00', 'AVAILABLE'),
(4, 2, '2026-10-01', '11:00:00', '11:30:00', 'AVAILABLE'),
(5, 2, '2026-10-01', '11:30:00', '12:00:00', 'AVAILABLE'),
(6, 3, '2026-10-01', '14:00:00', '14:30:00', 'BOOKED'),
(7, 3, '2026-10-01', '14:30:00', '15:00:00', 'AVAILABLE'),
(8, 4, '2026-10-02', '10:00:00', '10:30:00', 'AVAILABLE'),
(9, 5, '2026-10-02', '16:00:00', '16:30:00', 'AVAILABLE')
ON DUPLICATE KEY UPDATE slot_status=VALUES(slot_status);

-- 4. Insert Appointments
USE telemedicine_appointment_db;

INSERT INTO appointments (id, patient_id, practitioner_id, appointment_date, start_time, end_time, consultation_type, status, reason, meeting_link)
VALUES
(1, 1, 1, '2026-10-01', '09:00:00', '09:30:00', 'ONLINE', 'COMPLETED', 'Routine hypertension follow-up', 'https://meet.telemed.com/room-cardio-101'),
(2, 2, 3, '2026-10-01', '14:00:00', '14:30:00', 'ONLINE', 'CONFIRMED', 'Seasonal viral fever and throat irritation', 'https://meet.telemed.com/room-genmed-202'),
(3, 3, 2, '2026-10-02', '11:00:00', '11:30:00', 'IN_PERSON', 'PENDING', 'Skin rash and allergic consultation', NULL)
ON DUPLICATE KEY UPDATE status=VALUES(status);

-- 5. Insert Prescriptions
USE telemedicine_prescription_db;

INSERT INTO prescriptions (id, appointment_id, patient_id, practitioner_id, diagnosis, treatment_instructions, prescribed_at)
VALUES
(1, 1, 1, 1, 'Mild Essential Hypertension', 'Maintain low sodium diet, 30 minutes daily aerobic exercise, regular BP logging every morning.', '2026-10-01 09:35:00')
ON DUPLICATE KEY UPDATE diagnosis=VALUES(diagnosis);

INSERT INTO prescription_items (id, prescription_id, medication_name, dosage, frequency, duration, notes)
VALUES
(1, 1, 'Telmisartan', '40 mg', 'Once daily in the morning', '30 days', 'Take after breakfast with water'),
(2, 1, 'Amlodipine', '5 mg', 'Once daily in the evening', '30 days', 'Take before bedtime'),
(3, 1, 'Multivitamin B-Complex', '1 capsule', 'Once daily after lunch', '15 days', 'Nutritional supplement')
ON DUPLICATE KEY UPDATE medication_name=VALUES(medication_name);
