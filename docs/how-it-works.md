# CallGuard in simple words

A voice agent can send small events while a call is in progress. An event might say that consent was captured, identity was checked, an account was fetched, a transfer completed, or the call ended.

When `/api/events` receives an event, it checks the transient input for the P5 sensitive-pattern rule, keeps a masked finding if one matches, sanitizes the event, stores the sanitized version in process memory, and publishes only that safe event over SSE. The store has no capacity limit and is lost when the process restarts.

When a caller requests call findings, CallGuard sorts the stored events by sequence and runs the whole-trace reference evaluator. For example, if `FETCH_ACCOUNT` occurs before `IDENTITY_VERIFIED`, policy P1 returns a finding that identifies the triggering event. The API recomputes trace findings when requested; it does not maintain independent incremental monitors.

The React console requests data from the Spring Boot API. The Live Calls view can open an SSE connection, but it is not driven by a tested end-to-end incremental policy pipeline. Replay/parity views do not establish agreement between separate online and reference evaluators. Unsupported measurements and unavailable results should remain empty or marked not measured.

## One example

1. A call event records an account fetch before identity verification.
2. The event is stored as part of a sanitized in-memory trace.
3. A call or violation query causes the reference evaluator to sort and evaluate that trace.
4. Policy P1 returns a high-severity finding with the trigger event ID.
5. The API exposes that computed finding; the console can display API data when available.

The sample and tests use synthetic data. No real customer information is required. This example describes the whole-trace reference evaluator, not a production real-time guarantee.
