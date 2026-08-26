# My Ticket System

An AEM as a Cloud Service Support Ticket Management System (Core scope).

## Project Overview

Internal support-ticket application: create, list, view, update, comment, search, and filter tickets with backend state-machine enforcement and JCR persistence on **Publisher**.

**Stretch features not implemented:** authentication, RBAC, pagination, sorting, user-management UI, Cypress automation.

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

## Seed Users

Repoinit in `ui.config` creates on Author and Publish:

| User ID | Password | Purpose |
| ------- | -------- | ------- |
| `agent1` | `agent1` | Sample agent |
| `agent2` | `agent2` | Sample agent |
| `agent3` | `agent3` | Sample agent |

`admin` exists OOTB. Use these IDs for `createdBy` and `assignedTo` in UI/API. No user lookup API in Core.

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

**Last run (2026-08-25):** 176 tests, 0 failures.

### Integration tests (Author and Publish must be running)

```bash
mvn verify -Plocal -pl it.tests
```

**Last run (2026-08-25, 14:39 IST):** BUILD SUCCESS — 33/33 tests passed (`GetPageIT` 4, `TicketPageUrlIT` 4, `CreatePageIT` 1, `TicketApiIT` 24). Requires Author (`:4502`) and Publish (`:4503`).

See `test-results.md` for manual Dispatcher E2E and AEM restart persistence validation.

## Known Limitations (Core)

* No authentication — `createdBy`/`assignedTo` are client-supplied
* No RBAC, pagination, or sorting
* No user-management UI
* No screenshot archive in repository
* Cypress / `ui.tests` not executed (Stretch)

## Core vs Stretch

| Core (implemented) | Stretch (excluded) |
| ------------------ | ------------------ |
| Ticket CRUD + comments | Authentication |
| State machine | RBAC |
| Search + status filter | Pagination/sorting |
| AEM components + JS | Cypress UI automation |
| Integration tests | Additional entities |

## Troubleshooting

| Issue | Check |
| ----- | ----- |
| API 404 on Publish | Package deployed to Publish? Servlet path `/bin/mytickets/api/tickets` |
| UI empty / errors | Browser network tab; CSRF for POST/PATCH |
| Short URL 404 on Publish | `ui.config` publish resource resolver mapping installed |
| IT failures | Publish on `:4503`; seed users from repoinit |
| API 403 / persistence errors | Redeploy `ui.config`; verify `mytickets-service` principal ACL in User Management (not resource ACL on `/content/mytickets/tickets`) |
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
