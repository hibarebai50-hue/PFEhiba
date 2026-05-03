-- Migration Script for Admin Module
-- Adds new columns to employe table for admin management

-- Add new columns
ALTER TABLE employe 
ADD COLUMN adresse VARCHAR(255),
ADD COLUMN telephone_fixe VARCHAR(20),
ADD COLUMN telephone_mobile VARCHAR(20),
ADD COLUMN date_naissance DATE;

-- Update existing employees to have proper role format
UPDATE employe SET role = 'ROLE_EMPLOYEE' WHERE role = 'EMPLOYEE' OR role IS NULL;
UPDATE employe SET role = 'ROLE_ADMIN' WHERE role = 'MANAGER';

-- Note: Admin user will be created by DataInitializer.java automatically
-- Password for admin: admin123 (BCrypt encoded)
