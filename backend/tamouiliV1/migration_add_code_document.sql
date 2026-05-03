-- Migration script to add code_document column to type_document table
-- This provides clear identification for each document type
-- Run this script in your MySQL database

USE tamouili_db;

-- Add the new column
ALTER TABLE type_document 
ADD COLUMN code_document VARCHAR(50) NOT NULL UNIQUE AFTER nom_document;

-- Update existing records with proper document codes
UPDATE type_document SET code_document = 'CIN' WHERE id_type_doc = 1;
UPDATE type_document SET code_document = 'DEMANDE_FINANCEMENT' WHERE id_type_doc = 2;
UPDATE type_document SET code_document = 'ATTESTATION_TRAVAIL' WHERE id_type_doc = 3;
UPDATE type_document SET code_document = 'PV_NOMINATION' WHERE id_type_doc = 4;
UPDATE type_document SET code_document = 'REGISTRE_COMMERCE' WHERE id_type_doc = 5;
UPDATE type_document SET code_document = 'ATTESTATION_SALAIRE' WHERE id_type_doc = 6;
UPDATE type_document SET code_document = 'FICHE_PAIE' WHERE id_type_doc = 7;
UPDATE type_document SET code_document = 'RELEVE_COMPTE' WHERE id_type_doc = 8;
UPDATE type_document SET code_document = 'HISTORIQUE_CNSS' WHERE id_type_doc = 9;
UPDATE type_document SET code_document = 'INFOS_EMPLOYEUR' WHERE id_type_doc = 10;
UPDATE type_document SET code_document = 'TABLEAU_AMORTISSEMENT' WHERE id_type_doc = 11;
UPDATE type_document SET code_document = 'EXTRAIT_COMPTE_BANQUE' WHERE id_type_doc = 12;
UPDATE type_document SET code_document = 'JUSTIFICATIF_PROPRIETE' WHERE id_type_doc = 13;
UPDATE type_document SET code_document = 'CONTRAT_LOCATION' WHERE id_type_doc = 14;
UPDATE type_document SET code_document = 'RELEVE_LOYER' WHERE id_type_doc = 15;
UPDATE type_document SET code_document = 'FACTURE_PROFORMA' WHERE id_type_doc = 16;
UPDATE type_document SET code_document = 'OFFRE_PRIX' WHERE id_type_doc = 17;
UPDATE type_document SET code_document = 'CARTE_GRISE' WHERE id_type_doc = 18;
UPDATE type_document SET code_document = 'EXPERTISE' WHERE id_type_doc = 19;

-- Verify the update
SELECT id_type_doc, nom_document, code_document, obligatoire 
FROM type_document 
ORDER BY id_type_doc;
