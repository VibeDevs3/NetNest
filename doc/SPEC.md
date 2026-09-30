# NetNest Technical Specification

## Scope

Defines the implementation contract for the complete academic Layer 1 +
Layer 2 + Layer 3 prototype.

## Terminology

-   Box: physical NetNest appliance.
-   Guard: network enforcement software.
-   Policy: rules applied to a device/profile.
-   Profile: family-member grouping of devices.
-   Upstream: external DNS resolver.
-   Decision: ALLOW, BLOCK, or ERROR.

## Policy

Minimum rule types: exact domain, domain suffix/subdomain, category,
service, schedule.

Recommended precedence: 1. System safety/administrative lock 2. Active
schedule block 3. Explicit allow 4. Explicit domain/service deny 5.
Category deny 6. Default action

Every conflict case requires automated tests.

## DNS

Allowed flow: receive query → identify device → load policy → evaluate →
cache if valid → forward upstream if needed → return result → minimal
event.

Blocked flow: return a deterministic block response. Use a consistent
NXDOMAIN or configured sinkhole behavior. Do not invent an HTTPS block
page.

## Device Identity

Use MAC as a LAN-observed identifier with supporting IP, hostname, DHCP
lease, first/last seen, and display name. MAC randomization is a known
limitation.

## API

All endpoints use `/api/v1`.

Core resources: - GET `/status` - GET `/devices` - POST
`/devices/{id}/name` - GET/POST/PUT `/profiles` - GET/POST/PUT
`/policies` - GET/POST/PUT `/schedules` - GET `/events` - POST
`/auth/login` - POST `/auth/logout`

The UI must never directly access the database.

## Authentication

Layer 1: local admin credential, salted password hash, expiry,
authorization middleware, login rate limiting.

Layer 2: stronger device trust, key rotation, signed artifacts where
applicable.

Layer 3: authenticated parent identity, NetNest device trust, encrypted
transport, authorization, expiry/revocation.

Never store plaintext passwords or hard-code secrets.

## Persistence

SQLite is recommended for the Linux prototype. Persist devices,
profiles, policies, schedules, settings, and bounded events. Use
transactions for configuration changes.

## Layer 2 Contract

Investigate/implement bounded scope for: - enforced DNS - DoH/DoT
controls - IPv6 enforcement - gateway/firewall PoC - secure
communication - recovery - update/security architecture

Every bypass result must be classified as mitigated, detected-only,
requires another layer, or out of scope.

## Layer 3 Contract

Target flow: Parent App → encrypted/authenticated communication path →
NetNest Box → Local API/Policy Engine.

Demonstrate registration/trust, remote authentication, remote status,
remote policy/configuration, synchronization, offline handling, and
credential/session expiry. Never expose an unauthenticated public
management API.

## Hardware Contract

Maximum target prototype cost: approximately BDT 3,000. Required:
persistent storage, networking, stable power, recoverable boot, suitable
thermal behavior. Hardware-specific APIs must be isolated.

## Benchmarks

Measure DNS p50/p95/p99, queries/second, concurrent clients, rule
counts, startup, cache hit rate, policy evaluation, CPU, RAM, storage
writes, temperature, remote response latency, and reconnect time.

## Failure Behavior

Upstream failure: degraded status and valid cached answers where
appropriate. Guard crash: supervised restart. Corrupt configuration:
safe baseline and recovery. Remote disconnect: local policies remain
authoritative and no insecure fallback is enabled.

## Security Tests

Unauthorized API, expired session, malformed/oversized input, invalid
schedules, SQL/command injection, DNS flood, corrupt config, manual DNS
bypass, DoH/DoT, IPv6 bypass, remote authentication failure, credential
expiry, and stale/replayed commands where applicable.

## Definition of Done

Implementation works, tests pass, failure behavior is defined, security
reviewed, documentation updated, and real-device behavior verified for
network/security features.
