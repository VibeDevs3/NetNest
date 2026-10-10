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
- **Read & Reviewed:** 51 Markdown/YAML files.
- **Blocked / N/A:** 11 (Non-documentation files: SVG icons, PNG assets, and `.gitkeep` files in `docs/04-DESIGN/logo/` and `docs/archive/` were discovered but explicitly excluded from the text audit as they do not contain readable architecture or API definitions).

### Exact File-by-File Inventory
- "docs/README.md" - **Read/Reviewed**
- "docs/00-START-HERE/DECISIONS.md" - **Read/Reviewed**
- "docs/00-START-HERE/PROJECT.md" - **Read/Reviewed**
- "docs/01-REQUIREMENTS/SPEC.md" - **Read/Reviewed**
- "docs/01-REQUIREMENTS/SRS.md" - **Read/Reviewed**
- "docs/02-ARCHITECTURE/ANDROID.md" - **Read/Reviewed**
- "docs/02-ARCHITECTURE/ARCHITECTURE.md" - **Read/Reviewed**
- "docs/02-ARCHITECTURE/BACKEND.md" - **Read/Reviewed**
- "docs/02-ARCHITECTURE/DATABASE.md" - **Read/Reviewed**
- "docs/02-ARCHITECTURE/DNS.md" - **Read/Reviewed**
- "docs/03-IMPLEMENTATION/API.md" - **Read/Reviewed**
- "docs/03-IMPLEMENTATION/openapi.yaml" - **Read/Reviewed**
- "docs/03-IMPLEMENTATION/PHASE.md" - **Read/Reviewed**
- "docs/03-IMPLEMENTATION/PHASE7_ANDROID_FOUNDATION_PLAN.md" - **Read/Reviewed**
- "docs/03-IMPLEMENTATION/SECURITY.md" - **Read/Reviewed**
- "docs/03-IMPLEMENTATION/TESTING.md" - **Read/Reviewed**
- "docs/04-DESIGN/BRAND_GUIDELINES.md" - **Read/Reviewed**
- "docs/04-DESIGN/UX-UI/DESIGN_CHANGELOG.md" - **Read/Reviewed**
- "docs/04-DESIGN/UX-UI/DESIGN_DECISIONS.md" - **Read/Reviewed**
- "docs/04-DESIGN/UX-UI/README.md" - **Read/Reviewed**
- "docs/04-DESIGN/UX-UI/PROTOTYPE/PROTOTYPE_SPEC.md" - **Read/Reviewed**
- "docs/04-DESIGN/UX-UI/PROTOTYPE/STITCH_MASTER_PROMPT.md" - **Read/Reviewed**
- "docs/04-DESIGN/UX-UI/RESEARCH/MATERIAL3_RESEARCH_NOTES.md" - **Read/Reviewed**
- "docs/04-DESIGN/UX-UI/UI/ACCESSIBILITY.md" - **Read/Reviewed**
- "docs/04-DESIGN/UX-UI/UI/COLOR_SYSTEM.md" - **Read/Reviewed**
- "docs/04-DESIGN/UX-UI/UI/COMPONENT_MATRIX.md" - **Read/Reviewed**
- "docs/04-DESIGN/UX-UI/UI/COMPONENT_SPEC.md" - **Read/Reviewed**
- "docs/04-DESIGN/UX-UI/UI/DESIGN_SYSTEM.md" - **Read/Reviewed**
- "docs/04-DESIGN/UX-UI/UI/MATERIAL3_COMPONENT_REFERENCE.md" - **Read/Reviewed**
- "docs/04-DESIGN/UX-UI/UI/MOTION.md" - **Read/Reviewed**
- "docs/04-DESIGN/UX-UI/UI/TYPOGRAPHY.md" - **Read/Reviewed**
- "docs/04-DESIGN/UX-UI/UX/INFORMATION_ARCHITECTURE.md" - **Read/Reviewed**
- "docs/04-DESIGN/UX-UI/UX/SCREEN_SPEC.md" - **Read/Reviewed**
- "docs/04-DESIGN/UX-UI/UX/USER_FLOWS.md" - **Read/Reviewed**
- "docs/04-DESIGN/UX-UI/UX/UX_SPEC.md" - **Read/Reviewed**
- "docs/04-DESIGN/UX-UI/UX/UX_STATES.md" - **Read/Reviewed**
- "docs/05-RESEARCH/RESEARCH_NOTES.md" - **Read/Reviewed**
- "docs/06-STATUS/CHANGELOG.md" - **Read/Reviewed**
- "docs/06-STATUS/CURRENT_STATUS.md" - **Read/Reviewed**
- "docs/06-STATUS/DOCUMENTATION_CONFLICTS.md" - **Read/Reviewed**
- "docs/06-STATUS/PHASE8_RESEARCH_AND_PLANNING_DRAFT.md" - **Read/Reviewed**
- "docs/06-STATUS/PROJECT_CONTEXT_AUDIT.md" - **Read/Reviewed**
- "docs/06-STATUS/TODO.md" - **Read/Reviewed**
- "docs/06-STATUS/UNIFIED_PROJECT_CONTEXT.md" - **Read/Reviewed**
- "docs/07-AGILE/PHASE8_AGILE_ROADMAP.md" - **Read/Reviewed**
- "docs/07-AGILE/PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md" - **Read/Reviewed**
- "docs/07-AGILE/SPRINT-00-PLAN.md" - **Read/Reviewed**
- "docs/07-AGILE/SPRINT-01-PLAN.md" - **Read/Reviewed**
- "docs/07-AGILE/SPRINT-02-PLAN.md" - **Read/Reviewed**
- "docs/07-AGILE/SPRINT-03-PLAN.md" - **Read/Reviewed**
- "docs/archive/NetNest_Project_Documentation.md" - **Read/Reviewed**


## 4. Source Hierarchy, Approved Decisions, Proposals, and Conflicts
- **Source of Truth:** `/docs/00-START-HERE/DECISIONS.md`, `openapi.yaml`.
- **Approved Decisions (Architecture & Cache):** SSOT is the Box API; Room cache updates only on 2xx responses. Admin logout clears all Room tables. Activity history is strictly in-memory.
- **Approved Decisions (Owner Verified):**
  - **Manual IP Entry:** APPROVED for Phase 8 Local MVP. No mDNS or unsupported discovery.
  - **Cleartext HTTP:** CONDITIONALLY APPROVED for debug/capstone prototype builds on a trusted test LAN only. Release builds must strictly disallow cleartext HTTP (production TLS/certificate required). Note the risk of credential/JWT interception in debug.
  - **Physical Ownership Pairing:** DEFERRED to Phase 13. Do not implement a hardware PIN or placeholder pairing flow in Phase 8. Local Admin Authentication does not constitute proof of physical ownership.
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
*Note: Sprint 00 physically scaffolded these modules, but the `implementation(project(":domain:*"))` dependencies are not yet wired into the `:feature:*` build scripts. These must be added before Sprint 01 product code is written to ensure compile-time architectural enforcement.*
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
*Note: Due to the lack of an `/auth/status` endpoint in the API contract, the app cannot reliably auto-detect if the Box is uninitialized before prompting the user. The safest feasible flow is to ask the user whether they are setting up a new box or logging in, and handle the specific HTTP 400 response payloads (as implemented in `backend/app/api/v1/endpoints/auth.py`).*
```mermaid
graph TD
    A[Launch] --> B{Manual IP Entry}
    B --> C[GET /health]
    C -->|200 OK| D[GET /auth/me]
    D -->|200 OK| F[Dashboard]
    D -->|401 Unauthorized| G{Prompt User: Setup or Login?}
    G -->|Setup New Box| H[POST /auth/setup]
    H -->|200 OK| F
    H -->|400 'Admin account already exists'| I[Error: Box already set up]
    G -->|Login Existing| J[POST /auth/login]
    J -->|200 OK| F
    J -->|400 'Incorrect username or password'| K[Error: Invalid credentials]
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
| `/devices` | GET, POST | `:feature:devices` | FetchDevices, CreateDevice | Read cache; Write blocked |
| `/devices/{id}` | GET, PUT, DELETE | `:feature:devices` | GetDevice, UpdateDevice, DeleteDevice | Read cache; Write blocked |
| `/profiles` | GET, POST | `:feature:profiles`| FetchProfiles, CreateProfile | Read cache; Write blocked |
| `/profiles/{id}` | GET, PUT, DELETE | `:feature:profiles`| GetProfile, UpdateProfile, DeleteProfile | Read cache; Write blocked |
| `/policies` | GET, POST | `:feature:policies`| FetchPolicies, CreatePolicy | Read cache; Write blocked |
| `/policies/{id}` | GET, PUT, DELETE | `:feature:policies`| GetPolicy, UpdatePolicy, DeletePolicy | Read cache; Write blocked |
| `/policies/{id}/rules` | POST | `:feature:policies`| CreateRule | Read cache; Write blocked |
| `/policies/rules/{id}` | DELETE | `:feature:policies`| DeleteRule | Read cache; Write blocked |
| `/schedules` | GET, POST | `:feature:schedules`| FetchSchedules, CreateSchedule | Read cache; Write blocked |
| `/schedules/{id}`| GET, PUT, DELETE | `:feature:schedules`| GetSchedule, UpdateSchedule, DeleteSchedule | Read cache; Write blocked |
| `/activity`| GET | `:feature:activity` | FetchActivity | In-memory only; no cache |
| `/activity/summary`| GET | `:feature:dashboard` | FetchActivitySummary | In-memory only; no cache |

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
- **Guidelines:** Material 3 Expressive, NetNest Violet/Coral. Follows `docs/04-DESIGN/UX-UI/UI/DESIGN_SYSTEM.md`.
- **Supported Screens (In-Scope for Phase 8):**
  - **Launch/Discover:** Manual IP Entry only (mDNS Discovery is unsupported by backend and excluded).
  - **Setup/Auth:** Setup new Admin (`POST /auth/setup`) and Login (`POST /auth/login`).
  - **Home (Dashboard Shell):** Uses `/health` and `/activity/summary`. *Note: Uptime metric is unsupported by API and excluded.*
  - **Profiles (Children) & Detail:** Uses `/profiles` CRUD.
  - **Devices & Detail:** Uses `/devices` CRUD.
  - **Policies & Rules:** Uses `/policies` and `/policies/{id}/rules` CRUD.
  - **Schedules & Editor:** Uses `/schedules` CRUD.
  - **Activity:** Uses `/activity` (in-memory only pagination).
  - **Settings & System Status:** Uses `/health`.
- **Unsupported/Excluded Screens:**
  - Cloud Pairing / Cloud Login (Deferred to Phase 13).
  - Physical Ownership / Hardware PIN Pairing (Deferred to Phase 13).
  - Automated Box Discovery via mDNS (Backend limitation).
  - Box Uptime Display (Backend limitation).

## 14. Screen-to-API-to-ViewModel-to-Test Traceability
| Screen Route | ViewModel | API Dependencies | UI/UX Source | Test Acceptance |
|--------------|-----------|------------------|--------------|-----------------|
| `Route.Launch` | `LaunchViewModel` | `/health` | `USER_FLOWS.md` | Validates manual IP fallback. |
| `Route.Setup` | `SetupViewModel` | `/auth/setup` | `SCREEN_SPEC.md` | Handles 400 Admin Exists error gracefully. |
| `Route.Login` | `AuthViewModel` | `/auth/login`, `/auth/me` | `SCREEN_SPEC.md` | Secure JWT storage in Keystore. |
| `Route.Home` | `DashboardViewModel` | `/health`, `/activity/summary` | `SCREEN_SPEC.md` | Shows stale data indicator if offline. |
| `Route.Profiles`| `ProfilesViewModel` | `/profiles` | `SCREEN_SPEC.md` | Room cache integration; offline read support. |
| `Route.Devices`| `DevicesViewModel` | `/devices` | `SCREEN_SPEC.md` | Room cache integration; offline read support. |
| `Route.Policies`| `PoliciesViewModel` | `/policies`, `/policies/*/rules` | `SCREEN_SPEC.md` | Room cache integration; offline read support. |
| `Route.Schedules`| `SchedulesViewModel`| `/schedules` | `SCREEN_SPEC.md` | Room cache integration; offline read support. |
| `Route.Activity`| `ActivityViewModel` | `/activity` | `SCREEN_SPEC.md` | In-memory pagination; clears on exit. |

## 15. Detailed Four-Sprint Execution Plan and Acceptance Matrix
- **Sprint 00:** (Complete) Module scaffolding, Room cache policy setup.
- **Sprint 01:** Auth, Shell, & API Foundation.
  - **Task 1 (Blocking):** Architecture-boundary wiring and build verification (wire missing `:feature:*` → `:domain:*` Gradle dependencies and verify compile-time constraints).
  - **Task 2+:** Manual IP, Setup vs Login flow, Auth headers, Shell navigation.
- **Sprint 02:** Profiles, Policies, Devices. Layer 2 CRUD.
- **Sprint 03:** Schedules, Activity, Settings. Layer 3, Logs, Health.

## 16. Mandatory Per-Task and Per-Sprint Testing Strategy
- Add/update unit tests for business logic (Domain/ViewModel).
- Run API tests / MockWebServer for Retrofit boundaries.
- Full build and lint checks before task completion.

## 17. Unit, API, Integration, Regression, and Physical-Device UI Test Responsibilities
- **Agent:** Unit (JUnit 5, verified configured via `useJUnitPlatform()` in Gradle), Flow (Turbine), Integration (MockWebServer), Regression (CI commands).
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
- **Risk:** TLS setup friction on Local Box. **Decision:** Owner approved Cleartext HTTP exclusively for debug/capstone prototype on trusted LAN. Release builds must strictly enforce TLS.
- **Risk:** Device discovery is unsupported by backend. **Decision:** Owner approved Manual IP entry as the sole method for Phase 8.
- **Risk:** Physical ownership authentication. **Decision:** Deferred to Phase 13.

## 22. Step-by-Step Implementation Sequence with Verifiable Outputs
- One Sprint at a time. Do not proceed to the next until Owner approves the Physical Device UI test checklist.

## 23. Progress Tracking and Agent Handoff Instructions
- End of session: update `CURRENT_STATUS.md` and `CHANGELOG.md`.

## 24. Documentation Change-Control Process
- Any deviation from this plan requires explicit ADR update and Owner approval.

## 25. Pre-Sprint-01 Readiness Checklist
- [x] Sprint 00 Modules Scaffolded
- [x] Master Plan Created
- [x] Owner Approves Architecture, Cache, and Security Policies
- [ ] Owner Performs Final Sign-off on Master Plan (Blocking Sprint 01)
- [ ] **First Sprint 01 Task (Blocking Product Code):** Wire all missing `:feature:*` → `:domain:*` / `:data:*` dependencies and verify compile-time architecture boundaries via Gradle.
