# Candidate Information

| Field | Value |
| ----- | ----- |
| Name | Arpit Aulak |
| Role | Senior Software Engineer |
| Primary Technology Stack | AEM |
| Primary AI Tool Used | Cursor |
| Project Option Selected | Support Ticket Management System |
| Assessment Start Date | 24/08/2026 |
| Submission Date |  |

## Setup Summary

| Field | Value |
| ----- | ----- |
| Project | AEM Support Ticket Management System (Core) |
| Repository | `mytickets` (AEM as a Cloud Service Maven archetype) |
| Primary AI tool | Cursor |
| Java version | 21 |
| AEM SDK | `2026.8.27673.20260811T193135Z-260700` |
| Submission phase | Documentation and evidence (post Core implementation) |

## Project Summary

An internal support-ticket application built on AEM as a Cloud Service with:

- Publisher as canonical runtime for UI and API
- JCR persistence under `/content/mytickets/tickets/`
- REST API at `/bin/mytickets/api/tickets`
- Three HTL components (`ticket-list`, `ticket-form`, `ticket-detail`)
- Vanilla JavaScript clientlibs (Webpack + SCSS)
- Dispatcher rules for API and short URLs
- Unit and integration tests

## Scope Statement

**Core implemented.** Stretch features (authentication, RBAC, pagination, sorting, Cypress automation, additional entities) intentionally excluded.

## Evidence Index

| Document | Purpose |
| -------- | ------- |
| `README.md` | Setup, build, architecture |
| `requirements-analysis.md` | Requirements and baseline decisions |
| `acceptance-criteria.md` | Core acceptance checklist |
| `implementation-plan.md` | Phased delivery record |
| `design-notes.md` | Architecture and component design |
| `api-contract.md` | REST API specification |
| `data-model.md` | JCR data model |
| `ui-flow.md` | UI interaction flows |
| `test-strategy.md` | Testing approach |
| `test-results.md` | Executed test evidence |
| `debugging-notes.md` | Real debugging episodes |
| `code-review-notes.md` | AI-assisted review findings |
| `review-fixes.md` | Fixes from review |
| `tool-workflow.md` | AI workflow answers |
| `ai-prompts/` | Prompt history by phase |
| `tool-specific/cursor-workflow/` | Cursor-specific practices |
| `reflection.md` | Engineering reflection |
| `final-ai-usage-summary.md` | Cross-phase AI usage summary |
| `pr-description.md` | PR-style submission summary |
