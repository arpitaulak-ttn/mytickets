# Final AI Usage Summary

Cross-phase summary of Cursor usage for the Support Ticket Management System Core.

**Tool:** Cursor  
**Project:** AEM as a Cloud Service Maven archetype (`mytickets`)  
**Approach:** Incremental, human-validated, documentation-backed

---

## Phase overview

| Phase | AI role | Human role | Validation | Outcome |
| ----- | ------- | ---------- | ---------- | ------- |
| Requirements | Analyse archetype + planning docs | Challenge recommendations; lock Core scope | Document review | Baseline in `requirements-analysis.md` |
| Planning | Draft/update planning files | Approve architecture (Publisher runtime, etc.) | Peer self-review | Updated planning set |
| Architecture | Propose layering, API, JCR model | Reject SPA/auth/pagination | Design docs | `design-notes.md` |
| Implementation | Generate Java/HTL/JS/config | Slice-by-slice approval; run Maven | Unit + IT tests | Core features complete |
| Testing | Author test classes/matrices | Run `mvn test` / `mvn verify` | `test-results.md` | 176 unit; 28 ticket IT pass |
| Debugging | Investigate failures | Confirm with curl/browser | Episode notes | Real fixes documented |
| Code review | Surface risks/patterns | Accept/reject findings | `code-review-notes.md` | Fixes applied |
| UI/UX | Propose visual/UX improvements | Enforce no new features | Build + browser | Polished Core UI |
| Documentation | Draft assessment artifacts | Prevent fabricated evidence | Consistency audit | This submission pack |

---

## Requirements

- **AI:** Repository inspection; Core vs Stretch mapping; draft requirements updates.
- **Human:** Challenged Publisher-only API, field-edit rules, 409 for invalid transitions.
- **Representative prompt (summary):** “Read planning docs and identify modules relevant to Core implementation without coding yet.”
- **Outcome:** Locked baseline before application code.

---

## Planning

- **AI:** Updated eight planning documents after decisions.
- **Human:** Directed “do not implement yet” gates between planning and coding.
- **Validation:** Document cross-reference.
- **Outcome:** `implementation-plan.md` as delivery roadmap.

---

## Architecture

- **AI:** Proposed path-bound servlets, service user, three HTL components.
- **Human:** Rejected monolithic SPA; accepted PATCH/POST split.
- **Outcome:** Publisher-canonical runtime architecture.

---

## Implementation

- **AI:** Code generation across `core`, `ui.apps`, `ui.frontend`, `ui.config`, `dispatcher`.
- **Human:** Incremental milestones; deploy to Publish.
- **Validation:** `mvn test -pl core`, package install, manual UI.
- **Outcome:** Full Core feature set.

---

## Testing

- **AI:** Wrote state machine unit tests and `TicketApiIT` invalid-transition matrix.
- **Human:** Executed Maven; recorded actual counts in `test-results.md`.
- **Outcome:** Strong automated evidence for state machine rules.

---

## Debugging

- **AI:** Root-cause analysis for URL mapping, CSRF, CSS `hidden`, Java baseline.
- **Human:** curl/browser verification.
- **Outcome:** `debugging-notes.md` with real episodes only.

---

## Code review

- **AI:** Pattern/security/maintainability review.
- **Human:** Accepted/rejected per Core scope.
- **Outcome:** `code-review-notes.md`, `review-fixes.md`.

---

## UI/UX

- **AI:** Shared SCSS design system, component layout, loading/error/empty states.
- **Human:** Explicit “no feature expansion” constraint; reported visible alert bug.
- **Outcome:** Professional internal-tool UI within Core scope.

---

## Stretch — Authentication & Authorization

| Phase | AI role | Human role | Validation |
| ----- | ------- | ---------- | ---------- |
| Auth design | AEM native vs JWT/custom login | Selected Granite + CUG + groups | Design before code |
| Implementation | Filters, services, repoinit, frontend, dispatcher | Rejected adminResourceResolver; required API authority | 187 unit tests (2026-08-26) |
| Debugging | `data-can-write`, assignee dropdown, login redirect | Validated fixes | `debugging-notes.md` Episodes 7–10 |
| Documentation | This submission update | No fabricated IT re-runs; validated Stretch gaps manually | Gaps closed 2026-08-27 (`test-results.md`) |

---

## Documentation (assessment)

- **AI:** Generate/update submission docs from repo evidence.
- **Human:** Require honest gaps; validate Dispatcher E2E and AEM restart manually; re-run IT suite with Author up.
- **Outcome:** Full test evidence in `test-results.md` (39/39 ITs including Stretch auth + manual validations, verified 2026-08-27).

---

## Responsible AI

Secrets and production credentials were not placed in prompts or committed artifacts. Local dev user passwords are documented in README for local AEM only.

---

## Reusable workflow

See `tool-workflow.md` and `tool-specific/cursor-workflow/README.md`.
