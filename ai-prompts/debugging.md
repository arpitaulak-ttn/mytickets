# AI Prompts — Debugging Phase

See `debugging-notes.md` for full episode write-ups. Summaries below.

---

## Publish short URL 404

### Prompt / Purpose (summary)

Fix 404 when accessing `/us/en/tickets.html` directly on Publish.

### Cursor Response Summary

Identified outgoing-only resource resolver mapping; proposed bidirectional Publish config.

### What I Accepted

OSGi config update in `ui.config` publish run mode.

### Validation

`TicketPageUrlIT`; curl 200 on short URLs.

---

## Inconsistent `data-*` page paths

### Prompt / Purpose (summary)

Fix View/detail links using full repository paths while `href` used short URLs.

### Cursor Response Summary

Run-mode-aware `TicketUiPathSupport` in Sling models.

### Validation

HTML inspection on Publish; `TicketUiPathSupportTest`.

---

## CSRF on mutations

### Prompt / Purpose (summary)

Browser create/update/status failing with 403.

### Cursor Response Summary

CSRF token fetch in `ticket-api.js`.

### Validation

Manual UI flows on Publish.

---

## UI alerts always visible

### Prompt / Purpose (summary)

> "error and loading div are always visible even if the functionality works fine"

### Cursor Response Summary

CSS `display:flex` on `.cmp-ticket-alert` overrode `[hidden]`; add `[hidden]{display:none!important}`.

### What I Accepted

SCSS fix in `_ticket-shared.scss` and related files.

### Validation

Browser check after rebuild/deploy.

---

## TypeScript removal build failures

### Prompt / Purpose (summary)

Remove TypeScript; fix webpack/eslint after vanilla JS conversion.

### Cursor Response Summary

JS-only webpack; ESLint rule conflict in `ticket-list.js`; restore `acorn` peer dep.

### Validation

`npm run prod` success.

---

## Session: Assessment evidence gaps (resolved)

### Prompt / Purpose (summary)

Identify and close remaining test evidence gaps before submission.

### Context Provided

Initial IT run failed on archetype Author tests; Dispatcher and restart not yet recorded.

### Cursor Response Summary

Start Author; re-run `mvn verify -Plocal -pl it.tests`; document manual Dispatcher and restart validation.

### What I Accepted

33/33 IT pass; manual validations recorded without automation claims.

### Validation

See `ai-prompts/testing.md` — full IT suite and manual validation sessions.

---

## Session: Stretch — Auth debugging (summary)

**Prompt summary reconstructed from available development history.**

### Issues documented

- `data-can-write` boolean attribute → fields disabled for agents (`debugging-notes.md` Episode 7)
- Login `resource` full URL vs pathname (Episode 8)
- Assignee dropdown session ACL (Episode 9)
- Dispatcher login blocked (Episode 10)

### Validation

Fixes applied in implementation session; see `debugging-notes.md`.
