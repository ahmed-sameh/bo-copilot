-- Requests are now assigned to a CHECKER by round robin, so the creator moves to its own column.
-- assignee = the CHECKER who reviews the request (NULL while no checker could be assigned).
ALTER TABLE service_requests
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(100)
        CONSTRAINT chk_service_requests_created_by_lowercase CHECK (created_by = lower(created_by));

-- Until now assignee held the creator. Copy it over; existing assignee values stay as they are.
UPDATE service_requests SET created_by = assignee WHERE created_by IS NULL;

CREATE INDEX IF NOT EXISTS idx_service_requests_created_by ON service_requests (created_by, created_at DESC);
-- the retry job scans drafts that are still waiting for a checker
CREATE INDEX IF NOT EXISTS idx_service_requests_unassigned_drafts
    ON service_requests (created_at) WHERE status = 'DRAFT' AND assignee IS NULL;

-- Single-row round-robin cursor: the CHECKER who got the last request.
-- The row is locked (SELECT ... FOR UPDATE) while picking the next checker, so concurrent
-- creates and multiple request-service instances never hand out the same turn twice.
CREATE TABLE IF NOT EXISTS checker_assignment_cursor (
    id                      SMALLINT     PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    last_assigned_username  VARCHAR(100),
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT now()
);
INSERT INTO checker_assignment_cursor (id) VALUES (1) ON CONFLICT DO NOTHING;
