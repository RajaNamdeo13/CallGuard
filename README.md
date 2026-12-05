# CallGuard

**Deterministic runtime verification for voice-agent call compliance.**

CallGuard monitors AI voice-agent call event streams in real time and proves whether every call followed its compliance policies. Each violation comes with the exact events that caused it, so an auditor can see *why* a call failed, not just that it failed.

> Built for the Yubi Engineering Campus Challenge, **Problem Statement 4: AI Voice Agent Safety & Invariant Verification.**

![Overview dashboard]
<img width="2850" height="1504" alt="Screenshot 2026-12-06 025256" src="https://github.com/user-attachments/assets/25e799a8-f680-41d1-931b-aa579dd8e065" />

![Live call monitor]
<img width="2864" height="1516" alt="Screenshot 2026-12-06 025313" src="https://github.com/user-attachments/assets/8ce629e3-b35f-46f1-9cf3-976288905683" />

![System Health]
<img width="2848" height="1520" alt="Screenshot 2026-12-06 025341" src="https://github.com/user-attachments/assets/33ea7626-bd28-4a7d-b154-5efce13c3abc" />

---

## Why CallGuard

Most compliance tools ask an LLM whether a call looked compliant. That answer is hard to reproduce, hard to test, and can hallucinate violations.

CallGuard takes a different approach:

- **Deterministic verdicts.** The same trace always produces the same result. No LLM is in the verdict path.
- **Evidence-backed violations.** Every violation names the trigger event, the expected condition, the observed condition, and a remediation step.
- **Online and offline agree.** A streaming evaluator and a reference offline evaluator are tested to produce identical verdicts.
- **Measured, not claimed.** Precision and recall come from seeded fault injection with known ground truth.

---

## Quick Start

### Requirements

| Tool | Version |
|---|---|
| Java | 21 |
| Maven | 3.9.x (or use `./mvnw`) |
| Node.js | 20.x |
| Docker | 24+ (optional) |

### Run everything with one command

```bash
make run
```

This compiles the backend and frontend, runs the full test suite, generates sample call traces, runs offline and streaming evaluation, runs the benchmark, and starts the app.

Then open:

- Dashboard: http://localhost:8080
- API docs (Swagger UI): http://localhost:8080/swagger-ui.html

Target runtime on sample data: **under 3 minutes** on a standard laptop.

### Run with Docker

```bash
docker build -t callguard .
docker run -p 8080:8080 callguard
```

### Other commands

| Command | What it does |
|---|---|
| `make test` | Runs unit, property, equivalence, and integration tests |
| `make demo` | Loads seeded demo data and starts the app |
| `make benchmark` | Runs the benchmark and writes `reports/benchmarks.json` |
| `make clean` | Removes build output and the local database |

---

## How It Works

```
                 ┌──────────────────────────┐
                 │   React Dashboard        │
                 │   (TypeScript + Vite)    │
                 └─────────────┬────────────┘
                               │ REST + SSE
                 ┌─────────────▼────────────┐
                 │   Spring Boot API        │
                 └─────────────┬────────────┘
                               │
                 ┌─────────────▼────────────┐
                 │   Reorder Buffer         │  sequence ordering, dedup, late events
                 └─────────────┬────────────┘
                               │
                 ┌─────────────▼────────────┐
                 │   Shard Router           │  shard = hash(callId) % N
                 └─────────────┬────────────┘
                               │
        ┌──────────────┬───────┴───────┬──────────────┐
        ▼              ▼               ▼              ▼
   Identity       Consent        Duplicate       Human        ...   (9 policy monitors)
   Monitor        Monitor        Side-Effect     Escalation
                                 Monitor         Monitor
                               │
                 ┌─────────────▼────────────┐
                 │   Violations + Evidence  │  SQLite
                 └──────────────────────────┘
```

Each call is an ordered stream of events. Each policy is an independent monitor with its own small state machine. Events for the same call always go to the same single-threaded shard, so per-call order is preserved.

---

## Policies

| # | Policy | Rule | Severity |
|---|---|---|---|
| 1 | Identity verification | Account data is not disclosed before identity is verified | High |
| 2 | Consent | Substantive content does not start before consent is captured | High |
| 3 | Do-not-call check | Outbound dial requires a passed DNC check | Critical |
| 4 | Calling hours | Calls start inside a configured window and timezone | High |
| 5 | Sensitive data | Card numbers (Luhn-validated), Aadhaar-like numbers, OTPs, and account numbers are detected and masked | High |
| 6 | Human escalation | A customer's request for a human is fulfilled within N agent turns | High |
| 7 | Duplicate side effects | A side-effecting tool is not called twice with the same idempotency key | Critical |
| 8 | Duration and silence | Call length and silence stay within configured limits | Medium / Low |
| 9 | Prohibited claims | Agent does not make phrases such as "guaranteed returns" | High |

All thresholds, phrase lists, and enabled states are configurable in the Policy Library and through the API.

Full specification: [`docs/policy-model.md`](docs/policy-model.md)

---

## Example Violation

```
Violation: Identity verification missing          severity: HIGH

Trigger:    evt-102  fetch_account
Expected:   identity_verified must occur before fetch_account
Observed:   no identity_verified event in this call
Related:    evt-102 at 12:15:32 UTC
Remediation: run the identity check before any account lookup
```

---

## Dashboard Features

- **Overview:** calls evaluated, compliance rate, open violations, events per second, p50 latency, and a failure distribution by policy
- **Live Calls:** real-time event streams via Server-Sent Events, with auto-reconnect
- **Call Explorer:** searchable call list with a timeline, violation panel, and raw JSON view
- **Trace Replay:** step through a call event by event and watch policy states change
- **Policy Library:** enable, disable, and edit policy parameters
- **Violations:** filter by severity and policy
- **Test Generator:** create seeded traces with known faults and view precision and recall
- **Benchmarks:** latency percentiles and throughput history
- **System Health:** engine status, shard count, uptime, and database state

The UI is responsive (mobile, tablet, desktop), supports light and dark themes, and respects the reduced-motion setting.

---

## Correctness Invariants

These are enforced by automated tests:

1. **Online/offline equivalence:** `streamingVerdict(trace) == offlineVerdict(trace)` for 10,000 seeded traces.
2. **Shard invariance:** single-shard and multi-shard runs produce identical verdicts.
3. **Order tolerance:** shuffling events within the reorder window does not change the verdict.
4. **Duplicate tolerance:** repeated events do not change the verdict.
5. **Determinism:** the same seed and input produce byte-identical output.
6. **No raw sensitive data:** card numbers are masked in API responses, the UI, logs, and stored violations.
7. **Per-call ordering:** events for one call are never processed by two shards.

---

## Testing

```bash
make test
```

| Layer | What it covers |
|---|---|
| Unit | Each policy with passing and failing traces; Luhn validation; masking; reorder buffer; shard routing |
| Property (jqwik) | Compliant traces yield zero violations; shuffling and duplication do not change verdicts |
| Equivalence | Streaming vs offline verdicts on 10,000 seeded traces |
| Fault injection | Each injected fault triggers its expected policy |
| Integration | Spring Boot API with a temporary SQLite database |
| Frontend | Vitest and React Testing Library for key screens |

---

## Benchmarks and Accuracy

Results are generated by running the code. See `reports/` for the raw output.

**Environment**

| Parameter | Value |
|---|---|
| Machine | [CPU model, core count, RAM] |
| OS | [e.g. Ubuntu 24.04 / Windows 11] |
| Java | 21.0.x |
| Shards | 8 |
| Workload | 100,000 events across 5,000 calls |
| Seed | 42 |

**Throughput and latency**

| Metric | Result |
|---|---|
| Events per second | [from reports/benchmarks.json] |
| p50 latency | [from reports/benchmarks.json] |
| p95 latency | [from reports/benchmarks.json] |
| p99 latency | [from reports/benchmarks.json] |

**Detection accuracy (injected faults)**

| Policy | Injected | Detected | Precision | Recall |
|---|---|---|---|---|
| [fill from reports/accuracy.json] | | | | |

**Known limitations:** prohibited-claims detection is lexical, so paraphrases can be missed. The measured recall for that policy is reported above rather than hidden.

---

## API Overview

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/events` | Ingest one or many events |
| POST | `/api/calls/{callId}/finish` | Close a call and run end-of-call checks |
| GET | `/api/calls` | List calls with filters |
| GET | `/api/calls/{callId}/timeline` | Timeline with monitor state per event |
| GET | `/api/violations` | Violations with filters |
| GET | `/api/policies` | List policies |
| PUT | `/api/policies/{policyId}` | Update a policy |
| POST | `/api/evaluate` | Run offline evaluation and equivalence check |
| POST | `/api/generate-traces` | Generate seeded traces with faults |
| POST | `/api/benchmarks/run` | Run the benchmark |
| GET | `/api/stream` | Live events and violations (SSE) |
| GET | `/api/health` | Health status |

Full reference: [`docs/api.md`](docs/api.md) or Swagger UI.

---

## Project Structure

```
callguard/
├── backend/          Spring Boot app (Java 21, Maven)
│   └── src/
│       ├── main/java/com/callguard/   engine, policies, generator, api, repository
│       └── test/java/com/callguard/   unit, property, equivalence, integration
├── frontend/         React + TypeScript + Vite + Tailwind
├── docs/             architecture, policy model, API, screenshots
├── reports/          benchmark and accuracy outputs
├── Dockerfile        production container
├── Makefile          one-command workflow
├── README.md
└── SUBMISSION.md     engineering write-up for the Yubi review
```

---

## Limitations

- SQLite is used for simplicity. The repository layer is an interface, so PostgreSQL can replace it without changing the engine.
- Single-node deployment. Scaling beyond one machine would partition the stream by `callId` (for example, with Kafka) and keep the same monitors.
- Calling-hours values are configurable defaults. Verify the regulatory window before any production use.
- All data is synthetic. No real customer data is used or stored.
- An LLM is not used in the verdict path. An optional semantic-policy layer could be added later, but it would not decide verdicts.

---

## Documentation

- [Engineering write-up (SUBMISSION.md)](SUBMISSION.md)
- [Architecture](docs/architecture.md)
- [Policy model](docs/policy-model.md)
- [API reference](docs/api.md)

---

## Author

**Raja Namdeo**
[Your College] · Roll No. [Your Roll Number]
Yubi Engineering Campus Challenge, Problem Statement 4
