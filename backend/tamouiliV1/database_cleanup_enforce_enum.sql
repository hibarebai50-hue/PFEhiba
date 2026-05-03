-- Complete database cleanup and constraint enforcement
-- This script ensures database consistency with the 5 valid statuses

-- Step 1: Update invalid statuses to valid ones
UPDATE demande 
SET statut = 'REFUSEE' 
WHERE statut = 'ANNULEE';

UPDATE demande 
SET statut = 'EN_ATTENTE_DOCUMENTS' 
WHERE statut = 'COMPLEMENT_DEMANDE';

-- Step 2: Enforce ENUM constraint (MySQL syntax)
-- This will prevent any future invalid status values
ALTER TABLE demande 
MODIFY COLUMN statut ENUM(
  'BROUILLON',
  'EN_ANALYSE', 
  'EN_ATTENTE_DOCUMENTS',
  'ACCEPTEE',
  'REFUSEE'
) NOT NULL;

-- Step 3: Verify the changes
SELECT statut, COUNT(*) as count 
FROM demande 
GROUP BY statut
ORDER BY statut;

-- Step 4: Verify constraint exists
SHOW COLUMNS FROM demande LIKE 'statut';
