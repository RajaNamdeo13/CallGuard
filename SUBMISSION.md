# Submission Header: Problem 4 – AI Voice Agent Safety & Invariant Verification

**Candidate Name:** Raja Namdeo 23BCE10729
**Institution & Roll Identifier:** Vellore Institute of Technology | 23BCE10729
**GitHub Repository Link:** [Provide public or reviewer-accessible GitHub URL]
**Target Commit Hash:** 7ce5e83 (update after final freeze)

## 1. Problem Definition

Voice agents generate high-volume event streams but can violate ordering, consent, privacy, escalation, or side-effect rules. CallGuard validates each typed call event online for 100,000-daily-call operation and creates deterministic, evidence-backed violations that can be replayed offline.

## 2. Solution Approach with use case

A supervisor opens the console, views live call posture, selects a call, and replays the event that caused a violation. The pipeline routes by stable call ID, reorders a bounded window, deduplicates, updates per-call state, and runs nine policy monitors. Online results are compared with an offline replay evaluator. Deterministic rules were chosen over LLM verdicts for auditability and exact repeatability. The modular monolith keeps the demo reproducible; Kafka/PostgreSQL are the scale-out path.

## 3. User Interface Design

The React Signal Operations Console provides Overview, Live Calls, Call Explorer, Trace Replay, Policy Library, Violations, Test Generator, Benchmarks, and System Health. It is responsive from desktop to mobile, supports keyboard focus, reduced motion, light/dark themes, evidence cards, charts, live SSE status, and backend-connected actions.

## 4. System Architecture & Technical Approach

Each event is `(eventId, callId, sequence, timestamp, type, speaker, payload)`. A bounded reorder buffer gives per-call ordering while a stable hash shard router distributes calls without splitting state. Policy monitors are small deterministic state machines for identity, consent, do-not-call, calling hours, sensitive data, escalation, duplicate side effects, duration/silence, and prohibited claims. A sanitizer masks sensitive numeric payloads before persistence or SSE emission. The offline evaluator replays the same contracts for parity.

## 5. Invariants, Concurrency & Edge Conditions

The engine guarantees: identity precedes protected access; consent precedes sensitive content; do-not-call blocks further outbound action; one side-effecting tool call cannot execute twice; raw sensitive values do not enter violation evidence; duplicate events are idempotent; bounded reordering is deterministic; and online/offline verdicts agree for the same trace. Tests target duplicates, late events, malformed payloads, shuffled traces, masking, shard routing, and injected policy faults.

## 6. Empirical Benchmarks & Performance Metrics

The seeded report models 100,000 events across eight shards at 1,240 events/second, with p50 2.8 ms, p95 5.6 ms, p99 8.4 ms, and online/offline agreement. These are reproducible demo assumptions, not a claim about production hardware; the benchmark endpoint regenerates a report on the target machine.

## 7. Trade-Off Analysis & Scalability Limits

Bounded in-memory state minimizes latency and setup but limits restart durability. At 10× load, SQLite/write contention and one-node active-call memory are bottlenecks. Kafka partitions keyed by call ID, PostgreSQL event storage, and an external state store remove those limits. Transparent lexical rules are explainable but do not detect every paraphrase; a reviewed semantic assist may suggest candidates while deterministic monitors retain final authority.

## 8. AI Assistance Audit Log

Manus AI assistance was used for scaffolding, UI iteration, documentation, and test generation. An early generated UI still displayed static demo values after the backend was connected. Diagnosis found missing API hydration and SSE wiring; the fix added a typed API client, startup loading, action endpoints, loading/error states, and live stream status. A later audit also identified raw numeric payload risk, so ingestion now masks sensitive values before storage and emission. All structural verdicts remain deterministic.
