# Implementation Prompts

## 2026-08-24 — Java 21 and AEM SDK alignment

### Purpose

Align the generated AEM archetype project with the agreed technical baseline (Java 21, AEM SDK `2026.8.27673.20260811T193135Z-260700`) before implementing ticket functionality. No application code changes.

### Summary of Cursor's response

Cursor inspected the project and reported:

* **AEM SDK** — already set to `2026.8.27673.20260811T193135Z-260700` in root `pom.xml`; no change needed.
* **Java** — mismatch: `.cloudmanager/java-version` was 21 but Maven compiler `release`, enforcer minimum, and `it.tests` compiler properties were 11.
* **Minimum changes** — update `pom.xml` (compiler `release` 11→21, enforcer 11→21) and `it.tests/pom.xml` (compiler source/target 11→21).
* Ran builds with Java 21 via jenv (`openjdk64-21.0.10`).

### What I accepted

* Java 21 alignment via minimal POM changes only (no dependency upgrades, no application code).
* AEM SDK confirmed as already correct — no POM change for SDK.
* Validation requirement: full `mvn clean install` before claiming success.

### What I changed

* `pom.xml` — `maven-compiler-plugin` `<release>` 11 → 21; `maven-enforcer-plugin` minimum Java 11 → 21.
* `it.tests/pom.xml` — `maven.compiler.source` / `maven.compiler.target` 11 → 21.

### What I rejected

* No architectural or dependency changes were proposed or rejected in this step.
* No ticket functionality was implemented.

### How I validated the result

Builds executed with Java 21 (`openjdk64-21.0.10` via jenv):

| Command | Result |
| ------- | ------ |
| `mvn clean install` | BUILD SUCCESS (~102s) |
| `mvn clean test -pl core` | BUILD SUCCESS — Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 |
| `mvn clean install -pl all -am` | BUILD SUCCESS (includes AEM Analyser) |
| `mvn clean compile -pl it.tests` | BUILD SUCCESS — `Compiling 2 source files with javac [debug release 21]` |
| `mvn help:evaluate -Dexpression=aem.sdk.api -DforceStdout` | `2026.8.27673.20260811T193135Z-260700` |
| `javap` on `SimpleServlet` | Class file major version 65 (Java 21) |

Pre-existing warnings noted (not introduced by this change): BND baseline, npm `acorn` peer dependency, webpack `glob-import-loader`, npm `stable@0.1.8` deprecation.

Environment note: without jenv, `mvn -version` reported Java 11; enforcer now requires Java 21.

---

## Implementation milestones (summary)

| # | Milestone | Outcome | Validation |
| - | --------- | ------- | ---------- |
| 1 | AEM project baseline | Archetype inspected | Read-only review |
| 2 | Java 21 / SDK alignment | POM updated | `mvn clean install` (Phase 1) |
| 3 | Domain + state machine | `TicketStateMachine`, domain types | `TicketStateMachineTest` (23 tests) |
| 4 | JCR persistence | Repositories, repoinit, service user | Repository + persistence tests |
| 5 | Service layer | `TicketService`, `CommentService`, validation | Service unit tests |
| 6 | REST API | `TicketsApiServlet` at `/bin/mytickets/api/tickets` | `TicketsApiServletTest`, `TicketApiIT` |
| 7 | Integration tests | `TicketApiIT`, `TicketPageUrlIT`, archetype `GetPageIT`/`CreatePageIT` | **33/33** with Author + Publish (2026-08-25) |
| 8 | AEM components | `ticket-list`, `ticket-form`, `ticket-detail` | HTL validation, manual UI |
| 9 | Frontend integration | Vanilla JS clientlibs, CSRF | `npm run prod`, manual flows |
| 10 | Dispatcher | API filter/cache rules | Config review + **manual E2E validated** (2026-08-25) |
| 11 | UI/UX refinement | Shared SCSS, badges, states | Build + browser |
| 12 | Assessment docs | Evidence pack | Full test + manual validation recorded |
| 13 | **Stretch auth** | Groups, CUG, API filter, identity, logout | `mvn test -pl core` 187/187 (2026-08-26) |

### Stretch implementation (summary)

- `TicketAuthorizationService`, `TicketApiAuthorizationFilter`, `AuthenticatedUserRequestFilter`
- CUG on ticket pages; repoinit groups and seed users
- Server-derived `createdBy`; `RequestBodyParser` rejects client identity
- Frontend auth UX + logout; Dispatcher login rules

See `debugging-notes.md` Episodes 7–10.

### Problems encountered (representative)

- Publish short URL 404 → bidirectional resolver mapping
- `data-*` path mismatch → run-mode-aware models
- CSRF 403 on mutations → token in `ticket-api.js`
- TypeScript removal → JS-only webpack/eslint
- `[hidden]` alerts visible → CSS specificity fix

See `debugging-notes.md` for details.

