-- ============================================
-- Migration Script: Remove type_client concept
-- ============================================
-- Execute this script to clean up the database
-- ============================================

USE tamouili_db;

-- Step 1: Drop foreign key constraints
-- Check and drop foreign keys from type_document table
ALTER TABLE type_document DROP FOREIGN KEY IF EXISTS FKq8y9k0g1k4xq3z5v7m2n8p0r;
ALTER TABLE type_document DROP FOREIGN KEY IF EXISTS FK_type_document_type_client;

-- Check and drop foreign keys from client table
ALTER TABLE client DROP FOREIGN KEY IF EXISTS FKm5x7k2g9h6wq1z3v5n8m0p2r;
ALTER TABLE client DROP FOREIGN KEY IF EXISTS FK_client_type_client;

-- Step 2: Drop the columns
ALTER TABLE type_document DROP COLUMN IF EXISTS id_type_client;
ALTER TABLE client DROP COLUMN IF EXISTS id_type_client;

-- Step 3: Drop the type_client table
DROP TABLE IF EXISTS type_client;

-- Verify the changes
SHOW TABLES LIKE 'type_client';
DESCRIBE type_document;
DESCRIBE client;

-- Migration complete!
SELECT 'Migration completed successfully!' AS status;
