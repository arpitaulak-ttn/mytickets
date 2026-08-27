# Requirement Analysis

## Selected Project Option

**Project:** Support Ticket Management System
**Scope:** Core
**Primary Technology:** AEM as a Cloud Service / AEM SDK, Java 21, Sling, OSGi, HTL/JavaScript, JCR
**AI Development Tool:** Cursor

## My Understanding

The application is an internal support ticket management system that allows users to create, manage, search, and progress support tickets through a controlled lifecycle.

The solution is implemented as an **AEM as a Cloud Service** project using the standard AEM Maven archetype structure. It runs on the required topology:

* 1 Author
* 1 Publisher
* 1 Dispatcher

```text
Client
   |
Dispatcher
   |
Publisher  ← canonical runtime for ticket UI, API, and JCR data
   |
JCR (ticket runtime data)

Author  ← package deployment, OSGi configuration, content page setup
```

**Publisher is the canonical runtime** for ticket functionality. The ticket UI, API consumers, JCR ticket data, integration tests, and topology validation all target Publish. Author and Publish have separate JCR repositories; ticket data written on Author does not appear on Publish.

The OSGi bundle may register servlets on both instances (default archetype behaviour), but ticket operations are validated and accepted against **Publish** only.

Ticket data is **runtime application data** stored in JCR. It is not Author-managed content and is not replicated from Author to Publish.

AEM JCR is the persistence layer for tickets and comments. AEM OOTB users represent application users. There is no user-management UI and no authentication in Core.

The frontend uses the archetype stack (Webpack, JavaScript, SCSS, HTL, clientlibs). It provides a simple interface for managing tickets. Backend APIs handle validation, persistence, business rules, and state transitions.

The backend is the authoritative source for ticket state transitions. The frontend may hide obviously unavailable actions, but it must never be responsible for enforcing the state machine.

## Confirmed Architecture Baseline

The following decisions are locked for Core implementation:

| Decision | Value |
| -------- | ----- |
| AEM SDK | `2026.8.27673.20260811T193135Z-260700` |
| Java | 21 (Cloud Manager and local Maven compiler) |
| Canonical runtime | Publisher (`localhost:4503`) |
| Ticket JCR root | `/content/mytickets/tickets/` |
| API base path | `/bin/mytickets/api/tickets` (path-bound Sling servlets) |
| Repository access | Service user via repoinit + service-user mapper |
| User validation | `UserManager` existence check; **Stretch:** agent/admin group for `assignedTo` |
| Authentication | **Stretch:** AEM session + groups (`mytickets-users`, `mytickets-agents`, `mytickets-admins`) |
| `createdBy` | **Stretch:** server-derived from authenticated user |
| `assignedTo` on create | Optional; validated when provided |
| Field updates | Allowed regardless of ticket status |
| Status changes | Only via `POST /bin/mytickets/api/tickets/{id}/status` and state machine |
| Search | JCR-SQL2 `LIKE` on title/description (case-insensitive) |
| Dispatcher | Allow ticket API + login/logout paths; do not cache dynamic API/ticket/login responses |

### Technical Baseline (Validated)

Java and AEM SDK versions were aligned and validated before application implementation.

| Component | Previous | Final | Validated |
| --------- | -------- | ----- | --------- |
| Java (Maven compiler) | `release` 11 | `release` 21 | Yes — class file major version 65 |
| Java (Cloud Manager) | 21 | 21 | Unchanged |
| AEM SDK (`aem.sdk.api`) | `2026.8.27673.20260811T193135Z-260700` | `2026.8.27673.20260811T193135Z-260700` | Yes — property and artifact resolve |

**Why Java alignment was required:** `.cloudmanager/java-version` specified Java 21 while the archetype POM compiled to Java 11.

**Validation:** `mvn clean install` (BUILD SUCCESS), `mvn clean test -pl core` (5 tests, 0 failures), AEM Analyser passed via `all` module. See `implementation-plan.md` Phase 1 for full command list and results.

## Functional Requirements

### User

Users are seeded manually in AEM Security (no user-management UI, no repoinit for human users). Seed user creation is documented in README.

A user in the logical model contains:

* id
* name
* email
* role

In Core, API payloads reference users by **AEM user ID** only (`createdBy`, `assignedTo`). The `role` field is not validated or enforced (RBAC is out of scope). The backend validates that referenced user IDs exist in AEM via `UserManager`.

There is no user lookup API in Core. The UI uses documented seed user IDs.

### Ticket

A ticket contains:

* id
* title
* description
* priority
* status
* assignedTo
* createdBy
* createdAt
* updatedAt

The system must allow users to:

1. Create a ticket.
2. View a list of tickets.
3. Open a ticket detail view.
4. Update ticket title.
5. Update ticket description.
6. Update ticket priority.
7. Reassign a ticket.
8. Change ticket status through the defined state machine.
9. Search tickets using keywords.
10. Filter tickets by status.

Field updates (title, description, priority, assignee) are permitted for tickets in **any** status. Only status transitions are governed by the state machine.

### Comment

A comment contains:

* id
* ticketId
* message
* createdBy
* createdAt

Users must be able to add comments to a ticket and view its comments.

## State Machine

The ticket status lifecycle is strictly defined.

### Valid Transitions

```text
Open -> In Progress
In Progress -> Resolved
Resolved -> Closed
Open -> Cancelled
In Progress -> Cancelled
```

### Invalid Transitions

**Every transition not explicitly listed above is invalid.**

Invalid transitions must:

* be rejected by the backend with HTTP `409`
* leave the existing ticket status unchanged
* return a meaningful error response (`INVALID_STATUS_TRANSITION`)
* be handled clearly by the frontend

The state-machine rules must be implemented in backend/domain logic rather than only in the frontend.

## Non-Functional Requirements

### Persistence

Ticket and comment data must persist in AEM JCR on **Publish** and survive an AEM restart.

### Validation

Required fields must be validated by the backend.

The backend must reject invalid input regardless of whether frontend validation has already been performed.

`createdBy` and `assignedTo` (when provided) must reference existing AEM users.

### Error Handling

The backend must provide meaningful HTTP responses and structured error information.

The frontend must provide meaningful states for:

* validation errors
* API errors
* unavailable resources
* invalid status transitions
* empty results
* loading states

### Maintainability

Business logic should be separated from HTTP handling and repository access.

The implementation should follow existing AEM, Java, OSGi, and project conventions within the `com.mytickets` archetype structure.

### Security

No secrets, credentials, access tokens, or sensitive production information should be committed to the repository.

Repository access must use a dedicated service user via repoinit and service-user mapper configuration.

`createdBy` and `assignedTo` are client-supplied and not tied to the HTTP session (no authentication in Core).

### AEM Topology

The solution must support:

```text
Client
   |
Dispatcher
   |
Publisher
   |
JCR
```

Author is used for package deployment, OSGi configuration, and content page setup. It is not the canonical ticket runtime or datastore.

Dispatcher must route `/bin/mytickets/api/tickets*` requests to Publish and must not cache dynamic API responses.

The Core implementation will not attempt to solve synchronization of ticket data between multiple publisher environments.

## AEM-Specific Requirements

The solution must:

* run on AEM as a Cloud Service using the project AEM SDK version
* use Java 21
* use OSGi services for business logic in the `core` module
* use path-bound Sling Servlets (`@SlingServletPaths`) for `/bin/mytickets/api/tickets` endpoints
* use JCR for persistence under `/content/mytickets/tickets/`
* use a service user for repository access (repoinit + mapper in `ui.config`)
* validate user references via AEM `UserManager`
* keep HTTP/API handling separate from persistence
* avoid exposing internal JCR structures through APIs
* follow existing archetype conventions (`ui.apps`, `ui.frontend`, `ui.config`, etc.)
* configure Dispatcher to allow and not cache `/bin/mytickets/api/tickets*` endpoints
* pass AEM Analyser validation via the `all` module

## Assumptions

1. AEM JCR on Publish is the persistence store for tickets and comments.
2. The AEM archetype project provides the required build and deployment structure.
3. AEM OOTB/local users represent application users; seed users are created manually before testing.
4. User-management UI is outside Core scope.
5. Authentication and role-based authorization implemented in Stretch (AEM native).
6. ~~`createdBy` and `assignedTo` are client-supplied~~ → **Stretch:** `createdBy` server-derived; `assignedTo` client-supplied but validated.
7. `assignedTo` is optional on ticket creation.
8. Field updates are permitted regardless of ticket status; only status transitions are restricted.
9. Ticket data does not need to be synchronized between multiple publishers.
10. A simple internal application UI (HTL + clientlib JS) is sufficient.
11. Keyword search uses JCR-SQL2 `LIKE` on title and description without a custom Oak index at Core scale.
12. The frontend communicates with the backend through defined JSON APIs on Publish.
13. Publisher is the canonical runtime for ticket operations, UI, data, and integration tests.
14. Servlets may register on both Author and Publish, but ticket data and API validation target Publish only.

## Edge Cases

### Ticket Creation

* Missing title
* Missing description
* Invalid priority
* Missing creator
* Invalid assignee (when provided)
* Duplicate or invalid identifiers

### Ticket Updates

* Updating a nonexistent ticket
* Invalid field values
* Invalid assignee
* Updating fields on a Closed or Cancelled ticket (allowed — field updates are not restricted by status)

### State Changes

* Invalid transition (any transition not in the valid list)
* Transition from Closed
* Transition from Cancelled
* Repeating an already completed transition
* Concurrent or stale status updates

### Comments

* Empty message
* Missing creator
* Comment for nonexistent ticket
* Excessively large input

### Search

* Empty search (returns all tickets, or all matching status filter)
* No results
* Special characters
* Case differences (search is case-insensitive)
* Partial matches

### Persistence

* Missing repository node
* Repository access failure
* AEM restart
* Invalid/corrupt persisted data

## Core Scope Boundaries

The following are intentionally outside Core (some implemented in Stretch):

* User-management UI
* ~~Authentication implementation~~ → **Implemented in Stretch**
* ~~Role-based authorization~~ → **Implemented in Stretch (group-based)**
* User lookup API
* Pagination
* Sorting
* Priority/assignee filtering
* OpenAPI/Swagger
* Custom Oak indexes (unless runtime requires them)
* Cypress / full UI automation
* Multi-publisher data synchronization

These may be considered for future Stretch only after Core and auth Stretch are complete:

* Pagination
* Sorting
* Priority/assignee filtering beyond current dropdown
* OpenAPI/Swagger
* Custom Oak indexes (unless runtime requires them)
* Cypress / full UI automation
* Multi-publisher data synchronization

---

## Stretch — Authentication & Authorization (Implemented)

### Approach

* **AEM native authentication** — Granite login (`/libs/granite/core/content/login.html`); no custom login page, no JWT, no app-managed passwords.
* **Page protection** — Closed User Group on ticket pages; principal `mytickets-users`.
* **API protection** — `TicketApiAuthorizationFilter` on `/bin/mytickets/api/tickets*`.
* **Groups** — `mytickets-users` ⊃ `mytickets-agents` ⊃ `mytickets-admins` (repoinit nesting).
* **Identity** — `createdBy` server-derived; client cannot impersonate.
* **Assignment** — optional `assignedTo`; must exist and be agent/admin; assignee list via `mytickets-service`.
* **Not used** — `adminResourceResolver`, anonymous write, client-controlled roles.

### Rejected alternatives

* Custom login page / SPA auth
* JWT / OAuth application tokens
* Client-supplied `createdBy`
* Frontend-only authorization

### Updated assumptions (Stretch)

15. Authentication uses AEM session; backend authorization is authoritative.
16. `createdBy` is server-derived from `request.getRemoteUser()` / session identity.
17. `assignedTo` is validated for existence and agent/admin group membership.
18. Service user `mytickets-service` reads user/group data for assignee options only (not end-user impersonation).
