# API Contract

## General Conventions

The API exposes ticket-management functionality through **HTTP/JSON endpoints on Publish**.

| Convention | Value |
| ---------- | ----- |
| Base path | `/bin/mytickets/api/tickets` |
| Implementation constant | `TicketApiConstants.BASE_PATH` in `core` |
| Runtime | Publisher (canonical) |
| Servlet registration | `@SlingServletPaths` in `core` module |
| Content type | `application/json` |
| Authentication | None in Core |

JSON responses do not expose internal JCR node paths or structures.

### Error Structure

```json
{
  "error": {
    "code": "ERROR_CODE",
    "message": "Human-readable error message"
  }
}
```

### HTTP Status Codes

| Code | Usage |
| ---- | ----- |
| `200` | Successful read or update |
| `201` | Successful creation |
| `400` | Invalid request / validation failure |
| `404` | Ticket or user not found |
| `409` | Invalid status transition |
| `500` | Server / persistence failure |

### User References

* `createdBy` and `assignedTo` are **client-supplied AEM user IDs**.
* Backend validates existence via AEM `UserManager`.
* Caller identity is not verified (no authentication in Core).
* `assignedTo` is **optional** on ticket creation.

### Field Updates vs Status

* `PATCH /bin/mytickets/api/tickets/{id}` updates fields only (title, description, priority, assignee).
* Field updates are **permitted regardless of ticket status**.
* Status cannot be changed via `PATCH`.
* Status changes are **only** via `POST /bin/mytickets/api/tickets/{id}/status`.

---

## Endpoint: Create Ticket

**Method:** `POST`
**Path:** `/bin/mytickets/api/tickets`

### Request

```json
{
  "title": "Unable to access application",
  "description": "User receives an error when logging in.",
  "priority": "HIGH",
  "assignedTo": "agent1",
  "createdBy": "admin"
}
```

`assignedTo` is optional and may be omitted.

### Response — HTTP 201

```json
{
  "id": "ticket-123",
  "title": "Unable to access application",
  "description": "User receives an error when logging in.",
  "priority": "HIGH",
  "status": "Open",
  "assignedTo": "agent1",
  "createdBy": "admin",
  "createdAt": "2026-08-24T10:00:00Z",
  "updatedAt": "2026-08-24T10:00:00Z"
}
```

New tickets always start with status `Open`. `createdAt` and `updatedAt` are server-assigned.

### Validation

* `title` required
* `description` required
* `priority` must be one of: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`
* `createdBy` required; must reference an existing AEM user
* `assignedTo` optional; when provided, must reference an existing AEM user

### Errors

* `400` — invalid request (missing title, invalid priority, etc.)
* `404` — referenced user not found
* `500` — persistence failure

---

## Endpoint: List Tickets

**Method:** `GET`
**Path:** `/bin/mytickets/api/tickets`

### Query Parameters

| Parameter | Description |
| --------- | ----------- |
| `q` | Keyword search (title or description, case-insensitive) |
| `status` | Filter by exact status value |

Both parameters are optional. When both are provided, results must match both criteria.

Results are returned unsorted and unpaginated (Core scope).

### Response — HTTP 200

```json
{
  "items": [
    {
      "id": "ticket-123",
      "title": "Unable to access application",
      "priority": "HIGH",
      "status": "Open",
      "assignedTo": "agent1",
      "createdBy": "admin",
      "createdAt": "2026-08-24T10:00:00Z",
      "updatedAt": "2026-08-24T10:00:00Z"
    }
  ]
}
```

List items omit `description` for brevity. Use the get-by-id endpoint for full detail.

### Errors

* `400` — invalid status filter value
* `500` — server failure

---

## Endpoint: Get Ticket

**Method:** `GET`
**Path:** `/bin/mytickets/api/tickets/{id}`

### Response — HTTP 200

```json
{
  "id": "ticket-123",
  "title": "Unable to access application",
  "description": "User receives an error when logging in.",
  "priority": "HIGH",
  "status": "Open",
  "assignedTo": "agent1",
  "createdBy": "admin",
  "createdAt": "2026-08-24T10:00:00Z",
  "updatedAt": "2026-08-24T10:00:00Z"
}
```

### Errors

* `404` — ticket not found
* `500` — server failure

---

## Endpoint: Update Ticket

**Method:** `PATCH`
**Path:** `/bin/mytickets/api/tickets/{id}`

### Purpose

Update editable ticket fields. Does not change status.

### Request

```json
{
  "title": "Updated title",
  "description": "Updated description",
  "priority": "MEDIUM",
  "assignedTo": "agent2"
}
```

All fields are optional in the request body; only provided fields are updated.

### Validation

* Only `title`, `description`, `priority`, and `assignedTo` may be changed.
* **Status must not be changed through this endpoint.**
* **Field updates are permitted regardless of current ticket status** (including Closed and Cancelled).
* `priority` must be valid if provided.
* `assignedTo` must reference an existing AEM user if provided.

### Response — HTTP 200

Returns the updated ticket (same structure as Get Ticket).

### Errors

* `400` — invalid input
* `404` — ticket or user not found
* `500` — server failure

---

## Endpoint: Change Ticket Status

**Method:** `POST`
**Path:** `/bin/mytickets/api/tickets/{id}/status`

### Purpose

Request a ticket state transition. This is the **only** endpoint that changes ticket status.

### Request

```json
{
  "status": "In Progress"
}
```

### Valid Transitions

```text
Open -> In Progress
In Progress -> Resolved
Resolved -> Closed
Open -> Cancelled
In Progress -> Cancelled
```

**Every other transition is invalid.**

### Response — HTTP 200

Returns the updated ticket.

### Invalid Transition — HTTP 409

```json
{
  "error": {
    "code": "INVALID_STATUS_TRANSITION",
    "message": "Ticket cannot transition from Resolved to Cancelled."
  }
}
```

The ticket status must remain unchanged.

### Errors

* `400` — invalid or unrecognized status value
* `404` — ticket not found
* `409` — invalid transition
* `500` — server failure

---

## Endpoint: Add Comment

**Method:** `POST`
**Path:** `/bin/mytickets/api/tickets/{id}/comments`

### Request

```json
{
  "message": "The issue has been reproduced.",
  "createdBy": "agent1"
}
```

### Response — HTTP 201

```json
{
  "id": "comment-123",
  "ticketId": "ticket-123",
  "message": "The issue has been reproduced.",
  "createdBy": "agent1",
  "createdAt": "2026-08-24T10:30:00Z"
}
```

### Validation

* `message` required and non-empty
* Ticket must exist
* `createdBy` required; must reference an existing AEM user

### Errors

* `400` — invalid comment
* `404` — ticket or user not found
* `500` — server failure

---

## Endpoint: List Comments

**Method:** `GET`
**Path:** `/bin/mytickets/api/tickets/{id}/comments`

### Response — HTTP 200

```json
{
  "items": [
    {
      "id": "comment-123",
      "ticketId": "ticket-123",
      "message": "The issue has been reproduced.",
      "createdBy": "agent1",
      "createdAt": "2026-08-24T10:30:00Z"
    }
  ]
}
```

### Errors

* `404` — ticket not found
* `500` — server failure

---

## Dispatcher

* `/bin/mytickets/api/tickets*` requests must be allowed through Dispatcher filters.
* Dynamic API responses must not be cached.
* See `dispatcher/` module configuration.

## Error Principles

The API must:

* use appropriate HTTP status codes
* return consistent error structures
* avoid stack traces in responses
* avoid exposing JCR implementation details
* validate all input on the backend
* enforce state-machine rules on the backend only
* return HTTP `409` for invalid status transitions

## Out of Scope (Core)

* Authentication / session-based user identity
* Role-based authorization
* User lookup API
* Pagination and sorting
* OpenAPI/Swagger documentation endpoint
