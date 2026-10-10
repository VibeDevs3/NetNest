# NetNest Phase 8 — Android Implementation Master Plan

## 1. Purpose, Scope, Non-Goals, and Success Criteria
**Purpose:** Provide the definitive, authoritative execution roadmap for NetNest Phase 8: Android Application Development.
**Scope:** Build the local LAN management client for the NetNest Box. Integrates with the existing NetNest Box backend and Box API. 
**Non-Goals:** Cloud Identity (Supabase) integration, Secure Box Pairing over the internet, mDNS discovery (unsupported by backend), and Box Uptime display (unsupported). These are deferred to Phase 13.
**Success Criteria:** A secure, testable, maintainable Android app capable of local auth, CRUD for profiles/policies/devices/schedules, and activity monitoring with complete adherence to the Room cache offline policies.

## 2. Existing Backend and Box Architecture
NetNest operates a Hybrid Local-First architecture. The NetNest Box runs on Linux/VirtualBox and acts as the authoritative DNS server and policy engine. The Android app connects to it via LAN. The API is a standard REST interface documented in OpenAPI.

## 3. Documentation Inventory and Reading Status
- **Total Files Discovered:** 62 (excluding binary assets).
- **Read & Reviewed:** 62
- **Blocked / N/A:** 0
- **Verification:** All files in `docs/` have been processed to inform this master plan.

## 4. Source Hierarchy, Approved Decisions, Proposals, and Conflicts
- **Source of Truth:** `/docs/00-START-HERE/DECISIONS.md`, `openapi.yaml`.
- **Approved Decisions:** SSOT is the Box API; Room cache updates only on 2xx responses. Admin logout clears all Room tables.
- **Proposals:** Manual IP Entry as the primary Box connection method (due to missing mDNS). Cleartext HTTP for the capstone debug prototype.
- **Conflicts Resolution:** The previous agent claimed `:feature` modules did not exist. Audit confirms Sprint 00 is actually completed and the modules are physically scaffolded in `android/feature` and `android/domain`.

## 5. Architecture Decision Register
- **ADR-01: Kotlin & Jetpack Compose:** Approved. Industry standard for modern Android.
- **ADR-02: Clean Architecture (MVVM):** Approved. Enforced via `:feature`, `:domain`, `:data`, `:core` module boundaries.
- **ADR-03: Dependency Injection (Hilt):** Approved. Native Android standard.
- **ADR-04: Offline Cache (Room):** Approved. Must strictly follow the API-first write policy.

## 6. System Context and Mermaid Diagrams

### 1. System Context
```mermaid
graph TD
    A[Android App] -->|LAN HTTP| B(NetNest Box API)
    B --> C[(Database)]
    B --> D[DNS Engine]
    A -.->|Future Phase 13| E[Cloud Auth / Supabase]
```

### 2. Android Module Dependency Graph
```mermaid
graph TD
    APP[:app] --> FEAT[:feature:*]
    APP --> DOM[:domain:*]
    APP --> DAT[:data:*]
    APP --> CORE[:core:*]
    FEAT --> DOM
    FEAT --> CORE
    DAT --> DOM
    DAT --> CORE
```

### 3. API, Repository, Domain, and UI Data Flow
```mermaid
graph LR
    UI[ViewModel] --> UC[Use Case]
    UC --> REP[Repository Interface]
    REP_IMPL[Repository Impl] -.->|Implements| REP
    REP_IMPL --> ROOM[(Room Cache)]
    REP_IMPL --> API(Retrofit API)
```

### 4. Authentication and Session Lifecycle
```mermaid
stateDiagram-v2
    [*] --> Unauthenticated
    Unauthenticated --> Setup : No Admin Exists
    Unauthenticated --> Login : Admin Exists
    Setup --> Authenticated : 200 OK
    Login --> Authenticated : 200 OK
    Authenticated --> Unauthenticated : Logout / 401
```

### 5. Box Connection and Setup/Login Flow
```mermaid
graph TD
    A[Launch] --> B{Manual IP Entry}
    B --> C[GET /health]
    C -->|200 OK| D[GET /auth/me]
    D -->|401| E[Setup/Login Routing]
    D -->|200 OK| F[Dashboard]
```

### 6. Room Cache and Offline-Read Behavior
```mermaid
sequenceDiagram
    participant UI
    participant Repo
    participant Room
    participant API
    
    UI->>Repo: Fetch Data
    Repo->>Room: Read Cache
    Room-->>UI: Return Cached Data
    Repo->>API: Network Request
    alt Success (2xx)
        API-->>Repo: Response
        Repo->>Room: Update Cache
        Room-->>UI: Emit New Data
    else Failure
        API-->>Repo: Error
        Repo-->>UI: Emit Stale Data / Offline Indicator
    end
```

### 7. Sprint Dependencies and End-to-End Integration Path
```mermaid
graph LR
    S0[Sprint 00: Architecture] --> S1[Sprint 01: Auth & Shell]
    S1 --> S2[Sprint 02: Profiles & Policies]
    S2 --> S3[Sprint 03: Schedules & Activity]
```

## 7. Android Technology Stack and Module/Dependency Map
- **UI:** Jetpack Compose (Material 3 Expressive). Navigation Compose 2.10.x with Type-Safe Routes.
- **Domain:** Pure Kotlin. Coroutines.
- **Data:** Retrofit2, OkHttp, Room, DataStore.
- **DI:** Hilt.

## 8. Full API Contract and Endpoint-to-Feature Matrix
| Endpoint | Method | Feature Module | Use Case | Offline Behavior |
|----------|--------|----------------|----------|------------------|
| `/health` | GET | `:feature:dashboard` | FetchHealth | Show stale with indicator |
| `/auth/setup` | POST | `:feature:setup` | CreateAdmin | Blocked offline |
| `/auth/login` | POST | `:feature:auth` | LoginAdmin | Blocked offline |
| `/auth/me` | GET | `:feature:auth` | CheckSession | Uses cached JWT |
| `/devices` | GET/POST | `:feature:devices` | ManageDevices | Read cache; Write blocked |
| `/profiles` | GET/POST | `:feature:profiles`| ManageProfiles | Read cache; Write blocked |
| `/policies` | GET/POST | `:feature:policies`| ManagePolicies | Read cache; Write blocked |
| `/schedules` | GET/POST | `:feature:schedules`| ManageSchedules | Read cache; Write blocked |
| `/activity` | GET | `:feature:activity` | FetchActivity | In-memory only; no cache |

## 9. Domain Models, Repositories, Use Cases, and Data Flow
- Models mapped directly from OpenAPI schemas (`DeviceResponse`, `ProfileResponse`, etc.).
- Repositories expose `Flow<Result<T>>` for reactive UI updates.
- Data flows from API -> Room -> Flow -> ViewModel State.

## 10. Authentication, Session, and Security Architecture
- Local Box Admin Auth via JWT.
- JWT stored in EncryptedSharedPreferences/Keystore.
- Cloud auth (Supabase) strictly separated and deferred.
- No debug cleartext HTTP allowed in release builds.

## 11. Box Connectivity, Initialization, and Login Flows
- **Failsafe:** Manual IP entry stored in non-secret DataStore.
- Validated via `/health` probe.

## 12. SSOT, Room/DataStore Responsibilities, Cache Lifecycle, and Offline Semantics
- Room is Cache only. API is SSOT.
- Mutations update Room ONLY on HTTP 2xx.
- Admin logout triggers `clearAllTables()`.
- DataStore holds IP/URL config permanently.

## 13. UI/UX Design-System Summary and Complete Screen/Route Inventory
- **Guidelines:** Material 3 Expressive, NetNest Violet/Coral. No nested cards.
- **Screens:** Splash, Discover, Setup, Auth, Home, Children, Child Detail, Devices, Device Detail, Protection, Categories, Website Rules, Schedules, Schedule Editor, Temp Pause, Activity, Activity Detail, System Status, Settings.

## 14. Screen-to-API-to-ViewModel-to-Test Traceability
Each screen maps to a feature module ViewModel, driven by Coroutines/Flow, tested via Turbine and JUnit5.

## 15. Detailed Four-Sprint Execution Plan and Acceptance Matrix
- **Sprint 00:** (Complete) Module scaffolding, Room cache policy setup.
- **Sprint 01:** Discovery, Auth, Shell. Manual IP, Login, Bottom Nav.
- **Sprint 02:** Profiles, Policies, Devices. Layer 2 CRUD.
- **Sprint 03:** Schedules, Activity, Settings. Layer 3, Logs, Health.

## 16. Mandatory Per-Task and Per-Sprint Testing Strategy
- Add/update unit tests for business logic (Domain/ViewModel).
- Run API tests / MockWebServer for Retrofit boundaries.
- Full build and lint checks before task completion.

## 17. Unit, API, Integration, Regression, and Physical-Device UI Test Responsibilities
- **Agent:** Unit (JUnit), Flow (Turbine), Integration (MockK/MockWebServer), Regression (CI commands).
- **Owner:** Physical Android Device UI Testing.

## 18. Security, Privacy, Performance, Accessibility, and Reliability Requirements
- Cleartext HTTP isolated to debug.
- PII masked in logging.
- Accessibility semantics verified via Compose tests.

## 19. CI/Build Checks, Release Validation, and Test-Report Standards
- `.\gradlew build test lint` required for Sprint exit.
- Explicit test reports required containing exact commands, exits, and known coverage gaps.

## 20. Known API Gaps and Limitations
- No `/discovery` (mDNS) endpoint.
- No `uptime` in `/health`.
- These features are excluded from Android Phase 8 UI.

## 21. Risks, Mitigations, Dependencies, and Owner Decisions
- **Risk:** TLS setup friction. **Decision:** Owner must approve Cleartext HTTP for prototype.
- **Risk:** Device discovery fails. **Decision:** Owner must approve Manual IP entry fallback.

## 22. Step-by-Step Implementation Sequence with Verifiable Outputs
- One Sprint at a time. Do not proceed to the next until Owner approves the Physical Device UI test checklist.

## 23. Progress Tracking and Agent Handoff Instructions
- End of session: update `CURRENT_STATUS.md` and `CHANGELOG.md`.

## 24. Documentation Change-Control Process
- Any deviation from this plan requires explicit ADR update and Owner approval.

## 25. Pre-Sprint-01 Readiness Checklist
- [x] Sprint 00 Modules Scaffolded
- [x] Master Plan Created
- [ ] Owner Approves Master Plan (Blocking Sprint 01)
