# UI Flow

## Stretch — Authentication Entry Flow

```text
User
  ↓
Ticket Page (CUG-protected)
  ↓
Authenticated?
  ├── No → AEM Granite Login (/libs/granite/core/content/login.html?resource=<page>)
  │          ↓
  │       Return to Ticket Page
  │
  └── Yes
        ↓
    In mytickets-users?
      ├── No → Access Denied (CUG)
      └── Yes → Ticket Application
                ↓
            Agent/Admin? (for mutations)
              ├── No → Read-only UI (list/view; API mutations → 403)
              └── Yes → Full write UI (create/edit/assign/status/comment)
```

**Authorization enforcement points:**

| Layer | Mechanism |
| ----- | --------- |
| Page access | AEM CUG (`mytickets-users`) |
| API read | `TicketApiAuthorizationFilter` → `requireTicketUser()` |
| API write | `TicketApiAuthorizationFilter` → `requireAgent()` |
| `createdBy` | `TicketService` / `CommentService` derive from session |
| UI write controls | `data-can-write` (UX only; not a security boundary) |

**Logout:** **Log out** link in component header → `/system/sling/logout.html?resource=<current-page>`.

---

## Overview

The Core UI is an internal support-ticket interface on **Publisher**, focused on fast ticket management.

### Technology

| Layer | Technology |
| ----- | ---------- |
| Page | AEM page in `ui.content` under `/content/mytickets/` |
| Component | HTL components `ticket-list`, `ticket-form`, `ticket-detail` in `ui.apps` |
| JavaScript / CSS | Webpack + JavaScript + SCSS in `ui.frontend` → clientlibs |
| API calls | `fetch()` to `/bin/mytickets/api/tickets` on Publish |

There is no user lookup API. Assignee dropdown options are populated server-side from `mytickets-agents` group members (Stretch).

### Entry Point

User navigates to the ticket management page on Publish. Unauthenticated users are redirected to Granite login by CUG. After login, AEM returns to the `resource` page.

### Primary Screens

1. Ticket List
2. Create Ticket
3. Ticket Detail

---

## Flow 1 — Ticket List

### User Action

User opens the ticket management page on Publish.

### API

```text
GET /bin/mytickets/api/tickets
```

### Loading

Display a loading indicator while the request is in progress.

### Success

Display tickets in a list/table: title, status, priority, assignee, creator, created date, updated date.

### Empty

Display a clear message when no tickets exist.

### Error

Display a meaningful API error and provide a retry option where appropriate.

---

## Flow 2 — Search

### User Action

User enters a keyword.

### API

```text
GET /bin/mytickets/api/tickets?q=<keyword>
```

Search matches title or description (case-insensitive).

### Success

Display matching tickets.

### Empty

Display: "No tickets matched your search."

### Error

Display the API error without losing the current UI context.

---

## Flow 3 — Status Filter

### User Action

User selects a status.

### API

```text
GET /bin/mytickets/api/tickets?status=<status>
```

Valid values: `Open`, `In Progress`, `Resolved`, `Closed`, `Cancelled`.

### Combined Search and Filter

```text
GET /bin/mytickets/api/tickets?q=<keyword>&status=<status>
```

### Success

Display tickets matching the criteria.

### Empty

Display a status-specific empty state.

---

## Flow 4 — Create Ticket

### User Action

User selects "Create Ticket".

### Form Fields

* title (required)
* description (required)
* priority (required: LOW, MEDIUM, HIGH, CRITICAL)
* assignee (optional — dropdown of agent users; visible when `canWrite`)

**Stretch:** `createdBy` is not a form field — server sets it from authenticated user.

### Authorization

* Create form and submit button enabled only when `data-can-write="true"` (agent/admin).
* API `POST` independently requires agent/admin group membership.

### API Error Handling (Stretch)

* HTTP `401` → redirect to Granite login with current page as `resource`.
* HTTP `403` → display error message (authenticated but not authorized).

### API

```text
POST /bin/mytickets/api/tickets
```

### Success

Display success feedback; navigate to ticket detail or list.

### Error

Display backend validation or API errors.

---

## Flow 5 — Ticket Detail

### User Action

User selects a ticket from the list.

### API

```text
GET /bin/mytickets/api/tickets/{id}
GET /bin/mytickets/api/tickets/{id}/comments
```

### Display

Title, description, priority, status, assignee, creator, timestamps, comments, and available status actions.

---

## Flow 6 — Edit Ticket

### User Action

User selects edit on the ticket detail view.

### Editable Fields

* title
* description
* priority
* assignee

Field edits are **permitted regardless of ticket status** (including Closed and Cancelled).

### API

```text
PATCH /bin/mytickets/api/tickets/{id}
```

Status cannot be changed through this endpoint.

### Success

Update the displayed ticket.

### Error

Keep the current data and display the failure.

---

## Flow 7 — Change Status

### User Action

User selects an available status action.

### API

```text
POST /bin/mytickets/api/tickets/{id}/status
```

### Valid Transitions

```text
Open -> In Progress
In Progress -> Resolved
Resolved -> Closed
Open -> Cancelled
In Progress -> Cancelled
```

Every other transition is invalid.

### Frontend Behaviour

The UI may hide obviously invalid actions, but it must not implement the authoritative state machine.

### Successful Transition

Update the displayed ticket status.

### Invalid Transition — HTTP 409

* Do not update the status optimistically.
* Display the backend error (`INVALID_STATUS_TRANSITION`).
* Reconcile ticket state if necessary.

---

## Flow 8 — Add Comment

### User Action

User enters a comment and submits it.

### API

```text
POST /bin/mytickets/api/tickets/{id}/comments
```

### Validation

Empty comments should not be submitted. Backend validates.

### Success

Display the new comment in the comment list.

### Error

Display a meaningful failure message.

---

## Flow 9 — General API Failure

```text
User Action
    ↓
Loading
    ↓
API Request (Publish)
    ↓
 ┌──┴──────────┐
 ↓             ↓
Success       Failure
 ↓             ↓
Update UI     Error State
```

The UI must not silently fail.

---

## Flow 10 — Invalid State Transition

```text
User requests transition
        ↓
Frontend sends POST /bin/mytickets/api/tickets/{id}/status
        ↓
Backend state machine validates
        ↓
   ┌────┴────┐
   ↓         ↓
 Valid     Invalid
   ↓         ↓
Update     HTTP 409
ticket       ↓
           Show error
           Status unchanged
```

The backend is the source of truth.

---

## UI Design Principles

* Keep the UI simple.
* Use existing archetype patterns (HTL + Webpack clientlibs).
* No React, Angular, or additional frameworks.
* No user lookup API — use documented seed user IDs.
* Provide meaningful feedback for all states.
* Do not duplicate backend business rules.
* Do not hide important API failures.
* Target Publish for all API calls and manual testing.

## Out of Scope

* Pagination and sorting controls
* User lookup / picker API beyond agent group membership
* Cypress / automated UI tests

## Implemented in Stretch (not in original Core scope)

* AEM native authentication (Granite login + CUG)
* Group-based authorization and protected API filter
* Server-derived `createdBy`
* Logout button
* Frontend auth-aware UX (`data-can-write`, 401 redirect)
