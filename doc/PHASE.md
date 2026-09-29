# NetNest Development Phases

## Phase 0 — Repository and engineering baseline

**Goal:** establish a reproducible development environment.

Deliverables:
- monorepo structure
- README
- architecture decision records
- linting/formatting
- unit test framework
- CI test command
- `.env.example` without secrets
- development scripts

Suggested structure:

```text
netnest/
├── apps/
│   ├── parent-app/
│   └── local-dashboard/        # optional
├── services/
│   ├── api/
│   ├── guard/
│   └── device-discovery/
├── firmware/
│   └── esp32s3/                # experimental
├── hardware/
│   ├── bom/
│   ├── schematics/
│   ├── enclosure/
│   └── test-procedures/
├── docs/
├── tests/
└── scripts/
```

## Phase 1 — Networking laboratory

Learn and experimentally verify:
- DHCP
- DNS
- gateway
- LAN addressing
- ARP/neighbour discovery
- upstream DNS
- IPv4/IPv6 basics

Build a tiny DNS test service and verify it from a real phone/laptop.

**Exit criteria:** can explain and demonstrate a client DNS query end-to-end.

## Phase 2 — NetNest Guard core

Implement:
- DNS listener
- upstream forwarding
- cache
- domain matching
- allow/deny policy
- deterministic rule precedence
- structured decision result

**Exit criteria:** automated tests prove allow/block behavior.

## Phase 3 — Device identity

Implement:
- device discovery adapter
- MAC/IP/hostname ingestion
- persistent device registry
- manual device naming
- device-to-profile association

**Exit criteria:** test phone appears in dashboard with stable identity during normal LAN operation.

## Phase 4 — Scheduler and categories

Implement:
- weekly schedules
- schedule evaluation
- category lists
- service/domain lists
- list update format
- safe parsing and validation

Start with small version-controlled lists. Do not build a giant taxonomy first.

**Exit criteria:** child profile can be blocked during a defined time window and category rules work.

## Phase 5 — Local API

Implement:
- authentication
- device endpoints
- profile endpoints
- policy endpoints
- schedule endpoints
- status/events
- validation
- API versioning

**Exit criteria:** API can configure the entire prototype without direct database access.

## Phase 6 — Parent UI

Implement:
- setup flow
- device list
- device details
- profile/policy editor
- schedule editor
- activity/status
- error states

Use mock data first, then connect to the real API.

**Exit criteria:** a parent can complete the capstone acceptance demo through the UI.

## Phase 7 — Linux hardware appliance

Bring the stack to the selected SBC.

Tasks:
- service startup
- persistent storage
- network configuration
- watchdog/restart
- local recovery
- power-cycle testing
- optional Ethernet

**Exit criteria:** unplug/replug/reboot does not destroy policy configuration.

## Phase 8 — ESP32-S3 feasibility track

Do not port everything blindly. Benchmark:
- free RAM
- DNS concurrency
- rule-list size
- cache size
- flash writes
- startup time
- sustained query rate
- OTA footprint

**Exit criteria:** either a bounded embedded prototype passes agreed targets, or a documented engineering decision keeps Linux as the prototype/commercial base.

## Phase 9 — Security and bypass lab

Test:
- manual DNS change
- DoH
- DoT
- VPN
- IPv6
- mobile data
- API attacks
- credential handling

Classify each as:
- mitigated in Layer 1
- detected but not prevented
- Layer 2 work
- explicitly out of scope

## Phase 10 — Capstone validation

Run a clean-room installation with a fresh test network.

Collect metrics:
- discovery success
- DNS latency
- rule accuracy
- schedule accuracy
- restart recovery
- resource usage
- hardware stability

Freeze the Layer 1 build and tag it.

## Phase 11 — Layer 2 architecture

Produce design documents and proof-of-concepts for:
- gateway mode
- secure boot
- signed OTA
- IPv6 enforcement
- encrypted DNS controls
- remote management
- VPN/relay
- production hardware
- manufacturing/BOM
- privacy model

Do not let Layer 2 work destabilize the capstone release.

## Phase 12 — Commercial validation

After capstone:
- user interviews
- prototype trials
- willingness-to-pay research
- BOM validation
- support cost estimation
- manufacturing quotes
- enclosure/PCB revision
- production security review
- legal/privacy review

## Definition of Done — Layer 1

Layer 1 is done when:

- real client devices use NetNest DNS;
- per-device policy works;
- block/allow works;
- schedule works;
- configuration persists;
- UI controls the system through API;
- hardware survives repeated restart/power-cycle tests;
- automated tests pass;
- limitations are documented;
- capstone demo is repeatable from a clean setup.
