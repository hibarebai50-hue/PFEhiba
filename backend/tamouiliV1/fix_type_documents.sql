-- ============================================
-- Fix: Clean corrupted type_document records
-- ============================================

USE tamouili_db;

-- Step 1: Delete ALL existing type_document records (they have corrupted enum values)
DELETE FROM type_document;

-- Step 2: Reset auto-increment
ALTER TABLE type_document AUTO_INCREMENT = 1;

-- Step 3: Verify table is empty
SELECT COUNT(*) as record_count FROM type_document;

SELECT '✅ Table cleaned successfully! Now restart backend to repopulate with JPA.' AS status;
