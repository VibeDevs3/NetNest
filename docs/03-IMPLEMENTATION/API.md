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
- `GET /api/v1/health`
  - Unauthenticated JSON endpoint showing component status.
  - Returns `{"status": "ok|degraded", "api": "healthy", "database": "healthy", "dns_engine": "healthy|unhealthy|unconfigured", "activity_sync": "healthy|stale|failing|never_run"}`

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
- `GET /api/v1/activity/` — Paginated history
  - Filters: `device_id`, `action` (`ALLOW`|`BLOCK`), `category`, `start_time`, `end_time`
- `GET /api/v1/activity/summary` — Aggregated counts
  - Filters: `device_id`, `start_time`, `end_time`
- Note: There is NO `POST /api/v1/activity/ingest` endpoint. Activity is synced automatically in the background directly from AdGuard Home.

### Administration
- service health
- configuration status
- controlled recovery operations where approved

### Cloud APIs (Future / TBD)
- Parent account registration and authentication
- NetNest Box ownership / pairing registration
- Telemetry ingestion
*(Note: Cloud APIs are an architecturally distinct boundary. Exact endpoints are pending future design phases.)*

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
