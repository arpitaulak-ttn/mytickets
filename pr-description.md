# Pull Request Description (Submission Summary)

## Summary

Implements **Core** Support Ticket Management System on AEM as a Cloud Service, plus **Stretch — Authentication & Authorization**.

**Core:** ticket CRUD, comments, search/filter, state machine, JCR persistence on Publish, REST API, HTL components, Dispatcher rules, integration tests, UI/UX refinement.

**Stretch:** AEM-native authentication (Granite login + CUG), group-based authorization, server-derived `createdBy`, protected APIs, logout.

**Not implemented:** pagination, sorting, Cypress automation.

---

## Features implemented

- Create, list, view, update tickets (title, description, priority, assignee)
- Add and list comments
- Keyword search (`q`) and status filter
- Backend state machine with HTTP 409 on invalid transitions
- User ID validation via AEM `UserManager`
- Service-user JCR access to `/content/mytickets/tickets/`
- Three AEM components: `ticket-list`, `ticket-form`, `ticket-detail`
- Publish short URL support with integration tests

---

## Technical changes

| Area | Changes |
| ---- | ------- |
| `core` | Domain, state machine, repositories, services, path-bound API servlet, Sling models |
| `ui.apps` | HTL components, dialogs, clientlibs |
| `ui.frontend` | Vanilla JS + SCSS → `clientlib-site` |
| `ui.config` | Repoinit, service user mapper, Publish resource resolver mapping |
| `ui.content` | Ticket pages under `/content/mytickets/us/en/tickets/` |
| `dispatcher` | Allow/cache rules for `/bin/mytickets/api/tickets*` |
| `it.tests` | `TicketApiIT`, `TicketPageUrlIT` |

---

## AEM architecture

```text
Client → Dispatcher → Publisher → JCR
Author (package deployment / configuration)
```

Publisher is the canonical runtime for UI, API, and ticket data.

---

## JCR / persistence

- Tickets: `/content/mytickets/tickets/{ticketId}`
- Comments: child nodes under each ticket
- Runtime data on Publish (not Author-managed content)
- Service user: `mytickets-service`

---

## API

**Base path:** `/bin/mytickets/api/tickets`

| Method | Path | Purpose |
| ------ | ---- | ------- |
| POST | `/bin/mytickets/api/tickets` | Create |
| GET | `/bin/mytickets/api/tickets` | List/search/filter |
| GET | `/bin/mytickets/api/tickets/{id}` | Get |
| PATCH | `/bin/mytickets/api/tickets/{id}` | Update fields |
| POST | `/bin/mytickets/api/tickets/{id}/status` | Status transition |
| GET/POST | `/bin/mytickets/api/tickets/{id}/comments` | Comments |

---

## Frontend

- Webpack 5, JavaScript, SCSS, HTL, clientlibs
- Components bootstrapped via `data-cmp-is` pattern
- `fetch()` to API on Publish with CSRF for mutations
- UI/UX refinement: badges, panels, loading/error/empty states, responsive table

**Pages (Publish):**

- `/us/en/tickets.html` — list
- `/us/en/tickets/create.html` — create
- `/us/en/tickets/detail.html?ticketId=...` — detail

---

## Dispatcher

- Filter allow: GET, POST, PATCH on `/bin/mytickets/api/tickets*`
- Cache rule consideration for API paths (see `dispatcher/src/conf.dispatcher.d/cache/rules.any`)

---

## Stretch — Authentication & Authorization

- AEM native login (Granite + CUG on ticket pages) — no custom login page, no JWT
- Groups: `mytickets-users`, `mytickets-agents`, `mytickets-admins` (repoinit nesting)
- `TicketApiAuthorizationFilter` — GET requires users; POST/PATCH requires agents/admins
- `createdBy` server-derived; client `createdBy` rejected (400)
- `assignedTo` validated for AEM user + agent/admin group
- Frontend: `data-can-write`, 401 login redirect, logout button
- Dispatcher: login/logout filter rules; cache deny for auth paths
- Tests: +11 unit tests (187 total); `TicketApiAuthIT` (5 tests)

---

## Testing

| Tier | Result |
| ---- | ------ |
| Unit (`core`) | **187 tests, 0 failures** (2026-08-26) |
| Integration (`it.tests`) | **39/39 passed** — Core + Stretch auth ITs (verified 2026-08-27) |
| Manual — Dispatcher E2E | Validated Core (2026-08-25); Stretch login/auth (2026-08-27) |
| Manual — AEM restart persistence | Validated (2026-08-25) |

See `test-results.md`.

---

## AI usage

Cursor used for inspection, planning updates, incremental implementation, tests, debugging, review, UI refinement, and documentation. Human validated builds and tests. See `tool-workflow.md`, `ai-prompts/`, `final-ai-usage-summary.md`.

---

## Screenshots / demo notes

No screenshot archive is committed to the repository. Demo on local Publish:

1. Deploy: `mvn clean install -PautoInstallSinglePackagePublish`
2. Open `http://localhost:4503/us/en/tickets.html`
3. Create ticket → view detail → change status → add comment

---

## Known limitations

* No pagination or sorting
* No user-management UI (assignee list from AEM groups)
* No screenshot archive in repository
* Cypress / `ui.tests` not executed
* Full browser/Dispatcher auth E2E — **verified 2026-08-27** (`test-results.md`)

## Future improvements

* Pagination/sorting
* Cypress/UI automation
* CI pipeline with automated auth E2E
* Enhanced audit logging
