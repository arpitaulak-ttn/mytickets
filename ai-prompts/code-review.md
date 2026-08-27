# AI Prompts — Code Review Phase

---

## Session: AI-assisted review (Core complete)

### Prompt / Purpose (summary)

Review implementation for AEM practices, security, API alignment, frontend boundaries, tests.

### Context Provided

Completed `core`, `ui.apps`, `ui.frontend`, `ui.config`, `dispatcher`, `it.tests`.

### Cursor Response Summary

Findings documented in `code-review-notes.md`: API path doc drift, CSRF, service user, no client state machine, Dispatcher rules, archetype IT noise.

### What I Accepted

Documentation alignment fixes; CSRF helper; explicit Dispatcher allows.

### What I Rejected

Adding authentication to address user-ID spoofing (documented as Core limitation).

### Why

Stretch / out of Core scope.

### Validation

`review-fixes.md` checklist; CR-05 Dispatcher E2E manually validated (2026-08-25); full IT suite 33/33 with Author running.

---

## Session: UI/UX review

### Prompt / Purpose (summary)

UI refinement without scope expansion — verify no backend changes required.

### Cursor Response Summary

SCSS-only + HTL structure + JS presentation changes; no API contract changes.

### What I Accepted

Shared design system; user-facing error formatting in `ticket-ui.js`.

### Validation

Build + manual UI; `TicketApiIT` 24/24 unchanged after UI phase.

---

## Session: Post-review evidence closure

### Prompt / Purpose (summary)

Close review findings that depended on runtime validation (Dispatcher live test, full IT suite with Author).

### Context Provided

Candidate validated Dispatcher E2E and AEM restart; Author instance started for IT re-run.

### Cursor Response Summary

Update `code-review-notes.md` CR-05 validation and CR-09 decision; align `acceptance-criteria.md` with evidence.

### What I Accepted

Mark CR-05 as validated via manual Dispatcher E2E; note 33/33 IT pass when Author + Publish running.

### What I Rejected

Closing CR-09 by deleting archetype ITs (document only; optional future cleanup).

### Why

Archetype tests are low severity; ticket ITs are the Core signal.

### Validation

`test-results.md`; `mvn verify -Plocal -pl it.tests` BUILD SUCCESS (2026-08-25, verified twice).

---

## Session: Stretch — Security review (summary)

**Prompt summary reconstructed from available development history.**

### Purpose

Review Stretch auth for impersonation, API bypass, anonymous write, admin privilege use.

### Cursor response (summary)

Documented CR-10–CR-13 in `code-review-notes.md`; confirmed server `createdBy`, API filter authority, service user for assignees.

### Human decision

Accepted backend-authoritative model; rejected JWT and adminResourceResolver.

### Validation

Unit tests + partial manual curl; see `code-review-notes.md` Stretch section.
