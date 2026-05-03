-- Employee Module Migration Script
-- This script adds all necessary tables and columns for the employee module

-- ========================================
-- 1. Add fields to existing tables
-- ========================================

-- Add fields to demande table
ALTER TABLE demande 
ADD COLUMN commentaire_interne TEXT,
ADD COLUMN date_traitement DATETIME,
ADD COLUMN employe_id BIGINT;

-- Add foreign key for employe in demande
ALTER TABLE demande
ADD CONSTRAINT fk_demande_employe 
FOREIGN KEY (employe_id) REFERENCES employe(id);

-- Add fields to employe table
ALTER TABLE employe
ADD COLUMN role VARCHAR(50) DEFAULT 'EMPLOYEE',
ADD COLUMN active BOOLEAN DEFAULT TRUE;

-- Add fields to notification table
ALTER TABLE notification
ADD COLUMN employe_id BIGINT;

-- Add foreign key for employe in notification
ALTER TABLE notification
ADD CONSTRAINT fk_notification_employe 
FOREIGN KEY (employe_id) REFERENCES employe(id);

-- Add field to echeancier table
ALTER TABLE echeancier
ADD COLUMN id_financement BIGINT;

-- Add foreign key for financement in echeancier
ALTER TABLE echeancier
ADD CONSTRAINT fk_echeancier_financement 
FOREIGN KEY (id_financement) REFERENCES financement(id_financement);

-- ========================================
-- 2. Create new tables
-- ========================================

-- Create financement table
CREATE TABLE IF NOT EXISTS financement (
    id_financement BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_demande BIGINT UNIQUE NOT NULL,
    montant DECIMAL(15,2) NOT NULL,
    duree INT NOT NULL,
    taux DECIMAL(5,2) NOT NULL,
    date_debut DATETIME NOT NULL,
    date_fin DATETIME NOT NULL,
    created_at DATETIME NOT NULL,
    CONSTRAINT fk_financement_demande 
        FOREIGN KEY (id_demande) REFERENCES demande(id_demande)
);

-- ========================================
-- 3. Add indexes for better performance
-- ========================================

CREATE INDEX idx_demande_statut ON demande(statut);
CREATE INDEX idx_demande_date_creation ON demande(date_creation);
CREATE INDEX idx_demande_employe ON demande(employe_id);
CREATE INDEX idx_notification_employe ON notification(employe_id);
CREATE INDEX idx_notification_lu ON notification(lu);
CREATE INDEX idx_financement_date_debut ON financement(date_debut);
CREATE INDEX idx_echeancier_financement ON echeancier(id_financement);
CREATE INDEX idx_echeancier_etat ON echeancier(etat_paiement);

-- ========================================
-- Migration Complete
-- ========================================
