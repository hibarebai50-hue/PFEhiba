-- SQL Script to populate type_document table
-- Run this script in your MySQL database

USE tamouili_db;

-- Insert TypeDocument records (IDs 1-19)
-- Note: You need to adjust id_type_client based on your actual TypeClient records
-- For now, we'll use id_type_client = 1 (assuming it exists)

INSERT INTO type_document (id_type_doc, id_type_client, categorie, nom_document, code_document, validite_mois, obligatoire, remarque)
VALUES
-- Dossier Administratif (IDs 1-5)
(1, 1, 'ADMINISTRATIF', 'Copie CIN', 'CIN', NULL, TRUE, NULL),
(2, 1, 'ADMINISTRATIF', 'Demande de financement signée', 'DEMANDE_FINANCEMENT', NULL, TRUE, NULL),
(3, 1, 'ADMINISTRATIF', 'Attestation de travail (3 mois)', 'ATTESTATION_TRAVAIL', 3, TRUE, NULL),
(4, 1, 'ADMINISTRATIF', 'PV nomination (si gérant)', 'PV_NOMINATION', NULL, FALSE, NULL),
(5, 1, 'ADMINISTRATIF', 'Registre de commerce', 'REGISTRE_COMMERCE', NULL, FALSE, NULL),

-- Dossier Financier (IDs 6-12)
(6, 1, 'FINANCIER', 'Attestation salaire', 'ATTESTATION_SALAIRE', 3, TRUE, NULL),
(7, 1, 'FINANCIER', '3 fiches de paie', 'FICHE_PAIE', 3, TRUE, NULL),
(8, 1, 'FINANCIER', 'Relevé compte (3 mois)', 'RELEVE_COMPTE', 3, TRUE, NULL),
(9, 1, 'FINANCIER', 'Historique CNSS', 'HISTORIQUE_CNSS', NULL, TRUE, NULL),
(10, 1, 'FINANCIER', 'Infos employeur', 'INFOS_EMPLOYEUR', NULL, FALSE, NULL),
(11, 1, 'FINANCIER', 'Tableau amortissement (si endetté)', 'TABLEAU_AMORTISSEMENT', NULL, FALSE, NULL),
(12, 1, 'FINANCIER', 'Extrait compte banque', 'EXTRAIT_COMPTE_BANQUE', 3, FALSE, NULL),

-- Revenus supplémentaires (IDs 13-15)
(13, 1, 'REVENU_SUPPLEMENTAIRE', 'Justificatif propriété', 'JUSTIFICATIF_PROPRIETE', NULL, FALSE, NULL),
(14, 1, 'REVENU_SUPPLEMENTAIRE', 'Contrat location', 'CONTRAT_LOCATION', NULL, FALSE, NULL),
(15, 1, 'REVENU_SUPPLEMENTAIRE', 'Relevé confirmant loyer', 'RELEVE_LOYER', 3, FALSE, NULL),

-- Véhicule neuf (ID 16)
(16, 1, 'VEHICULE', 'Facture pro-forma', 'FACTURE_PROFORMA', NULL, TRUE, NULL),

-- Véhicule occasion (IDs 17-19)
(17, 1, 'VEHICULE', 'Offre de prix', 'OFFRE_PRIX', NULL, TRUE, NULL),
(18, 1, 'VEHICULE', 'Carte grise', 'CARTE_GRISE', NULL, TRUE, NULL),
(19, 1, 'VEHICULE', 'Expertise', 'EXPERTISE', NULL, TRUE, NULL)

ON DUPLICATE KEY UPDATE nom_document = VALUES(nom_document);

-- Verify the insert
SELECT id_type_doc, nom_document, obligatoire FROM type_document ORDER BY id_type_doc;
