# Test Strategy

## Test Scope

The Core test strategy proves business correctness across the API, backend services, state machine, and JCR persistence on **Publisher**.

The highest-priority area is the ticket status state machine.

## Test Tiers

| Tier | Module | Framework | Target |
| ---- | ------ | --------- | ------ |
| Unit | `core` | JUnit 5, Mockito, AEM Mock (`AppAemContext`) | No AEM instance required |
| Integration | `it.tests` | JUnit 4, AEM Cloud Testing Clients, Maven Failsafe | **Publish** (`localhost:4503`) |
| Manual UI | Browser | Manual validation on Publish | Publish |
| UI automation | `ui.tests` | Cypress | **Stretch — not Core** |

## Unit Tests (`core`)

Location: `core/src/test/java/com/mytickets/core/`

Use `AppAemContext` for repository-level tests.

### Coverage

* State machine: all valid and invalid transitions
* Domain validation: required fields, priority enum, status enum
* User validation logic (mocked `UserManager`)
* Repository operations with AEM Mock
* Servlet error mapping (status codes, error JSON structure)

### Command

```text
mvn clean test
```

## Integration Tests (`it.tests`)

Location: `it.tests/src/main/java/com/mytickets/it/tests/*IT.java`

**Executed results:** See `test-results.md` (2026-08-25).

| Class | Status |
| ----- | ------ |
| `TicketApiIT` | 24/24 passed on Publish |
| `TicketPageUrlIT` | 4/4 passed on Publish |
| `GetPageIT` | 4/4 passed (requires Author `:4502`) |
| `CreatePageIT` | 1/1 passed (requires Author `:4502`) |

**Full suite:** `mvn verify -Plocal -pl it.tests` — BUILD SUCCESS, 33/33 (last verified 2026-08-25T14:39:35+05:30; Author + Publish required).

**Manual validation (candidate):** Dispatcher E2E and AEM restart persistence — recorded in `test-results.md`.

Integration tests make HTTP calls to AEM via AEM Cloud Testing Clients.

### Target Instance

**Publish (`localhost:4503`)** is the canonical target for all ticket API integration tests.

Author (`localhost:4502`) is not used for ticket data tests. Author and Publish have separate JCR repositories.

### Prerequisites

1. AEM SDK running locally with Author (4502) and Publish (4503).
2. Deploy packages to Publish:

```text
mvn clean install -PautoInstallSinglePackagePublish
```

3. Seed users `agent1`, `agent2`, and `agent3` are created via repoinit when `ui.config` is deployed (`admin` exists OOTB).

### Command

```text
mvn clean verify -Plocal -pl it.tests
```

Override Publish URL if needed:

```text
mvn clean verify -Plocal -pl it.tests -Dit.publish.url=http://localhost:4503
```

## State Machine Tests (Mandatory)

### Valid Transitions

Each must succeed (HTTP `200`):

| Current Status | Requested Status | Expected |
| -------------- | ---------------- | -------- |
| Open           | In Progress      | Success  |
| In Progress    | Resolved         | Success  |
| Resolved       | Closed           | Success  |
| Open           | Cancelled        | Success  |
| In Progress    | Cancelled        | Success  |

### Invalid Transitions

**Every transition not listed above must be rejected** (HTTP `409`).

| Current Status | Requested Status | Expected |
| -------------- | ---------------- | -------- |
| Open           | Resolved         | Rejected |
| Open           | Closed           | Rejected |
| In Progress    | Open             | Rejected |
| In Progress    | Closed           | Rejected |
| Resolved       | Open             | Rejected |
| Resolved       | In Progress      | Rejected |
| Resolved       | Cancelled        | Rejected |
| Closed         | Open             | Rejected |
| Closed         | In Progress      | Rejected |
| Closed         | Resolved         | Rejected |
| Closed         | Cancelled        | Rejected |
| Cancelled      | Open             | Rejected |
| Cancelled      | In Progress      | Rejected |
| Cancelled      | Resolved         | Rejected |
| Cancelled      | Closed           | Rejected |

For every invalid transition, verify:

1. Backend rejects with HTTP `409`.
2. Error body contains `INVALID_STATUS_TRANSITION`.
3. Ticket status remains unchanged (re-fetch and assert).

## API / Integration Tests

### Ticket Creation

* Valid creation succeeds (HTTP `201`)
* Required fields enforced
* Invalid priority rejected
* Invalid assignee rejected
* Missing `createdBy` rejected
* `assignedTo` optional (creation without assignee succeeds)
* Created ticket persisted and retrievable

### Ticket Retrieval

* Existing ticket retrieved (HTTP `200`)
* Nonexistent ticket returns HTTP `404`

### Ticket Update

* Editable fields updated (HTTP `200`)
* Field update on Closed ticket succeeds (field updates not restricted by status)
* Status not changeable via PATCH
* Invalid data rejected
* Nonexistent ticket returns HTTP `404`

### Comments

* Valid comment created (HTTP `201`)
* Empty comment rejected
* Comment on nonexistent ticket rejected
* Comments retrievable for a ticket

### Search

* Keyword returns matching tickets (title or description)
* Case-insensitive matching
* No matches returns empty `items` array
* Combined `q` + `status` filter works

### Status Filter

* Filtering by each valid status works
* No-match filter returns empty result
* Invalid status value returns HTTP `400`

## Persistence Tests

Verify on Publish:

* Created ticket exists in JCR under `/content/mytickets/tickets/`
* Updated values persist
* Comments persist under ticket's `comments/` node
* Comments remain associated with their ticket
* Data retrievable after AEM restart (where practical)

## Frontend Validation (Manual)

Manual browser testing on Publish covers:

* Ticket list, search, status filter
* Ticket creation, detail, editing, reassignment
* Status changes (valid and invalid)
* Comments
* Loading, empty, error, and invalid-transition states

Cypress UI automation is Stretch, not Core.

## Error-Path Testing

* Invalid request payload
* Missing required fields
* Invalid identifiers
* Nonexistent ticket
* Nonexistent user
* Invalid status transition (HTTP `409`, status unchanged)
* Repository failure where practical

## Test Quality Principles

Tests should:

* verify observable behaviour
* verify important business rules
* avoid relying unnecessarily on implementation details
* fail when business behaviour is incorrect
* remain readable

Tests should not be added solely to increase code coverage.

## Out of Scope (remaining Stretch)

* Pagination and sorting
* User CRUD / user-management UI
* Multi-publisher synchronization
* Performance / load testing
* Cypress / full end-to-end browser automation

---

## Stretch — Authentication & Authorization Testing

### Unit / AEM Mock (`core`)

| Area | Test classes |
| ---- | ------------ |
| API filter | `TicketApiAuthorizationFilterTest` |
| Request identity binding | `AuthenticatedUserRequestFilterTest` |
| Group / assignee logic | `TicketAuthorizationServiceTest` |
| Auth UI model | `TicketAuthUiModelTest` |
| Model `canWrite` | `TicketFormModelTest` (agent vs ticketuser) |
| Servlet rejection of client `createdBy` | `TicketsApiServletTest` |
| Service auth + assignee | `TicketServiceTest`, `TicketServiceBehaviorTest`, `CommentServiceTest`, `CommentServiceBehaviorTest` |

**Support:** `AuthTestSupport` mocks `UserManager` group membership and registers test `AuthenticatedUserSource`.

### Integration (`it.tests`)

| Class | Focus |
| ----- | ----- |
| `TicketApiAuthIT` | Anonymous 401; read-only user; agent create; assignee validation |
| `TicketApiIT` (updated) | `createTicketIgnoresClientCreatedBy`, `createCommentRejectsClientCreatedBy` |

Uses `CQClient` with repoinit seed users against Publish.

### Manual validation (Stretch)

| Scenario | Method |
| -------- | ------ |
| Unauthenticated API | curl without credentials |
| Client `createdBy` rejection | curl POST with `createdBy` field |
| Agent vs read-only user | curl with `-u user:pass` |
| `data-can-write` in HTML | curl page as agent |
| CUG login redirect | Browser — validated 2026-08-27 |
| Dispatcher login path | Browser through Dispatcher — validated 2026-08-27 |

### Regression

* All Core state-machine ITs must continue to pass (`TicketApiIT` transition tests).
* Core unit count increased from 176 → 187 with auth tests; no Core behaviour removed.

## Test Execution Summary

| Command | Purpose |
| ------- | ------- |
| `mvn clean test` | Unit tests (`core`) |
| `mvn clean install -PautoInstallSinglePackagePublish` | Deploy to Publish |
| `mvn clean verify -Plocal -pl it.tests` | Integration tests on Publish |
| `cd ui.frontend && npm run prod` | Frontend build |

Results are recorded in `test-results.md` after execution. No result is documented as passing until actually executed.

## AEM Analyser

Static analysis runs automatically during `mvn clean install` via the `aemanalyser-maven-plugin` in the `all` module.
