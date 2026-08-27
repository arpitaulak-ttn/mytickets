# Debugging Notes

Real issues encountered during Core implementation. Episodes are documented honestly; this is not an exhaustive bug log.

---

## Episode 1 — Java 21 baseline mismatch

### Problem

Maven compiler and enforcer targeted Java 11 while Cloud Manager `.cloudmanager/java-version` specified Java 21.

### Investigation

Cursor inspected `pom.xml`, `it.tests/pom.xml`, and `.cloudmanager/java-version`.

### AI assistance

Recommended minimal POM alignment (compiler `release` and enforcer) without dependency upgrades.

### Human validation

Ran `mvn clean install` and `mvn test -pl core` with Java 21 (jenv).

### Root cause

Archetype default Java 11 settings not updated to match agreed baseline.

### Fix

Updated `pom.xml` and `it.tests/pom.xml` compiler settings to 21.

### Regression testing

Full reactor build and core unit tests.

---

## Episode 2 — Publish short URLs returned 404

### Problem

Mapped short paths (e.g. `/us/en/tickets.html`) returned 404 on Publish when accessed directly on port 4503.

### Investigation

Compared `config.publish` resource resolver mapping with Dispatcher rewrite rules. Cursor identified outgoing-only mapping (`/content/mytickets/</`) that shortened links but did not resolve inbound short URLs on Publish.

### AI assistance

Proposed bidirectional mapping for Publish run mode.

### Human validation

`curl` against Publish for list, detail, and create short URLs (expect 200).

### Root cause

Publish OSGi mapping was outgoing-only; short URLs were generated but not resolved inbound without Dispatcher rewrite.

### Fix

Updated `ui.config/.../config.publish/org.apache.sling.jcr.resource.internal.JcrResourceResolverFactoryImpl.cfg.json` to bidirectional mapping (`/content/mytickets/:/`).

### Regression testing

Added `TicketPageUrlIT` (4 tests). Manual curl verification.

---

## Episode 3 — Inconsistent navigation URLs (full vs short paths)

### Problem

HTML `href` links used short mapped paths, but JavaScript `data-detail-page` / `data-create-page` attributes retained full `/content/mytickets/...` paths, causing inconsistent "View" navigation on Publish.

### Investigation

Compared HTL output with Sling model path resolution. Reviewed `TicketUiPathSupport` and run modes.

### AI assistance

Implemented run-mode-aware URL mapping in Sling models using `SlingSettingsService` (short URLs only on `publish`).

### Human validation

Inspected rendered HTML `data-*` attributes on Publish; verified short paths.

### Root cause

Models always emitted repository paths; link rewriter shortened `href` only.

### Fix

`TicketUiPathSupport`, `TicketListModel`, `TicketFormModel`, `TicketDetailModel` + unit tests.

### Regression testing

`TicketUiPathSupportTest`, `TicketListModelTest` (publish short-path case).

---

## Episode 4 — CSRF failures on ticket mutations

### Problem

POST/PATCH requests from the browser failed until CSRF token handling was added.

### Investigation

Reviewed AEM CSRF requirements for Sling POST servlet endpoints. Network tab showed 403 responses.

### AI assistance

Added CSRF token fetch (`/libs/granite/csrf/token.json`) and `CSRF-Token` header in `ticket-api.js`, with retry on 403.

### Human validation

Manual create/update/status change flows on Publish.

### Root cause

AEM requires CSRF token for mutating requests from the browser.

### Fix

`ui.frontend/.../ticket/ticket-api.js`

### Regression testing

Manual UI flows; API ITs use admin client (not browser CSRF path).

---

## Episode 5 — TypeScript stack removed; ESLint/build friction

### Problem

After converting to vanilla JS, webpack build failed on ESLint rules (`no-inner-declarations`, `func-style`) and temporarily on missing `acorn` peer dependency.

### Investigation

Reviewed `webpack.common.js`, `.eslintrc.js`, and `package.json` after TS removal.

### AI assistance

Simplified webpack/eslint config; fixed `ticket-list.js` lint issue; restored `acorn` for webpack.

### Human validation

`npm run prod` success.

### Root cause

TypeScript tooling and stricter ESLint config not aligned with vanilla JS source.

### Fix

Removed TS deps; JS-only webpack/eslint; documentation updated.

### Regression testing

`npm run prod`; Maven frontend module build.

---

## Episode 6 — Loading/error alerts always visible (UI/UX phase)

### Problem

After UI refinement, loading and error alert panels remained visible even when tickets loaded successfully.

### Investigation

Browser inspection + CSS review. `.cmp-ticket-alert { display: flex }` overrode the HTML `hidden` attribute.

### AI assistance

Added `[hidden] { display: none !important; }` rules for alerts, panels, and layout wrappers.

### Human validation

Browser check after CSS rebuild and `ui.apps` deploy.

### Root cause

CSS `display: flex` specificity beat browser default `[hidden]` behaviour.

### Fix

`_ticket-shared.scss`, `_ticket-list.scss`, `_ticket-detail.scss`

### Regression testing

Manual UI check on Publish ticket list.

---

## Episode 6 — Repoinit ACL not applied on new instance

### Problem

On a fresh AEM instance, repoinit created `mytickets-service` but did not grant write access to `/content/mytickets/tickets`. Ticket API persistence failed.

### Investigation

Compared repoinit script with AEM as a Cloud Service service-user guidance. Resource-based `set ACL on /path ... for mytickets-service` does not reliably apply for service users; principal ACLs require the user under `system/cq:services`.

Also found `ui.content` installed an empty `/content/mytickets/tickets` node via content package merge, which is unnecessary because repoinit owns that runtime path.

### AI assistance

Recommended switching to:

```text
create service user mytickets-service with forced path system/cq:services/mytickets
ensure principal ACL for mytickets-service
  allow jcr:all on /content/mytickets/tickets
  allow jcr:read on /home/users
end
```

### Human validation

Redeploy `ui.config` to Publish; confirm principal permissions on service user in User Management; verify ticket create via API.

### Root cause

Resource-based `set ACL` for a service user not created under `system/cq:services` — principal ACLs were never applied (AEMaaCS uses principal-based authorization for system service users).

### Fix

- `ui.config/.../RepositoryInitializer~mytickets.cfg.json` — forced path + `ensure principal ACL`
- Removed `ui.content/.../content/mytickets/tickets/.content.xml` (folder created by repoinit only)

### Regression testing

Redeploy `ui.config`; create ticket via API/UI on Publish.

---

## Episode 7 — Stretch: form fields disabled for agents (`data-can-write`)

### Problem

After Stretch auth implementation, agent/admin users saw all form inputs disabled; create/edit UI non-functional.

### Investigation

Browser devtools showed `data-can-write` present without value (HTML boolean attribute). JavaScript checked `getAttribute('data-can-write') === 'true'`, which failed for empty attribute.

### Cursor assistance

Identified HTL boolean rendering vs strict string comparison in `ticket-form.js` / `ticket-detail.js`.

### Human validation

curl page HTML as `agent1` — confirmed `data-can-write` without `="true"` before fix; `data-can-write="true"` after HTL change.

### Root cause

HTL `${model.canWrite}` renders boolean attribute without value when true.

### Fix

HTL: `data-can-write="${model.canWrite ? 'true' : 'false'}"` on all ticket components.

### Regression testing

Manual browser check; `TicketFormModelTest` agent `isCanWrite` assertions.

---

## Episode 8 — Stretch: login redirect `resource` parameter

### Problem

After Granite login, user was not returned to the ticket page despite `resource` query parameter.

### Investigation

`buildLoginUrl` used `window.location.href` (full URL with scheme/host). Granite login expects repository path.

### Fix

`ticket-api.js`: use `window.location.pathname + window.location.search` for `resource` param.

### Validation

Full browser CUG redirect and Dispatcher auth flow — verified 2026-08-27 (`test-results.md`).

---

## Episode 9 — Stretch: assignee dropdown shows only current agent

### Problem

Logged in as `agent3`, assignee dropdown showed only "Unassigned" and `agent3`.

### Investigation

`listAgentAssigneeOptions` used end-user `ResourceResolver`; on Publish, users can only enumerate their own user entry under `/home/users`.

### Fix

Load group members via `mytickets-service` `ResourceResolver`; repoinit ACL `jcr:read` on `/home/groups`; recursive group member collection for nested `mytickets-admins`.

### Regression testing

`TicketAuthorizationServiceTest`; manual UI after deploy.

---

## Episode 10 — Stretch: Dispatcher blocks login page

### Problem

Granite login URL not reachable through Dispatcher.

### Fix

Added `filters.any` rules for `/libs/granite/core/content/login.html`, `j_security_check`, Sling login, and logout paths.

### Validation

Config review; live Dispatcher Stretch auth test — validated 2026-08-27 (`test-results.md`).

---

## Episodes not deeply documented

Smaller issues (content page `cq:responsive`, clientlib entry points, repoinit tickets folder) were resolved during implementation without separate long-form write-ups. See `implementation-plan.md` and git history.

## Honest assessment

The project had **several integration/configuration issues** typical of AEM Publish + frontend + OSGi mapping work. The majority of business-logic defects were caught by unit and integration tests early. UI issues required manual browser validation.
