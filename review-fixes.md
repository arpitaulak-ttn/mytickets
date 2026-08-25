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

## Documentation-only fixes (assessment phase)

| Item | Action |
| ---- | ------ |
| TypeScript references | Updated to JavaScript across docs |
| UI/UX refinement | Documented in `design-notes.md`, `reflection.md` |
| `[hidden]` CSS bug | Fixed in SCSS; documented in `debugging-notes.md` |
| Prompt history | Expanded under `ai-prompts/` |

## Not fixed (documented limitations)

- No authentication
- No pagination/sorting
- Archetype Author ITs still fail without Author instance
- Dispatcher live E2E not recorded in `test-results.md`
