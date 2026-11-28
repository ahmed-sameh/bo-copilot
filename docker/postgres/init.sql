-- Runs once, the first time the postgres volume is created.
-- One database + one login per service: no service can read another service's tables.
CREATE USER auth_user     WITH PASSWORD 'auth_pass';
CREATE USER request_user  WITH PASSWORD 'request_pass';
CREATE USER audit_user    WITH PASSWORD 'audit_pass';
CREATE USER copilot_user  WITH PASSWORD 'copilot_pass';

CREATE DATABASE auth_db     OWNER auth_user;
CREATE DATABASE request_db  OWNER request_user;
CREATE DATABASE audit_db    OWNER audit_user;
CREATE DATABASE copilot_db  OWNER copilot_user;

-- knowledge-service needs pgvector (the extension must be created by the superuser)
CREATE USER knowledge_user WITH PASSWORD 'knowledge_pass';
CREATE DATABASE knowledge_db OWNER knowledge_user;
\connect knowledge_db
CREATE EXTENSION IF NOT EXISTS vector;
