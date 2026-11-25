-- Drafts are not submitted yet, so submitted_at must allow NULL.
-- Hibernate inserts an explicit NULL, which bypasses the column DEFAULT and violated NOT NULL.
ALTER TABLE service_requests ALTER COLUMN submitted_at DROP NOT NULL;
ALTER TABLE service_requests ALTER COLUMN submitted_at DROP DEFAULT;
