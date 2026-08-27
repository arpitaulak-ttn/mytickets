# AI Prompts — Design Phase

---

## Session: API and persistence design

### Prompt / Purpose (summary)

Finalize API contract, JCR data model, and backend layering after planning lock.

### Context Provided

Locked `requirements-analysis.md`, state machine rules, Publisher runtime decision.

### Cursor Response Summary

Documented path-bound servlet at `/bin/mytickets/api/tickets` (implementation path), PATCH vs POST status split, repoinit for `/content/mytickets/tickets`, service user `mytickets-service`, DTO vs Sling Model separation.

### What I Accepted

- PATCH for fields, POST `/status` for lifecycle
- JCR structure under `/content/mytickets/tickets/{id}`
- Comments as child resources
- UserManager existence checks only

### What I Changed

API path documented in places as `/bin/mytickets` during early planning; corrected in implementation and assessment docs to `/bin/mytickets/api/tickets`.

### What I Rejected

Exposing JCR paths in JSON; storing tickets as Author-managed content.

### Why

Security and AEM topology constraints.

### Validation

`data-model.md`, `api-contract.md`, `design-notes.md` cross-review.

---

## Session: Frontend architecture

### Prompt / Purpose (summary)

Design three HTL components with thin server / rich client pattern.

### Cursor Response Summary

`ticket-list`, `ticket-form`, `ticket-detail`; `data-cmp-is` bootstrapping; shared `ticket-api.js`; no SPA.

### What I Accepted

AEM-native components + clientlibs; fetch to Publish API.

### What I Rejected

Monolithic `ticketmanagement` component; client-side state machine authority.

### Why

Assignment requires AEM components; backend must enforce rules.

### Validation

`ui-flow.md`, `design-notes.md`.

---

## Session: Dispatcher design

### Prompt / Purpose (summary)

Allow ticket API through Dispatcher; avoid caching dynamic responses.

### Cursor Response Summary

Filter rules for GET/POST/PATCH on `/bin/mytickets/api/tickets*`; cache exclusions.

### What I Accepted

Explicit allow rules in `filters.any`.

### Validation

Config file review; **manual Dispatcher E2E validated by candidate** (2026-08-25, `test-results.md`).

---

## Session: URL mapping design (Publish)

### Prompt / Purpose (summary)

Support short public URLs on Publish (`/us/en/tickets.html`).

### Cursor Response Summary

Bidirectional resource resolver mapping on Publish; Dispatcher rewrite for inbound paths.

### What I Accepted

`config.publish` mapping `/content/mytickets/:/`.

### What I Rejected

Outgoing-only mapping (caused 404 on direct Publish access).

### Why

Short URLs must resolve on Publish without Dispatcher in local dev.

### Validation

`TicketPageUrlIT`; curl checks (see `debugging-notes.md`).

---

## Session: UI/UX refinement design

### Prompt / Purpose (summary)

Improve UI/UX without feature expansion — professional internal tool look.

### Cursor Response Summary

Shared `cmp-ticket-app` design tokens, badges, alerts, skeleton loading, responsive table, detail sidebar layout.

### What I Accepted

Visual hierarchy, loading/error/empty states, accessibility basics.

### What I Rejected

New UI framework; external assets; pagination/sorting UI.

### Validation

`npm run prod`; browser check on Publish.

---

## Session: Stretch — Authentication & authorization design (summary)

**Prompt summary reconstructed from available development history.**

### Purpose

Design Stretch auth using AEM-native mechanisms; document group model and API boundaries.

### Cursor response (summary)

Granite login + CUG for pages; `TicketApiAuthorizationFilter` for API; nested groups; server `createdBy`; service user for assignee enumeration.

### Human decision

Accepted. Rejected custom login, JWT, client `createdBy`, frontend-only security.

### Validation

Implementation + `design-notes.md` Stretch section; unit/integration tests per `test-results.md`.
