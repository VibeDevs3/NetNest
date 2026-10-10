# Sprint 00: Architecture & Design Baseline

## 1. Sprint Goal and Value
Establish the technical foundation for Phase 8. Define the Android architecture boundaries, testing strategy, navigation routing, and API contract mapping. This Sprint prevents rework by explicitly enforcing Room cache rules and architecture boundaries.

## 2. Scope and Non-Goals
- **In Scope:** Defining `:feature` module scaffolding, CI/CD verification, Navigation Compose 2.x Type-Safe routing definitions, and global Room caching rules.
- **Non-Goals:** Implementing UI screens, integrating the Box API, performing Supabase Auth execution, or executing product features.

## 3. Prerequisites and Dependencies
- **Phase 7 Completion:** Verified by historical test pass evidence (Commit `f5a01c2`). *Note: Current test execution cannot be claimed in this plan, as no physical ADB device is presently attached.*
- **Approved Phase 8 Master Roadmap.**

## 4. Documentation References
- `docs/03-IMPLEMENTATION/openapi.yaml`
- `docs/01-REQUIREMENTS/SRS.md`

## 5. Preserved Architecture Decisions
- **Clean Architecture:** `:feature -> :domain <- :data`.
- **UI:** Jetpack Compose, Material 3 Expressive.
- **Navigation:** Navigation Compose 2.10.2 with Type-Safe Routes (`@Serializable`).
- **Cloud Auth:** Supabase Auth remains the selected provider (implementation deferred to Phase 13).

## 6. Global Room Cache & State Policy (Cross-Sprint Rule)
- **Authoritative Source:** The Box API is the absolute Single Source of Truth (SSOT).
- **API-First Writes:** All mutations (POST/PUT/DELETE) must execute against the Box API first.
- **Cache Updates:** The local Room database is updated *only* upon receiving a successful HTTP 2xx response.
- **Stale Data:** If an API call fails (offline), the UI must display the Room-cached data alongside an explicit `Offline / Stale Data` visual indicator. Do not silently discard pending mutations.
- **Admin Logout Policy:** Upon Admin logout, clear all sensitive Room cache. This includes session credentials and sensitive cached records (devices, profiles, policies, schedules). The `clearAllTables()` Room method removes every table and clears these successfully. Non-secret Box connection configuration is kept separately in DataStore and retained.
- **Activity History:** Activity history is kept **in-memory only**. It is not persisted in Room due to privacy constraints and storage limitations. Offline limitation: Activity history cannot be guaranteed to remain available when the API is unavailable or the process is restarted.

## 7. User Stories and Backlog
1. **SPIKE-001 (Architecture Boundaries):** Scaffold empty `:feature` modules (setup, auth, dashboard, profiles, policies, devices, schedules, activity, settings) with correct dependency limits.
2. **SPIKE-002 (API Mapping):** Map existing `openapi.yaml` endpoints to Domain Repositories to confirm coverage.
3. **SPIKE-003 (Testing Strategy):** Configure JUnit5 and Turbine dependencies for all new feature modules.

## 8. Definition of Ready (DoR) & Definition of Done (DoD)
- **DoR:** API contracts (`openapi.yaml`) are finalized for the scope of the Spike.
- **DoD:** Module boundaries are physically scaffolded and enforced by Gradle. Testing libraries are imported. Room cache policy is documented in `README.md`.

## 9. Automated Test Requirements
- Gradle build passes. Module dependency rules (`:feature` cannot depend on `:feature`) are validated by compilation constraints.

## 10. Risks, Assumptions, and Evidence Gaps
- **Assumption:** Phase 7 DI and Network layers are fully stable.
- **Gap:** No backend `/discovery` endpoint exists.

## 11. Sprint Review and Exit Criteria
- Owner must explicitly review the scaffolded modules and this document.
- Owner approval required to begin Sprint 01 product features.
