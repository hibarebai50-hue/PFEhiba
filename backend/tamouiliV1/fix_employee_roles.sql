-- =====================================================
-- SQL Migration Script: Email Domain & Role Fix
-- Date: 2026-04-23
-- Purpose: 
--   1. Update all employee emails from @banquezitouna.tn to @banquezitouna.com
--   2. Fix employee roles to remove duplicate ROLE_ prefix
-- =====================================================

-- Step 1: Update email domain from .tn to .com
UPDATE employe 
SET email = REPLACE(email, '@banquezitouna.tn', '@banquezitouna.com') 
WHERE email LIKE '%@banquezitouna.tn';

-- Step 2: Fix roles - remove ROLE_ prefix (CustomUserDetailsService adds it automatically)
UPDATE employe SET role = 'ADMIN' WHERE role = 'ROLE_ADMIN';
UPDATE employe SET role = 'EMPLOYEE' WHERE role = 'ROLE_EMPLOYEE';

-- Step 3: Verify the changes
SELECT id, email, role, nom, prenom, active FROM employe ORDER BY id;

-- Step 4: Check for any remaining .tn emails (should return 0)
SELECT COUNT(*) as remaining_tn_emails 
FROM employe 
WHERE email LIKE '%@banquezitouna.tn';

-- Step 5: Verify email uniqueness (should return no duplicates)
SELECT email, COUNT(*) as count 
FROM employe 
GROUP BY email 
HAVING COUNT(*) > 1;
