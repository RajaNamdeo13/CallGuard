# CallGuard Implementation Plan

## Implementation
CallGuard is a readable modular monolith: a Spring Boot 3.3 / Java 21 backend owns deterministic event evaluation, nine policy monitors, seeded demo data, reports, and health endpoints; a React 18 / TypeScript / Vite frontend consumes the same REST-shaped data contract and renders the operations console. The first runnable preview includes a deterministic client-side demo adapter so the UI remains useful before the Java service is started. The Java source is structured for SQLite/JdbcTemplate replacement and exposes the core data model and policy contracts.

## Project structure
- `backend/`: Java 21 Spring Boot service, domain records, policy interfaces, deterministic evaluator, controllers, and seed data.
- `frontend/`: Vite React TypeScript app with route-aware pages, responsive shell, charts, replay, policy editor, generator, benchmarks, and health views.
- `docs/`: architecture and policy rationale.
- `reports/`: generated-result placeholders and benchmark schema.
- Root Docker/Make/README/SUBMISSION files document the one-command workflow.

## Design movement
- Signal Operations Console (0.04): dark precision tooling with audit-grade density.
- Editorial compliance atlas (0.06): generous paper-like reading surfaces and report typography.
- Neon observatory (0.08): luminous telemetry panels and high-contrast monitoring cues.

Chosen: **Signal Operations Console**.

### Design movement
A calm, high-trust command center inspired by aviation dispatch systems and modern observability tools, not a generic SaaS dashboard.

### Core principles
1. Evidence before decoration: every metric points toward a trace, policy, or event.
2. Quiet hierarchy: deep graphite surfaces let mint, amber, and coral signals carry meaning.
3. Human-readable density: compact tables pair with spacious detail panels and predictable navigation.
4. Motion with purpose: transitions explain state changes, never distract from audit work.

### Color philosophy
Graphite is the neutral workspace. Mint is reserved for verified/compliant states, amber for attention, and coral for violations. A restrained iris accent marks navigation and selected controls. The palette should feel controlled rather than alarming.

### Layout paradigm
A persistent rail and a wide evidence canvas. Overview pages use an asymmetric first row: one large compliance pulse panel beside compact signal cards, followed by chart strips and a live incident rail. Detail pages use a sticky evidence index alongside a scrollable timeline.

### Signature elements
- The **SignalMark**: a small split-ring mark that suggests a call stream converging into a verified checkpoint.
- **Trace chips**: mono event IDs and sequence labels used as navigational anchors.
- **Compliance pulse**: a circular score treatment with a fine orbit line and a single large percentage.

### Interaction philosophy
Every clickable thing looks actionable without relying on color alone. Filters update immediately, replay is controllable with keyboard-friendly buttons, and evidence links scroll to and highlight the triggering event.

### Animation
Use short 160–260ms fades/slides, stagger rows by 30ms, and animate counters only on entry. Replay events arrive with a soft vertical lift; violation cards use a brief coral glow. Disable non-essential motion under `prefers-reduced-motion`.

### Typography system
Use Space Grotesk for display and headings, Inter for body copy, and JetBrains Mono for IDs, JSON, and metric labels. Headings use tight tracking; data labels use uppercase microtype with generous letter spacing.

### Brand essence
CallGuard is an explainable runtime verification console for teams responsible for safe voice-agent operations. Personality: precise, calm, accountable.

### Brand voice
Headlines sound direct and operational: “Prove every call stayed within policy.” CTAs are concrete: “Replay trace”, “Run benchmark”, “Inspect evidence”.

### Wordmark & logo
A split-ring `CG` mark with a small trailing event tick, paired with the CallGuard wordmark in Space Grotesk.

### Signature brand color
Signal Mint `#63E6BE`.
