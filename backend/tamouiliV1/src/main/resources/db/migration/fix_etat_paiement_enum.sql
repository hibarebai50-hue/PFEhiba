-- ============================================================
-- Migration EtatPaiement : PENDING/PAYE/RETARD → EN_ATTENTE/PAYEE/EN_RETARD
-- Ordre : élargir → migrer → restreindre
-- ============================================================

-- Étape 1 : élargir l'enum echeancier pour accepter les deux jeux de valeurs
ALTER TABLE echeancier
  MODIFY COLUMN etat_paiement ENUM('PENDING','PAYE','RETARD','EN_ATTENTE','EN_ATTENTE_VERIFICATION','PAYEE','EN_RETARD') NOT NULL;

-- Étape 2 : migrer les données echeancier
UPDATE echeancier SET etat_paiement = 'EN_ATTENTE' WHERE etat_paiement = 'PENDING';
UPDATE echeancier SET etat_paiement = 'PAYEE'       WHERE etat_paiement = 'PAYE';
UPDATE echeancier SET etat_paiement = 'EN_RETARD'   WHERE etat_paiement = 'RETARD';

-- Étape 3 : restreindre aux nouvelles valeurs uniquement
ALTER TABLE echeancier
  MODIFY COLUMN etat_paiement ENUM('EN_ATTENTE','EN_ATTENTE_VERIFICATION','PAYEE','EN_RETARD') NOT NULL;

-- Répéter pour la table paiement
ALTER TABLE paiement
  MODIFY COLUMN statut_paiement ENUM('PENDING','PAYE','RETARD','EN_ATTENTE','EN_ATTENTE_VERIFICATION','PAYEE','EN_RETARD') NOT NULL;

UPDATE paiement SET statut_paiement = 'EN_ATTENTE' WHERE statut_paiement = 'PENDING';
UPDATE paiement SET statut_paiement = 'PAYEE'       WHERE statut_paiement = 'PAYE';
UPDATE paiement SET statut_paiement = 'EN_RETARD'   WHERE statut_paiement = 'RETARD';

ALTER TABLE paiement
  MODIFY COLUMN statut_paiement ENUM('EN_ATTENTE','EN_ATTENTE_VERIFICATION','PAYEE','EN_RETARD') NOT NULL;

-- Ajout du champ recu_path sur paiement
ALTER TABLE paiement ADD COLUMN IF NOT EXISTS recu_path VARCHAR(500) NULL;
