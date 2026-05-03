-- =====================================================
-- Fix: Rendre id_client nullable dans la table notification
-- Nécessaire pour les notifications destinées aux employés
-- (qui n'ont pas de id_client)
-- =====================================================

-- Étape 1 : Supprimer la contrainte NOT NULL sur id_client
ALTER TABLE notification MODIFY COLUMN id_client BIGINT NULL;

-- Étape 2 : Vérification
SELECT COLUMN_NAME, IS_NULLABLE, DATA_TYPE
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = 'tamouili_db'
  AND TABLE_NAME = 'notification'
  AND COLUMN_NAME IN ('id_client', 'employe_id');
