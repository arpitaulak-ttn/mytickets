# Review Fixes

Fixes applied following AI-assisted code review (`code-review-notes.md`).

| ID | Fix | Files | Validation |
| -- | --- | ----- | ---------- |
| CR-01 | Align API base path in documentation to `/bin/mytickets/api/tickets` | `api-contract.md`, `README.md`, `implementation-plan.md`, `ui-flow.md` | Grep + IT constants |
| CR-02 | Keep status hints UX-only; show API errors on 409 | `ticket-detail.js`, `ticket-status-hints.js` | `TicketApiIT` invalid transition matrix |
| CR-03 | Service user repoinit + mapper | `ui.config` repoinit, service user mapper | Deploy + persistence IT |
| CR-04 | User existence validation | `UserValidationService.java` | Unit + IT tests |
| CR-05 | Dispatcher filter allows ticket API methods | `dispatcher/.../filters.any`, `cache/rules.any` | Config review |
| CR-06 | DTO mapping hides JCR paths | Repository + API layer | API response inspection |
| CR-07 | Thin HTL/models | `ticket-*.html`, `Ticket*Model.java` | Component review |
| CR-08 | CSRF token in frontend API client | `ticket-api.js` | Manual mutation UI |
| CR-09 | Document archetype IT Author dependency | `test-results.md`, `test-strategy.md` | IT execution record |

## Stretch review fixes

| ID | Fix | Files | Validation |
| -- | --- | ----- | ---------- |
| CR-10 | API authorization filter before servlet | `TicketApiAuthorizationFilter.java` | Filter + IT tests |
| CR-11 | Session user binding + model `canWrite` | `AuthenticatedUserRequestFilter`, models | Unit tests |
| CR-12 | Service user for assignee options | `TicketAuthorizationService`, repoinit | `TicketAuthorizationServiceTest` |
| CR-13 | Dispatcher login/logout filters | `filters.any`, `cache/rules.any` | Config review |
| — | HTL explicit `data-can-write` strings | `ticket-*.html` | curl HTML check |
| — | Login `resource` pathname fix | `ticket-api.js` | Code review |
| — | Logout button | `TicketAuthUiModel`, `ticket-auth-actions` | `TicketAuthUiModelTest` |

## Documentation-only fixes (assessment phase)

| Item | Action |
| ---- | ------ |
| TypeScript references | Updated to JavaScript across docs |
| UI/UX refinement | Documented in `design-notes.md`, `reflection.md` |
| `[hidden]` CSS bug | Fixed in SCSS; documented in `debugging-notes.md` |
| Prompt history | Expanded under `ai-prompts/` |

## Not fixed (documented limitations)

* No pagination/sorting
* Archetype Author ITs still fail without Author instance
* Browser CUG login redirect and Dispatcher auth E2E — verified 2026-08-27 (`test-results.md`)
