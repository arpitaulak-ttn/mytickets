# Reflection

Honest engineering reflection on building the AEM Support Ticket Management System Core with Cursor-assisted development.

---

## What did I build?

A Publisher-centric support ticket application on AEM as a Cloud Service:

- REST API for tickets and comments with backend validation and state machine enforcement
- JCR persistence under `/content/mytickets/tickets/` using a dedicated service user
- Three AEM components (`ticket-list`, `ticket-form`, `ticket-detail`) with vanilla JavaScript clientlibs
- Dispatcher configuration for API access and short URLs
- 176 unit tests and 28 ticket-related integration tests on Publish

---

## Where did AI help most?

1. **Bootstrapping from archetype** — quickly mapping modules, OSGi patterns, and where ticket code should live.
2. **Boilerplate generation** — servlets, repositories, HTL shells, webpack clientlibs, repoinit scripts.
3. **Test matrices** — especially invalid status transition coverage in `TicketApiIT`.
4. **Debugging configuration issues** — Publish URL mapping, CSRF, CSS `hidden` attribute conflicts.
5. **Documentation updates** — keeping planning docs aligned after architectural decisions.

---

## Where did AI produce weak or wrong suggestions?

1. **Initial planning assumptions** — some paths (e.g. `/api/tickets` shorthand, TypeScript stack) did not match final implementation without human correction.
2. **Overconfidence on “validated” UI** — AI sometimes reported success from curl/build without full browser regression; human browser checks were still required.
3. **Risk of scope creep** — suggestions occasionally drifted toward convenience features (extra abstractions, doc rewrites) that were rejected to keep Core minimal.

---

## How were problems caught?

- **Maven test failures** — compiler/enforcer, unit tests, IT failures
- **curl / browser inspection** — Publish URL mapping, HTML `data-*` attributes, visible alert panels
- **Challenging recommendations** — explicit user review of Publisher-only runtime and field-update rules before coding
- **Code review pass** — documented in `code-review-notes.md`

---

## Decisions requiring human judgment

| Decision | Why human judgment mattered |
| -------- | --------------------------- |
| Publisher as canonical runtime | Assignment topology + JCR separation |
| Field updates on any status | Business rule choice vs locking closed tickets |
| HTTP 409 for invalid transitions | API contract clarity |
| Vanilla JS instead of TypeScript | Simpler stack for assessment scope |
| UX status hints without client state machine | Balance usability vs authority |
| UI/UX refinement without new features | Scope boundary enforcement |

---

## Incremental prompting

Breaking work into phases (baseline → domain → API → UI → dispatcher → tests → UI polish) reduced risk. Each slice had a verifiable outcome before moving on. A single “build the whole app” prompt would have hidden integration issues until late.

---

## What I learned about AEM

- Author and Publish have **separate JCR repositories** — ticket data must be validated on Publish.
- **Resource resolver mappings** affect both link generation and inbound short URL resolution.
- **Service users + repoinit** are essential for secure runtime data writes.
- **CSRF** is required for browser-initiated mutations.
- **Sling Models** are appropriate for author dialog config, not for ticket runtime data in Core.

---

## What would I change in a real project?

- Run integration tests in CI with both Author and Publish (or drop archetype Author ITs).
- Add structured UI test suite (even smoke Playwright/Cypress) for critical flows.
- Automate Dispatcher validation in pipeline.
- Centralise API path constants in docs from a single source of truth.
- Feature flags / environment config for API base paths across Author/Publish/Dispatcher.

---

## Reusable prompts

Patterns that worked well (summarised — see `ai-prompts/`):

- “Inspect the repository; do not modify files yet.”
- “Challenge this architectural recommendation before we lock it.”
- “Implement [slice] only; run tests; report failures.”
- “Fix [symptom] on Publish; show root cause before changing code.”
- “Update documentation to match implementation evidence; do not invent test results.”

---

## AI is not autonomous

Cursor accelerated implementation and documentation, but **every architectural lock, test execution, and deployment was human-directed or human-verified**. AI proposals were treated as drafts until validated against builds, tests, or runtime behaviour.
