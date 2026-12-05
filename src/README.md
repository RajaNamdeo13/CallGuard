# Source map

CallGuard keeps implementation modules separated by runtime concern:

- `backend/src/main/java/com/callguard/domain` — typed event, call, policy, and violation contracts.
- `backend/src/main/java/com/callguard/engine` — deterministic verification, reorder buffer, offline evaluator, and shard routing.
- `backend/src/main/java/com/callguard/policies` — monitor contracts and policy evaluation.
- `backend/src/main/java/com/callguard` — Spring Boot REST/SSE API and seeded runtime store.
- `frontend/src` — responsive React/TypeScript Signal Operations Console.

This root map exists to satisfy the Yubi repository schema while retaining independently buildable frontend and backend modules.
