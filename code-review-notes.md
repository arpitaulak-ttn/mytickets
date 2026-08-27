# Code Review Notes

AI-assisted code review performed during and after Core implementation. Severity: **High** / **Medium** / **Low**.

Review areas: Java/AEM practices, state machine, persistence, services, API, frontend, security, service-user config, Dispatcher, tests, error handling, maintainability.

---

## Findings

### CR-01 — API path documentation drift

| | |
| - | - |
| **Severity** | Medium |
| **Finding** | Planning docs referenced `/bin/mytickets` while implementation uses `/bin/mytickets/api/tickets` (`TicketApiConstants.BASE_PATH`). |
| **Decision** | Update documentation to match implementation; no servlet path change (working ITs). |
| **Fix** | `api-contract.md`, `README.md`, `implementation-plan.md` |
| **Validation** | Cross-check with `TicketApiHttpSupport.BASE_PATH` and Dispatcher `filters.any` |

### CR-02 — Frontend must not enforce state machine

| | |
| - | - |
| **Severity** | High |
| **Finding** | Risk of duplicating transition rules in JavaScript. |
| **Decision** | Accept UX hints only (`ticket-status-hints.js` disables unlikely buttons); backend remains authoritative. |
| **Fix** | Detail component shows all status buttons; invalid transitions return 409 from API. |
| **Validation** | `TicketApiIT.invalidTransitionsReturn409AndLeaveStatusUnchanged` |

### CR-03 — Service user and ACLs

| | |
| - | - |
| **Severity** | High |
| **Finding** | Ticket writes must not use anonymous or request user for JCR persistence. |
| **Decision** | Accept repoinit + service-user mapper pattern. |
| **Fix** | `mytickets-service` user, ACL on `/content/mytickets/tickets`, `ServiceResourceResolverProvider` |
| **Validation** | Repository tests; successful persistence on Publish |

### CR-04 — UserManager validation (Core → superseded by Stretch)

| | |
| - | - |
| **Severity** | Medium (Core) |
| **Finding** | `createdBy`/`assignedTo` were client-supplied; only existence validated. |
| **Decision (Core)** | Document as limitation. |
| **Stretch resolution** | `createdBy` server-derived; `assignedTo` validated for agent/admin groups; API filter enforces caller authorization. |
| **Validation** | `TicketApiAuthorizationFilterTest`, `TicketApiAuthIT`, `TicketsApiServletTest` |

### CR-05 — Dispatcher must allow mutating API methods

| | |
| - | - |
| **Severity** | High |
| **Finding** | Default deny rules could block PATCH/POST to ticket API. |
| **Decision** | Explicit allow rules for GET/POST/PATCH on `/bin/mytickets/api/tickets*`. |
| **Fix** | `dispatcher/.../filters.any` |
| **Validation** | Config review; live Dispatcher E2E validated manually (2026-08-25, `test-results.md`) |

### CR-06 — Do not expose JCR paths in JSON

| | |
| - | - |
| **Severity** | Medium |
| **Finding** | API DTOs must use logical IDs, not `/content/mytickets/tickets/...` paths. |
| **Decision** | Accept — repositories map nodes to DTOs. |
| **Validation** | API response inspection in servlet tests and ITs |

### CR-07 — HTL must remain thin

| | |
| - | - |
| **Severity** | Medium |
| **Finding** | Business logic in HTL or Sling Models would couple UI to ticket data. |
| **Decision** | Models expose author dialog config only; ticket data via `fetch()` in JS. |
| **Validation** | Component review |

### CR-08 — CSRF for browser mutations

| | |
| - | - |
| **Severity** | High |
| **Finding** | Browser POST/PATCH without CSRF fails on AEM. |
| **Decision** | Accept CSRF token helper in `ticket-api.js`. |
| **Validation** | Manual UI mutation flows |

### CR-09 — Archetype IT noise

| | |
| - | - |
| **Severity** | Low |
| **Finding** | `GetPageIT` / `CreatePageIT` require Author; fail when only Publish runs. |
| **Decision** | Document in `test-results.md`; full suite passes when Author is running (33/33 on 2026-08-25). |
| **Rejected** | Disabling Failsafe entirely. |

---

## Intentionally rejected suggestions

| Suggestion | Reason rejected |
| ---------- | ---------------- |
| SPA / React frontend | Out of scope; AEM component architecture required |
| Authentication / RBAC | Was Core exclusion; **implemented in Stretch** (AEM native) |
| Client-side state machine | Backend must remain authoritative |
| Reject field edits on Closed/Cancelled tickets | Human decision: field updates allowed on any status |
| Pagination and sorting | Core exclusion |
| Single mega-prompt full app generation | Too risky; incremental slices preferred |

---

## Maintainability observations

- Clear layering: servlet → service → repository → JCR
- State machine isolated in `TicketStateMachine`
- Shared frontend utilities (`ticket-api.js`, `ticket-ui.js`)
- Test coverage strongest around state machine and API ITs
- Documentation now aligned to actual API base path

See `review-fixes.md` for applied fixes.

---

## Stretch — Authentication & Authorization Review

### Security questions

| Question | Finding |
| -------- | ------- |
| Can a client impersonate another user via `createdBy`? | **No** — `RequestBodyParser` rejects client `createdBy`; services derive from session. |
| Can a user bypass frontend restrictions via API? | **No** — `TicketApiAuthorizationFilter` runs before servlet; group checks authoritative. |
| Can an unauthenticated user write ticket data? | **No** — POST/PATCH require authenticated agent/admin; anonymous GET returns 401. |
| Can a user outside ticket groups access the app? | **No** — CUG blocks pages; API returns 403 without `mytickets-users`. |
| Does the app use admin privileges for tickets? | **No** — `mytickets-service` only; not `adminResourceResolver`. |

### CR-10 — Backend authorization must be authoritative

| | |
| - | - |
| **Severity** | High |
| **Finding** | Frontend `canWrite` must not be sole security control. |
| **Decision** | Accept `TicketApiAuthorizationFilter` + `TicketAuthorizationService` as authoritative; UI is UX only. |
| **Validation** | `TicketApiAuthorizationFilterTest`, direct curl with `ticketuser` |

### CR-11 — Session identity on Publish pages

| | |
| - | - |
| **Severity** | High |
| **Finding** | `ResourceResolver.getUserID()` may not reflect CUG session user for HTL `canWrite`. |
| **Decision** | `AuthenticatedUserRequestFilter` + explicit `getCurrentUserId()` from `request.getRemoteUser()` in models. |
| **Validation** | `AuthenticatedUserRequestFilterTest`, `TicketFormModelTest` |

### CR-12 — Assignee enumeration via service user

| | |
| - | - |
| **Severity** | Medium |
| **Finding** | End-user session cannot list other agents for dropdown. |
| **Decision** | Use `mytickets-service` with read ACL on `/home/users` and `/home/groups` for assignee options only. |
| **Validation** | `TicketAuthorizationServiceTest` |

### CR-13 — Dispatcher login/logout paths

| | |
| - | - |
| **Severity** | High |
| **Finding** | Default Dispatcher deny blocks Granite login. |
| **Decision** | Explicit allow rules for login and logout URLs. |
| **Validation** | Config review; live Dispatcher Stretch auth validated 2026-08-27 (`test-results.md`) |

### Rejected (Stretch)

| Suggestion | Reason |
| ---------- | ------ |
| Custom JWT login | Assignment requires AEM native auth |
| Custom login page | Same |
| `adminResourceResolver` for user listing | Security constraint |
| Frontend-only RBAC | Backend filter required |
