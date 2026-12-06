# CallGuard status

This snapshot is tied to `plan.md`. A checked item means its stated work was completed and the relevant check passed; overall acceptance is still blocked.

## Verified so far

- [x] P0 honesty cleanup: removed fabricated reports, corrected unsupported result claims, removed unused tool artifacts, and passed the fake-result scan.
- [x] P1 root layout, Maven project/wrapper, toolchain pins, lockfile, and Docker digest provenance are present.
- [x] The latest end-to-end run passed frontend and Java tests, production frontend build, Maven package, headless sample/report generation, anti-fabrication scan, layout check, and submission checks.
- [x] The current suite passes one frontend test and nine Java tests, including API regressions for masked sensitive findings, endpoint availability status, and active-call counting.
- [x] API ingestion detects P5 transiently before masking; the tested event, violation, and timeline responses do not contain the raw synthetic card number.

## Blocking and unfinished work

- [ ] `make run` / `make verify` acceptance: the latest run exits nonzero at the required 5,000-trace differential-test gate. Do not weaken the gate or compare the reference evaluator with itself.
- [ ] P2 engine: integrate per-event monitors, reorder handling, bounded shard workers, policy configuration, finish behavior, typed validation, thread-safe/capped storage, and comprehensive privacy-safe evidence.
- [ ] P3 evaluation: implement the independent seeded generator and fault injector, differential and shard-invariance tests, held-out adversarial cases, and measured labeled quality results. The existing benchmark covers only the whole-trace reference evaluator.
- [ ] P4 UI: add behavioral/accessibility tests and connect detailed, replay, live, and parity views to genuine API/evaluator data; keep unsupported results empty or not measured.
- [ ] P1 packaging: verify `make run` from a clean clone and build/run both Docker modes where Docker is available.
- [x] P5 docs: completed the final consistency pass; the latest run still fails the differential-test acceptance gate described above.

The current store is volatile, unbounded, and not established as safe for concurrent reads. API ingestion now detects P5 before masking for the tested path, but other sensitive formats and response/log paths are not comprehensively verified. No measured precision/recall, held-out miss rate, online/offline parity, shard scaling, or coverage result exists. See `docs/KNOWN_LIMITATIONS.md` before making any claim.

## Candidate actions

Review and be ready to explain the code, rewrite Section 8 of `SUBMISSION.md` in your own words, freeze before filling `FILL AFTER FREEZE`, run Docker checks if available, and send the repository URL plus exact submitted SHA to the coordinator before the deadline. No remote push or merge has been authorized.
