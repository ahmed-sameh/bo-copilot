# AI service flow charts

PNG versions for slides are next to this file. GitHub renders the Mermaid below.

## 1. Question flow (copilot-service)

```mermaid
flowchart TD
    A([Employee asks a question<br/>POST /api/copilot/ask or /assist + JWT]) --> B[API Gateway<br/>checks JWT, adds X-Correlation-Id]
    B --> C[CopilotController<br/>creates RunContext with runId]
    C --> D{Which endpoint?}
    D -- "/ask" --> F1
    D -- "/assist" --> O
    subgraph ORCH [Orchestrator - max 2 rounds, timeout per step]
        O[Round i] --> A1[Agent 1: Knowledge Retrieval<br/>calls knowledge-service search]
        A1 --> A2{Agent 2: Policy Validation<br/>best similarity >= 0.55?}
        A2 -- no --> INS[Evidence insufficient]
        A2 -- yes --> L1[qwen3: are the sources enough?<br/>JSON answer]
        L1 --> V{sufficient?}
        V -- "no, missing info and rounds left" --> RQ[New query = question + missing info] --> O
        V -- "no, nothing more to search" --> INS
        V -- yes --> OK[Evidence sufficient]
        INS --> PR{prepareRequest = true?}
        OK --> PR
        PR -- yes --> A3[Agent 3: Request Preparation<br/>qwen3 extracts fields as JSON]
        A3 --> VR{All required fields valid?<br/>NID 14 digits, account, name, CR}
        VR -- no --> MF[Draft with missingFields]
        VR -- yes --> RS[request-service POST /api/requests<br/>with employee token: saved as DRAFT]
        PR -- no --> SUF
        MF --> SUF
        RS --> SUF{Evidence sufficient?}
    end
    SUF -- no --> REF([Refuse with reason])
    SUF -- yes --> G
    subgraph KS [knowledge-service search]
        K1[Embed question<br/>Ollama nomic-embed-text] --> K2[Semantic search<br/>pgvector cosine]
        K1 --> K3[Keyword search<br/>Postgres full-text]
        K2 --> K4[Merge with RRF, top 5 chunks]
        K3 --> K4
    end
    A1 -.-> K1
    F1[Fallback / simple mode:<br/>retrieve chunks] --> F2{best similarity >= 0.55?}
    F2 -- no --> REF
    F2 -- yes --> G
    G[GroundedAnswerService<br/>qwen3 answers from numbered sources] --> GC{NOT_ENOUGH_EVIDENCE<br/>or no valid citation?}
    GC -- yes --> REF
    GC -- no --> ANS([Answer + citations<br/>document, page or section])
    ORCH -. "any error or timeout" .-> F1
    REF --> LOG[RunTracker saves tokens, cost, steps<br/>in copilot_runs]
    ANS --> LOG
    LOG --> RESP([ApiResponse to the employee])
    classDef stop fill:#fde2e1,stroke:#c0392b,color:#000
    classDef good fill:#e3f4e1,stroke:#2e7d32,color:#000
    classDef draft fill:#e7f1fb,stroke:#1f6fb2,color:#000
    class REF stop
    class ANS good
    class RS draft
```

## 2. Document ingestion (knowledge-service)

```mermaid
flowchart LR
    U([Supervisor uploads PDF or .md<br/>POST /api/documents]) --> H
    S([Startup: every file in<br/>knowledge-docs folder]) --> H
    H[SHA-256 hash of the file] --> DUP{Already ingested?}
    DUP -- yes --> SKIP([Skip: duplicate = true])
    DUP -- no --> E[1. Extract<br/>PDF: one section per page<br/>MD: one section per heading]
    E --> CL[2. Clean<br/>fix spaces, remove<br/>prompt-injection lines]
    CL --> CH[3. Chunk<br/>800 chars, 150 overlap,<br/>never crosses a page]
    CH --> EM[4. Embed<br/>Ollama nomic-embed-text<br/>768 numbers per chunk]
    EM --> IX[5. Index<br/>documents row +<br/>document_chunks: vector + tsvector]
    IX --> DONE([201 Document ingested])

    classDef good fill:#e3f4e1,stroke:#2e7d32,color:#000
    class DONE good
```
