# NetNest — System Architecture

**Status:** Production baseline  
**Version:** 1.0

## 1. System Boundary

NetNest consists of:

1. NetNest Box — Linux-based local appliance (authoritative local control plane).
2. NetNest Guard — backend, DNS integration, policy and schedule services running on the box.
3. NetNest Cloud — Account identity, pairing metadata, and telemetry.
4. NetNest App — Android parent-control client.

The existing home router remains the network gateway and Wi-Fi provider.

## 2. Runtime Topology

```text
Internet
   |
ISP / ONU
   |
Existing Home Router
   |-------------------- Wi-Fi / LAN --------------------|
   |                                                       |
NetNest Box                                           Family Devices
   |
Local API + Policy Engine + Schedule Engine
   |
AdGuard Home
   |
Upstream DNS
```

The NetNest box is connected to the router's LAN.

The router advertises NetNest's local IP as DNS through DHCP.

### Hybrid Local-First Boundaries

- **Android ↔ Cloud:** Parent Account / identity services.
- **Android ↔ NetNest Box:** Local control and authentication.
- **Cloud ↔ NetNest Box:** Future service integration boundary, details TBD.

## 3. Request Flow

1. A client requests DNS for a domain.
2. The router/DHCP configuration causes the client to use NetNest DNS.
3. NetNest receives the DNS request.
4. The policy/schedule context determines whether the request is allowed.
5. Blocked requests receive a controlled blocked response.
6. Allowed requests are resolved through the configured upstream DNS path.
7. Relevant activity may be recorded according to the retention policy.

## 4. Component Boundaries

### Android
Responsible for:
- cloud identity authentication;
- setup guidance and secure Box pairing;
- local authentication;
- device/profile management;
- policy configuration;
- schedules;
- temporary controls;
- activity/status presentation.

### NetNest Cloud (Future)
Responsible for:
- parent account identity;
- authentication services;
- ownership / pairing metadata;
- crash and error telemetry.

### REST API
Responsible for:
- validation;
- authentication/authorization;
- stable API contracts;
- orchestration of domain services.

### Policy Engine
Responsible for deterministic policy evaluation.

### Schedule Engine
Responsible for time-window activation and temporary overrides.

### Device/Profile Service
Responsible for device registration, identity and profile assignment.

### DNS Adapter
Responsible for translating NetNest policy state into the DNS engine's supported configuration.

### AdGuard Home
Responsible for mature DNS filtering/resolution functionality.

### Database
Responsible for persistent product state and metadata.

## 5. Reliability Principles

- Services start automatically.
- Configuration survives reboot.
- Failed background operations are observable.
- DNS service health is monitored.
- Configuration synchronization is idempotent.
- API failures must not corrupt persisted policy state.

## 6. Security Boundary

The local API is a privileged control plane. It must validate all inputs, authenticate callers, authorize actions and avoid unsafe shell execution.

The DNS data plane must not expose administrative operations without authentication.

## 7. Resource Strategy

The system must remain suitable for a low-cost SBC. Memory, CPU, storage and temperature must be measured rather than assumed.

## 8. Architecture Change Rule

See `docs/00-START-HERE/DECISIONS.md`.
