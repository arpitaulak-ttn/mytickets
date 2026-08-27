# Reflection

Honest engineering reflection on building the AEM Support Ticket Management System with Cursor-assisted development.

---

## What did I build?

A Publisher-centric support ticket application on AEM as a Cloud Service:

- REST API for tickets and comments with backend validation and state machine enforcement
- JCR persistence under `/content/mytickets/tickets/` using a dedicated service user
- Three AEM components (`ticket-list`, `ticket-form`, `ticket-detail`) with vanilla JavaScript clientlibs
- Dispatcher configuration for API access, login paths, and short URLs
- **Core:** 176+ unit tests and integration tests on Publish
- **Stretch:** AEM-native authentication and group-based authorization

---

## Stretch — why AEM-native authentication?

The assignment Stretch goal required authentication without building a parallel auth system. Options considered:

| Approach | Outcome |
| -------- | ------- |
| Custom login page + JWT | **Rejected** — violates Stretch constraints; duplicates AEM capabilities |
| AEM Granite login + CUG + groups | **Selected** — uses platform auth; aligns with AEMaaCS patterns |
| Client-supplied `createdBy` | **Rejected** — impersonation risk; replaced with server-derived identity |

AI helped compare options, but the **human decision** was to treat AEM session identity as the source of truth and enforce authorization on the server (`TicketApiAuthorizationFilter`), not in JavaScript alone.

---

## Where did AI help most?

1. **Bootstrapping from archetype** — module map, OSGi patterns, repoinit.
2. **Incremental implementation** — filters, services, HTL, tests in scoped prompts.
3. **Security scaffolding** — group model, filter ordering, exception mapping.
4. **Debugging** — `data-can-write` boolean attribute bug, assignee dropdown ACL, login `resource` URL format.
5. **Documentation** — keeping planning docs aligned with implementation.

---

## Where did AI need challenging?

1. **Identity on Publish** — initial `canWrite` relied on `ResourceResolver.getUserID()` which failed for CUG sessions; required `request.getRemoteUser()` and request-scoped binding.
2. **Assignee listing** — session user cannot enumerate other agents; AI initially used session `UserManager` — fixed with `mytickets-service` (not `adminResourceResolver`).
3. **Frontend as security** — AI correctly gated UI but human insisted API filter remain authoritative.
4. **Test claims** — documentation must not claim passes without executed commands.

---

## How server-side authorization changed the Core design

| Core assumption | Stretch change |
| --------------- | -------------- |
| Client sends `createdBy` | Server derives from session |
| Anyone can call API on Publish | Filter requires group membership |
| Assignee = any existing user | Assignee must be agent/admin |
| No page protection | CUG on ticket pages |

The state machine and JCR structure were **unchanged** — auth wrapped existing behaviour.

---

## Lessons learned

1. **Design auth before coding** — rejecting JWT/custom login early saved rework.
2. **HTL boolean attributes are not JSON booleans** — explicit `"true"`/`"false"` strings required for JS.
3. **Publish user enumeration is restricted** — service user with minimal read ACL is appropriate for assignee dropdowns.
4. **Dispatcher is part of auth** — login URLs must be explicitly allowed.
5. **AI proposes; human validates** — especially security boundaries and test evidence.

---

## Gaps status (2026-08-27)

All Stretch validation gaps from the 2026-08-26 documentation update were closed by candidate manual verification. See `test-results.md` — Stretch manual validation section.

Remaining out-of-scope items: Cypress/`ui.tests`, screenshot archive, visual regression automation.
