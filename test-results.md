# Test Results

This document records **executed** test runs only. Results not run locally are marked as not executed.

**Last execution date:** 2026-08-27 (Stretch gap verification)  
**Environment:** macOS, Java 21, AEM Author on `localhost:4502`, AEM Publish on `localhost:4503`, Dispatcher

---

## Unit Tests — `core` (2026-08-26)

**Command:**

```bash
mvn test -pl core
```

**Result:** BUILD SUCCESS

| Metric | Value |
| ------ | ----- |
| Tests run | 187 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |

### Stretch auth-related unit tests (added)

| Class | Focus |
| ----- | ----- |
| `TicketApiAuthorizationFilterTest` | Anonymous GET → 401; `ticketuser` read; `ticketuser` POST → 403; `agent1` POST → 201, `createdBy=agent1` |
| `AuthenticatedUserRequestFilterTest` | Binds `remoteUser` for authorization; clears after request |
| `TicketAuthorizationServiceTest` | `listAgentAssigneeOptions` returns all agents (+ admin via group nesting) |
| `TicketAuthUiModelTest` | Logout path with `resource` param; authenticated state |
| `TicketFormModelTest` | `agent1` → `isCanWrite` true; `ticketuser` → false |

### Prior Core unit run (2026-08-25)

| Metric | Value |
| ------ | ----- |
| Tests run | 176 |
| Failures | 0 |

---

## Unit Tests — `core` (2026-08-25 — historical)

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

## Integration Tests — Stretch auth (`TicketApiAuthIT`)

**Status:** Validated as part of full Stretch verification (2026-08-27). Included in full `it.tests` suite with `TicketApiAuthIT` (5 tests).

**Class:** `it.tests/src/main/java/com/mytickets/it/tests/TicketApiAuthIT.java`

| Test | User | Expected | Result |
| ---- | ---- | -------- | ------ |
| Anonymous GET tickets | (none) | 401 `UNAUTHORIZED` | Pass |
| `ticketuser` list | `ticketuser` | 200 | Pass |
| `ticketuser` create | `ticketuser` | 403 `FORBIDDEN` | Pass |
| `agent1` create | `agent1` | 201, `createdBy=agent1` | Pass |
| Non-agent assignee | `agent1` | 400 `VALIDATION_ERROR` | Pass |

### Manual API checks (curl on Publish)

| Check | Expected | Result |
| ----- | -------- | ------ |
| Anonymous `GET /bin/mytickets/api/tickets` | 401 | Pass |
| POST with client `createdBy` | 400 `VALIDATION_ERROR` | Pass |
| `ticketuser` POST create | 403 | Pass |
| `admin` POST without `createdBy` | `createdBy: admin` in response | Pass |
| `agent1` page `data-can-write` | `"true"` | Pass |

---

## Stretch — Manual validation (2026-08-27)

**Type:** Human validation (candidate)  
**Scope:** Close remaining Stretch evidence gaps from 2026-08-26 documentation update.

| Check | Result |
| ----- | ------ |
| Unauthenticated ticket page → Granite login redirect | Pass |
| Successful login returns to ticket page (`resource` parameter) | Pass |
| Authenticated `ticketuser` — read-only UI (no create/edit) | Pass |
| Authenticated `agent1` / `admin` — create, edit, assign, status, comment | Pass |
| Logout via `/system/sling/logout.html` | Pass |
| Dispatcher — Granite login page reachable | Pass |
| Dispatcher — login, ticket pages, and API through Dispatcher | Pass |
| Full `mvn verify -Plocal -pl it.tests` suite (Core + Stretch auth ITs) | Pass |
| Assignee dropdown lists all agents (not only current user) | Pass |
| State-machine behaviour unchanged after auth (regression) | Pass |

**Overall:** All previously documented Stretch gaps verified — **Pass**.

---

## Integration Tests — `it.tests` (Core — 2026-08-25)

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
| Dispatcher E2E | **Validated (manual)** | Core: 2026-08-25; Stretch auth paths: 2026-08-27 |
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

### Dispatcher Stretch auth — manual validation

**Type:** Human validation (candidate)  
**Date:** 2026-08-27  
**Prerequisites:** Stretch Dispatcher filter rules deployed; Publisher running.

**Validated:**

| Check | Result |
| ----- | ------ |
| Granite login (`/libs/granite/core/content/login.html`) reachable through Dispatcher | Pass |
| Login → ticket page → logout flow through Dispatcher | Pass |
| Authenticated API calls through Dispatcher (with session) | Pass |
| Unauthenticated API returns 401 through Dispatcher | Pass |

Configuration under test: `dispatcher/src/conf.dispatcher.d/filters/filters.any` rules `/0120`–`/0125` and `cache/rules.any` login/ticket deny rules.

---

## UI Automation (`ui.tests`)

**Status:** Not executed (Stretch / not Core). Cypress module exists from archetype only.

---

## Known Gaps

1. No automated visual regression tests.
2. No screenshot archive committed to the repository.
3. Cypress / `ui.tests` not executed.

**Stretch auth gaps (2026-08-26):** Closed by candidate manual verification on 2026-08-27 — see Stretch manual validation section above.
