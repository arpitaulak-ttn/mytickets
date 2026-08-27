# Design Notes

## Architecture Overview

The Core application runs on **AEM as a Cloud Service** using the standard `com.mytickets` Maven archetype.

```text
                    ┌──────────────┐
                    │    Browser   │
                    └──────┬───────┘
                           │
                           ▼
                    ┌──────────────┐
                    │  Dispatcher  │  allow /bin/mytickets/api/tickets*; no cache
                    └──────┬───────┘
                           │
                           ▼
                    ┌──────────────┐
                    │   Publisher  │  ← canonical runtime
                    │              │
                    │ HTL / JS     │
                    │ Sling API    │
                    │ OSGi Services│
                    │ Service User │
                    └──────┬───────┘
                           │
                           ▼
                    ┌──────────────┐
                    │     JCR      │
                    │ /content/    │
                    │ mytickets/   │
                    │ tickets/     │
                    └──────────────┘

                    ┌──────────────┐
                    │    Author    │  package deploy, OSGi config,
                    │              │  content page setup only
                    └──────────────┘
```

**Publisher is the canonical runtime** for ticket UI, API consumption, JCR ticket data, integration tests, and topology validation.

The OSGi bundle registers servlets on both Author and Publish (default behaviour). Ticket data on Author and Publish are **separate JCR repositories** — ticket operations are validated against Publish only.

Ticket data is **runtime application data**, not Author-managed content. It is not replicated from Author to Publish.

## Technology Baseline

| Component | Version | Status |
| --------- | ------- | ------ |
| Platform | AEM as a Cloud Service | Confirmed |
| AEM SDK | `2026.8.27673.20260811T193135Z-260700` | Validated (property unchanged; artifact resolves) |
| Java | 21 | Validated (POM updated from 11; build and tests pass) |
| Backend | OSGi bundle (`core` module), path-bound Sling Servlets | Planned |
| Persistence | JCR on Publish | Planned |
| Frontend | Webpack 5, JavaScript, SCSS, HTL, clientlibs | Confirmed (archetype) |
| Testing | JUnit 5 + AEM Mock (unit); JUnit 4 + AEM Cloud Testing Clients (IT on Publish) | Confirmed (archetype) |

Java alignment: `pom.xml` compiler `release` and enforcer minimum updated 11 → 21; `it.tests/pom.xml` compiler source/target updated 11 → 21. Validated with `mvn clean install` (BUILD SUCCESS) and `mvn clean test -pl core` (5 tests, 0 failures). See `implementation-plan.md` Phase 1 for full validation record.

## Frontend Design

The frontend uses the archetype stack: **Webpack + JavaScript + SCSS** compiled into clientlibs, rendered via **native AEM HTL components** in `ui.apps`. The UI is **not** a standalone SPA — it is three author-placeable components on Publish pages.

### Design Principles

| Principle | Implication |
| --------- | ----------- |
| **AEM-native** | Three HTL components on editable template pages — not a monolithic frontend application |
| **Backend authoritative** | No client-side state machine; no client-side user or ticket validation rules |
| **Thin server, rich client** | HTL renders shell + author configuration; JS calls the API and renders dynamic data |
| **Publish runtime** | All `fetch()` calls target Publish; ticket data is not Author-managed content |
| **Separation of concerns** | List, Form, and Detail are separate components (and separate pages) |

The JS layer uses `fetch()` to call `/bin/mytickets/api/tickets` endpoints on Publish.

There is no user lookup API. The UI uses documented seed user IDs (dialog-configured dropdown or text input with server-side validation via the API).

### Archetype Integration

The ticket components follow existing archetype conventions:

| Layer | Location | Role |
| ----- | -------- | ---- |
| HTL components | `ui.apps/.../components/ticket-{list,form,detail}/` | Markup shell, `data-cmp-is` hooks, author config as data attributes |
| Sling Models | `core/.../models/Ticket{List,Form,Detail}Model.java` | Author dialog config only — **not** ticket data |
| JS / SCSS | `ui.frontend/src/main/webpack/components/` | API calls, DOM rendering, user interaction |
| Clientlibs | `mytickets.site` (via existing Webpack → `clientlib-site` pipeline) | Single site bundle includes all ticket scripts |
| Pages | `ui.content` under `/content/mytickets/` | One primary component per page |
| Policies | `conf/mytickets/settings/wcm/policies/` | Whitelist components in container policies |

Component JS follows the `helloworld` pattern: `data-cmp-is` bootstrapping, `data-cmp-hook-*` element hooks, `MutationObserver` for author-mode re-init.

### Page Topology

Three Publish pages (editable template `page-content`), each with one primary component:

| Page | Example path | Component | Purpose |
| ---- | ------------ | --------- | ------- |
| Ticket List | `/content/mytickets/us/en/tickets` | `ticket-list` | Browse, search, filter |
| Create Ticket | `/content/mytickets/us/en/tickets/create` | `ticket-form` | Create mode |
| Ticket Detail | `/content/mytickets/us/en/tickets/detail` | `ticket-detail` | View, edit fields, transition status, comments |

Navigation between pages uses **query parameters**, not client-side routing:

* List → Detail: `detail.html?ticketId=ticket-123`
* List → Create: `create.html`
* Detail → List: `tickets.html`
* Field edits happen inline on the Detail page (`PATCH`) — no separate edit page

Publish short URLs are supported via `config.publish` bidirectional resource resolver mapping (`/content/mytickets/:/`).

### Component 1 — Ticket List

**Resource type:** `mytickets/components/ticket-list`

#### Responsibilities

| Layer | Responsibility |
| ----- | -------------- |
| **Component** | Search/filter UI shell, results table, loading/empty/error states, links to detail/create pages |
| **HTL** | Static markup scaffold, author labels, `data-*` config attributes, accessibility structure |
| **Sling Model** | Expose author config only — **not** ticket data |
| **Client JS** | `GET /bin/mytickets/api/tickets`, render rows, debounced search, status filter, handle API errors |
| **API** | `GET /bin/mytickets/api/tickets`, `GET /bin/mytickets/api/tickets?q=…`, `GET /bin/mytickets/api/tickets?status=…`, combined `q` + `status` |

#### HTL (`ticket-list.html`)

* Root: `<section class="cmp-ticket-list" data-cmp-is="ticket-list">`
* Semantic regions: search bar, status filter, results table/list, status messages
* Config via data attributes: `data-api-base`, `data-detail-page`, `data-create-page`
* **No ticket rows in HTL** — JS populates after fetch

#### Sling Model (`TicketListModel`)

Thin configuration adapter:

* `apiBasePath` — dialog, default `/bin/mytickets/api/tickets`
* `detailPagePath` — dialog path picker
* `createPagePath` — dialog path picker
* `defaultStatusFilter` — optional dialog select
* `resultsHeading`, `emptyMessage` — dialog text fields

Does **not** call `TicketService` or ticket repositories.

#### Client JS (`ticket-list.js`)

* On init: `fetch(apiBase)` → render items
* Search input → debounced `fetch(apiBase?q=…&status=…)`
* Status filter change → combined request
* Row click / "View" → `detailPage + ?ticketId={id}`
* "Create ticket" → navigate to `createPage`
* Display API error JSON (`error.code`, `error.message`)
* **Does not** implement transition logic

### Component 2 — Ticket Form

**Resource type:** `mytickets/components/ticket-form`

Used on the **Create** page. Edit-in-place for existing tickets belongs on **Ticket Detail** (`PATCH`), not a separate edit page.

#### Responsibilities

| Layer | Responsibility |
| ----- | -------------- |
| **Component** | Create-ticket form: title, description, priority, assignee, createdBy |
| **HTL** | Form fields, labels, validation message regions, submit/cancel buttons |
| **Sling Model** | Author config: API path, redirect targets, assignee options, default createdBy |
| **Client JS** | `POST /bin/mytickets/api/tickets`, display 400/404 errors from API, redirect on 201 |
| **API** | `POST /bin/mytickets/api/tickets` (create mode only) |

#### HTL (`ticket-form.html`)

* `<form class="cmp-ticket-form" data-cmp-is="ticket-form" data-mode="create">`
* Fields: title, description, priority (`LOW` \| `MEDIUM` \| `HIGH` \| `CRITICAL`), assignee (optional), createdBy
* Cancel → list page link; message area for API errors

#### Sling Model (`TicketFormModel`)

* `apiBasePath`, `listPagePath`, `detailPagePath` (post-create redirect target)
* `defaultCreatedBy` — optional dialog default (e.g. `admin`)
* `assigneeOptions[]` — dialog multifield (userId + label; seed users `agent1`–`agent3`)
* `submitLabel`, `cancelLabel`, `successRedirectTarget` (list or detail)

#### Client JS (`ticket-form.js`)

* Submit → `POST /bin/mytickets/api/tickets` with JSON body
* On **201**: redirect to detail or list page (author-configurable)
* On **400/404**: render `error.message` from API — **does not** duplicate field/priority/user rules
* Optional UX-only checks (non-empty title/description) before submit; API remains authoritative

### Component 3 — Ticket Detail

**Resource type:** `mytickets/components/ticket-detail`

Placed on the **Detail** page. Reads `ticketId` from URL query string (`?ticketId=`).

#### Responsibilities

| Layer | Responsibility |
| ----- | -------------- |
| **Component** | Full ticket view: fields, status actions, comments, inline field edit |
| **HTL** | Layout regions for ticket header, editable fields, status buttons, comment list, add-comment form |
| **Sling Model** | Author config only: API path, list page, assignee options, optional button labels |
| **Client JS** | All read/write API interaction |
| **API** | `GET`, `PATCH`, `POST …/status`, `GET/POST …/comments` |

#### HTL (`ticket-detail.html`)

* `<article class="cmp-ticket-detail" data-cmp-is="ticket-detail">`
* Regions (empty, JS-filled): ticket summary, editable fields form, status action buttons, comments list, add-comment form, back-to-list link
* JS reads `ticketId` from `window.location.search`

#### Sling Model (`TicketDetailModel`)

* `apiBasePath`, `listPagePath`, `assigneeOptions[]`
* Optional `statusActionLabels` for i18n button text (labels only)

Status buttons are driven by the **API response**, not a client-side transition map. For Core, show all candidate status buttons and let the API return **409** for invalid transitions; always re-fetch ticket after a failed transition.

#### Client JS (`ticket-detail.js`)

| Action | API call |
| ------ | -------- |
| Load ticket | `GET /bin/mytickets/api/tickets/{id}` |
| Load comments | `GET /bin/mytickets/api/tickets/{id}/comments` |
| Save fields | `PATCH /bin/mytickets/api/tickets/{id}` |
| Change status | `POST /bin/mytickets/api/tickets/{id}/status` `{ "status": "…" }` |
| Add comment | `POST /bin/mytickets/api/tickets/{id}/comments` |

Error handling:

* **409** `INVALID_STATUS_TRANSITION` → show message, re-fetch ticket (status unchanged server-side)
* **400** → show validation errors
* **404** → ticket-not-found state

**Must not** implement the transition matrix in JS.

### Shared API Modules

Small shared JavaScript modules centralise API interaction and UI helpers:

```text
ui.frontend/src/main/webpack/components/ticket/
├── ticket-api.js
├── ticket-ui.js
└── ticket-status-hints.js
```

Responsibilities:

* Build URLs from configurable base path
* `fetch` with JSON headers and CSRF token handling
* Parse `ErrorResponse` (`error.code`, `error.message`)
* Shared DOM helpers and status display hints

Used by all three component scripts. Keeps API paths in one place.

### Clientlib Structure

Keep the existing archetype model — one site bundle, not per-component clientlibs:

| Clientlib | Category | Role |
| --------- | -------- | ---- |
| `clientlib-dependencies` | `mytickets.dependencies` | Third-party JS/CSS |
| `clientlib-site` | `mytickets.site` | `site.js` / `site.css` including all ticket component scripts |
| `clientlib-base` | `mytickets.base` | Core Components embed; included via page HTL |

Page policy on `page-content` template already attaches `mytickets.dependencies` and `mytickets.site`. No page-policy change required for Core.

Build pipeline: `ui.frontend` (Webpack) → `dist/clientlib-site/` → `aem-clientlib-generator` → `ui.apps/.../clientlibs/` → deployed via `ui.apps`.

### Authoring and Policy Requirements

1. Register three components in `componentGroup="My Ticket System - Content"`.
2. Update container policies to allow `mytickets/components/ticket-list`, `ticket-form`, `ticket-detail`.
3. Create three content pages under `/content/mytickets/us/en/tickets/` in `ui.content`.
4. Configure dialog path pickers to reference those pages.
5. Map policies in `conf/mytickets/settings/wcm/templates/page-content/policies/`.

### Proposed File Layout

```text
ui.apps/.../components/
├── ticket-list/
│   ├── .content.xml
│   ├── _cq_dialog/.content.xml
│   └── ticket-list.html
├── ticket-form/
│   ├── .content.xml
│   ├── _cq_dialog/.content.xml
│   └── ticket-form.html
└── ticket-detail/
    ├── .content.xml
    ├── _cq_dialog/.content.xml
    └── ticket-detail.html

core/.../models/
├── TicketListModel.java
├── TicketFormModel.java
└── TicketDetailModel.java

ui.frontend/src/main/webpack/components/
├── ticket/
│   ├── ticket-api.js
│   ├── ticket-ui.js
│   └── ticket-status-hints.js
├── ticket-list.js + _ticket-list.scss
├── ticket-form.js  + _ticket-form.scss
└── ticket-detail.js + _ticket-detail.scss

ui.content/.../content/mytickets/us/en/tickets/
├── .content.xml              (list page → ticket-list)
├── create/.content.xml       (create page → ticket-form)
└── detail/.content.xml       (detail page → ticket-detail)
```

### What Stays Out of AEM/JCR

| Data | Where it lives |
| ---- | -------------- |
| Ticket records | JCR `/content/mytickets/tickets/` via API on Publish |
| Ticket field values in component nodes | **No** — not Author-managed content |
| State machine rules | `TicketStateMachine` OSGi service in `core` |
| User existence | `UserValidationService` via API |

### Field Updates

Field updates (title, description, priority, assignee) are **permitted regardless of ticket status**. The UI does not restrict editing based on status. Status changes use `POST /bin/mytickets/api/tickets/{id}/status` only.

### Error States

The UI handles: loading, empty result, validation failure (API `400`), resource not found (API `404`), API failure (`500`), invalid status transition (API `409` + re-fetch).

The frontend is not the authoritative source of business rules.

### Implementation Order

1. Shared `ticket/ticket-api.js` (and related helpers)
2. Ticket List component + model
3. Ticket Form component + model
4. Ticket Detail component + model
5. `ui.content` pages
6. Policy updates

## Backend Design

```text
Sling Servlet (path-bound, thin)
        ↓
Application Service
        ↓
Domain / State Machine
        ↓
Repository Service (service user)
        ↓
JCR (/content/mytickets/tickets/)
```

### Sling Servlets

* Registered with `@SlingServletPaths` at `/bin/mytickets/api/tickets` and sub-paths.
* Available on both Author and Publish; validated on Publish.
* Responsibilities: receive HTTP requests, parse JSON, invoke services, map errors to HTTP status codes.
* No complex business logic in servlets.
* JSON DTOs are separate from Sling Models.

### Application Services

* Coordinate business operations.
* Validate business rules and user references via `UserManager`.
* Invoke state-machine service for status changes.
* Delegate persistence to repository services.

### State Machine

Implemented as `TicketStateMachineService` in `core`.

**Valid transitions:**

```text
Open -> In Progress
In Progress -> Resolved
Resolved -> Closed
Open -> Cancelled
In Progress -> Cancelled
```

**Invalid:** every other transition. Rejected with HTTP `409` (`INVALID_STATUS_TRANSITION`). Ticket status remains unchanged.

Status changes are **only** possible through `POST /bin/mytickets/api/tickets/{id}/status`. The field-update endpoint (`PATCH`) cannot change status.

### Repository / Persistence Services

* Encapsulate JCR operations using a dedicated service user.
* Ticket root: `/content/mytickets/tickets/{ticketId}/`
* Comments: `/content/mytickets/tickets/{ticketId}/comments/{commentId}/`
* Node type: `nt:unstructured` with named properties.
* Search: JCR-SQL2 `LIKE` on `title` and `description` (case-insensitive).
* Status filter: property equality query.
* Combined search + filter: both predicates applied.

### User Validation

* `createdBy` and `assignedTo` are client-supplied AEM user IDs.
* Backend validates existence via `UserManager` (service user context).
* `assignedTo` is optional on create.
* No authentication — caller identity is not verified.
* No user lookup API.

## Database Design

AEM JCR on **Publish** is the persistence layer.

```text
User (AEM OOTB, seeded manually)
 |
 | referenced by id
 |
 +--------------------+
 |                    |
Ticket             Comment
 |
 +---- has many ----> Comment
```

JCR structure (see `data-model.md`):

```text
/content/mytickets/tickets/
    {ticketId}/
        title, description, priority, status, assignedTo, createdBy, createdAt, updatedAt
        comments/
            {commentId}/
                message, createdBy, createdAt
```

## Validation Strategy

### Frontend

Provides immediate user feedback. Not authoritative.

### Backend

Authoritative validation for all fields, user references, and state transitions.

### Domain

State-machine validation is independent of the HTTP layer.

### Field Updates vs Status

* `PATCH /bin/mytickets/api/tickets/{id}` — field updates only; allowed on any status.
* `POST /bin/mytickets/api/tickets/{id}/status` — status transitions only; governed by state machine.

## Error Handling Strategy

```json
{
  "error": {
    "code": "INVALID_STATUS_TRANSITION",
    "message": "Ticket cannot transition from Resolved to Cancelled."
  }
}
```

| Scenario | HTTP Status |
| -------- | ------------- |
| Invalid input | `400` |
| Resource not found | `404` |
| Invalid status transition | `409` |
| Server failure | `500` |

Internal exceptions and JCR details must not be exposed to the client.

## Search and Filtering

* **Keyword search:** JCR-SQL2 `LIKE` on `title` OR `description`, case-insensitive.
* **Status filter:** exact match on `status` property.
* **Combined:** `GET /bin/mytickets/api/tickets?q=<keyword>&status=<status>`.
* No custom Oak index at Core scale.
* No pagination or sorting.

## Author / Publisher / Dispatcher

| Instance | Role |
| -------- | ---- |
| **Publisher** | Canonical runtime: UI, API, JCR ticket data |
| **Author** | Package deployment, OSGi config, content page setup |
| **Dispatcher** | Routes traffic to Publisher; allows `/bin/mytickets/api/tickets*`; does not cache API responses |

Local development may deploy to Author for quick iteration, but ticket flows must be validated on Publish before acceptance.

Deploy to Publish: `mvn clean install -PautoInstallSinglePackagePublish`

## Dispatcher Configuration

* **Filters:** allow `/bin/mytickets/api/tickets` requests through to Publisher.
* **Cache:** disable caching for `/bin/mytickets/api/tickets*` dynamic responses.
* Customize via `dispatcher/src/conf.dispatcher.d/filters/filters.any` and `cache/rules.any` (not immutable defaults).

## Security

* No secrets in repository.
* Service user for JCR access (repoinit + mapper in `ui.config`).
* Input validation on backend.
* No internal JCR paths in API responses.
* No stack traces in API responses.
* **No authentication in Core** — `createdBy`/`assignedTo` are client-supplied.
* **No RBAC in Core** — user `role` is not enforced.
* Dispatcher access rules reviewed for API endpoints.

## Testing Strategy

| Tier | Location | Target |
| ---- | -------- | ------ |
| Unit | `core/src/test/java` | State machine, validation, repository (AEM Mock) |
| Integration | `it.tests/src/main/java/*IT.java` | Publish (`localhost:4503`) |
| Manual UI | Browser on Publish | All UI flows |

State-machine integration tests are mandatory. See `test-strategy.md`.

Cypress UI automation is Stretch, not Core.

## UI/UX Refinement (Post-Core)

**Type:** Refinement only — no new features, APIs, or business rules.

### Initial limitations

- Minimal table/form styling from archetype defaults
- Plain text for status/priority (no badges)
- Basic loading text; empty/error states not differentiated
- Detail page single-column layout; weak comment presentation

### Improvements implemented

| Area | Change |
| ---- | ------ |
| Visual hierarchy | `cmp-ticket-app` shell: headers, subtitles, panels |
| Ticket list | ID column, badges, created/updated dates, result count, skeleton loading |
| Search/filter | Toolbar panel; filter-aware empty state |
| Forms | Required markers, inline validation, grouped fields |
| Detail | Hero + sidebar metadata; status badge; conversation-style comments |
| States | Spinner, alerts, `[hidden]` CSS fix for loading/error panels |
| Responsive | Table → card layout below 900px |
| Accessibility | Labels, `role="alert"`, focus styles, keyboard row navigation |

### Intentionally unchanged

- Three components; same API contract; backend state machine
- No pagination, sorting, auth, or RBAC

**Update (Stretch):** Authentication and group-based authorization now implemented — see Stretch section above.

See `debugging-notes.md` (Episode 6) for `[hidden]` CSS bug fix.

## Core Scope Exclusions

Not in Core: pagination, sorting, priority/assignee filtering beyond dropdown, Cypress automation, custom Oak indexes (unless runtime requires), multi-publisher sync.

---

## Stretch — Authentication & Authorization Architecture

### Authentication

```text
Browser → Dispatcher → Publish
              ↓
         CUG on ticket pages (mytickets-users)
              ↓
    Unauthenticated → /libs/granite/core/content/login.html?resource=<page>
              ↓
         AEM session established
              ↓
    AuthenticatedUserRequestFilter binds session user (ThreadLocal)
```

**No custom login page. No JWT.**

### Authorization layers

| Layer | Component | Rule |
| ----- | --------- | ---- |
| Page | CUG (`ui.content`) | `mytickets-users` |
| API filter | `TicketApiAuthorizationFilter` | GET → users; POST/PATCH → agents/admins |
| Service | `TicketAuthorizationService` | Group membership via `UserManager` |
| UI | `data-can-write` in HTL | Agent/admin only (UX) |

### Group model (repoinit)

```text
mytickets-users
  └── mytickets-agents
        └── mytickets-admins
```

### Identity changes

| Field | Core | Stretch |
| ----- | ---- | ------- |
| `createdBy` | Client-supplied | Server-derived from session |
| `assignedTo` | Existence check only | Existence + agent/admin group |

### Service user usage (Stretch)

`mytickets-service` gains `jcr:read` on `/home/groups` (in addition to `/home/users`) so `listAgentAssigneeOptions` can enumerate agents without using the end-user session (which only sees self on Publish).

**Not** `adminResourceResolver` — same dedicated service user as Core persistence.

### Dispatcher (Stretch additions)

`filters.any`: Granite login GET/POST, Sling login, logout GET/POST.  
`cache/rules.any`: deny cache for login paths and ticket HTML paths.

### Frontend (Stretch)

* `ticket-api.js`: 401 → Granite login with pathname `resource` param
* `data-can-write="${model.canWrite ? 'true' : 'false'}"` — explicit string (boolean attribute broke JS check)
* Logout via `ticket-auth-actions` HTL template + `TicketAuthUiModel`
* Read-only users: disabled inputs, hidden create button

See `debugging-notes.md` Episodes 7–10 for Stretch issues.
