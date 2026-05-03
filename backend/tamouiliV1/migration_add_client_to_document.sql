-- ============================================
-- Migration: Add id_client to document table
-- ============================================

USE tamouili_db;

-- Step 1: Add id_client column (allow NULL temporarily for migration)
ALTER TABLE document 
ADD COLUMN id_client BIGINT NULL;

-- Step 2: Populate id_client from the associated demande
UPDATE document d
INNER JOIN demande dm ON d.id_demande = dm.id_demande
SET d.id_client = dm.id_client
WHERE d.id_client IS NULL;

-- Step 3: Make id_client NOT NULL now that it's populated
ALTER TABLE document 
MODIFY COLUMN id_client BIGINT NOT NULL;

-- Step 4: Add foreign key constraint
ALTER TABLE document
ADD CONSTRAINT fk_document_client 
FOREIGN KEY (id_client) REFERENCES client(id_client) 
ON DELETE CASCADE;

-- Step 5: Verify the changes
DESCRIBE document;

SELECT '✅ Migration complete: id_client added to document table' AS status;
