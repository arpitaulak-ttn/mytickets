# Test Results

This document records **executed** test runs only. Results not run locally are marked as not executed.

**Last execution date:** 2026-08-25  
**Environment:** macOS, Java 21, AEM Author on `localhost:4502`, AEM Publish on `localhost:4503`

---

## Unit Tests — `core`

**Command:**

```bash
mvn test -pl core
```

**Result:** BUILD SUCCESS

| Metric | Value |
| ------ | ----- |
| Tests run | 176 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |

### Notable test classes

| Class | Tests | Focus |
| ----- | ----- | ----- |
| `TicketStateMachineTest` | 23 | All valid + invalid transitions |
| `TicketServiceBehaviorTest` | 33 | Service-layer behaviour |
| `TicketCommentPersistenceLayerTest` | 27 | Ticket + comment persistence |
| `TicketsApiServletTest` | 15 | Servlet mapping and error responses |
| `TicketServiceTest` | 18 | Ticket service operations |
| `TicketUiPathSupportTest` | 6 | Author vs Publish URL mapping in models |
| `JcrTicketRepositoryPersistenceTest` | 3 | JCR ticket repository |
| `JcrCommentRepositoryPersistenceTest` | 5 | JCR comment repository |
| `UserValidationServiceTest` | 4 | UserManager validation |

### State machine unit evidence

`TicketStateMachineTest` covers:

**Valid transitions (asserted):**

| From | To |
| ---- | -- |
| Open | In Progress |
| In Progress | Resolved |
| Resolved | Closed |
| Open | Cancelled |
| In Progress | Cancelled |

**Invalid transitions (asserted via `InvalidStatusTransitionException`):**

Includes Open→Resolved, Open→Closed, In Progress→Open, In Progress→Closed, Resolved→Open, Resolved→In Progress, Resolved→Cancelled, Closed→*, Cancelled→* (representative invalid set in unit tests).

---

## Integration Tests — `it.tests`

**Command:**

```bash
mvn verify -Plocal -pl it.tests
```

**Overall result:** BUILD SUCCESS

**Last verified:** 2026-08-25T14:39:35+05:30 (Author + Publish running)

| Class | Tests | Failures | Errors | Notes |
| ----- | ----- | -------- | ------ | ----- |
| `GetPageIT` | 4 | 0 | 0 | Archetype boilerplate; Author (`localhost:4502`) |
| `TicketPageUrlIT` | 4 | 0 | 0 | Publish short URLs |
| `CreatePageIT` | 1 | 0 | 0 | Archetype boilerplate; Author |
| `TicketApiIT` | 24 | 0 | 0 | Ticket API on Publish (`localhost:4503`) |

**Integration total:** 33 tests, 33 passed, 0 failed.  
**Build time:** ~6 s (2026-08-25T14:39:35+05:30 run).

> **Earlier run (same day, ~14:21):** First successful full suite after Author was started — same 33/33 result.  
> **Earlier run (same day, Author down):** BUILD FAILURE — 5 errors in `GetPageIT` / `CreatePageIT`. Ticket tests (`TicketApiIT`, `TicketPageUrlIT`) passed in all runs.

### State machine integration evidence (`TicketApiIT`)

**Valid transitions (HTTP 200, status persisted):**

| Test method | Transition path |
| ----------- | --------------- |
| `validStatusTransitionsThroughApi` | Open → In Progress → Resolved → Closed |
| `openToCancelledIsValid` | Open → Cancelled |
| `inProgressToCancelledIsValid` | Open → In Progress → Cancelled |

**Invalid transitions (HTTP 409, status unchanged):**

`invalidTransitionsReturn409AndLeaveStatusUnchanged` asserts **14 invalid transitions** from each terminal/intermediate state, including:

| Current | Requested (sample) | HTTP | Error code | Status unchanged |
| ------- | ------------------ | ---- | ---------- | ---------------- |
| Open | Resolved | 409 | `INVALID_STATUS_TRANSITION` | Yes |
| Open | Closed | 409 | `INVALID_STATUS_TRANSITION` | Yes |
| In Progress | Open | 409 | `INVALID_STATUS_TRANSITION` | Yes |
| In Progress | Closed | 409 | `INVALID_STATUS_TRANSITION` | Yes |
| Resolved | Open | 409 | `INVALID_STATUS_TRANSITION` | Yes |
| Resolved | In Progress | 409 | `INVALID_STATUS_TRANSITION` | Yes |
| Resolved | Cancelled | 409 | `INVALID_STATUS_TRANSITION` | Yes |
| Closed | Open | 409 | `INVALID_STATUS_TRANSITION` | Yes |
| Cancelled | Open | 409 | `INVALID_STATUS_TRANSITION` | Yes |
| *(and additional Closed/Cancelled outbound cases in same test)* | | | | |

**PATCH status rejection:**

`patchRejectsStatusChange` — `PATCH` with `{ "status": "Closed" }` returns HTTP 400 (`VALIDATION_ERROR`); ticket remains `Open`.

### Other API integration evidence (selected)

| Test | Result |
| ---- | ------ |
| `createTicketReturns201AndPersists` | 201 + GET confirms persistence |
| `updateTicketFieldsReturns200` | Field update without status change |
| `updateClosedTicketFieldsSucceeds` | Fields editable when status is Closed |
| `searchByKeywordIsCaseInsensitive` | `q` parameter |
| `filterByStatusReturnsMatchingTickets` | `status` parameter |
| `combineSearchAndStatusFilter` | Combined `q` + `status` |
| `createTicketRejectsUnknownUser` | 404 `USER_NOT_FOUND` |
| `addAndRetrieveComments` | Comment create + list |

### Publish URL integration evidence (`TicketPageUrlIT`)

| Test | URL | Expected |
| ---- | --- | -------- |
| `repositoryTicketListPageResolvesOnPublish` | `/content/mytickets/us/en/tickets.html` | 200 |
| `mappedShortTicketListPageResolvesOnPublish` | `/us/en/tickets.html` | 200 |
| *(detail/create short URL tests)* | mapped paths | 200 |

---

## Full Reactor Build

**Command:** `mvn clean install`  
**Status:** Executed during Phase 1 baseline alignment (see `implementation-plan.md`). Not re-run for this documentation update on 2026-08-25.

---

## Manual / UI Validation

| Area | Status | Notes |
| ---- | ------ | ----- |
| Ticket list UI on Publish | Validated | Browser check during UI/UX phase; API covered by ITs |
| Create ticket flow | Validated | Functional testing during implementation |
| Detail / status / comments | Validated | API IT covers backend; UI exercised manually |
| Dispatcher E2E | **Validated (manual)** | Candidate verified Dispatcher → Publisher routing (see below) |
| Persistence across AEM restart | **Validated (manual)** | Candidate verified ticket data survives Publish restart (see below) |

### Dispatcher E2E — manual validation

**Type:** Human validation (candidate)  
**Date:** 2026-08-25  
**Prerequisites:** Local Dispatcher configuration deployed; Publisher running with application packages installed.

**Validated:**

| Check | Result |
| ----- | ------ |
| Ticket UI pages reachable through Dispatcher (short URLs) | Pass |
| Ticket API (`/bin/mytickets/api/tickets`) reachable through Dispatcher | Pass |
| API write operations (create/update) succeed through Dispatcher | Pass |
| API responses reflect current data (not incorrectly cached) | Pass |

Configuration under test: `dispatcher/src/conf.dispatcher.d/filters/filters.any` (allow GET/POST/PATCH on `/bin/mytickets/api/tickets*`) and `cache/rules.any` (no-cache for `/bin/mytickets/api/tickets*`).

### AEM restart persistence — manual validation

**Type:** Human validation (candidate)  
**Date:** 2026-08-25  
**Target:** AEM Publish (`localhost:4503`)

**Procedure:**

1. Create a ticket on Publish (UI or API).
2. Confirm ticket persisted under `/content/mytickets/tickets/` and retrievable via `GET /bin/mytickets/api/tickets/{id}`.
3. Restart the Publish AEM instance.
4. After restart, confirm the same ticket is still retrievable via API and visible in the ticket list UI.

**Result:** Pass — ticket data and comments survived Publish restart.

---

## UI Automation (`ui.tests`)

**Status:** Not executed (Stretch / not Core). Cypress module exists from archetype only.

---

## Known Gaps

1. No automated visual regression tests.
2. No screenshot archive committed to the repository.
3. Cypress / `ui.tests` not executed (Stretch).
