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

## 2. Local Box API (Current)

The Local Box API is the currently implemented API. The NetNest Box remains authoritative for local control.
For a complete, machine-readable definition of all currently implemented endpoints, see the OpenAPI contract:

👉 **[docs/03-IMPLEMENTATION/openapi.yaml](openapi.yaml)**

### System
- `GET /api/v1/health`
  - Unauthenticated JSON endpoint showing component status.
  - Returns `{"status": "ok|degraded", "api": "healthy", "database": "healthy", "dns_engine": "healthy|unhealthy|unconfigured", "activity_sync": "healthy|stale|failing|never_run"}`

### Authentication
- login/session lifecycle
- session expiration
- logout/revocation where supported

### Devices
- list/get/register/update
- profile assignment
- enable/disable controls

### Profiles
- list/create/update/delete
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
- Note: There is NO `POST /api/v1/activity/ingest` endpoint. Activity is synced automatically in the background directly from AdGuard Home. Activity is purely for tracking and is NOT Layer 4.

### Administration
- service health
- configuration status
- controlled recovery operations where approved

## 3. NetNest Cloud API (Future / TBD)

Cloud APIs are outside the current OpenAPI contract.
- Parent Account / Cloud identity remains future design.
- Secure pairing protocol remains future design.
- Telemetry ingestion is TBD.

*(Note: Cloud APIs are an architecturally distinct boundary. Exact endpoints are pending future design phases.)*

## 4. Error Contract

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

## 5. Idempotency

Configuration operations that may be retried must be designed to avoid accidental duplicate state.

## 6. Versioning

Breaking API changes require an explicit versioning decision.

## 7. Authentication

The API must authenticate administrative requests and enforce authorization before performing privileged actions.

## 8. Validation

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

## 9. Documentation Requirement

Every implemented endpoint must have:

- request schema;
- response schema;
- error cases;
- authentication requirement;
- authorization requirement;
- integration test.
