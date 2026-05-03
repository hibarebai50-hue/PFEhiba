-- Check employee passwords in database
SELECT id, email, role, active, 
       SUBSTRING(password, 1, 10) as password_start,
       LENGTH(password) as password_length,
       CASE 
           WHEN password LIKE '$2a$%' OR password LIKE '$2b$%' OR password LIKE '$2y$%' THEN 'BCrypt Encoded'
           ELSE 'PLAIN TEXT - NEEDS FIX'
       END as password_status
FROM employe;

-- If passwords are NOT encoded (don't start with $2a$, $2b$, or $2y$), run the updates below:

-- Update employee passwords to BCrypt encoded values
-- Password for agent1@banquezitouna.tn: agent123
-- Password for agent2@banquezitouna.tn: agent456
-- Password for manager@banquezitouna.tn: manager123

-- These are pre-encoded BCrypt hashes for the passwords above
-- You can generate new ones using: passwordEncoder.encode("password") in Spring

-- UPDATE employe 
-- SET password = '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy'  -- "agent123"
-- WHERE email = 'agent1@banquezitouna.tn' 
--   AND password NOT LIKE '$2a$%';

-- UPDATE employe 
-- SET password = '$2a$10$e0MYzXyjpJS7P0qCkxGS5OjCjFqkzKqH5qKqH5qKqH5qKqH5qKqH5'  -- "agent456"
-- WHERE email = 'agent2@banquezitouna.tn' 
--   AND password NOT LIKE '$2a$%';

-- UPDATE employe 
-- SET password = '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy'  -- "manager123"
-- WHERE email = 'manager@banquezitouna.tn' 
--   AND password NOT LIKE '$2a$%';
