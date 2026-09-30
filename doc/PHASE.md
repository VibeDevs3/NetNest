# NetNest Development Phases --- Five-Month Full Prototype

## Target

Deliver an integrated Layer 1 + Layer 2 + Layer 3 prototype.

## Phase 0 --- Engineering Baseline

Repository, README, ADRs, linting, tests, CI/test command, environment
template, development scripts.

## Phase 1 --- Networking Laboratory

Verify DHCP, DNS, gateway, LAN addressing, ARP/neighbour discovery,
upstream DNS, IPv4/IPv6. Demonstrate a real client DNS query end-to-end.

## Phase 2 --- Guard Core

DNS listener, upstream forwarding, cache, domain matching, deterministic
precedence, structured decisions. Verify with automated and real-client
tests.

## Phase 3 --- Device Identity

Discovery adapters, MAC/IP/hostname ingestion, persistent registry,
naming, profile association, identity limitations.

## Phase 4 --- Scheduler and Categories

Weekly/cross-midnight schedules, curated category/service lists, safe
parsing, bounded list loading.

## Phase 5 --- Local API

Authentication, authorization, devices, profiles, policies, schedules,
status/events, validation, versioning.

## Phase 6 --- Parent App

Setup, devices, profiles, policies, schedules, status/events,
loading/error/empty states. Complete Layer 1 acceptance flow.

## Phase 7 --- Prototype Hardware

Selected SBC bring-up, service startup, persistent storage, network
configuration, watchdog/restart, recovery, power-cycle and thermal
testing.

## Phase 8 --- Layer 2

Enforced DNS, bypass mitigation, DoH/DoT handling, IPv6 controls,
gateway/firewall PoC where required, stronger security and recovery.
Validate on real devices.

## Phase 9 --- Layer 3

Device registration/trust, remote authentication, encrypted
communication, remote status, remote policy/configuration,
synchronization, offline handling, credential expiry.

## Phase 10 --- Full Integration

Integrate all layers, app and hardware. Run clean installation,
multi-device, restart, network-failure, and remote-disconnect tests.

## Phase 11 --- Security/Bypass Lab

Manual DNS, DoH, DoT, VPN/proxy where feasible, IPv6, API attacks,
credential attacks, remote authentication, malformed input, resource
exhaustion.

## Phase 12 --- Performance/Hardware Validation

Measure latency, throughput, concurrency, rule capacity, CPU/RAM,
storage, temperature, boot/recovery, remote latency/reconnect.

## Phase 13 --- Showcase

Final build, clean-room setup, test checklist, architecture, BOM,
limitations, security findings, benchmarks, repeatable demo.

## Five-Month Schedule

-   Month 1: Phases 0--4
-   Month 2: Phases 5--7; Layer 1 freeze
-   Month 3: Phase 8; Layer 2
-   Month 4: Phase 9; Layer 3
-   Month 5: Phases 10--13; integration, security, performance, final
    showcase

## Priority Rule

If time is constrained: preserve complete Layer 1, then core Layer 2
demonstrations, then one reliable Layer 3 end-to-end path. Cut optional
features before cutting testing and integration.
