# NetNest Technical Specification

## 1. Scope

This specification defines the implementation contract for Layer 1 and the architectural contract for Layer 2.

## 2. Terminology

- **Box:** physical NetNest appliance.
- **Guard:** network enforcement software running on the Box.
- **Policy:** a set of rules applied to a device/profile.
- **Profile:** logical family member grouping one or more devices.
- **Upstream:** external DNS resolver used for allowed queries.
- **Decision:** ALLOW, BLOCK, or ERROR.

## 3. Policy Model

A policy contains:

```yaml
id: policy-child-default
profile_id: child-1
enabled: true
default_action: ALLOW
rules:
  - type: category
    value: adult
    action: BLOCK
    priority: 100
  - type: service
    value: gambling
    action: BLOCK
    priority: 90
  - type: domain
    value: example.com
    action: ALLOW
    priority: 200
schedules:
  - id: bedtime
    days: [mon, tue, wed, thu, fri, sat, sun]
    start: "22:00"
    end: "07:00"
    action: BLOCK
```

## 4. Rule Types

Minimum Layer 1 types:

- exact domain
- domain suffix/subdomain
- category
- service
- schedule

Optional:
- regex/pattern rules, only if implementation remains safe and predictable.

## 5. Rule Semantics

The system must define whether a rule applies to:

- exact domain only;
- all subdomains;
- parent domain and subdomains.

Recommended behavior: `example.com` matches `example.com` and subdomains unless a future syntax explicitly requests exact-only behavior.

## 6. Rule Precedence

Implement a single deterministic precedence algorithm and test it. Recommended conceptual order:

```text
1. System safety/administrative lock rules
2. Active schedule block
3. Explicit allow exception
4. Explicit domain/service deny
5. Category deny
6. Default action
```

If the team chooses another ordering, update this section before coding and add tests for every conflict case.

## 7. DNS Behavior

### Allowed

1. Receive query.
2. Identify source device.
3. Load effective policy.
4. Evaluate rules.
5. If allowed, answer cache if valid.
6. Otherwise forward to upstream.
7. Return upstream result.
8. Emit minimal event metadata.

### Blocked

Return a deterministic block response. The prototype may use NXDOMAIN or a configured sinkhole address. The choice must be consistent across tests.

Do not create a fake HTTP block page unless the network architecture actually supports it; HTTPS makes this more complex than DNS blocking.

## 8. Device Identity

Primary identity candidate:

```text
stable LAN identifier = MAC address
```

But modern devices may randomize MAC addresses. Therefore the system should treat MAC as a LAN-observed identifier, not a guaranteed permanent human identity.

Supporting signals:
- IP address
- hostname
- DHCP lease
- first/last seen
- manually assigned display name

## 9. Device Discovery Interface

The discovery layer should expose a platform-neutral record:

```json
{
  "id": "device-123",
  "mac": "AA:BB:CC:DD:EE:FF",
  "ip": "192.168.1.42",
  "hostname": "child-phone",
  "displayName": "Child Phone",
  "lastSeen": "2026-09-29T10:00:00Z"
}
```

The Guard must not depend directly on a particular Linux command. Use an adapter/interface so the source can later be changed for embedded hardware.

## 10. API Contract

All API endpoints are versioned under `/api/v1`.

### Status

`GET /api/v1/status`

Response:

```json
{
  "version": "0.1.0",
  "guard": "running",
  "dns": "running",
  "upstream": "reachable",
  "uptimeSeconds": 1234
}
```

### Devices

`GET /api/v1/devices`

`POST /api/v1/devices/{id}/name`

### Profiles

`GET /api/v1/profiles`

`POST /api/v1/profiles`

`PUT /api/v1/profiles/{id}`

### Policies

`GET /api/v1/policies`

`POST /api/v1/policies`

`PUT /api/v1/policies/{id}`

### Schedules

`GET /api/v1/schedules`

`POST /api/v1/schedules`

`PUT /api/v1/schedules/{id}`

### Events

`GET /api/v1/events?limit=100`

Events must be bounded and local-only in Layer 1.

## 11. Authentication

Layer 1 minimum:
- local admin credential
- salted password hash
- session/token with expiry
- authorization middleware
- rate limiting on login

Do not store plaintext passwords.

Layer 2:
- device-bound trust bootstrap
- secure credential rotation
- signed application builds
- secure boot
- remote account/device identity if remote management is introduced.

## 12. Persistence

SQLite is recommended for the Linux prototype.

The persistence layer must support transactions for policy changes and migrations.

ESP32 feasibility may use NVS plus a compact rule representation; do not force SQLite-like assumptions into firmware.

## 13. DNS List Format

Start simple:

```text
# comments allowed
example.com
*.example.org
```

Normalize:
- lowercase
- trailing-dot handling
- IDNA/punycode policy
- whitespace/comments

Never load unbounded external lists directly into memory without limits.

## 14. Schedule Semantics

Schedules use local household time.

A schedule crossing midnight is valid:

```text
22:00 -> 07:00
```

DST/timezone handling should be documented for Linux. ESP32 must synchronize time before schedule enforcement if schedules are used.

## 15. Event Schema

```json
{
  "timestamp": "2026-09-29T10:00:00Z",
  "deviceId": "device-123",
  "eventType": "DNS_DECISION",
  "domain": "example.com",
  "decision": "BLOCK",
  "reason": "CATEGORY"
}
```

For a commercial product, privacy review should determine whether raw domains are stored. A hashed/minimized representation may be preferable for some telemetry.

## 16. Hardware Interface Contract

### Linux Box

The software must expect:
- one LAN/Wi-Fi network interface;
- persistent filesystem;
- monotonic clock/RTC support through OS;
- process supervision.

### ESP32-S3

The firmware abstraction should provide:
- network connectivity
- persistent key/value storage
- time synchronization
- watchdog
- OTA hooks
- logging abstraction

## 17. Configuration

Use environment variables only for development secrets and deployment-specific settings. Persistent product configuration belongs in the config DB or secure device storage.

Example:

```text
NETNEST_UPSTREAM_DNS=1.1.1.1
NETNEST_API_BIND=0.0.0.0
NETNEST_LOG_LEVEL=info
```

Do not commit real credentials.

## 18. Layer 2 Architecture

### Option A — Managed LAN DNS

```text
Router DHCP
   |
   +--> DNS = NetNest
```

Simple and appropriate for Layer 1.

### Option B — Enforced DNS gateway

NetNest becomes the LAN gateway/firewall and can redirect/block unauthorized DNS paths. This increases control but requires routing, NAT, firewall, DHCP, IPv6, failure recovery, and provisioning work.

### Option C — Outside-home VPN

```text
Child device
    |
 encrypted tunnel
    v
NetNest / relay
    |
 Internet
```

This is a Layer 2 design problem because home reachability, CGNAT, public addressing, relay infrastructure, battery usage, bandwidth, and privacy all matter.

## 19. Layer 2 Security Roadmap

- secure boot
- signed firmware/software
- encrypted configuration secrets
- certificate/key lifecycle
- protected recovery mode
- DNS interception/enforcement
- IPv6 firewall policy
- DoH/DoT policy controls
- remote update rollback
- vulnerability disclosure process
- dependency/SBOM management

## 20. Performance Benchmark Plan

Measure instead of assuming:

- DNS p50/p95/p99 latency
- queries/second
- concurrent clients
- memory with 1k/10k/50k rules
- startup time
- cache hit rate
- policy evaluation time
- CPU load
- flash writes
- temperature

For ESP32-S3 specifically, record free heap before/after loading lists and during sustained DNS traffic.

## 21. Failure Behavior

If upstream DNS fails:
- expose degraded status;
- retain cached answers where valid;
- do not silently disable all filtering;
- avoid blocking the parent UI from showing system health.

If Guard crashes:
- supervisor restarts it;
- API reports degraded state;
- logs capture crash reason.

If configuration is corrupted:
- fail safely to a known baseline;
- preserve recoverability;
- provide factory reset.

## 22. Security Test Cases

- unauthorized API call → 401/403
- expired session → rejected
- malformed domain → safe handling
- huge domain/list input → bounded resource usage
- invalid schedule → validation error
- SQL injection payload → rejected/parameterized
- command injection payload → no shell execution from untrusted input
- DNS query flood → service remains responsive within defined limits
- corrupted config → recovery path

## 23. Documentation Contract

Every feature must have:
- purpose
- API/data impact
- test coverage
- security considerations
- failure behavior
- user-visible behavior

No feature is considered complete because the UI looks correct; the network behavior must be verified.
