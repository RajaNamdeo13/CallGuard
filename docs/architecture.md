# Architecture

CallGuard is a modular monolith. Events are routed by `floorMod(callId.hashCode(), workerCount)` so every call has one logical monitor owner. A bounded reorder buffer releases sequence numbers in order, drops exact duplicates, and records late events instead of silently applying them. Streaming evaluation and offline reference evaluation share the event model but remain separate implementations so equivalence is meaningful.

The frontend is a responsive React operations console. It consumes the same JSON-shaped contract as the backend and can display seeded demo data while the service is offline.
