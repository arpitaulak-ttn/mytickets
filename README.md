# My Ticket System

An AEM as a Cloud Service Support Ticket Management System (**Core** + **Stretch: Authentication & Authorization**).

## Project Overview

Internal support-ticket application: create, list, view, update, comment, search, and filter tickets with backend state-machine enforcement and JCR persistence on **Publisher**.

**Core (implemented):** ticket CRUD, comments, search/filter, state machine, REST API, AEM components, Dispatcher rules, integration tests.

**Stretch (implemented):** AEM-native authentication (Granite login + CUG), group-based authorization, server-derived `createdBy`, protected APIs, logout button.

**Stretch (not implemented):** pagination, sorting, user-management UI, Cypress automation.

## Architecture

```text
Client → Dispatcher → Publisher → JCR
Author (package deployment and configuration only)
```

**Publisher is the canonical runtime** for the ticket UI, API, and JCR ticket data. Ticket data is runtime application data under `/content/mytickets/tickets/` — not Author-managed content.

| Component | Technology |
| --------- | ---------- |
| Platform | AEM as a Cloud Service |
| AEM SDK | `2026.8.27673.20260811T193135Z-260700` |
| Java | 21 |
| Backend | OSGi bundle (`core`), path-bound Sling Servlet, OSGi services |
| Frontend | Webpack 5, JavaScript, SCSS, HTL, clientlibs |
| Persistence | JCR on Publish (service user `mytickets-service`) |
| Testing | JUnit 5 + AEM Mock (unit); JUnit 4 + AEM Cloud Testing Clients (IT on Publish) |

## AEM Topology

| Instance | Role |
| -------- | ---- |
| Author (`:4502`) | Deploy packages, configure pages/templates |
| Publish (`:4503`) | **Ticket UI, API, JCR data** |
| Dispatcher | Route public URLs; allow ticket API; short URL rewrite |

## Modules

* **core:** Java OSGi bundle — domain, state machine, services, repositories, API servlet, Sling models
* **ui.apps:** HTL components (`ticket-list`, `ticket-form`, `ticket-detail`), clientlibs, dialogs
* **ui.config:** Repoinit, service-user mapper, Publish resource resolver mapping
* **ui.content:** Pages under `/content/mytickets/us/en/tickets/`
* **ui.frontend:** Webpack build (JavaScript/SCSS → clientlibs)
* **dispatcher:** API filters and cache rules
* **it.tests:** Integration tests (Publish)
* **ui.tests:** Cypress (Stretch — not executed for Core)
* **all:** Container package + AEM Analyser

## Prerequisites

* AEM SDK `2026.8.27673.20260811T193135Z-260700`
* Java 21
* Maven 3.3.9+
* Node.js (for `ui.frontend`; also via frontend-maven-plugin)

## Build

```bash
mvn clean install
```

Deploy to Publish (required for ticket functionality):

```bash
mvn clean install -PautoInstallSinglePackagePublish
```

Deploy to Author only:

```bash
mvn clean install -PautoInstallSinglePackage
```

Frontend only:

```bash
cd ui.frontend && npm run prod
```

Validate Dispatcher (optional):

```bash
cd dispatcher && ./bin/validate.sh src
```

## Local Setup

1. Start AEM SDK Author + Publish.
2. Deploy full package to Publish (command above).
3. Open ticket UI on Publish:
   - List: `http://localhost:4503/us/en/tickets.html`
   - Create: `http://localhost:4503/us/en/tickets/create.html`
   - Detail: `http://localhost:4503/us/en/tickets/detail.html?ticketId=<id>`

## Authentication & Authorization (Stretch)

The application uses **AEM's native authentication** — no custom login page, no JWT, no application-managed passwords.

### AEM groups (repoinit)

| Group | Purpose |
| ----- | ------- |
| `mytickets-users` | Read access — ticket pages (CUG) and read API |
| `mytickets-agents` | Write access — create/update tickets, assign, comment, status changes (nested under `mytickets-users`) |
| `mytickets-admins` | Same write capabilities as agents (nested under `mytickets-agents`) |

### Local seed users

Repoinit in `ui.config` creates users and group membership on Author and Publish:

| User ID | Groups | Typical use |
| ------- | ------ | ----------- |
| `ticketuser` | `mytickets-users` | Read-only ticket access |
| `agent1`, `agent2`, `agent3` | `mytickets-agents` (+ inherited `mytickets-users`) | Agent workflows |
| `admin` | `mytickets-admins` (+ inherited groups) | Full agent/admin access |

Passwords for local dev users match the user ID (repoinit `create user … with password …`). **Do not use these credentials outside local AEM.**

### Access flow

1. Unauthenticated user requests a ticket page → AEM CUG redirects to Granite login (`/libs/granite/core/content/login.html?resource=…`).
2. After successful login → user returns to the requested ticket page.
3. **Page access:** CUG requires membership in `mytickets-users`.
4. **API access:** `TicketApiAuthorizationFilter` enforces group checks server-side (GET requires `mytickets-users`; POST/PATCH require agent/admin).
5. **Write UI:** HTL sets `data-can-write` from `TicketAuthorizationService`; frontend disables mutation controls when false. Backend remains authoritative.
6. **Logout:** **Log out** link → `/system/sling/logout.html?resource=<current-page>`.

### Identity rules

- `createdBy` is **server-derived** from the authenticated AEM session user on create (client cannot supply it).
- `assignedTo` is optional; when provided, backend validates the user exists and is in `mytickets-agents` or `mytickets-admins`.
- JCR persistence uses service user `mytickets-service` (not `adminResourceResolver`, not anonymous write).

### Ticket pages (Publish)

| Page | URL (short) | CUG |
| ---- | ----------- | --- |
| List | `http://localhost:4503/us/en/tickets.html` | Yes |
| Create | `http://localhost:4503/us/en/tickets/create.html` | Yes |
| Detail | `http://localhost:4503/us/en/tickets/detail.html?ticketId=<id>` | Yes |

Unauthorized authenticated users (not in `mytickets-users`) are denied by CUG. Authenticated read-only users see tickets but cannot create/edit (API returns 403 for mutations).

## API Overview

**Base path:** `/bin/mytickets/api/tickets`

| Method | Path | Purpose |
| ------ | ---- | ------- |
| POST | `/bin/mytickets/api/tickets` | Create ticket |
| GET | `/bin/mytickets/api/tickets` | List (`q`, `status` query params) |
| GET | `/bin/mytickets/api/tickets/{id}` | Get ticket |
| PATCH | `/bin/mytickets/api/tickets/{id}` | Update fields |
| POST | `/bin/mytickets/api/tickets/{id}/status` | Status transition |
| GET/POST | `/bin/mytickets/api/tickets/{id}/comments` | Comments |

Full contract: `api-contract.md`.

## Frontend / Pages

Three AEM components on editable template pages:

| Component | Page | Purpose |
| --------- | ---- | ------- |
| `ticket-list` | `/us/en/tickets` | List, search, filter |
| `ticket-form` | `/us/en/tickets/create` | Create ticket |
| `ticket-detail` | `/us/en/tickets/detail` | View/edit, status, comments |

Clientlibs: `mytickets.site` (Webpack → `clientlib-site`).

## Testing

### Unit tests

```bash
mvn test -pl core
```

**Last run (2026-08-26):** 187 tests, 0 failures (includes Stretch auth tests).

### Integration tests (Author and Publish must be running)

```bash
mvn verify -Plocal -pl it.tests
```

**Last run (Core, 2026-08-25):** BUILD SUCCESS — 33/33 tests passed.  
**Stretch:** `TicketApiAuthIT` included in full IT suite — **verified 2026-08-27** (39 tests). See `test-results.md`.

See `test-results.md` for manual Dispatcher E2E and AEM restart persistence validation.

## Known Limitations

* No pagination or sorting
* No user-management UI (assignee list comes from AEM group membership via service user)
* No screenshot archive in repository
* Cypress / `ui.tests` not executed

Stretch auth validation (CUG login redirect, Dispatcher auth E2E, full IT suite) — verified 2026-08-27. See `test-results.md`.

## Core vs Stretch

| Core (implemented) | Stretch — Auth (implemented) | Stretch (not implemented) |
| ------------------ | ---------------------------- | ------------------------- |
| Ticket CRUD + comments | AEM native login + CUG | Pagination/sorting |
| State machine | Group-based authorization | Cypress UI automation |
| Search + status filter | Server-derived `createdBy` | |
| AEM components + JS | Protected API filter | |
| Integration tests | Auth ITs + extended unit tests | |

## Troubleshooting

| Issue | Check |
| ----- | ----- |
| API 404 on Publish | Package deployed to Publish? Servlet path `/bin/mytickets/api/tickets` |
| UI empty / errors | Browser network tab; CSRF for POST/PATCH |
| Short URL 404 on Publish | `ui.config` publish resource resolver mapping installed |
| IT failures | Publish on `:4503`; seed users from repoinit |
| API 401 / 403 | Check AEM session login and group membership (`mytickets-users` for read, `mytickets-agents`/`mytickets-admins` for write) |
| API 403 / persistence errors | Redeploy `ui.config`; verify `mytickets-service` principal ACL in User Management (not resource ACL on `/content/mytickets/tickets`) |
| Login page 404 on Dispatcher | Reload Dispatcher; verify `filters.any` allows Granite login and `/system/sling/logout.html` |
| Form fields disabled for agents | Hard-refresh; verify `data-can-write="true"` in page HTML (HTL must emit explicit string, not boolean attribute) |
| `mvn verify` IT errors | Author ITs need `:4502` or ignore archetype IT classes |

## Assessment Documentation

| Document | Description |
| -------- | ----------- |
| `candidate-info.md` | Submission index |
| `tool-workflow.md` | AI workflow (assignment questions) |
| `ai-prompts/` | Prompt history by phase |
| `tool-specific/cursor-workflow/` | Cursor practices |
| `test-results.md` | Executed test evidence |
| `debugging-notes.md` | Real debugging episodes |
| `code-review-notes.md` / `review-fixes.md` | Review findings |
| `reflection.md` | Engineering reflection |
| `final-ai-usage-summary.md` | AI usage summary |
| `pr-description.md` | Submission PR summary |
| `requirements-analysis.md` | Requirements baseline |
| `acceptance-criteria.md` | Acceptance checklist |
| `implementation-plan.md` | Phased plan |
| `design-notes.md` | Architecture + UI refinement |
| `api-contract.md` | REST API |
| `data-model.md` | JCR model |
| `ui-flow.md` | UI flows |
| `test-strategy.md` | Test approach |

## Maven Settings

Adobe Maven repository required: [Set up the Adobe Maven Repository](http://helpx.adobe.com/experience-manager/kb/SetUpTheAdobeMavenRepository.html)
