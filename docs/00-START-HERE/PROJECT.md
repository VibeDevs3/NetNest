# NetNest — Project Constitution

## 1. Purpose

NetNest is a Hybrid Local-First parental network guardian for a home network.

The project has three primary software components:

1. NetNest Box — Linux-based local appliance (authoritative local control plane).
2. NetNest Cloud — Account identity, pairing metadata, and telemetry.
3. NetNest Android App — parent control application.

The existing home router remains the gateway, Wi-Fi provider, DHCP provider, NAT device, and Internet connection point.

NetNest connects to the router through Ethernet and receives a stable LAN identity. The parent configures the NetNest LAN IP as the router DNS server once.

## 2. Locked Product Model

The three layers are mandatory and must never be reinterpreted:

### Layer 1 — DNS-Based Blocking
Answers: **What should be blocked?**

### Layer 2 — Policy-Based Blocking
Answers: **Who should be affected?**

### Layer 3 — Schedule-Based Blocking
Answers: **When should it be active?**

These layers are cumulative:

```text
DNS rules
   ↓
Profile/device policy
   ↓
Active schedule
   ↓
Final DNS decision
```

## 3. Locked Architecture

```text
Internet
   |
Existing Home Router
   |
   +-- Parent devices
   +-- Child devices
   +-- Other LAN devices
   |
   +-- Ethernet --> NetNest Box
                       |
                       +-- DNS filtering
                       +-- Policy engine
                       +-- Schedule engine
                       +-- FastAPI (Local API)
                       +-- SQLite
                       |
                       +<-- Android App --> NetNest Cloud (Identity/Telemetry)
```

NetNest is NOT the gateway in the capstone.

Do not redesign the project into:
- a router replacement,
- a transparent bridge,
- a gateway appliance,
- a cloud-managed system,
- a web dashboard.

Those are future directions only.

## 4. Product Goals

- Centralized parental DNS control.
- Device/profile-specific policies.
- Time-based restrictions.
- Hybrid Local-First operation (core parental control is not cloud-dependent).
- Android-only parent UI.
- Low-cost prototype.
- Secure implementation.
- Testable architecture.
- Production-grade engineering quality within capstone scope.

## 5. Current Technology Baseline

| Component | Decision |
|---|---|
| Appliance OS | Debian/Armbian-class Linux |
| DNS engine | AdGuard Home |
| Backend | Python + FastAPI |
| Database | SQLite |
| API | REST/JSON |
| Android | Kotlin + Jetpack Compose |
| Android architecture | ViewModel + Repository + Coroutines/Flow |
| Android storage | DataStore / Keystore as appropriate |
| Network | Ethernet |
| Prototype SBC | Orange Pi One, 1GB preferred |
| Storage | Existing 16GB microSD |
| Cloud | Identity, telemetry, and pairing metadata |
| Web app | Out of scope |

## 6. Engineering Principles

1. Do not invent infrastructure that is not required.
2. Reuse mature components for DNS.
3. Do not implement a DNS server from scratch.
4. Keep product logic separate from the DNS engine.
5. Keep Android UI separate from network/data logic.
6. Validate all inputs.
7. Never store plaintext passwords.
8. Never hardcode secrets.
9. Do not silently weaken security to make a feature easier.
10. Every major feature needs tests.
11. Every requirement must have an acceptance criterion.
12. Prefer deterministic behavior over hidden magic.
13. Document limitations honestly.
14. Never claim packet-level enforcement from DNS-only architecture.
15. Preserve the locked architecture unless an explicit architecture revision is approved.

## 7. Definition of Done

A feature is not done because it compiles.

A feature is done when:
- implementation exists,
- error paths are handled,
- security implications are reviewed,
- unit/integration tests exist where applicable,
- UI state is handled,
- persistence is verified,
- restart/recovery behavior is verified,
- documentation is updated,
- acceptance criteria pass.

## 8. Architecture Change Rule

If an agent believes a requirement cannot be implemented under the current architecture:

1. Stop implementation of that architectural change.
2. Document the conflict.
3. Identify the exact requirement causing it.
4. Propose a minimal change.
5. Do not silently change the architecture.

The locked three-layer model must remain intact.
