-- copilot-service baseline migration.
-- Add tables in new files: V2__create_xxx.sql, V3__..., never edit a migration that already ran.
CREATE TABLE IF NOT EXISTS schema_info (
    id          SMALLINT PRIMARY KEY DEFAULT 1,
    service     VARCHAR(50) NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
INSERT INTO schema_info (service) VALUES ('copilot-service') ON CONFLICT DO NOTHING;
