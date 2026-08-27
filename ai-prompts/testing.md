# AI Prompts — Testing Phase

---

## Session: Unit test strategy

### Prompt / Purpose (summary)

Define and implement unit tests for state machine, services, repositories, servlet.

### Context Provided

`test-strategy.md`; JUnit 5 + AEM Mock (`AppAemContext`).

### Cursor Response Summary

`TicketStateMachineTest` with parameterized invalid cases; service behaviour tests; servlet error mapping tests.

### What I Accepted

State machine as highest-priority unit coverage.

### Validation

```bash
mvn test -pl core
```

**Result:** 176 tests, 0 failures (2026-08-25).

---

## Session: Integration test suite (`TicketApiIT`)

### Prompt / Purpose (summary)

Prove API behaviour on Publish including full invalid-transition matrix.

### Cursor Response Summary

`TicketApiHttpSupport` helpers; tests for CRUD, search, filter, comments, 409 matrix, PATCH status rejection.

### What I Accepted

24 integration tests in `TicketApiIT`.

### Validation

```bash
mvn verify -Plocal -pl it.tests
```

**Result:** `TicketApiIT` — 24/24 passed on Publish (2026-08-25).

---

## Session: Publish URL integration tests

### Prompt / Purpose (summary)

Verify repository and mapped short URLs resolve on Publish.

### Cursor Response Summary

`TicketPageUrlIT` — 4 tests.

### Validation

4/4 passed (2026-08-25).

---

## Session: Full integration suite with Author running

### Prompt / Purpose (summary)

> "Author is running, can you try to verify `mvn verify -Plocal -pl it.tests` and update docs."

### Context Provided

AEM Author (`localhost:4502`) and Publish (`localhost:4503`) both running; earlier run failed when Author was down.

### Cursor Response Summary

Re-run full Failsafe suite; update `test-results.md`, README, and `test-strategy.md` with BUILD SUCCESS and per-class counts.

### What I Accepted

Full suite green including archetype `GetPageIT` (4) and `CreatePageIT` (1).

### What I Rejected

Reporting only ticket ITs as "complete" while archetype Author tests still failing.

### Why

Assessment requires honest full-suite evidence when Author is available.

### Validation

| Run | Time | Result |
| --- | ---- | ------ |
| 2026-08-25 ~14:21 | ~27 s | BUILD SUCCESS — 33/33 |
| 2026-08-25 14:39:35+05:30 | ~6 s | BUILD SUCCESS — 33/33 (re-verification) |

**Per-class breakdown (both successful runs):**

| Class | Tests | Target |
| ----- | ----- | ------ |
| `GetPageIT` | 4 | Author |
| `TicketPageUrlIT` | 4 | Publish |
| `CreatePageIT` | 1 | Author |
| `TicketApiIT` | 24 | Publish |

> **Earlier run (Author down):** BUILD FAILURE — 5 errors in `GetPageIT` / `CreatePageIT`. `TicketApiIT` and `TicketPageUrlIT` passed in all runs.

---

## Session: Manual Dispatcher E2E validation

### Prompt / Purpose (summary)

Candidate validated Dispatcher → Publisher routing after Core implementation (documented during assessment evidence phase).

### Context Provided

Local Dispatcher config deployed; Publisher with application packages; `filters.any` and `cache/rules.any` for `/bin/mytickets/api/tickets*`.

### Cursor Response Summary

Document manual validation in `test-results.md` and `acceptance-criteria.md` without inventing HTTP traces.

### What I Accepted

Record as **human validation (candidate)** — UI pages, API CRUD, short URLs, no incorrect caching.

### What I Rejected

Presenting manual checks as automated IT output.

### Why

No Dispatcher IT module in Core; config + live routing is valid manual evidence.

### Validation

Candidate confirmation; documented in `test-results.md` (2026-08-25). `acceptance-criteria.md` Dispatcher criterion checked.

---

## Session: AEM restart persistence validation

### Prompt / Purpose (summary)

Candidate validated ticket data survives Publish AEM restart (documented during assessment evidence phase).

### Context Provided

Tickets persisted under `/content/mytickets/tickets/` on Publish.

### Cursor Response Summary

Document procedure and pass result in `test-results.md` without fabricating ticket IDs.

### What I Accepted

Manual procedure: create ticket → confirm API/UI → restart Publish → confirm retrieval.

### What I Rejected

Claiming automated restart test exists in `it.tests`.

### Why

Restart testing is manual at Core scale; honest documentation required.

### Validation

Candidate confirmation; `acceptance-criteria.md` restart criteria checked (2026-08-25).

---

## Session: Frontend validation

### Prompt / Purpose (summary)

Manual and build validation of UI components (no Cypress in Core).

### Cursor Response Summary

Recommended curl + browser checks; `npm run prod` for clientlibs.

### What I Accepted

Manual UI validation across list, create, detail, status, and comments during implementation and UI/UX phase.

### What I Rejected

Claiming full UI test automation without Cypress execution.

### Why

Cypress module is Stretch / not executed for Core.

### Validation

`npm run prod`; browser checks on Publish; API behaviour covered by `TicketApiIT`.

---

## Known test gaps (honest)

- `mvn verify -Plocal -pl it.tests` requires **both** Author (`:4502`) and Publish (`:4503`) for a green full suite (archetype `GetPageIT` / `CreatePageIT`).
- No screenshot archive in repository.
- Cypress / `ui.tests` not executed (Stretch).

**Stretch auth gaps (2026-08-26):** Closed by candidate verification on 2026-08-27 — see `test-results.md`.

---

## Session: Stretch — Auth testing (summary)

**Prompt summary reconstructed from available development history.**

### Purpose

Add unit and integration tests for authentication/authorization; run verification checklist.

### Cursor response (summary)

`TicketApiAuthorizationFilterTest`, `TicketApiAuthIT`, `AuthTestSupport`, updated servlet/service tests; `mvn test -pl core` 187 pass.

### Human decision

Require actual test execution before claiming pass; document IT gaps honestly.

### Validation

`mvn test -pl core` — 187/0/0 (2026-08-26). Full IT suite including Stretch auth — verified 2026-08-27 (`test-results.md`).
