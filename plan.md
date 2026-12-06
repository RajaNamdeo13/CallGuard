# CallGuard delivery plan

This board separates verified work from planned work. A checkbox is green only after the named checks pass; no benchmark/quality figures are assumed.

## P0 — honesty cleanup
- [x] Delete fabricated report JSON and remove static UI/API figures and demo fallbacks.
- [x] Remove unsupported claims and unused route-artifact file; add the fake-result scan.
- [x] Run frontend and Java tests and confirm the source/doc scan passes.

## P1 — layout, run setup, and pins
- [x] Move Java into root `src/`, tests into `tests/`, and the React app into `web/`; remove the source-layout stub.
- [x] Add a root Maven project, pinned Maven Wrapper, explicit Maven plugin versions, and Node/JDK version files.
- [x] Resolve real Docker base-image index digests and record their registry sources.
- [x] Build the production frontend and packaged Java artifact; the headless sample and reference benchmark wrote `reports/report.md` and `reports/report.json`.
- [ ] Green `make run` acceptance from a clean clone; the present run reaches and fails the required differential-test gate.
- [ ] Build and run the Docker image; Docker is unavailable in this environment.

## P2 — real engine
- [x] Detect P5 on a transient raw API event before masking; retain only a masked finding and add an API regression test.
- [ ] Wire validation, reorder buffering, per-call incremental monitors, bounded shard workers, and a safe violations store.
- [ ] Apply policy configuration to behavior; implement end-of-call checks, typed errors for all inputs, and resource bounds.
- [ ] Add named tests for concurrency, invalid inputs, policy boundaries, privacy leaks, and shard invariance.

## P3 — tests and measurements
- [x] Add a deterministic synthetic fixture factory and a real repeated-run reference-evaluator microbenchmark; results are environment-specific and not a production claim.
- [ ] Implement an independent seeded trace/fault generator, the required online/reference differential run, and report any disagreement.
- [ ] Add held-out adversarial cases and measured per-policy precision/recall only when labeled output exists.
- [ ] Run the full-scale benchmark and document the workload, environment, repetitions, and spread.

## P4 — UI wiring
- [x] Remove hardcoded dashboard values and retain API-backed loading, empty, error, and not-measured states.
- [ ] Add behavioral tests for API data, failures, empty content, inert untrusted text, keyboard access, and reduced motion.
- [ ] Connect all detail/replay/parity views to real evaluator output and capture real screenshots.

## P5 — docs
- [x] Replace stale layout and architecture claims; record actual benchmark scope and Docker limitation.
- [ ] Complete API, assumptions, defense guide, limitations, AI audit, and final submission consistency review.
- [ ] Re-run the final acceptance gate after the last code and documentation change.

## Checkpoint / safe baseline

At the 2:30 PM IST checkpoint, if P2 or P3 is not green, freeze the safe baseline: no benchmark/quality claims, all missing results shown as not measured, and only the tested API/runtime path documented. Do not add speculative numbers or claim unfinished features. The assignment hard cutoff is 5:00 PM IST; do not push to the submitted branch after it.
