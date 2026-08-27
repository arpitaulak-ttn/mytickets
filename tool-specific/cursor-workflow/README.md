# Cursor Workflow

Practical Cursor usage for the My Ticket System AEM project.

---

## Repository context

- Open the **Maven multi-module root** (`mytickets/`) as the workspace.
- `AGENTS.md` and `.cursor/rules` provide persistent AEM constraints (modules, build commands, branch safety).
- Cursor reads `core/`, `ui.apps`, `ui.config`, etc. directly — no need to paste entire files into prompts if they are in the workspace.

---

## Incremental prompts (not one-shot)

The workflow **intentionally avoided** asking Cursor to generate the entire application in one prompt.

Typical sequence:

1. Inspect repository (read-only)
2. Challenge / lock architecture in docs
3. Align Java 21 / SDK baseline
4. Implement domain + state machine + tests
5. Persistence + repoinit + service user
6. API servlet + servlet tests
7. HTL components + clientlibs
8. Dispatcher rules
9. Integration tests on Publish
10. UI/UX refinement (scoped)
11. Documentation / evidence pack
12. **Stretch:** Auth architecture → implementation → security review → doc update

Each step ended with **Maven or curl validation** before continuing.

---

## Stretch — Authentication workflow

1. **Architecture first** — explicit prompt to use AEM native auth; reject JWT/custom login before coding.
2. **Challenge AI** — user questioned Publisher session identity, assignee listing, frontend vs API security.
3. **Incremental delivery** — repoinit → filter → services → HTL/JS → dispatcher rules.
4. **Security testing** — filter tests, auth IT, curl impersonation attempts.
5. **Post-ship fixes** — `data-can-write` HTL string, login pathname, service user for groups.
6. **Documentation pass** — repo as source of truth; honest test evidence gaps.

**Engineering principle recorded:** AI proposed options; human selected AEM-native approach.

---

## Context management

| Practice | Reason |
| -------- | ------ |
| Reference file paths in prompts | Reduces hallucination |
| Keep planning docs in repo | Single source of truth across sessions |
| Summarize decisions in markdown | Survives chat context limits |
| Use `ai-prompts/` for prompt history | Assessment evidence |

---

## Inspect before modify

Early prompt pattern:

> Inspect the repository and determine [modules, SDK, Java, …]. **Do not modify any files.**

This prevented premature code generation before architecture was locked.

---

## Plans before implementation

Planning updates were required **before** ticket Java/HTL existed. Implementation prompts referenced locked `design-notes.md` and `api-contract.md`.

---

## Focused implementation prompts

Examples (summarised):

- "Implement `TicketStateMachine` and unit tests only."
- "Add repoinit and service-user mapper in `ui.config`."
- "Wire `TicketsApiServlet` to services; add servlet tests."
- "Implement `ticket-list` HTL + JS; no new backend APIs."

---

## Test prompts

- "Add `TicketApiIT` covering invalid transitions with HTTP 409 and unchanged status."
- "Run `mvn test -pl core` and report actual counts."

Cursor runs commands when permitted; human reviews output for `test-results.md`.

---

## Debugging prompts

- "Short URL returns 404 on Publish — investigate resource resolver mapping."
- "Loading div always visible — check CSS vs `hidden` attribute."

Include **symptom**, **environment** (Author vs Publish), and **expected behaviour**.

---

## Review prompts

- "Review Core implementation for AEM security patterns and API alignment."
- "UI/UX refinement must not add features — review scope."

Findings go to `code-review-notes.md`; fixes to `review-fixes.md`.

---

## Documentation prompts

- "Update assessment docs from repo evidence; do not invent test results."
- "Record prompt history with accepted/rejected/changed sections."

---

## Prompt history capture

After significant sessions, append to the relevant `ai-prompts/*.md` file:

- Purpose
- Context
- Cursor summary
- Accepted / changed / rejected
- Why
- Validation

Mark reconstructed prompts as **summary** when exact text unavailable.

---

## Token / usage budget

| Strategy | Benefit |
| -------- | ------- |
| Smaller scoped tasks | Fewer tokens per turn, easier validation |
| Repo files over pasted blobs | Cursor reads on demand |
| Document decisions once | Avoid re-explaining architecture each session |
| Defer Stretch features | Prevents scope creep and wasted iterations |

---

## Security prompts (Stretch)

- "Implement AEM-native authentication — no custom login, no JWT."
- "Can a client impersonate another user via createdBy?"
- "Use service user for assignee listing — not adminResourceResolver."
- "Backend authorization must be authoritative; frontend is UX only."

---

## Security

Do not paste:

- Production passwords or API keys
- Cloud Manager tokens
- Customer PII

Local dev seed user passwords are documented in README for local AEM only.

---

## Related documents

- `tool-workflow.md` — assignment question answers
- `ai-prompts/` — phase-grouped prompt history
- `AGENTS.md` — build and module reference
