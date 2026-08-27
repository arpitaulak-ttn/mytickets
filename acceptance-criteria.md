# Acceptance Criteria

## Assessment Status (2026-08-26)

| Category | Evidence |
| -------- | -------- |
| Core ticket features | Implemented; API ITs + manual UI |
| Stretch authentication | Implemented and verified (2026-08-27) |
| State machine | Unit tests + `TicketApiIT` (valid + 14 invalid transitions) |
| API on Publish | `/bin/mytickets/api/tickets` |
| UI components | `ticket-list`, `ticket-form`, `ticket-detail` |
| Integration tests | **33/33 passed** (`mvn verify -Plocal -pl it.tests` with Author + Publish) |
| Dispatcher E2E | Manual validation recorded in `test-results.md` |
| AEM restart persistence | Manual validation recorded in `test-results.md` |
| Documentation | Submission pack in repo |

Detailed test evidence: `test-results.md`.

---

## Core

* [x] A user can create a ticket through the UI on Publish.
* [x] A newly created ticket is persisted in AEM JCR on Publish.
* [x] A user can view a list of persisted tickets.
* [x] A user can open a ticket detail view.
* [x] A user can update ticket title.
* [x] A user can update ticket description.
* [x] A user can update ticket priority.
* [x] A user can reassign a ticket.
* [x] A user can add a comment to a ticket.
* [x] A user can view comments belonging to a ticket.
* [x] A user can search tickets using a keyword.
* [x] A user can filter tickets by status.
* [x] Ticket data survives an AEM restart on Publish.

## Field Updates

* [x] Field updates (title, description, priority, assignee) succeed regardless of ticket status.
* [x] Status cannot be changed through the field-update endpoint (`PATCH /bin/mytickets/api/tickets/{id}`).
* [x] Status changes are only possible through `POST /bin/mytickets/api/tickets/{id}/status`.

## State Machine

### Valid Transitions

* [x] `Open -> In Progress` succeeds.
* [x] `In Progress -> Resolved` succeeds.
* [x] `Resolved -> Closed` succeeds.
* [x] `Open -> Cancelled` succeeds.
* [x] `In Progress -> Cancelled` succeeds.

### Invalid Transitions

Every transition not listed above is invalid. The following examples must be rejected:

* [x] `Open -> Resolved` is rejected.
* [x] `Open -> Closed` is rejected.
* [x] `In Progress -> Open` is rejected.
* [x] `In Progress -> Closed` is rejected.
* [x] `Resolved -> Open` is rejected.
* [x] `Resolved -> In Progress` is rejected.
* [x] `Resolved -> Cancelled` is rejected.
* [x] `Closed -> Open` is rejected.
* [x] `Closed -> In Progress` is rejected.
* [x] `Closed -> Resolved` is rejected.
* [x] `Closed -> Cancelled` is rejected.
* [x] `Cancelled -> Open` is rejected.
* [x] `Cancelled -> In Progress` is rejected.
* [x] `Cancelled -> Resolved` is rejected.
* [x] `Cancelled -> Closed` is rejected.

For every invalid transition:

* [x] The backend rejects the request with HTTP `409`.
* [x] The ticket status remains unchanged.
* [x] A meaningful error is returned (`INVALID_STATUS_TRANSITION`).
* [x] The frontend displays a meaningful error.

## Validation

* [x] Missing ticket title is rejected by the backend.
* [x] Missing ticket description is rejected by the backend.
* [x] Invalid priority is rejected by the backend.
* [x] Invalid ticket status is rejected by the backend.
* [x] Invalid assignee is rejected by the backend (when provided).
* [x] Invalid `createdBy` is rejected by the backend. **Stretch:** client-supplied `createdBy` is rejected; server sets identity.
* [x] `assignedTo` is optional on ticket creation.
* [x] Missing comment message is rejected by the backend.
* [x] A comment cannot be added to a nonexistent ticket.
* [x] A nonexistent ticket cannot be updated.
* [x] Invalid identifiers are handled safely.
* [x] User IDs are validated against AEM `UserManager` (existence only).

## API

* [x] API endpoints are available on Publish at `/bin/mytickets/api/tickets`.
* [x] API endpoints return appropriate HTTP status codes.
* [x] Successful API responses have a consistent structure.
* [x] Error responses have a consistent structure.
* [x] Internal repository/JCR details are not exposed to clients.
* [x] State transitions are enforced by backend services.
* [x] Invalid status transitions return HTTP `409`.

## Error Handling

* [x] The UI shows a loading state while API requests are pending.
* [x] The UI shows an appropriate empty state when no tickets exist.
* [x] API failures produce a meaningful error message.
* [x] Backend validation errors are displayed to the user.
* [x] Invalid state transitions are displayed clearly.
* [x] A failed update does not incorrectly change the UI state.

## Search and Filtering

* [x] Keyword search returns matching tickets (title or description, case-insensitive).
* [x] Search handles no matching results.
* [x] Status filtering returns only tickets matching the selected status.
* [x] Search and status filtering can be combined (`?q=<keyword>&status=<status>`).

## Persistence

* [x] Tickets are persisted to JCR under `/content/mytickets/tickets/` on Publish.
* [x] Comments are persisted to JCR under each ticket's `comments/` child node.
* [x] Persisted tickets can be retrieved after application restart.
* [x] Persisted comments remain associated with their ticket.
* [x] Repository access uses a dedicated service user.

## AEM Topology

* [x] The application runs using the required Author/Publisher/Dispatcher topology.
* [x] Ticket UI and API are validated on Publish (canonical runtime).
* [x] Ticket API requests are routed appropriately through Dispatcher.
* [x] API responses are not incorrectly cached by Dispatcher (cache rules configured).
* [x] Repository access follows AEM security conventions (service user).

## Testing

* [x] Unit tests cover state machine, validation, and repository logic in `core`.
* [x] Integration tests target Publish (`localhost:4503`).
* [x] Integration tests exist for all valid state transitions.
* [x] Integration tests exist for invalid state transitions.
* [x] Integration tests verify that invalid transitions do not change ticket state.
* [x] Backend validation is tested.
* [x] Core API behaviour is tested.
* [x] Test results are recorded in `test-results.md`.

## Documentation

* [x] README contains setup instructions.
* [x] Database/persistence setup is documented.
* [x] Seed user setup is documented.
* [x] API contract is documented.
* [x] Data model is documented.
* [x] UI flow is documented.
* [x] Test strategy is documented.
* [x] Prompt history is included.
* [x] AI workflow is documented.
* [x] Debugging activity is documented where applicable.
* [x] Code review activity is documented.
* [x] Reflection is completed.
* [x] Final AI usage summary is completed.

## Security

* [x] No secrets are committed.
* [x] Sensitive production information is not included in prompts or repository artifacts.
* [x] Repository access uses a dedicated service user (not anonymous write).
* [x] User-provided input is validated by the backend.
* [x] **Stretch:** Authentication uses AEM native session; API authorization enforced server-side.
* [x] **Stretch:** Client cannot impersonate users via `createdBy`.
* [x] **Stretch:** No `adminResourceResolver` for ticket operations.

---

## Stretch — Authentication & Authorization

Evidence: unit tests (`TicketApiAuthorizationFilterTest`, `TicketAuthorizationServiceTest`, …), `TicketApiAuthIT` (during Stretch implementation), partial manual curl/browser validation. See `test-results.md`.

### Authentication

* [x] Unauthenticated API requests receive HTTP `401` (`UNAUTHORIZED`).
* [x] No custom login page is implemented (Granite login at `/libs/granite/core/content/login.html`).
* [x] No JWT or application-managed password handling.
* [x] Ticket pages use AEM CUG (`cq:cugEnabled`, `rep:cugPolicy` → `mytickets-users`).
* [x] Successful login returns the user to the ticket page via `resource` parameter.
* [x] Logout link uses `/system/sling/logout.html` with `resource` query parameter.

### Authorization — groups

* [x] Application groups `mytickets-users`, `mytickets-agents`, `mytickets-admins` created via repoinit with nesting.
* [x] Read API (`GET`) requires `mytickets-users` membership.
* [x] Mutation API (`POST`, `PATCH`) requires `mytickets-agents` or `mytickets-admins` membership.
* [x] Authenticated user without `mytickets-users` cannot access CUG-protected pages (AEM CUG).
* [x] `ticketuser` (users only) can list/read tickets via API; cannot create (HTTP `403`).
* [x] `agent1` / `admin` can create tickets via API.
* [x] Frontend write controls gated by `data-can-write` (UX only; backend enforces authorization).

### Identity & assignment

* [x] `createdBy` is derived from authenticated AEM user on the server (`TicketService`, `CommentService`).
* [x] Client-supplied `createdBy` is rejected (`RequestBodyParser` → HTTP `400` `VALIDATION_ERROR`).
* [x] `assignedTo` validated for AEM user existence and agent/admin group membership when provided.
* [x] Assignee dropdown populated via service user reading `mytickets-agents` group membership (not session-limited enumeration).

### Security constraints

* [x] No secrets committed to repository.
* [x] No `adminResourceResolver` for ticket operations.
* [x] No anonymous write to ticket content.
* [x] JCR persistence remains on dedicated service user `mytickets-service`.
* [x] Core state machine rules remain enforced (no auth bypass in status transitions).

### Dispatcher (Stretch)

* [x] Dispatcher filters allow ticket API (GET/POST/PATCH).
* [x] Dispatcher filters allow Granite login, Sling login, and logout paths.
* [x] Cache rules deny ticket API, ticket pages, and login paths.
* [x] Full Dispatcher login E2E — validated 2026-08-27 (`test-results.md`).
