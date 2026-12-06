# Submission Header: Problem 4 – AI Voice Agent Safety & Invariant Verification

**Candidate Name:** Raja Namdeo
**Institution & Roll Identifier:** VIT | 23BCE10729
**GitHub Repository Link:** https://github.com/RajaNamdeo13/CallGuard
**Target Commit Hash:** FILL AFTER FREEZE

## 1. Problem Definition

Voice-agent event streams can violate consent, identity, privacy, calling, escalation, or side-effect rules. CallGuard evaluates typed events against deterministic policy checks and returns violations with event references and remediation text. This is a local demonstrator, not a production service.

## 2. Solution Approach with use case

A reviewer starts the service, submits call events, and inspects the call record and policy findings in the console/API. The implementation keeps data in process memory. Deterministic checks are used instead of LLM verdicts so ordered input can be evaluated repeatably. Persistent storage, distributed stream processing, and production integrations are not implemented.

## 3. User Interface Design

The React console requests overview, call, policy, violation, benchmark-status, and runtime data from the API. It uses explicit empty, error, and not-measured states rather than sample values. Full behavior across screens and accessibility modes has not been verified.

## 4. System Architecture & Technical Approach

The backend is Java/Spring Boot; the frontend is React, TypeScript, and Vite. Events contain an ID, call ID, sequence, timestamp, type, speaker, and payload. The whole-trace reference evaluator sorts events by sequence and applies deterministic checks for consent, identity-before-account-fetch, DNC-before-outbound-dial, calling hours, sensitive patterns, human transfer, duplicate side-effect keys, duration/silence, and prohibited phrases. API ingestion checks each transient raw event for P5 before sanitizing it, retains only the masked finding, and stores the sanitized event. An API integration test checks that a synthetic card value is absent from ingest, event, violation, and timeline responses. This is not comprehensive DLP or legal-policy verification.

## 5. Invariants, Concurrency & Edge Conditions

The latest suite has one frontend test and nine Java tests. Tests cover selected reference checks, a deterministic sample and workload fixture, masked P5 ingestion, explicit unavailable generator/parity responses, and active-call counting. The 5,000-trace differential gate does not pass because its required test is missing. Storage is volatile and single-process; concurrent-ingestion correctness, policy configurability, online/offline parity, and complete privacy handling are not established.

## 6. Empirical Benchmarks & Performance Metrics

`reports/report.md` contains observed throughput and latency percentiles for a deterministic synthetic workload evaluated by the whole-trace reference implementation. This local microbenchmark is not a production load test. Precision/recall, held-out miss rate, online/offline parity, and real-world detector quality are not measured.

## 7. Trade-Off Analysis & Scalability Limits

The evaluator materializes and sequence-sorts each whole trace, so longer calls increase evaluation work. The in-memory store has no capacity bound and contains ordinary lists behind a concurrent map; sustained ingestion can grow heap use, and concurrent reads need stronger synchronization. These are code-inspected risks, not measured 10× results. A future design could partition by `callId` on an ordered log such as Kafka, use bounded queues with backpressure and per-shard state, then write findings to a columnar store with PostgreSQL for durable queries. Those changes require shard-invariance and load tests before any scale claim. Regex and phrase rules are transparent but can miss paraphrases and produce false positives.

## 8. AI Assistance Audit Log

Manus AI assistance was used to inspect and modify code, docs, and tests. Source/report comparison exposed hardcoded benchmark, summary, and accuracy outputs plus a fabricated trace-generator count. UI inspection exposed static figures and demo records. Tracing API ingestion found sanitize-before-detect; reading the assertion exposed the tautological test; inspecting `/api/evaluate` found the literal equivalence claim; searching helper-class call sites showed reorder, shard, and monitor classes were not wired.

Fabricated report files and static values were removed; summaries now derive from stored data, accuracy/benchmark endpoints say not measured, and the trace-generator endpoint no longer returns a fabricated zero count. The UI uses API data and truthful report/no-finding labels, but broad UI behavior remains untested. The tautological assertion became a same-origin API-base test. The parity endpoint now reports unavailable, with a regression test. P5 runs transiently before masking, with an API privacy test; health active-call counting was corrected and tested. Monitor/reorder/shard integration and the differential gate remain unfinished. Human review and a green final acceptance run are still required.
