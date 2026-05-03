-- Check accepted demandes and their montantFinance values
USE tamouili_db;

SELECT 
    id_demande,
    statut,
    prix_vehicule,
    apport,
    montant_finance,
    date_creation
FROM demande
WHERE statut = 'ACCEPTEE';

-- Show what the calculation should be
SELECT 
    id_demande,
    prix_vehicule,
    apport,
    (prix_vehicule - IFNULL(apport, 0)) as calculated_montant_finance,
    montant_finance as current_montant_finance,
    CASE 
        WHEN montant_finance IS NULL THEN 'NEEDS UPDATE'
        WHEN montant_finance = (prix_vehicule - IFNULL(apport, 0)) THEN 'CORRECT'
        ELSE 'MISMATCH'
    END as status
FROM demande
WHERE statut = 'ACCEPTEE';
