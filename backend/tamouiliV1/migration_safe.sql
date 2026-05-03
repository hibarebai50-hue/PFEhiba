-- ============================================
-- Migration Script: Remove type_client concept
-- SAFE VERSION - Finds constraint names automatically
-- ============================================
-- HOW TO EXECUTE:
-- Option 1: Copy and paste into phpMyAdmin SQL tab
-- Option 2: Open in MySQL Workbench and execute
-- Option 3: Use command: mysql -u root < migration_safe.sql
-- ============================================

USE tamouili_db;

-- Step 1: Generate and execute DROP statements for foreign keys
-- This dynamically finds the actual constraint names

-- For type_document table
SET @fk_type_doc = (
    SELECT CONSTRAINT_NAME 
    FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE 
    WHERE TABLE_SCHEMA = 'tamouili_db' 
    AND TABLE_NAME = 'type_document' 
    AND REFERENCED_TABLE_NAME = 'type_client'
    LIMIT 1
);

SET @sql_type_doc = IF(@fk_type_doc IS NOT NULL, 
    CONCAT('ALTER TABLE type_document DROP FOREIGN KEY ', @fk_type_doc), 
    'SELECT ''No foreign key found on type_document'' AS msg'
);

PREPARE stmt FROM @sql_type_doc;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- For client table
SET @fk_client = (
    SELECT CONSTRAINT_NAME 
    FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE 
    WHERE TABLE_SCHEMA = 'tamouili_db' 
    AND TABLE_NAME = 'client' 
    AND REFERENCED_TABLE_NAME = 'type_client'
    LIMIT 1
);

SET @sql_client = IF(@fk_client IS NOT NULL, 
    CONCAT('ALTER TABLE client DROP FOREIGN KEY ', @fk_client), 
    'SELECT ''No foreign key found on client'' AS msg'
);

PREPARE stmt FROM @sql_client;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Step 2: Drop the columns
ALTER TABLE type_document DROP COLUMN IF EXISTS id_type_client;
ALTER TABLE client DROP COLUMN IF EXISTS id_type_client;

-- Step 3: Drop the type_client table
DROP TABLE IF EXISTS type_client;

-- Step 4: Verify the changes
SELECT '=== Verification ===' AS status;
SELECT 'type_client table exists:' AS check_item, 
       (SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES 
        WHERE TABLE_SCHEMA = 'tamouili_db' AND TABLE_NAME = 'type_client') AS result;

SELECT 'type_document columns:' AS check_item;
SHOW COLUMNS FROM type_document;

SELECT 'client columns:' AS check_item;
SHOW COLUMNS FROM client;

-- Migration complete!
SELECT '✅ Migration completed successfully!' AS status;
