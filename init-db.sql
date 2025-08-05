-- SmartTable Database Initialization Script

-- Create sample tables
INSERT INTO restaurant_tables (table_number, capacity, location, status, qr_code, created_at, updated_at) VALUES
('T01', 2, 'Window View', 'AVAILABLE', 'QR_T01_ABCD1234', NOW(), NOW()),
('T02', 2, 'Window View', 'AVAILABLE', 'QR_T02_EFGH5678', NOW(), NOW()),
('T03', 4, 'AC Room', 'AVAILABLE', 'QR_T03_IJKL9012', NOW(), NOW()),
('T04', 4, 'AC Room', 'AVAILABLE', 'QR_T04_MNOP3456', NOW(), NOW()),
('T05', 6, 'Patio', 'AVAILABLE', 'QR_T05_QRST7890', NOW(), NOW()),
('T06', 6, 'Patio', 'AVAILABLE', 'QR_T06_UVWX1234', NOW(), NOW()),
('T07', 4, 'Main Area', 'AVAILABLE', 'QR_T07_YZAB5678', NOW(), NOW()),
('T08', 2, 'Main Area', 'AVAILABLE', 'QR_T08_CDEF9012', NOW(), NOW()),
('T09', 8, 'Private Room', 'AVAILABLE', 'QR_T09_GHIJ3456', NOW(), NOW()),
('T10', 4, 'Bar Area', 'AVAILABLE', 'QR_T10_KLMN7890', NOW(), NOW())
ON CONFLICT (table_number) DO NOTHING;

-- Create sample users (passwords are bcrypt encoded for 'password123')
INSERT INTO users (username, email, password, first_name, last_name, role, active, created_at, updated_at) VALUES
('admin', 'admin@smarttable.com', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBaLIwz1.JJr4q', 'System', 'Administrator', 'ADMIN', true, NOW(), NOW()),
('waiter1', 'waiter1@smarttable.com', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBaLIwz1.JJr4q', 'John', 'Smith', 'WAITER', true, NOW(), NOW()),
('waiter2', 'waiter2@smarttable.com', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBaLIwz1.JJr4q', 'Sarah', 'Johnson', 'WAITER', true, NOW(), NOW()),
('cleaner1', 'cleaner1@smarttable.com', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBaLIwz1.JJr4q', 'Mike', 'Wilson', 'CLEANING_STAFF', true, NOW(), NOW()),
('cleaner2', 'cleaner2@smarttable.com', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBaLIwz1.JJr4q', 'Lisa', 'Brown', 'CLEANING_STAFF', true, NOW(), NOW())
ON CONFLICT (username) DO NOTHING;

-- Set phone numbers for staff
UPDATE users SET phone_number = '+1-555-0101' WHERE username = 'admin';
UPDATE users SET phone_number = '+1-555-0102' WHERE username = 'waiter1';
UPDATE users SET phone_number = '+1-555-0103' WHERE username = 'waiter2';
UPDATE users SET phone_number = '+1-555-0104' WHERE username = 'cleaner1';
UPDATE users SET phone_number = '+1-555-0105' WHERE username = 'cleaner2';