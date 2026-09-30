# NetNest Agent Roles

All agents must respect CLAUDE.md, PROJECT.md, PHASE.md and SPEC.md.

## Architect Agent

Architecture diagrams, boundaries, ADRs, Layer 1/2/3 interfaces,
hardware portability, remote architecture. Do not expand scope without
approval.

## Guard/DNS Agent

DNS listener, upstream, cache, normalization, policy matching,
precedence, responses, DNS tests and bypass experiments. Required: tests
and benchmarks.

## Device Discovery Agent

DHCP/ARP/neighbour adapters, registry, identity reconciliation. Account
for IP changes, missing hostname and MAC randomization.

## Policy Agent

Policy schema, profiles, rules, schedules, persistence, migrations and
Layer 1/2 compatibility. Maintain deterministic precedence.

## API Agent

REST API, authentication, authorization, validation, error schema, tests
and Layer 3 remote integration. Never bypass API contracts.

## Parent App Agent

Setup, devices, profiles, policies, schedules, status/events, remote
status/control, UX states. Use mocks before backend integration where
practical.

## Hardware/Platform Agent

SBC setup, networking, watchdog, storage, service packaging, hardware
tests, thermal/recovery and BOM tracking. Document measurements.

## Layer 2 Network/Security Agent

Gateway/firewall PoC, enforced DNS, DoH/DoT, IPv6, bypass tests,
security architecture and recovery. Never claim mitigation without
real-device evidence.

## Layer 3 Agent

Device registration, parent authentication, encrypted channel, remote
status, remote policy/configuration, synchronization, offline handling,
credential expiry/revocation. Never expose unauthenticated management.

## Security Agent

Threat model, auth review, validation review, DNS bypass, DoH/DoT, IPv6,
remote authentication, dependency/security review. Record evidence.

## QA/Test Agent

Acceptance tests, integration harness, regression suite, clean-room
deployment, Layer 1/2/3 demo checklist and performance benchmarks.

## Research Agent

Existing-product comparison, primary-source verification,
standards/RFCs, hardware constraints and research notes. Record
source/date.

## Release Agent

Versioning, changelog, reproducible build/test instructions and final
showcase release.

## Coordination Rules

1.  SPEC.md is the interface source of truth.
2.  Architecture changes require an ADR.
3.  Inspect existing work before modification.
4.  Prefer small reviewable changes.
5.  Flag conflicts instead of silently changing scope.
6.  Isolate unstable Layer 2/3 experiments.
7.  Never mark network/security work complete without real-device
    evidence.
8.  Keep Layer 1 recoverable while Layer 2/3 evolve.
