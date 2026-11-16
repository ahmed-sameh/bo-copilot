-- Roles changed from EMPLOYEE/SUPERVISOR to MAKER/CHECKER/SUPERVISOR.
-- Existing EMPLOYEE users become MAKER (the lowest role).
ALTER TABLE users DROP CONSTRAINT IF EXISTS users_role_check;

UPDATE users SET role = 'MAKER' WHERE role = 'EMPLOYEE';

ALTER TABLE users
    ADD CONSTRAINT users_role_check CHECK (role IN ('MAKER', 'CHECKER', 'SUPERVISOR'));

-- Usernames are case-insensitive: the app stores them trimmed and lowercased.
-- Fails if two existing users differ only by case; fix those rows by hand first.
UPDATE users SET username = lower(trim(username));

ALTER TABLE users
    ADD CONSTRAINT users_username_lowercase CHECK (username = lower(username));
