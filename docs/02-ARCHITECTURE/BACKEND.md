# NetNest — Backend Engineering Specification

## 1. Purpose

This document defines how the local NetNest backend must be engineered.

The backend runs on the NetNest Box and is the locally authoritative control plane responsible for product logic, persistence, authentication, scheduling, DNS integration, and system status.

**Architectural Distinction:**
- **Local NetNest Backend:** The service described in this document. It enforces rules and manages the Box.
- **NetNest Cloud (Future):** An architecturally distinct service providing account identity, telemetry, and pairing metadata. This document does NOT specify the cloud backend design or implementation.

## 2. Recommended Stack

- Python 3.x supported by the selected Linux distribution.
- FastAPI.
- Pydantic.
- SQLAlchemy or an equally disciplined persistence layer.
- SQLite.
- Alembic or equivalent migration mechanism.
- Pytest.
- Uvicorn/Gunicorn-equivalent deployment approach appropriate for the appliance.
- systemd for service management.

The exact library versions must be pinned in the repository after compatibility testing.

## 3. Backend Architecture

Use a layered architecture:

```text
HTTP/API Layer
      |
Application/Service Layer
      |
Domain/Policy Layer
      |
Repository/Data Layer
      |
SQLite

External adapter:
Policy/DNS Integration -> AdGuard Home
```

Do not place business logic directly inside route handlers.

## 4. Suggested Repository

```text
backend/
├── app/
│   ├── api/
│   ├── core/
│   ├── domain/
│   ├── services/
│   ├── repositories/
│   ├── models/
│   ├── schemas/
│   ├── integrations/
│   │   └── adguard/
│   ├── workers/
│   └── main.py
├── tests/
│   ├── unit/
│   ├── integration/
│   └── contract/
├── migrations/
├── pyproject.toml
├── .env.example
└── README.md
```

## 5. Domain Services

Minimum services:

- AuthService.
- DeviceService.
- ProfileService.
- PolicyService.
- RuleService.
- ScheduleService.
- ActivityService.
- HealthService.
- DnsIntegrationService.

## 6. Authentication

Requirements:
- Password hashing using a modern password hashing algorithm.
- Unique salt handled by the password hashing library.
- Login throttling/rate limiting.
- Session/token expiry.
- Logout/revocation.
- Password change.
- No plaintext passwords.
- No password in logs.

Do not invent cryptography.

## 7. Authorization

Every mutation endpoint must verify:
1. Authentication.
2. Authorization.
3. Resource ownership/availability.

Do not rely only on Android-side access control.

## 8. Database

SQLite is the capstone database.

Requirements:
- Foreign keys enabled.
- Transactions.
- Migration history.
- Indexes for frequently queried fields.
- No raw string-concatenated SQL.
- Controlled connection lifecycle.

Recommended indexes:
- devices.profile_id
- devices.last_seen
- domain_rules.profile_id
- schedules.profile_id
- activity_events.device_id
- activity_events.timestamp
- sessions.admin_id

## 9. Policy Engine

Implement the policy evaluator as a pure/testable domain component.

Input:

```text
device
profile
domain
current_time
policy
rules
schedule_state
```

Output:

```text
decision = ALLOW | BLOCK
reason
category
matched_rule
```

This makes policy behavior auditable and testable.

### 9.1 Service Domain Bundles (ADR-019)
The policy engine supports specific child-facing service blocks (`Rule.type == "SERVICE"`). Services map to authoritative domain bundles (e.g. YouTube, TikTok, Instagram, Facebook, Roblox, Discord) and compile into AdGuard client-scoped rules (`||domain^$client=<ip>`). Custom domain allows (`@@||domain^$client=<ip>`) strictly take precedence over service blocks.

## 10. Schedule Engine

The schedule engine must:
- use one explicit timezone,
- correctly handle DST if relevant to the configured timezone,
- support cross-midnight intervals,
- avoid duplicated conflicting logic,
- provide deterministic tests.

Do not use the Android device clock as the authoritative source.

The NetNest Box is authoritative for policy time.

### 10.1 Context-Aware Schedule Modes & Bonus Time Overrides (ADR-019)
- **Schedule Context Modes:**
  - `BEDTIME`: Full recreational downtime. All non-allowlisted recreational traffic is blocked.
  - `STUDY_MODE`: Targeted distraction filtering. Blocks entertainment, gaming, social media, and video streaming while educational domains (e.g. `khanacademy.org`, `.edu`) remain accessible.
- **Per-Profile Bonus Time:**
  - When `profile.paused_until > now`, schedule restrictions for the child's assigned client IPs are temporarily bypassed.
  - Expiration is evaluated by the 30-second periodic reconcile loop, which automatically restores schedule enforcement without parent manual intervention.

## 11. AdGuard Integration

Create an adapter layer.

The product code must not spread AdGuard-specific API calls throughout the application.

Example (Phase 6 Activity Sync):

```text
ActivitySyncService
     |
AdGuardClient (Adapter)
     |
AdGuard Home HTTP API (/control/querylog)
```

The adapter handles authentication (HTTP Basic), parsing AdGuard's time format, mapping `FilteringReason` to NetNest actions, and generating a deterministic `source_fingerprint` for deduplication.

## 12. Configuration Synchronization

A policy update should follow:

```text
Validate request
    ↓
Update database transaction
    ↓
Apply DNS configuration
    ↓
Verify integration result
    ↓
Commit/mark applied
```

Avoid a state where the database says one thing while DNS enforcement silently uses another.

If full transactional synchronization with the external DNS engine is impossible, implement:
- desired state,
- applied state,
- reconciliation,
- retry,
- health reporting.

## 13. Activity Logging

Do not log every internal debug event as a user-facing activity record.

Separate:
- application logs,
- security logs,
- DNS activity.

**Implementation (Phase 6)**:
- DNS Activity is ingested via a background systemd oneshot timer (`netnest-activity-sync.timer`) polling AdGuard.
- Deduplication relies on `source_fingerprint`.
- **Retention**: Configured via `ACTIVITY_RETENTION_DAYS` (default 30). The sync worker cleans up expired rows in chunks during every run.

## 14. API Versioning

Use:

```text
/api/v1
```

Breaking API changes require a new API version.

## 15. API Security

- Validate every request.
- Limit payload sizes.
- Rate-limit authentication.
- Sanitize error responses.
- Never return password hashes.
- Never expose internal file paths.
- Never expose stack traces.
- Never expose secrets.

## 16. Background Workers

Use workers only where required:
- schedule reconciliation,
- DNS synchronization,
- health checks,
- retention cleanup.

Do not create unnecessary always-running workers.

## 17. Service Management

Use systemd.

Required behavior:
- automatic startup,
- restart on failure,
- controlled shutdown,
- clear logs,
- dependency ordering.

## 18. Backend Tests

Minimum:
- policy unit tests,
- schedule unit tests,
- auth tests,
- repository tests,
- API integration tests,
- AdGuard adapter tests using a controlled test boundary,
- migration tests,
- error handling tests.

## 19. Backend Quality Gate

Backend cannot be marked complete until:
- tests pass,
- lint/type checks pass,
- migrations work from a clean database,
- restart persistence is verified,
- authentication is tested,
- policy precedence is tested,
- schedule edge cases are tested,
- secrets are absent from repository,
- deployment starts through systemd.
