CREATE TABLE IF NOT EXISTS audit_log
(
    id
    BIGSERIAL
    PRIMARY
    KEY,
    request_id
    VARCHAR
(
    64
) NOT NULL,
    user_name VARCHAR
(
    100
) NOT NULL,
    user_id VARCHAR
(
    64
) NOT NULL,
    action VARCHAR
(
    100
) NOT NULL,
    request JSONB,
    issued_time TIMESTAMPTZ NOT NULL DEFAULT now
(
)
    );

CREATE INDEX IF NOT EXISTS idx_audit_log_request_id ON audit_log (request_id);
CREATE INDEX IF NOT EXISTS idx_audit_log_user_id ON audit_log (user_id);
CREATE INDEX IF NOT EXISTS idx_audit_log_issued_time ON audit_log (issued_time);