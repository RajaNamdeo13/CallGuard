# API quick reference

Implemented in-memory endpoints are rooted at `/api`:

- `GET /health` — process uptime, storage mode, and active-call count.
- `GET /dashboard/summary` — counts derived from the current process store; performance status is not measured.
- `GET /calls`, `GET /calls/{callId}`, `GET /calls/{callId}/events`, `GET /calls/{callId}/timeline`, and `GET /calls/{callId}/violations` — current call data and computed findings.
- `GET /violations` — whole-trace findings recomputed from sanitized traces, plus masked P5 findings retained at ingestion.
- `GET /policies` and `PUT /policies/{policyId}` — in-memory policy configuration. Configuration is not fully applied to evaluator behavior.
- `POST /events` and `POST /events/batch` — transiently check incoming events for P5, store sanitized events, and publish sanitized events over SSE. Input validation and batch-item isolation are incomplete.
- `POST /calls/{callId}/finish` — returns current call status and findings; it does not close the call or run additional end-of-call checks.
- `GET /stream` — server-sent event stream of sanitized ingested events.
- `POST /evaluate` — reports that independent online/offline parity evaluation is unavailable.
- `POST /generate-traces`, `GET /reports/accuracy`, `POST /benchmarks/run`, and `GET /benchmarks` — explicit not-implemented or not-measured responses; these endpoints do not generate the bundled headless report.

The separate headless runner writes the current local reference-evaluator sample and microbenchmark to `reports/`. No database or OpenAPI UI dependency is configured. CORS currently allows all origins, request and stored-state limits are absent, and this API is not production hardened.
