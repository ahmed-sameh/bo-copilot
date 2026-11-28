-- One row per copilot call: who asked what, what happened, how many tokens, how much it would cost.
CREATE TABLE copilot_runs (
    run_id             UUID PRIMARY KEY,
    correlation_id     VARCHAR(100),
    username           VARCHAR(100) NOT NULL,
    mode               VARCHAR(20)  NOT NULL,    -- ASK | ASSIST | FALLBACK
    question           TEXT         NOT NULL,
    outcome            VARCHAR(20)  NOT NULL,    -- ANSWERED | REFUSED | FAILED
    prompt_tokens      INT          NOT NULL DEFAULT 0,
    completion_tokens  INT          NOT NULL DEFAULT 0,
    llm_calls          INT          NOT NULL DEFAULT 0,
    estimated_cost_usd NUMERIC(12, 6) NOT NULL DEFAULT 0,
    duration_ms        BIGINT       NOT NULL,
    steps              TEXT,                     -- e.g. "retrieval#1 OK 120ms > validation#1 OK 3400ms"
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_copilot_runs_user ON copilot_runs (username, created_at DESC);
