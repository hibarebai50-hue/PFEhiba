-- =====================================================
-- Fix: Ajouter les nouvelles valeurs à l'ENUM statut
-- de la table demande
-- Nécessaire car ddl-auto=update ne modifie pas les ENUMs
-- =====================================================

ALTER TABLE demande 
MODIFY COLUMN statut ENUM(
    'BROUILLON',
    'EN_ANALYSE',
    'EN_ATTENTE_DOCUMENTS',
    'ACCEPTEE',
    'REFUSEE',
    'CLIENT_CONFIRME',
    'ANNULEE_PAR_CLIENT'
) NOT NULL;

-- Vérification
SELECT COLUMN_TYPE 
FROM INFORMATION_SCHEMA.COLUMNS 
WHERE TABLE_SCHEMA = 'tamouili_db' 
  AND TABLE_NAME = 'demande' 
  AND COLUMN_NAME = 'statut';
