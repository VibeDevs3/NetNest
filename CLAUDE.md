# NetNest Engineering Instructions

## Mission

Build a capstone-grade **Layer 1 + Layer 2 + Layer 3 prototype** for
technical evaluation and project showcasing, while preserving a path to
a commercial hardware product.

## Non-Negotiable Rules

1.  Guard is the enforcement core.
2.  API mediates UI-to-system operations.
3.  UI never accesses DB directly.
4.  Policy semantics are platform-neutral.
5.  Hardware-specific functions use adapters.
6.  Layer 1/2/3 have explicit boundaries and acceptance criteria.
7.  Layer 2/3 must not silently weaken Layer 1.
8.  Never claim 100% bypass resistance.
9.  No hard-coded secrets.
10. Policy, DNS, security and network behavior require tests.
11. Network/security features require real-device validation.
12. Prefer maintainable engineering.

## Workflow

Before code changes: read PROJECT.md, PHASE.md, SPEC.md; identify phase;
inspect interfaces/tests; make the smallest coherent change; add tests;
run checks; update docs.

## Coding

Strong typing where supported; small modules; no UI business logic; no
scattered SQL; no shell commands from untrusted input; validate API
input; normalize domains; deterministic precedence; bounded DNS
processing; structured logs; network timeouts.

## DNS

Normalize case/trailing dots. Test exact/subdomains. Handle malformed
queries safely. Make upstream failures visible. Keep block behavior
deterministic. Do not assume DNS prevents every bypass.

## Layer 2

For DNS enforcement, DoH/DoT, IPv6, gateway/firewall and security work
document topology, assumptions, tested behavior, failure mode and bypass
limitations.

## Layer 3

Authenticate parent and Box, encrypt transport, authorize commands,
expire/revoke credentials, handle offline state, never expose
unauthenticated public management.

## Security

Hash passwords; separate authentication/authorization; secure secrets;
no debug production endpoints; parameterized DB; input/rate limits;
validate remote commands; avoid leaking secrets.

## Hardware

Prototype target approximately BDT 3,000 maximum. Record board/software
versions. Power-cycle and recovery tests are mandatory. Benchmark
CPU/RAM/network/thermal behavior. Keep hardware replaceable.

## UI

Prioritize setup, devices, profiles, policies, schedules, status, and
Layer 3 remote status/control. Provide
loading/success/empty/error/disconnected states.

## Testing

Unit, integration, real-device network, security, hardware recovery,
performance, Layer 2 bypass, and Layer 3 authentication/connectivity
tests.

## Definition of Done

Implementation works; tests cover behavior; failure cases considered;
security reviewed; docs updated; no secrets/debug shortcuts.
