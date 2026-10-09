# NetNest — Development Phases

## Phase 0 — Repository and Agent Setup

### Goal
Create a disciplined repository before feature development.

Tasks:
- Initialize Git.
- Create backend/android/docs structure.
- Add `.gitignore`.
- Add environment example.
- Add coding standards.
- Add CI commands.
- Read PROJECT.md, SPEC.md, BACKEND.md, AGENTS.md before implementation.

Exit criteria:
- Repository builds/opens.
- No secrets.
- Documentation is present.
- Agent can explain architecture.

---

## Phase 1 — Hardware and Linux

### Goal
Make the SBC a reliable headless Linux appliance.

Tasks:
- Install supported Linux.
- Configure Ethernet.
- Establish SSH.
- Configure hostname.
- Configure stable LAN addressing.
- Configure time synchronization.
- Configure systemd.
- Verify storage.

Exit criteria:
- Boots headless.
- Ethernet works.
- Stable IP works.
- SSH works for development.
- Reboot preserves configuration.

---

## Phase 2 — DNS Foundation

### Goal
Make NetNest function as a local DNS filtering appliance.

Tasks:
- Install AdGuard Home.
- Configure upstream DNS.
- Configure listening interface.
- Test allowed domain.
- Test blocked domain.
- Test router DNS.
- Verify client uses NetNest.

Exit criteria:
- DNS requests reach NetNest.
- Blocking works.
- Normal resolution works.
- Router/client behavior is documented.

---

## Phase 3 — Backend Foundation

### Goal
Build a maintainable API and database.

Tasks:
- FastAPI skeleton.
- Configuration.
- Database.
- Migrations.
- Authentication.
- Health endpoints.
- Error handling.
- Logging.
- Test framework.

Exit criteria:
- API starts as service.
- Database migration works.
- Authentication works.
- Tests run automatically.

---

## Phase 4 — Layer 2 Policy Engine

### Goal
Implement profile/device-specific control.

Tasks:
- Device model.
- Profile model.
- Policy model.
- Domain rules.
- Category rules.
- Rule precedence.
- DNS integration adapter.
- Policy synchronization.

Exit criteria:
- Two profiles can have different policies.
- Device assignment works.
- Allow/block behavior is deterministic.
- Persistence works.

---

## Phase 5 — Layer 3 Schedule Engine

### Goal
Implement time-based policy activation.

Tasks:
- Schedule model.
- Timezone.
- Daily schedules.
- Weekly schedules.
- Cross-midnight logic.
- Temporary override.
- Reconciliation worker.

Exit criteria:
- Schedule activation works.
- Schedule expiration works.
- Bedtime works.
- Reboot does not destroy schedules.

---

## Phase 6 — Activity and Health

### Goal
Provide useful observability.

Tasks:
- DNS activity ingestion/representation.
- Device activity.
- Profile summaries.
- Retention.
- System health.
- DNS health.
- Storage health.

Exit criteria:
- Parent can see useful local activity.
- Activity does not grow without limit.
- Health identifies component failures.

---

## Phase 7 — Android Foundation

### Goal
Create production-quality Android architecture.

Tasks:
- Kotlin and Gradle environment.
- Compose theme and design system tokens.
- Navigation architecture setup.
- Base ViewModel and architecture patterns.
- Repository and database layer.
- API client and network interceptors.
- Authentication infrastructure and token lifecycle.
- Error model.
- Secure local storage (AES/GCM).

Exit criteria:
- App architecture is separated.
- API errors are handled.
- No secrets are hardcoded.

---

## Phase 8 — Android Product Features

Implement in this order:

1. Discovery.
2. Setup wizard.
3. Authentication (Login UX).
4. Dashboard.
5. Devices.
6. Profiles.
7. Policies.
8. Schedules.
9. Activity.
10. System settings.

Each feature requires:
- UI,
- state handling,
- API integration,
- loading state,
- empty state,
- error state,
- success feedback,
- tests.

---

## Phase 9 — Full Integration

Test:

```text
Router
  ↕
NetNest DNS
  ↕
Policy Engine
  ↕
Backend
  ↕
Android
```

Tasks:
- End-to-end profile policy.
- End-to-end schedule.
- DNS verification.
- Device identification.
- Reboot persistence.
- Error recovery.

---

## Phase 10 — Security Hardening

Tasks:
- Auth review.
- Authorization review.
- Input validation.
- Rate limiting.
- Secret scan.
- Dependency audit.
- Android security review.
- Log review.
- Network exposure review.

Exit criteria:
- No known critical security issue remains unresolved for the capstone.

---

## Phase 11 — Performance and Reliability

Measure:
- DNS latency.
- API latency.
- CPU.
- RAM.
- storage.
- temperature.
- sustained uptime.
- DNS success rate.

Exit criteria:
- Measurements documented.
- No unexplained resource leak.
- Stable home-network workload demonstrated.

---

## Phase 12 — Defense Build

Freeze:
- hardware,
- Linux image,
- backend,
- Android APK,
- database schema,
- test network.

Prepare:
- demo script,
- test cases,
- architecture explanation,
- limitations,
- benchmark results,
- screenshots,
- final documentation.

---

## Phase Gate Rule

Never move permanently to the next phase if the previous phase's exit criteria are failing.

Do not compensate for an architectural problem with random code patches.
