# Implementation Plan

## Status: Core Complete (2026-08-25) + Stretch Auth Complete (2026-08-26)

Phases 1–12 implemented (Core). Phase 13 Stretch — AEM Authentication & Authorization implemented. See `test-results.md` for executed test evidence.

## Overview

The Core implementation is developed incrementally on top of the existing AEM as a Cloud Service archetype project (`com.mytickets`).

The implementation will prioritize:

1. Correct business behaviour.
2. A clean separation between API, business logic, and persistence.
3. Backend enforcement of the state machine.
4. Meaningful unit and integration tests.
5. A simple but usable frontend (HTL + Webpack clientlibs).
6. A complete AI-assisted engineering workflow.

Stretch functionality will not be started until the Core acceptance criteria are satisfied.

## Architecture Baseline (Confirmed)

| Area | Decision |
| ---- | -------- |
| Runtime | Publisher is canonical for UI, API, JCR data, and ITs |
| JCR path | `/content/mytickets/tickets/{ticketId}/comments/{commentId}/` |
| API | Path-bound Sling servlets at `/bin/mytickets/api/tickets` |
| Users | AEM OOTB seed users; `UserManager` existence validation |
| Auth | **Stretch:** AEM native session + group authorization |
| `createdBy` | **Stretch:** server-derived from authenticated user |
| Search | JCR-SQL2 `LIKE` on title/description |
| Java | 21 (validated — see Technical Baseline Alignment below) |
| AEM SDK | `2026.8.27673.20260811T193135Z-260700` (validated) |
| Frontend | Webpack + JavaScript + SCSS + HTL + clientlibs |

## Phase 1 — Project Baseline ✅

### Tasks (Complete)

* Inspected the generated AEM project.
* Confirmed AEM SDK version: `2026.8.27673.20260811T193135Z-260700`.
* Confirmed Java 21 for Cloud Manager; aligned Maven compiler `release` to 21 (completed).
* Identified modules: `core`, `ui.apps`, `ui.config`, `ui.content`, `ui.frontend`, `all`, `it.tests`, `dispatcher`.
* Identified frontend: Webpack 5, JavaScript, SCSS, HTL, clientlibs.
* Identified tests: JUnit 5 + AEM Mock (unit), JUnit 4 + AEM Cloud Testing Clients (integration).
* Reviewed OSGi and Dispatcher configuration.
* Established Cursor project rules (`.cursor/rules/aem-project.mdc`).
* Locked architectural decisions in planning documents.

### Validation

* Existing Maven build succeeds.
* Existing archetype tests pass.

### Technical Baseline Alignment (Completed)

Aligned the generated archetype project with the agreed Java 21 and AEM SDK baseline before application implementation.

#### Java

| Setting | Previous | Final |
| ------- | -------- | ----- |
| `pom.xml` — `maven-compiler-plugin` `<release>` | `11` | `21` |
| `pom.xml` — `maven-enforcer-plugin` `requireJavaVersion` | `11` | `21` |
| `it.tests/pom.xml` — `maven.compiler.source` / `target` | `11` | `21` |
| `.cloudmanager/java-version` | `21` | `21` (unchanged) |

**Why required:** Cloud Manager uses Java 21 (`.cloudmanager/java-version`). The archetype POM compiled to Java 11 bytecode, creating a mismatch with the agreed baseline and Cloud Manager pipelines.

**Files changed:** `pom.xml`, `it.tests/pom.xml`

#### AEM SDK

| Setting | Previous | Final |
| ------- | -------- | ----- |
| `pom.xml` — `aem.sdk.api` | `2026.8.27673.20260811T193135Z-260700` | `2026.8.27673.20260811T193135Z-260700` (unchanged) |
| `aem-sdk-api` dependency | `${aem.sdk.api}` | `${aem.sdk.api}` (unchanged) |

**Why checked:** Confirm the property matched the agreed SDK version. No POM change was required.

#### Validation Performed

Builds executed with Java 21 (`openjdk64-21.0.10` via jenv):

| Command | Result |
| ------- | ------ |
| `mvn clean install` | **BUILD SUCCESS** (full reactor, ~102s) |
| `mvn clean test -pl core` | **BUILD SUCCESS** — Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 |
| `mvn clean install -pl all -am` | **BUILD SUCCESS** (includes AEM Analyser) |
| `mvn clean compile -pl it.tests` | **BUILD SUCCESS** — `Compiling 2 source files with javac [debug release 21]` |
| `mvn help:evaluate -Dexpression=aem.sdk.api -DforceStdout` | `2026.8.27673.20260811T193135Z-260700` |
| `javap` on `SimpleServlet` | Class file major version **65** (Java 21) |

#### Pre-existing warnings (not introduced by alignment)

* BND baseline: no previous version to baseline against
* npm peer dependency: `acorn-import-assertions` / `acorn@^8` in `ui.frontend`
* Webpack: `glob-import-loader` wildcard path warning in `main.js`
* npm: `stable@0.1.8` deprecation notice

#### Environment note

Maven must run with Java 21. Without jenv initialization, `mvn -version` reported Java 11 on the build host. The enforcer now requires Java 21.

## Phase 2 — Domain Model

### Tasks

* Define `Ticket` and `Comment` domain types in `core`.
* Define `Priority` enum: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`.
* Define `Status` enum: `Open`, `In Progress`, `Resolved`, `Closed`, `Cancelled`.
* Define domain exceptions (e.g. `InvalidStatusTransitionException`).
* Define domain-level validation requirements.

### Location

`core/src/main/java/com/mytickets/core/domain/`

### Validation

* Code compiles.
* Domain unit tests pass.

## Phase 3 — State Machine

### Tasks

* Implement `TicketStateMachineService` in `core`.
* Define valid transitions in one location:

```text
Open -> In Progress
In Progress -> Resolved
Resolved -> Closed
Open -> Cancelled
In Progress -> Cancelled
```

* Reject every other transition.
* Return domain error for invalid transitions (mapped to HTTP `409` by servlet layer).

### Location

`core/src/main/java/com/mytickets/core/statemachine/`

### Validation

All valid and invalid transitions must be unit tested. This is the highest-priority business-rule area.

## Phase 4 — Repository Infrastructure

### Tasks

* Add repoinit in `ui.config` for:
  * `/content/mytickets/tickets/` folder structure
  * Service user (`mytickets-service`) with appropriate ACLs
* Add service-user mapper OSGi config in `ui.config`.
* Declare `/content/mytickets/tickets` root in `ui.apps.structure`.
* Implement `TicketRepository` and `CommentRepository` in `core`.
* Implement JCR-SQL2 search (case-insensitive `LIKE` on title/description).
* Implement status filtering.
* Implement ticket CRUD and comment create/retrieve.

### Location

* Repoinit / OSGi: `ui.config/src/main/content/jcr_root/apps/mytickets/osgiconfig/`
* Structure: `ui.apps.structure/pom.xml`
* Java: `core/src/main/java/com/mytickets/core/repository/`

### Validation

* Maven build.
* Repository unit tests with AEM Mock.
* Package deploys to Publish.
* Persistence across restart on Publish.

## Phase 5 — Backend API

### Tasks

Implement path-bound Sling servlets for:

| Method | Path | Purpose |
| ------ | ---- | ------- |
| `POST` | `/bin/mytickets/api/tickets` | Create ticket |
| `GET` | `/bin/mytickets/api/tickets` | List/search/filter |
| `GET` | `/bin/mytickets/api/tickets/{id}` | Get ticket |
| `PATCH` | `/bin/mytickets/api/tickets/{id}` | Update fields |
| `POST` | `/bin/mytickets/api/tickets/{id}/status` | Status transition |
| `POST` | `/bin/mytickets/api/tickets/{id}/comments` | Add comment |
| `GET` | `/bin/mytickets/api/tickets/{id}/comments` | List comments |

### Design Constraints

* Servlets use `@SlingServletPaths` (not resource-type binding).
* Servlets remain thin; delegate to application services.
* Business logic in services; persistence in repositories.
* Backend validates all inputs.
* `UserManager` validates `createdBy` and `assignedTo` existence.
* `assignedTo` optional on create.
* Field updates allowed regardless of status; status only via state machine.
* Invalid transitions return HTTP `409`.
* JSON DTOs separate from Sling Models.

### Location

`core/src/main/java/com/mytickets/core/servlets/` and `core/.../services/`

### Validation

* Unit tests for servlet error mapping.
* Integration tests on Publish.

## Phase 6 — Dispatcher Configuration

### Tasks

* Allow `/bin/mytickets/api/tickets` through Dispatcher filters (`filters.any`).
* Disable caching for `/bin/mytickets/api/tickets*` responses (`cache/rules.any` or equivalent).
* Validate routing: Client → Dispatcher → Publisher → API.

### Location

`dispatcher/src/`

### Validation

* Dispatcher config packages successfully.
* API responses are not cached during topology validation.
* **Evidence (2026-08-25):** Manual Dispatcher E2E validated by candidate — `test-results.md`.

## Phase 7 — Frontend

### Tasks

* Create `ticket-list`, `ticket-form`, `ticket-detail` HTL components in `ui.apps`.
* Implement JS/SCSS in `ui.frontend` (Webpack → clientlibs).
* Add ticket management page in `ui.content` under `/content/mytickets/`.
* Implement: ticket list, search, status filter, create form, detail view, edit, reassignment, status actions, comments.
* UI uses documented seed user IDs (no user lookup API).

### UI States

Every major API interaction accounts for: loading, success, empty result, validation error, API error, invalid state transition.

### Location

* HTL: `ui.apps/.../components/ticket-{list,form,detail}/`
* JS/SCSS: `ui.frontend/src/main/webpack/components/`
* Page: `ui.content/.../content/mytickets/`

### Validation

* Frontend build (`ui.frontend`).
* Manual browser testing on Publish.
* API calls target Publish.

## Phase 8 — Integration Testing

### Priority

State-machine integration tests on **Publish** are mandatory.

### Tasks

* Implement ticket API ITs in `it.tests` targeting `it.publish.url` (`localhost:4503`).
* Cover: all valid transitions, all invalid transitions, unchanged state on failure.
* Cover: creation, validation, update, comments, search, status filter, persistence.
* Unit tests in `core` for state machine, validation, repository.

### Commands

```text
mvn clean test                          # unit tests
mvn clean install -PautoInstallSinglePackagePublish  # deploy to publish
mvn clean verify -Plocal -pl it.tests   # integration tests
```

### Validation

All mandatory ITs pass against Publish.

**Evidence (2026-08-25):** `mvn verify -Plocal -pl it.tests` — BUILD SUCCESS, 33/33 (Author + Publish running).

## Phase 9 — AEM Topology Validation

### Tasks

Validate:

```text
Client → Dispatcher → Publisher → JCR
```

* Ticket UI accessible on Publish.
* API requests routed through Dispatcher.
* API responses not cached.
* Author used for deployment only; ticket data lives on Publish.

**Evidence (2026-08-25):** Manual Dispatcher E2E and AEM restart persistence — `test-results.md`.

## Phase 10 — Final Review

### Tasks

* Run complete build (`mvn clean install`).
* Run unit and integration test suites.
* Verify acceptance criteria.
* Review security (service user, no secrets, no auth bypass claims).
* Review repository access and error handling.
* Perform AI-assisted and human code review.
* Apply accepted review fixes.
* Run tests again.

## Phase 11 — Documentation

Complete:

* README.md (setup, seed users, Publish deployment)
* test-results.md
* debugging-notes.md
* code-review-notes.md
* review-fixes.md
* pr-description.md
* reflection.md
* final-ai-usage-summary.md
* tool-workflow.md
* AI prompt history

## Milestones

| Milestone | Criteria |
| --------- | -------- |
| M1 — Project Baseline | Build succeeds; decisions documented ✅ |
| M2 — Domain and State Machine | State machine implemented and unit tested |
| M3 — Repository Infrastructure | Repoinit, service user, JCR persistence on Publish |
| M4 — Backend API | All Core API endpoints on Publish |
| M5 — Dispatcher | API allowed and not cached ✅ |
| M6 — Frontend | Core UI workflows on Publish ✅ |
| M7 — Integration Tests | State-machine and API ITs pass on Publish ✅ |
| M8 — Topology | Author/Publisher/Dispatcher validated ✅ |
| M9 — Final Review | All Core acceptance criteria pass ✅ |
| M10 — Stretch Auth | AEM native auth + groups + protected API ✅ |

## Phase 13 — Stretch: AEM Authentication & Authorization ✅

### Tasks (Complete)

* Authentication design — AEM native (Granite login + CUG); rejected custom login/JWT
* Repoinit groups: `mytickets-users`, `mytickets-agents`, `mytickets-admins` with nesting
* Seed users: `ticketuser`, `agent1–3`, `admin` group assignments
* CUG on ticket pages (`ui.content`)
* `TicketAuthorizationService` — group checks, assignee validation, assignee listing via service user
* `TicketApiAuthorizationFilter` — GET requires users; POST/PATCH requires agents/admins
* `AuthenticatedUserRequestFilter` + `RequestAuthenticatedUserSource` — session identity binding
* `UnauthorizedException` / `ForbiddenException` — API error mapping (401/403)
* Server-derived `createdBy`; `RequestBodyParser` rejects client `createdBy`
* Frontend: `data-can-write`, 401 login redirect, logout button, disabled read-only UI
* Dispatcher: login/logout filter rules; cache deny for auth paths and ticket pages
* Tests: filter tests, auth ITs, model tests, service regression
* Service user ACL: `jcr:read` on `/home/users` and `/home/groups` for assignee enumeration

### Validation

* `mvn test -pl core` — 187/187 (2026-08-26)
* `TicketApiAuthIT` + updated `TicketApiIT` — verified 2026-08-27 (full IT suite)
* Partial manual curl validation on Publish — see `test-results.md`

## AI Usage Plan

AI will be used for requirement analysis, design, implementation, test design, debugging, code review, and documentation.

AI is not the final authority. Generated code is validated using project conventions, Maven builds, automated tests, AEM runtime validation, manual review, and acceptance criteria.

## Risks

| Risk | Mitigation |
| ---- | ---------- |
| Incorrect AEM API assumptions | Verify against AEM SDK `2026.8.27673...` and official docs |
| Over-engineering | Keep Core scope small; no Stretch until complete |
| Incorrect state transitions | Centralize state machine; test every transition |
| Author/Publish data confusion | Document and test on Publish only |
| JCR search performance | JCR-SQL2 `LIKE` sufficient at Core scale; no custom Oak index unless needed |
| Dispatcher caching | Explicit no-cache rules for `/bin/mytickets/api/tickets*` |
| Client-trusted user IDs | Document as Core limitation; validate existence only |
| AI-generated defects | Builds, tests, runtime validation, human review |
