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
