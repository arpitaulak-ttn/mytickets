# Tool Workflow — Cursor AI-Assisted Development

This document answers the assignment workflow questions for the Support Ticket Management System Core implementation.

**Primary AI tool:** Cursor (IDE-integrated agent with repository context, terminal access, and structured rules)

---

## 1. Primary AI tool used

**Cursor** was used as the primary AI development tool for requirements analysis, planning updates, implementation, testing support, debugging, code review, UI refinement, and documentation.

---

## 2. How project context is provided

Context was provided incrementally rather than in a single mega-prompt:

| Context type | How it was provided |
| ------------ | ------------------- |
| Repository structure | Cursor inspected the AEM archetype modules directly (`core`, `ui.apps`, `ui.config`, etc.) |
| Planning baseline | Existing markdown files (`requirements-analysis.md`, `design-notes.md`, …) were referenced and updated through Cursor |
| Architecture decisions | Explicit user challenges to AI recommendations (e.g. Publisher-only runtime, field edits on closed tickets) were recorded before implementation |
| Workspace rules | `AGENTS.md` and `.cursor/rules` provided persistent AEM project constraints |
| Runtime evidence | Terminal output, Maven builds, curl checks against Publish (`:4503`) |
| Conversation continuity | Multi-turn sessions preserved decision history (see `ai-prompts/`) |

**Intentionally not shared:** passwords, API keys, production credentials, private infrastructure secrets.

---

## 3. AI for requirement analysis

Cursor inspected the empty archetype and existing planning documents, then helped:

- Map Core vs Stretch scope
- Identify Publisher as canonical runtime for ticket data
- Clarify JCR runtime data vs Author-managed content
- Surface gaps (user lookup API, authentication out of scope)

**Human role:** Challenged several initial recommendations (API environment, closed-ticket edits, invalid transition HTTP code) before locking the baseline. See `ai-prompts/planning.md`.

---

## 4. AI for planning and design

Cursor drafted and updated planning documents. The human directed document updates after architectural agreement.

Design evolution is recorded in `design-notes.md` and `ai-prompts/design.md`, including:

- Path-bound Sling servlets
- PATCH for fields / POST for status
- Service-user JCR access
- Three HTL components instead of a monolithic SPA
- Vanilla JavaScript frontend (TypeScript removed after initial archetype stack)

---

## 5. AI for code generation

Cursor generated Java services, servlets, repositories, HTL, JavaScript, SCSS, OSGi config, Dispatcher rules, and tests **in focused increments** (e.g. state machine, then persistence, then API, then UI).

The workflow **did not** use a single prompt to generate the entire application.

---

## 6. How AI-generated code is validated

| Validation | Method |
| ---------- | ------ |
| Compile | `mvn clean install` / module builds |
| Unit tests | `mvn test -pl core` (176 tests) |
| Integration tests | `mvn verify -Plocal -pl it.tests` (ticket ITs on Publish) |
| HTL | `htl-maven-plugin` during `ui.apps` build |
| Dispatcher | `dispatcher/bin/validate.sh` (when run) |
| Manual | Browser/curl against Publish |
| Code review | AI-assisted review with human acceptance/rejection |

---

## 7. AI for testing

Cursor helped author:

- `TicketStateMachineTest` and service/repository tests
- `TicketsApiServletTest`
- `TicketApiIT` (including 409 invalid-transition matrix)
- `TicketPageUrlIT`

Test execution remained a **human-triggered** Maven/terminal step. Results are in `test-results.md` — not invented.

---

## 8. AI for debugging

Cursor assisted investigation of real issues (Publish short URL 404s, URL mapping in `data-*` attributes, CSRF on mutations, visible `hidden` alerts). See `debugging-notes.md` and `ai-prompts/debugging.md`.

Human validation: curl, browser check, re-run tests, redeploy packages.

---

## 9. AI for code review

Cursor performed AI-assisted review of changes (patterns, security, API contract alignment). Findings recorded in `code-review-notes.md`; accepted fixes in `review-fixes.md`.

---

## 10. Information intentionally not shared

- AEM admin passwords beyond local dev defaults in README (documented as local-only)
- Cloud Manager tokens, production dispatcher keys
- Customer PII or production user data
- Unnecessary secrets in prompts

Structural configuration (paths, OSGi service user names, repoinit scripts) was shared because it is required for AEM development context.

---

## 11. Reusing this workflow in a real project

Recommended repeatable process:

1. **Inspect before build** — map archetype/modules; do not assume.
2. **Lock decisions in docs** — separate requirement / decision / assumption.
3. **Challenge AI recommendations** — especially topology and security boundaries.
4. **Implement vertically in slices** — domain → persistence → API → UI → dispatcher → tests.
5. **Validate every slice** — automated tests + targeted manual checks.
6. **Capture prompt history** — what was accepted, changed, rejected, and why.
7. **Keep humans in the loop** — AI proposes; engineer approves and runs builds.

See `tool-specific/cursor-workflow/README.md` for Cursor-specific practices.

---

## 12. Stretch — Authentication & Authorization (added)

Cursor was used for:

- **Architecture analysis** before implementation — AEM native auth vs JWT/custom login
- **Security-focused prompting** — “backend authorization must be authoritative”; “no adminResourceResolver”
- **Incremental implementation** — repoinit groups → filter → services → frontend → dispatcher
- **Challenge prompts** — user asked AI to justify Publisher-only auth patterns; rejected custom login
- **Security testing** — filter tests, auth ITs, curl impersonation checks
- **Post-implementation fixes** — `data-can-write`, login `resource` URL, assignee service user

**Human decisions retained:**

- AEM native authentication selected deliberately
- Client-controlled `createdBy` rejected
- Frontend `canWrite` is UX only; API filter is security boundary
- Service user for assignee listing (not admin resolver)

See `ai-prompts/implementation.md` (Stretch sessions) and `reflection.md`.
