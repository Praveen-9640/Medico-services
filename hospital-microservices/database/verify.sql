-- ============================================================
-- Run in MySQL Workbench AFTER the services have started once.
-- (Databases + tables are created automatically by Hibernate;
--  you do NOT need to create them by hand.)
-- ============================================================
SHOW DATABASES LIKE 'hospital_%';

-- 1) auth-service ---------------------------------------------
USE hospital_auth_db;
SELECT id, name, email, role, LEFT(password, 20) AS password_hash_preview FROM users;
-- Passwords must look like  $2a$10$....  (BCrypt), never plain text.

-- 2) doctor-service -------------------------------------------
USE hospital_doctor_db;
SELECT * FROM doctors;

-- 3) patient-service (appointments) ---------------------------
USE hospital_patient_db;
SELECT id, name, doctor, hospital, appointment_date, appointment_time, status, booked_by FROM patient;

-- 4) pharmacy-service -----------------------------------------
USE hospital_pharmacy_db;
SELECT * FROM medicines;
SELECT * FROM medicines WHERE quantity <= 10;   -- low stock

-- OPTIONAL: if the old monolith DB (hospital_db) is no longer needed
-- DROP DATABASE hospital_db;
