# AI Prompts — Planning Phase

Prompt history grouped by lifecycle phase. Exact wording preserved where available from development sessions; otherwise marked as **summary**.

---

## Session: Repository inspection (pre-implementation)

### Prompt / Purpose

Understand the empty AEM archetype before writing application code.

### Context Provided

Empty `mytickets` repository; request to inspect modules, SDK version, Java version, test frameworks, OSGi, Dispatcher — **without modifying files**.

### Cursor Response Summary

Produced module map (`core`, `ui.apps`, `ui.config`, `ui.content`, `ui.frontend`, `it.tests`, `dispatcher`), identified SDK `2026.8.27673.20260811T193135Z-260700`, Java 11 in POM vs 21 in Cloud Manager file, archetype sample servlet/model, repoinit stub, frontend TypeScript stack.

### What I Accepted

Module boundaries and reuse of archetype patterns (FileVault packages, `AppAemContext`, path-bound servlets as target pattern).

### What I Changed

Used inspection output as input to planning docs rather than implementing immediately.

### What I Rejected

N/A (read-only session).

### Why

Needed factual baseline before architectural decisions.

### Validation

Manual review of Cursor's module table against `pom.xml` and directory structure.

---

## Session: Core scope alignment

### Prompt / Purpose (summary)

Read planning documents and identify where backend, API, persistence, UI, tests, and Dispatcher changes belong — still without implementation.

### Context Provided

`requirements-analysis.md`, `acceptance-criteria.md`, `implementation-plan.md`, `design-notes.md`, `api-contract.md`, `data-model.md`, `ui-flow.md`, `test-strategy.md`.

### Cursor Response Summary

Mapped features to modules; flagged Publisher as runtime target; noted Stretch exclusions.

### What I Accepted

Three-component UI model; Publisher-canonical ticket data; service-user persistence.

### What I Rejected

Treating Author as ticket data store; user lookup API in Core.

### Why

Ticket data is runtime application data; Author/Publish JCR are separate.

### Validation

Architecture challenge session (see below).

---

## Session: Challenge architectural recommendations

### Prompt / Purpose (summary)

> "Before updating planning documents, I want to challenge a few recommendations rather than automatically accepting them."

Topics: API execution environment (Publisher-only), editing closed/cancelled tickets, invalid transition HTTP code, user handling.

### Context Provided

Assignment topology (Author + Publisher + Dispatcher); planning assumptions.

### Cursor Response Summary

Defended Publisher-only for ticket runtime; recommended allowing field edits on any status; confirmed HTTP 409 for invalid transitions with backend enforcement.

### What I Accepted

Publisher canonical runtime; field updates regardless of status; 409 for invalid transitions; optional `assignedTo`; no auth in Core.

### What I Rejected

Initial hesitation to allow edits on closed tickets (after evaluation, allowed).

### Why

Simplest defensible Core behaviour aligned with assignment and testability.

### Validation

Updated all planning documents; locked baseline before coding.

---

## Session: Lock planning documents

### Prompt / Purpose (summary)

Update planning documents to reflect final decisions; **do not implement application functionality yet**.

### What I Accepted

Full planning doc refresh across eight files + README architecture sections.

### Validation

Document review; no Java ticket classes created in that step.

---

## Session: Java 21 / AEM SDK alignment

See `ai-prompts/implementation.md` (first entry) — planning-adjacent baseline work.

---

## Session: Assessment scope lock (post-implementation)

### Prompt / Purpose (summary)

Confirm Core vs Stretch boundaries before final documentation submission.

### Context Provided

Completed ticket features; assignment requires clear separation of implemented Core vs excluded Stretch.

### Cursor Response Summary

Documented exclusions: authentication, RBAC, pagination, sorting, Cypress, additional entities, Docker/CI unless implemented.

### What I Accepted

Stretch items remain explicitly out of scope in README, `acceptance-criteria.md`, and `requirements-analysis.md`.

### What I Rejected

Expanding scope during documentation phase to close evidence gaps (e.g. Cypress for Dispatcher).

### Why

Assessment integrity — documentation reflects actual delivery.

### Validation

`acceptance-criteria.md` Core checklist; `test-results.md` honest gaps (screenshots, Cypress only).

---

## Session: Stretch — Authentication architecture (summary)

**Prompt summary reconstructed from available development history.**

### Purpose

Implement Stretch authentication/authorization using AEM-native mechanisms; reject custom login and JWT.

### Cursor response (summary)

Proposed AEM Granite login + CUG for pages, group-based API authorization filter, server-derived `createdBy`, repoinit groups (`mytickets-users`, `mytickets-agents`, `mytickets-admins`), Dispatcher login rules.

### Human decision

Accepted AEM-native approach. Rejected JWT, custom login page, client `createdBy`, `adminResourceResolver`.

### Validation

`mvn test -pl core` (187 tests); partial curl/IT during implementation — see `test-results.md`.
