# bo-copilot

Banking Operations Copilot: a Spring Boot microservices skeleton (ITI graduation project).
This version is **config only**. There's no business logic yet, but every service starts, registers with Eureka,
is reachable through the gateway, and can talk to the others over REST (Feign). There's no message broker: services talk to each other only over REST.

> **New to the project? Start with [SETUP.md](SETUP.md)**, the step-by-step guide to run everything.

## Stack
Java 21 · Spring Boot 3.5.16 · Spring Cloud 2025.0.3 · Spring AI 1.1.8 · PostgreSQL 16 (pgvector image) · Docker Compose

## Services

| Module | Port | Job | Database |
| --- | --- | --- | --- |
| discovery-server | 8761 | Eureka registry (dashboard: http://localhost:8761) | none |
| api-gateway | 8080 | Single entry point: routing, JWT check, correlation ID, CORS | none |
| auth-service | 8081 | Users, roles, login, issues JWTs (HS256) via common-lib `JwtService` | auth_db |
| knowledge-service | 8082 | Document ingestion (extract, clean, chunk, embed, index) and hybrid search (pgvector + full-text, RRF) | knowledge_db |
| copilot-service | 8083 | AI copilot: 3 agents + orchestrator on a local Ollama model; grounded answers with citations | copilot_db |
| request-service | 8084 | Service requests, approval, simulated execution | request_db |
| audit-service | 8085 | Audit trail and AI usage: receives events at `POST /internal/audit/events` | audit_db |
| common-lib | none | Shared auto-config: correlation ID filter, JWT resource server, Feign header forwarding, and the `AuditEvent` contract | none |

The AI services use the **Ollama Mac app** (not a container), so the model runs fast on the Mac GPU. Install it from https://ollama.com, keep it running, then once:
```bash
ollama pull qwen3:14b            # chat model (needs ~10 GB free RAM; qwen3:8b is faster)
ollama pull nomic-embed-text     # embedding model for search
ollama list                      # both names must appear exactly like this
ollama create bo-copilot -f ai-feature/training/Modelfile   # optional custom model, then set OLLAMA_CHAT_MODEL=bo-copilot in .env
```
Inside Docker the services reach it at `http://host.docker.internal:11434`; from the IDE they use `http://localhost:11434`. Guide, documents, evaluation and training files: `ai-feature/`.

## Gateway routes

| Path | Service |
| --- | --- |
| `/api/auth/**` | auth-service |
| `/api/requests/**`, `/api/approvals/**` | request-service |
| `/api/audit/**` | audit-service |
| `/api/copilot/**` | copilot-service |
| `/api/documents/**` | knowledge-service |

Public (no token needed): `/api/auth/**`, `/api/*/ping/**`, `/actuator/health`. Everything else needs `Authorization: Bearer <JWT>`.
`/internal/**` endpoints are for service-to-service calls only. The gateway never routes them.

## How the services communicate
- **Discovery:** every service registers with Eureka. The gateway uses `lb://<service-name>` and Feign uses `@FeignClient(name = "<service-name>")`, so nothing hard-codes a host or port.
- **Sync (Feign):** see `copilot-service/.../client/RequestServiceClient.java`. common-lib forwards the caller's `Authorization` header and `X-Correlation-Id` on every Feign call. Resilience4j provides the fallback when a service is down.
- **Audit events (REST):** services send an `AuditEvent` (from common-lib) to audit-service with a Feign client: `AuditClient` in request-service and `AuditServiceClient` in copilot-service, calling `POST /internal/audit/events`. If audit-service is down, the fallback logs a warning and the main action still succeeds.
- **Security:** JWTs are signed with one shared HS256 secret (`JWT_SECRET`). auth-service creates them with common-lib's `JwtService`; every service validates them through common-lib, and the gateway uses the same secret. Each user has one role, in the `role` claim (`MAKER`, `CHECKER`, `SUPERVISOR`), and `CHECKER` inherits `MAKER` (`SUPERVISOR` inherits nothing). Use `@PreAuthorize("hasRole('SUPERVISOR')")` in services.
- **Tracing:** the gateway sets `X-Correlation-Id`, and every log line prints it as `[id]`.
- **Databases:** one Postgres container with one database and login per service (`docker/postgres/init.sql`). Each service owns its schema through Flyway (`src/main/resources/db/migration`).

## Run everything with Docker (recommended)
```bash
cp .env.example .env          # optional: choose OLLAMA_CHAT_MODEL (default qwen3:14b)
docker compose up --build     # first build downloads Maven deps, so it takes a few minutes
```

## Run locally from the IDE (for development)
```bash
docker compose up -d postgres                # infrastructure only (Postgres on localhost:5433)
mvn clean install -DskipTests                # builds common-lib first
```
Then start the apps in this order: `discovery-server` → `auth-service` → `request-service`, `audit-service`, `copilot-service` → `api-gateway`.
All defaults in `application.yml` point to `localhost`, so no extra config is needed.

## Check that it works
```bash
# every service through the gateway
curl localhost:8080/api/auth/ping
curl localhost:8080/api/requests/ping
curl localhost:8080/api/audit/ping
curl localhost:8080/api/copilot/ping

# copilot -> request + audit via Feign, and one audit event sent to audit
curl -H "X-Correlation-Id: demo-1" localhost:8080/api/copilot/ping/downstream
curl localhost:8080/api/audit/ping/events          # eventsReceived goes up

# security: protected route without a token -> 401
curl -i localhost:8080/api/requests
```
Dashboard: Eureka http://localhost:8761

A Postman collection with tests for all of this is in `postman/bo-copilot.postman_collection.json` (Import, then Run collection).

## Where to start coding
| Owner | Next step |
| --- | --- |
| Lead | auth-service: `users` table (V2 migration), login endpoint that issues JWTs with common-lib's `JwtService` (claims: `sub`, `userId`, `role`) |
| request-service dev | `ServiceRequestRepository` entity + V2 migration, CRUD for own drafts, state machine |
| copilot-service dev | Spring AI chat call, then the agents. Add a `knowledge-service` Feign client when it exists |
| knowledge dev | create `knowledge-service` (port 8082) from request-service as a template, enable `vector` in `knowledge_db` |

## Notes
- The JWT signing key is generated when auth-service starts, so old tokens stop working after a restart. That's fine locally; use a keystore later.
- The `/api/*/ping` endpoints only exist to check the wiring. Remove them when real endpoints exist.
- Postgres is published on **localhost:5433** (not 5432) so it never clashes with a Postgres installed on your machine. Connect a DB tool with `localhost:5433`, user `postgres` / `postgres`.
- Docker Compose publishes every service port so you can test each one directly. In a real deployment, only expose the gateway (8080), because `/internal/**` endpoints don't require a token.
- Never edit a Flyway migration that already ran. Add `V2__...sql`, `V3__...sql` instead.
