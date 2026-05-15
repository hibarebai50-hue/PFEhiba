-- ============================================================
-- Migration: Add profile fields to client table
-- Run ONCE against tamouili_db before restarting the backend.
-- All columns are nullable so existing rows are unaffected.
-- ============================================================

ALTER TABLE client
    ADD COLUMN IF NOT EXISTS cin               VARCHAR(8)  NULL UNIQUE,
    ADD COLUMN IF NOT EXISTS statut_professionnel VARCHAR(20) NULL,
    ADD COLUMN IF NOT EXISTS secteur_travail   VARCHAR(10) NULL;

-- Verify
DESCRIBE client;
