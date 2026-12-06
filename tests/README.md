# Automated tests

Run `make test` from the repository root. Java tests are under `tests/java`; Vitest tests are under `tests/web`. The latest observed suite contains nine Java tests across three classes and one frontend test. Java coverage includes selected reference rules, a deterministic synthetic sample and compliant fixture, P5 masking at API ingestion, explicit unavailable responses for generator/parity endpoints, and active-call counting. The frontend test checks only same-origin API base configuration.

This is a narrow suite. It does not include the required 5,000-trace differential comparison, independent fault injection, shard invariance, complete privacy/log scans, broad policy-boundary tests, or comprehensive UI behavior tests. Passing `make test` alone does not mean `make verify` or the assignment acceptance gate passes.
