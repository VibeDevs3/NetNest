# NetNest — Implementation Specification

## 1. Authority

This file translates the approved SRS into implementation-oriented requirements.

The SRS is the formal requirements baseline. This document is the engineering interpretation.

## 2. Functional Scope

### Layer 1 — DNS-Based Blocking

Required:
- Domain block.
- Domain allow.
- Category block.
- Parental filtering.
- Safe browsing where supported.
- Safe search where supported.
- DNS forwarding.
- DNS caching through the selected DNS engine.
- Filtering status.

### Layer 2 — Policy-Based Blocking

Required:
- Device registration.
- Device naming.
- Device/profile assignment.
- Child profiles.
- Per-profile category rules.
- Per-profile domain rules.
- Optional device override.
- Deterministic precedence.
- Enable/disable profile.

### Layer 3 — Schedule-Based Blocking

Required:
- Recurring schedule.
- Day-of-week selection.
- Start/end time.
- Local timezone.
- Cross-midnight schedule.
- Schedule enable/disable.
- Temporary override.

## 3. Android Features

Required screens:

1. Discovery.
2. Setup wizard.
3. Authentication.
4. Dashboard.
5. Profiles.
6. Devices.
7. Policy.
8. Schedules.
9. Activity.
10. Settings/System status.

## 4. Architecture Roles and Identity Models

- **Parent/User Account:** The cloud identity belonging to the person who owns/manages NetNest. Stores authentication and ownership metadata in the NetNest Cloud.
- **NetNest Box:** The physical/local control system. Locally authoritative for all network-control data.
- **Child Profile:** A profile inside NetNest Box used to group devices and apply parental policies. This is NOT a cloud user account.
- **Device:** A physical client device on the home network managed by the NetNest Box.

## 6. Setup Requirements

The setup wizard must:

1. Discover NetNest locally.
2. Show NetNest IP.
3. Create administrator credentials.
4. Explain router DNS setup.
5. Verify API reachability.
6. Verify DNS service.
7. Verify that clients use NetNest DNS.
8. Create first profile.
9. Register first device.
10. Enable initial protection.

## 6. Device Model

Minimum device data:

```text
id
name
ip_address
network_identifier
profile_id
enabled
last_seen
created_at
updated_at
```

The implementation must not assume that MAC addresses are always observable. Router behavior can affect client identity.

## 7. Profile Model

```text
id
name
description
enabled
created_at
updated_at
```

## 8. Policy Model

A policy must represent:

- parental control state,
- safe browsing state,
- safe search state,
- category rules,
- domain rules,
- schedule association.

## 9. Rule Model

```text
domain
rule_type
enabled
target
```

Rule types:

```text
ALLOW
BLOCK
```

The implementation must document precedence.

## 10. Schedule Model

```text
id
target
days
start_time
end_time
timezone
enabled
action/policy
```

Cross-midnight schedules must be handled explicitly.

## 11. Activity Model

Activity is DNS-level activity, not a complete browsing history.

Minimum fields:

```text
timestamp
device
domain
action
category
rule_source
```

## 12. API Contract

Base path:

```text
/api/v1
```

Required groups:

```text
/auth
/status
/system
/devices
/profiles
/policies
/rules
/schedules
/activity
```

API requirements:
- JSON.
- Consistent error envelope.
- Authentication middleware.
- Input validation.
- Authorization.
- Pagination for potentially large activity/device responses.
- Idempotent behavior where appropriate.
- No sensitive data in errors.

## 13. Error Contract

Use a consistent shape such as:

```json
{
  "error": {
    "code": "DEVICE_NOT_FOUND",
    "message": "The requested device does not exist.",
    "details": {}
  }
}
```

Never expose stack traces to the Android client.

## 14. Policy Evaluation

The final policy evaluator must be deterministic.

Recommended evaluation:

```text
1. Resolve device/profile
2. Resolve active schedule
3. Resolve explicit domain rules
4. Resolve category rules
5. Resolve safety policy
6. Produce ALLOW/BLOCK decision
7. Record decision metadata if logging is enabled
```

The exact precedence must be implemented as a single testable component, not duplicated throughout the codebase.

## 15. Persistence

Configuration must survive:
- API restart.
- DNS engine restart.
- Device reboot.

Use transactions for multi-table policy updates.

## 16. Idempotency

Repeated operations should not create duplicates.

Examples:
- Re-running device registration.
- Re-applying the same policy.
- Re-saving an unchanged schedule.

## 17. Configuration Synchronization

The backend is the source of truth for NetNest product configuration.

The DNS engine is an implementation dependency.

Do not make the Android app directly manipulate raw DNS-engine configuration.

## 18. Health Model

Expose health independently for:

```text
API
Database
DNS Engine
Network
Storage
```

Overall health should not hide component failures.

## 19. Production Quality Rules

- Type hints.
- Structured logging.
- Configuration through environment/config files.
- No magic constants for security-sensitive values.
- Dependency pinning.
- Database migrations.
- Automated tests.
- Static analysis/linting.
- Formatting.
- CI-ready commands.
- Reproducible setup.
