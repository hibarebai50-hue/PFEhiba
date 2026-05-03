-- ============================================
-- Complete Fix: Clean & prepare type_document table
-- ============================================

USE tamouili_db;

-- Step 1: Delete ALL existing records
DELETE FROM type_document;

-- Step 2: Reset auto-increment
ALTER TABLE type_document AUTO_INCREMENT = 1;

-- Step 3: Update ENUM column to match new Java enum
ALTER TABLE type_document 
MODIFY COLUMN categorie ENUM(
    'DOSSIER_ADMINISTRATIF',
    'DOSSIER_FINANCIER',
    'REVENUS_LOCATIFS',
    'VEHICULE_NEUF',
    'VEHICULE_OCCASION'
) NOT NULL;

-- Step 4: Verify
DESCRIBE type_document;
SELECT COUNT(*) as record_count FROM type_document;

SELECT '✅ Database ready! Restart backend to populate 19 document types.' AS status;
