# NetNest — API Contract

**Base path:** `/api/v1`

This document defines the contract boundary between Android and NetNest Guard.

## 1. API Principles

- JSON request/response bodies.
- Explicit schemas.
- Consistent error envelope.
- Authentication required for administrative operations.
- Input validation at the API boundary.
- No direct database access from Android.
- No direct AdGuard configuration manipulation from Android.

## 2. Resource Areas

### System
- `GET /api/v1/status`
- health/readiness information

### Authentication
- login/session lifecycle
- session expiration
- logout/revocation where supported

### Devices
- list devices
- get device
- register/update device
- assign profile
- enable/disable controls

### Profiles
- list/create/update/delete profiles
- profile policy configuration

### Policies
- domain rules
- category rules
- allowlist/blocklist
- policy state

### Schedules
- daily/weekly schedules
- enable/disable
- temporary overrides

### Activity
- filtered activity
- summaries/counts
- bounded history

### Administration
- service health
- configuration status
- controlled recovery operations where approved

## 3. Error Contract

Errors must be machine-readable and human-readable.

A baseline shape:

```json
{
  "error": {
    "code": "DEVICE_NOT_FOUND",
    "message": "The requested device does not exist.",
    "details": {}
  }
}
```

Do not expose stack traces, secrets or internal filesystem details.

## 4. Idempotency

Configuration operations that may be retried must be designed to avoid accidental duplicate state.

## 5. Versioning

Breaking API changes require an explicit versioning decision.

## 6. Authentication

The API must authenticate administrative requests and enforce authorization before performing privileged actions.

## 7. Validation

Validate:

- IDs;
- domain names;
- schedule ranges;
- profile names;
- pagination;
- sorting;
- enum values;
- payload size;
- unsupported fields.

## 8. Documentation Requirement

Every implemented endpoint must have:

- request schema;
- response schema;
- error cases;
- authentication requirement;
- authorization requirement;
- integration test.
