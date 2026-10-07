# NetNest — SRS Reference

This repository copy is a condensed agent-facing reference.

The formal SRS is:

**NetNest Final SRS v1.0**

## Core Requirements

### Layer 1 — DNS-Based Blocking

- Domain blocking.
- Category blocking.
- Parental protection.
- Safe browsing where supported.
- Safe search where supported.
- Custom blocklist.
- Custom allowlist.

### Layer 2 — Policy-Based Blocking

- Device registration.
- Device naming.
- Profile creation.
- Device/profile assignment.
- Profile policies.
- Device-specific rules where supported.
- Deterministic precedence.

### Layer 3 — Schedule-Based Blocking

- Daily schedules.
- Weekly schedules.
- Bedtime.
- Study time.
- Enable/disable.
- Temporary override.
- Cross-midnight handling.
- Local timezone.

### Cloud Account & Identity

- Parent/User account (cloud identity).
- Cloud authentication.
- NetNest ownership/pairing.
- Cloud service boundary definition.

### Android

- Discovery.
- Setup wizard.
- Dual Authentication (Cloud identity and Local Box).
- Dashboard.
- Devices.
- Profiles.
- Policies.
- Schedules.
- Activity.
- System status.

### Non-Functional

- Performance.
- Availability.
- Reliability.
- Security.
- Privacy.
- Maintainability.
- Testability.
- Resource efficiency.
- Local-first operation.
- Cloud outage resilience for core control.

For exact FR/NFR IDs and acceptance criteria, use the official SRS v1.0 file outside this condensed reference.
