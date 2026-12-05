# CallGuard in simple words

A voice agent creates a stream of small events while it talks to a customer. An event can say that the call started, consent was captured, identity was verified, an account was fetched, a transfer was completed, or the call ended.

CallGuard reads these events in order. It keeps a small memory for each call. For example, the identity monitor remembers whether identity verification happened. If the agent tries to fetch account information first, CallGuard immediately creates a violation with the exact event ID, what should have happened, what actually happened, and what the supervisor should do.

The React website is the control room. It calls the Spring Boot API for dashboard numbers, calls, policies, violations, reports, benchmarks, and health. The Live Calls page also opens an SSE connection. When the backend receives a new event, it sends that event to connected browsers without requiring a page refresh.

The backend keeps the verdict deterministic. It does not ask an AI model to guess. Given the same event trace, it produces the same result. The offline evaluator can replay a complete trace, while the streaming engine can inspect events as they arrive. Their results are compared so the streaming system can be trusted.

## One example

1. The customer asks for account details.
2. The agent calls `FETCH_ACCOUNT`.
3. CallGuard checks its state and sees that `IDENTITY_VERIFIED` is missing.
4. Policy P1 creates a high-severity violation.
5. The backend exposes that violation through `/api/violations`.
6. The React dashboard displays it in the exception queue.
7. A supervisor opens Trace Replay and sees the exact event that caused the failure.

All example data is synthetic. No real customer information is required.
