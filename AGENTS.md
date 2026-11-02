# NetNest Agent Rules

This repository is production-oriented. Do not build toy implementations.

## Mandatory Session-Start Instructions

Every new implementation session MUST follow this protocol:

1. Read `/AGENTS.md` and other applicable project instructions.
2. Read `/docs/06-STATUS/CURRENT_STATUS.md`.
3. Read the relevant Phase 8 Master Plan (`/docs/07-AGILE/PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md`) and `/docs/00-START-HERE/DECISIONS.md`.
4. Review all relevant requirements, architecture, backend/API, database, security, testing, and UI/UX design documentation for the current feature.
5. Inspect the actual code before proposing or making changes.

Then read the relevant subsystem documentation.

## Non-negotiable architecture

- NetNest is not the primary router.
- Existing router remains the home router.
- NetNest connects by LAN.
- Router DNS points to NetNest.
- AdGuard Home is the DNS engine.
- Layer 1 = DNS-Based Blocking.
- Layer 2 = Policy-Based Blocking.
- Layer 3 = Schedule-Based Blocking.
- Core operation is local-first.

## Conflict rule

If documentation conflicts, STOP. Do not silently choose an interpretation. Report the conflict and identify affected files.

## Quality rule

A feature is complete only when implementation, persistence, security, tests, error handling and documentation are complete.

## Status rule

Update `/docs/06-STATUS/CURRENT_STATUS.md`, `/docs/06-STATUS/TODO.md`, and `/docs/06-STATUS/CHANGELOG.md` after meaningful milestones or architecture changes.

## Security rule

Never add plaintext passwords, hardcoded secrets, unsafe SQL, unsafe shell execution, disabled TLS verification, or sensitive logging.

## Research rule

If an implementation depends on a current third-party API, hardware specification, OS behavior or security recommendation, verify the current source before finalizing the implementation.

## Mandatory 13-Step Documentation-First Workflow

Every agent and human contributor implementing or modifying any feature or screen MUST execute this complete 13-step workflow in sequence without skipping:

1. **Documentation discovery and read before planning or coding:** Locate and inspect the authoritative documentation inventory (`docs/06-STATUS/DOCUMENTATION_INVENTORY.txt`), read all applicable requirements, architecture decisions, and implementation contracts.
2. **Architecture verification before modifying features:** Re-read and conform to approved ADRs, data boundaries, and module dependency constraints.
3. **Companion UX research before designing UI:** Analyze standard companion app patterns (e.g. Google Fast Pair, eero, TP-Link Tether) and user context (e.g. non-technical parents) before designing screens.
4. **UI/UX design specifications before writing Composables:** Ensure explicit UX/UI specs exist covering all 6 states: First-run/Idle, Loading/Searching, Content/Discovered, Empty, Error, and Offline/Stale.
5. **Material 3 Expressive compliance checks:** Adhere strictly to M3 Expressive tokens, centered Secondary Top App Bars with NO subtitle, responsive touch targets (>= 48dp), and clean English-only string resources (`values/strings.xml`).
6. **Local-first Room persistence verification:** Ensure all durable UI data originates from Room, writes are verified or synchronized, and clear cache semantics are respected.
7. **Real hardware and backend deployment verification:** Deploy and verify services on real target environments (e.g., Debian Linux Box / VM via SSH and systemd), never assuming simulated environments reflect reality.
8. **Real network testing before claiming discovery works:** Verify mDNS / Avahi / NSD multicast resolution and HTTP connectivity end-to-end across physical/bridged network boundaries.
9. **Unit and integration tests before manual acceptance:** Write and execute deterministic automated unit and integration tests covering positive, negative, and edge-case paths.
10. **Pre-acceptance regression checks:** Run test suites across all related modules to guarantee zero collateral breakage.
11. **Build verification:** Execute Gradle compilation (`assembleDebug`) and ensure zero compilation warnings or errors treated as failures.
12. **Review complete Git diff:** Audit the full Git diff (`git diff`) before committing to ensure no unintended modifications or leftover temporary files.
13. **Supply physical-device acceptance checklists and pause for user acceptance:** Provide detailed step-by-step verification instructions for testing on physical Android hardware and pause for user confirmation before proceeding to subsequent increments.

