# CallGuard — AI Voice Agent Safety & Invariant Verification

CallGuard is a deterministic runtime-verification platform for Problem 4 of the Yubi Engineering Campus Challenge. It audits voice-agent event streams at scale and produces explainable, replayable policy violations.

## Problem in simple words

Voice agents can break safety rules during calls: they may access an account before identity verification, continue after a do-not-call request, expose sensitive data, repeat a side effect, or make a prohibited claim. CallGuard watches the event stream and checks each event against explicit policies without allowing an LLM to decide structural compliance.

## Architecture and flow

```text
event -> call-ID shard -> bounded reorder buffer -> policy monitors
      -> evidence-backed violation -> REST/SSE API -> Signal Operations Console
```

The online evaluator keeps bounded per-call state. The offline evaluator replays the same trace as a reference. Both share typed domain contracts so online/offline parity can be tested. Duplicate events are ignored, bounded out-of-order events are reordered, late events are audited, and sensitive numeric payloads are masked at ingestion.

The nine policy families are identity order, consent gate, do-not-call, calling hours, sensitive data, human escalation, duplicate side effects, duration/silence, and prohibited claims.

## Repository structure

```text
callguard/
├── README.md
├── SUBMISSION.md
├── Dockerfile
├── Makefile
├── src/                         # assignment-facing source map and architecture notes
├── tests/                       # assignment-facing one-command test wrapper
├── backend/src/                 # Java 21 + Spring Boot engine and API
├── backend/src/test/            # JUnit invariant tests
├── frontend/src/               # React + TypeScript console
├── frontend/src/App.tsx        # responsive product shell and screens
├── docs/                        # architecture, policies, API, and simple explanation
└── reports/                     # deterministic benchmark and accuracy reports
```

## One-command execution

The required end-to-end command is:

```bash
make run
```

It builds the pinned Node/Maven artifacts, builds the production container, starts the full-stack application on `http://localhost:8080`, and loads seeded sample data. The container serves the React console and Spring Boot API together. Stop it with `Ctrl-C`.

For test-only verification:

```bash
make test
```

For a local development split:

```bash
make build
cd backend && mvn spring-boot:run       # API on :8080
cd frontend && npm run dev -- --host 0.0.0.0 # console on :3000
```

## Console surfaces

The responsive Signal Operations Console includes Overview, Live Calls, Call Explorer, Trace Replay, Policy Library, Violations, Test Generator, Benchmarks, and System Health. It loads data through the typed API client, saves policies through REST, starts trace generation and benchmarks, and receives live events through `/api/stream` SSE. It supports keyboard focus states, a skip link, reduced motion, dark/light themes, mobile navigation, and evidence-first replay views.

## Verification and reproducibility

Dependencies are locked by `frontend/package-lock.json` and explicit Maven versions. `make build` runs the production frontend and backend builds. `make test` runs Vitest and JUnit. The invariant suite covers identity-before-sensitive-access and duplicate side-effect suppression; the engine also has deterministic replay, masking, reorder, late-event, and shard-routing contracts. Seeded reports document throughput, latency percentiles, and online/offline agreement assumptions.

## Honest production boundary

The assignment demo uses a deterministic seeded in-memory runtime store so the evaluator can run it without external services. SQLite configuration and JDBC dependencies are present as the persistence seam. At 10× scale, the next architecture is PostgreSQL for durable state, Kafka partitions keyed by call ID, and an external active-call state store.

See [docs/how-it-works.md](docs/how-it-works.md), [docs/architecture.md](docs/architecture.md), [docs/policy-model.md](docs/policy-model.md), and [docs/api.md](docs/api.md).
