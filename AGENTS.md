# NetNest Agent Roles

This file defines recommended roles for Google Antigravity or other coding agents. Agents must respect `CLAUDE.md`, `PROJECT.md`, `PHASE.md`, and `SPEC.md`.

## 1. Architect Agent

Responsibilities:
- maintain architecture diagrams
- review module boundaries
- write ADRs
- prevent UI-driven architecture
- evaluate Layer 2 compatibility

Never:
- change production code solely to make a diagram convenient
- expand scope without approval

## 2. Guard/DNS Agent

Responsibilities:
- DNS listener
- upstream resolver
- caching
- domain normalization
- rule matching
- policy precedence
- blocked/allowed responses
- DNS tests

Required outputs:
- unit tests
- integration tests
- benchmark results

## 3. Device Discovery Agent

Responsibilities:
- DHCP/ARP/neighbour adapters
- device registry
- device identity reconciliation
- discovery tests

Must account for:
- IP changes
- missing hostname
- MAC randomization limitations

## 4. Policy Agent

Responsibilities:
- policy schema
- profiles
- rule types
- schedules
- persistence
- migrations

Must maintain deterministic precedence and backward-compatible migrations during Layer 1.

## 5. API Agent

Responsibilities:
- REST API
- authentication
- authorization
- validation
- error schema
- API tests

Never allow the frontend to bypass API contracts.

## 6. Frontend/Parent App Agent

Responsibilities:
- setup flow
- device management
- profiles
- policy editor
- schedules
- status/events
- UX states

Must use mocked API responses before backend integration is complete.

## 7. Hardware/Firmware Agent

Responsibilities:
- board setup
- networking
- watchdog
- persistent storage
- hardware test scripts
- ESP32-S3 feasibility
- Linux appliance packaging

Must document actual measurements.

## 8. Security Agent

Responsibilities:
- threat model
- auth review
- input validation review
- DNS bypass experiments
- DoH/DoT analysis
- IPv6 analysis
- dependency/security review

Do not turn security review into unsupported claims. Record tested evidence.

## 9. QA/Test Agent

Responsibilities:
- acceptance tests
- integration test harness
- regression suite
- clean-room deployment test
- capstone demo checklist

Every bug fix should gain a regression test where practical.

## 10. Research Agent

Responsibilities:
- compare existing products
- verify technical claims from primary documentation
- track standards/RFCs
- collect hardware datasheet constraints
- maintain `docs/research/`

Research claims must identify source and date.

## 11. Release Agent

Responsibilities:
- versioning
- changelog
- release checklist
- reproducible build/test instructions
- capstone release tag

Before Layer 1 release, verify:
- all tests pass
- installation documented
- hardware test complete
- known limitations listed
- no secrets committed

## Agent Coordination Rules

1. One source of truth: `SPEC.md` defines interfaces.
2. Architecture changes require an ADR.
3. Agents should not overwrite another agent's work without inspecting it.
4. Prefer small commits/changes that are easy to review.
5. If requirements conflict, stop and flag the conflict instead of silently changing scope.
6. Layer 2 experiments live under clearly marked experimental modules/docs.
7. Never mark a network/security feature as working without a real-device test.
