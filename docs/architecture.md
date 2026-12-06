# Architecture

```mermaid
flowchart LR
    Browser[React console in web/] -->|REST and SSE| API[Spring Boot API]
    API -->|transient raw event| P5[P5 sensitive-pattern check]
    P5 -->|masked finding| Store[Volatile in-memory store]
    P5 -->|sanitize event| Store
    Store -->|sanitized trace on query| Ref[Whole-trace reference evaluator]
    Ref --> Findings[Computed violations]
    Store -->|sanitized event| Browser
    Headless[Headless evaluation CLI] --> Ref
    Generator[Deterministic synthetic trace factory] --> Headless
```

API ingestion checks each incoming event transiently for P5 before sanitization. It retains only the masked P5 finding, stores the sanitized event, and emits that sanitized event to connected SSE clients. When call data is requested, the service sorts the stored sanitized trace and invokes the whole-trace reference evaluator for the other findings. Restarting the service clears call and policy state.

The deterministic synthetic trace factory supplies inputs to the bounded sample and reference-evaluator microbenchmark. It is separate from the evaluator. The P5 precheck is not an incremental monitor pipeline and does not establish online/offline parity.

The repository contains helper classes for reordering, shard routing, and offline evaluation, but they are not integrated into API ingestion. There is no independent incremental evaluator, persistent store, bounded state policy, or proven streaming/offline equivalence. Those features remain unfinished. The P5 API regression test verifies one synthetic card number is reported in masked form and absent from the tested response bodies; it does not prove comprehensive privacy protection.
