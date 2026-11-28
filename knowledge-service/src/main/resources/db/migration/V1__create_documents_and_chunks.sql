-- The "vector" extension is created by docker/postgres/init.sql (needs the postgres superuser).
-- This line is a no-op when it already exists.
CREATE EXTENSION IF NOT EXISTS vector;

-- One row per ingested file.
CREATE TABLE documents (
    id            BIGSERIAL PRIMARY KEY,
    title         VARCHAR(255) NOT NULL,
    file_name     VARCHAR(255) NOT NULL,
    format        VARCHAR(10)  NOT NULL,          -- PDF | MARKDOWN
    content_hash  VARCHAR(64)  NOT NULL UNIQUE,   -- SHA-256 of the file: blocks duplicate ingestion
    version       INT          NOT NULL DEFAULT 1,
    chunk_count   INT          NOT NULL DEFAULT 0,
    removed_lines INT          NOT NULL DEFAULT 0, -- suspicious "instruction" lines removed while cleaning
    ingested_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- One row per chunk. Holds both the embedding (semantic search) and a tsvector (keyword search).
CREATE TABLE document_chunks (
    id           BIGSERIAL PRIMARY KEY,
    document_id  BIGINT       NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    chunk_index  INT          NOT NULL,
    page_number  INT,                              -- PDF page (null for Markdown)
    section      VARCHAR(255) NOT NULL,            -- "Page 3" or the Markdown heading
    content      TEXT         NOT NULL,
    embedding    vector(768)  NOT NULL,            -- nomic-embed-text = 768 dimensions
    content_tsv  tsvector GENERATED ALWAYS AS (to_tsvector('english', content)) STORED
);

CREATE INDEX idx_chunks_embedding ON document_chunks USING hnsw (embedding vector_cosine_ops);
CREATE INDEX idx_chunks_tsv       ON document_chunks USING gin (content_tsv);
