-- Fix invalid statut values after removing ANNULEE and COMPLEMENT_DEMANDE from enum
-- This script updates all demandes with invalid status to valid values

-- Update ANNULEE to REFUSEE (annulation = refusal)
UPDATE demande 
SET statut = 'REFUSEE' 
WHERE statut = 'ANNULEE';

-- Update COMPLEMENT_DEMANDE to EN_ATTENTE_DOCUMENTS (similar meaning)
UPDATE demande 
SET statut = 'EN_ATTENTE_DOCUMENTS' 
WHERE statut = 'COMPLEMENT_DEMANDE';

-- Verify the changes
SELECT statut, COUNT(*) as count 
FROM demande 
GROUP BY statut;
