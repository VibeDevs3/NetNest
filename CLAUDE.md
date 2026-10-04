# NetNest Coding Context

Read `/AGENTS.md` first.

Then read:
- `/docs/00-START-HERE/PROJECT.md`
- `/docs/00-START-HERE/DECISIONS.md`
- `/docs/01-REQUIREMENTS/SRS.md`
- `/docs/01-REQUIREMENTS/SPEC.md`
- `/docs/02-ARCHITECTURE/ARCHITECTURE.md`
- relevant subsystem documentation.

Do not change locked architecture silently.

Core baseline:
- Android: Kotlin + Jetpack Compose
- Backend: Python + FastAPI + SQLite
- DNS: AdGuard Home
- Appliance: Linux SBC
- Local-first

Three layers:
1. DNS-Based Blocking
2. Policy-Based Blocking
3. Schedule-Based Blocking

Production quality, tests and security are mandatory.
