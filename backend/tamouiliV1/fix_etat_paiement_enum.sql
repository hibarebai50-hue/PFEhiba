-- =====================================================
-- Migration: EtatPaiement enum + recu_path column
-- Ordre obligatoire: élargir → migrer → restreindre
-- =====================================================

-- ÉTAPE 1 : Élargir l'enum pour accepter les nouvelles ET anciennes valeurs
ALTER TABLE echeancier
  MODIFY COLUMN etat_paiement ENUM(
    'PENDING','PAYE','RETARD',
    'EN_ATTENTE','EN_ATTENTE_VERIFICATION','PAYEE','EN_RETARD'
  ) NOT NULL;

ALTER TABLE paiement
  MODIFY COLUMN statut_paiement ENUM(
    'PENDING','PAYE','RETARD',
    'EN_ATTENTE','EN_ATTENTE_VERIFICATION','PAYEE','EN_RETARD'
  ) NOT NULL;

-- ÉTAPE 2 : Migrer les données existantes
UPDATE echeancier SET etat_paiement = 'EN_ATTENTE' WHERE etat_paiement = 'PENDING';
UPDATE echeancier SET etat_paiement = 'PAYEE'       WHERE etat_paiement = 'PAYE';
UPDATE echeancier SET etat_paiement = 'EN_RETARD'   WHERE etat_paiement = 'RETARD';

UPDATE paiement SET statut_paiement = 'EN_ATTENTE' WHERE statut_paiement = 'PENDING';
UPDATE paiement SET statut_paiement = 'PAYEE'       WHERE statut_paiement = 'PAYE';
UPDATE paiement SET statut_paiement = 'EN_RETARD'   WHERE statut_paiement = 'RETARD';

-- ÉTAPE 3 : Restreindre aux nouvelles valeurs uniquement
ALTER TABLE echeancier
  MODIFY COLUMN etat_paiement ENUM(
    'EN_ATTENTE','EN_ATTENTE_VERIFICATION','PAYEE','EN_RETARD'
  ) NOT NULL;

ALTER TABLE paiement
  MODIFY COLUMN statut_paiement ENUM(
    'EN_ATTENTE','EN_ATTENTE_VERIFICATION','PAYEE','EN_RETARD'
  ) NOT NULL;

-- ÉTAPE 4 : Ajouter la colonne recu_path sur paiement
ALTER TABLE paiement ADD COLUMN IF NOT EXISTS recu_path VARCHAR(500) NULL;

-- Vérification
SELECT 'echeancier' as table_name, COLUMN_TYPE
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'echeancier' AND COLUMN_NAME = 'etat_paiement'
UNION ALL
SELECT 'paiement', COLUMN_TYPE
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'paiement' AND COLUMN_NAME = 'statut_paiement';
