# NetNest Phase 8 — Agile Master Roadmap

## Phase 8 Goal
Deliver the core Android product application on top of the existing NetNest Box backend. Establish the Navigation Compose 2.x Type-Safe shell, integrate with the local Box API, and implement management screens for Profiles, Policies, Devices, Schedules, and Activity.

## Supabase & Cloud Scope Constraint
**Verified Project Decision:** Supabase is the selected Cloud Authentication provider. 
However, Supabase Parent Authentication and Local Box Authentication are distinct concerns. Full Cloud Integration and Secure Box Pairing are deferred to Phase 13. Phase 8 focuses exclusively on the local LAN administration of the Box. No backend rewrites are planned.

## Master Sprint Schedule

| Sprint | Name | Goal / Main Outcome | Included Features | Dependencies | Key Risks | Owner Decisions Required | Exit Criteria | Document |
|---|---|---|---|---|---|---|---|---|
| **00** | Architecture & Design Baseline | Scaffold Android architecture boundaries, testing strategy, and Room caching policy. | None (Architecture/Scaffolding only) | Phase 7 Historical Pass Evidence | None | Review caching policy | Sprint 00 Plan approved | [SPRINT-00-PLAN.md](SPRINT-00-PLAN.md) |
| **01** | Discovery, Auth & Shell | Establish Box connection, UI-driven initialization routing, local auth, and app shell. | Setup UI, Login UI, Dashboard Nav Shell | Sprint 00 | No explicit `/discovery` API | Approve Manual IP fallback | Local login works, Dashboard renders. | [SPRINT-01-PLAN.md](SPRINT-01-PLAN.md) |
| **02** | Profiles, Policies & Devices | Core parental controls. Create policies, profiles, and assign devices. | Profiles UI, Policies UI, Devices UI | Sprint 01 | Cache invalidation bugs | None | User can block a domain for a specific device. | [SPRINT-02-PLAN.md](SPRINT-02-PLAN.md) |
| **03** | Schedules, Activity & Settings | Time-based rules and observability. | Schedules UI, Activity UI, System Settings UI | Sprint 02 | Missing Uptime metric | Accept missing Uptime | Schedules apply; Activity paginates. | [SPRINT-03-PLAN.md](SPRINT-03-PLAN.md) |

## Dependency Graph & Critical Path
- **Critical Path:** Sprint 00 -> Sprint 01 -> Sprint 02 -> Sprint 03.
- **Sequential Execution Required:** Sprints must execute sequentially to validate Room caching and authentication patterns safely. 
- **Missing API Capabilities:** The backend does not support an mDNS broadcast `/discovery` mechanism, nor does it provide an Uptime metric in `/health` or `/activity/summary`. These are recorded as explicit gaps.

## Agile Execution Rules
1. Read the approved Sprint document.
2. Verify prerequisites and repository state.
3. Implement ONLY the Sprint's approved backlog items.
4. Run automated tests and build checks.
5. Review architecture, API behavior, UX, and acceptance criteria.
6. Fix failures and rerun affected tests.
7. Report changed files, real test results, and incomplete items.
8. Present a Sprint review and ask for owner acceptance.
9. Await explicit owner approval before starting the next Sprint.
