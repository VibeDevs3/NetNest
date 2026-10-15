# NetNest Phase 8 — Android Implementation Master Plan

## 1. Purpose, Scope, Non-Goals, and Success Criteria
**Purpose:** Provide the definitive execution roadmap for NetNest Phase 8: Android Application Development.
**Scope:** Implement the official NetNest Android User Journey: Welcome/Onboarding -> Cloud Authentication (Firebase) -> Main Dashboard (Unconnected State) -> Connect NetNest Box (Automatic Discovery primary, Manual IP fallback) -> Local Box Authentication -> Box Management. Integrates with Firebase Auth, Supabase DB, and existing Box API.
**Non-Goals:** Remote Box management over the internet, migrating local DNS/policy data to Supabase, and hardware PIN physical ownership pairing.
**Success Criteria:** Secure, testable Android app handling dual authentication (Firebase Cloud + Local Box Admin), Box discovery, and Room cache policies.

## 2. Phase 8 Feature-by-Feature End-to-End Implementation Protocol
Every feature must be implemented end to end, including its UI, domain logic, applicable backend/API integration, database work, authentication, authorization, error handling, and tests. A fresh documentation review is required before every feature.

This review must include:
1. Product requirements and specifications.
2. Android and system architecture.
3. Backend/API and database documentation.
4. Security and authentication requirements.
5. UI/UX and design-system documentation.
6. Testing requirements.
7. Current implementation status and existing code.

## 3. Existing Backend and Box Architecture
NetNest operates a Hybrid Local-First architecture. The NetNest Box runs on Linux/VirtualBox and acts as the authoritative DNS server and policy engine. The Android app connects to it via LAN. The API is a standard REST interface documented in OpenAPI.

## 4. Documentation Inventory and Reading Status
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
- **Approved Decisions (Owner Verified):**
  - **Android User Flow:** Welcome -> Cloud Auth (Firebase) -> Dashboard (Empty state if no box) -> Connect Box (Auto Discovery primary, Manual IP fallback) -> Local Box Auth -> Box Management.
  - **Cloud Tech Stack:** Firebase Auth (Email/Pass + Google) + Supabase PostgreSQL (Cloud App Data only).
  - **Local Tech Stack:** NetNest Box API remains authoritative for local DNS filtering, policies, schedules, etc. Local data is not migrated to Supabase.
  - **Firebase-to-Supabase RLS:** Supabase RLS will validate Firebase JWTs for cloud data access.
  - **Cleartext HTTP:** Conditionally approved for debug/capstone prototype local Box connections. Release builds must strictly disallow cleartext HTTP.
- **Conflicts Resolution:** Overrode previous plans that deferred Cloud Identity. Firebase Auth is now explicitly in-scope for Phase 8. Box Discovery is required as the primary connection method.

## 5. Architecture Decision Register
- **ADR-01: Kotlin & Jetpack Compose:** Approved. Industry standard for modern Android.
- **ADR-02: Clean Architecture (MVVM):** Approved. Enforced via `:feature`, `:domain`, `:data`, `:core` module boundaries.
- **ADR-03: Dependency Injection (Hilt):** Approved. Native Android standard.
- **ADR-04 / ADR-017: Room Local Source of Truth and Offline-First Architecture:** Approved. Room is the Android application's local source of truth for persisted UI data. All new persisted features must be designed offline-first. Remote responses flow through repositories into Room before reaching the UI.


## 6. System Context and Mermaid Diagrams

### 1. System Context
```mermaid
graph TD
    A[Android App] -->|LAN HTTP| B(NetNest Box API)
    B --> C[(Database)]
    B --> D[DNS Engine]
    A -->|Phase 8 (Firebase Auth)| E[Cloud Identity / Supabase]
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
*Note: The user journey mandates Cloud Authentication before Box Connection.*
```mermaid
graph TD
    A[Launch] --> B{First Time?}
    B -->|Yes| C[Onboarding / Welcome]
    B -->|No| D[Cloud Auth: Firebase]
    C --> D
    D --> E[Dashboard - Empty State]
    E --> F{Connect Box}
    F -->|Automatic Discovery| G[Discovered Box]
    F -->|Manual IP Fallback| H[Entered IP]
    G --> I[GET /health]
    H --> I
    I -->|200 OK| J[GET /auth/me]
    J -->|401 Unauthorized| K{Prompt: Setup or Login?}
    K -->|Setup New Box| L[POST /auth/setup]
    K -->|Login Existing| M[POST /auth/login]
    L -->|200 OK| N[Box Management]
    M -->|200 OK| N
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
- **Dual Authentication Model:**
  1. **Firebase Cloud Identity:** Handles Email/Password and Google Sign-In. Issues JWTs for Cloud App access (Supabase).
  2. **NetNest Box Local Admin:** Separate credentials stored securely on the Box. Issues local session tokens for Box management.
- **Supabase Integration:** Supabase PostgreSQL handles cloud data. Firebase JWTs are verified by Supabase using Row Level Security (RLS) policies. Client bypass of RLS is strictly prohibited. Service-role keys are never exposed.
- **Local Connection Security:** Cleartext HTTP allowed for debug on trusted LAN; release enforces TLS.

## 11. Box Connectivity, Initialization, and Login Flows
- **Failsafe:** Manual IP entry stored in non-secret DataStore.
- Validated via `/health` probe.

## 12. SSOT, Room/DataStore Responsibilities, Cache Lifecycle, and Offline Semantics (ADR-017)
- **Room is the Local Source of Truth:** ViewModels observe Room-backed streams (`Flow<T>`). Remote responses flow through repositories into Room before becoming the UI's persisted data source.
- **Authoritative Remote Owners:** NetNest Cloud (Parent Profile/Identity) and NetNest Box (Devices, Profiles, Policies, Schedules). Room does not replace them as remote owners.
- **Offline-First Resilience:** Previously synchronized data is viewable offline. UI explicitly models Loading, Content, Stale/Offline, and Error states.
- **Optimistic Mutations & Pending Sync:** Supported offline actions write to Room with `PENDING_SYNC` status and reconcile upon connection recovery.
- **App Configuration:** DataStore retains non-secret connection config (`box_base_url`) permanently across host switches.
- **Transient State vs Storage:** Reachability checks (`/health`) are transient in-memory StateFlow, never saved as permanent reachability. DNS activity queries remain in-memory.
- **Admin Logout:** Clears sensitive local Room tables via `clearAllTables()` while preserving non-secret connection settings.


## 13. UI/UX Design-System Summary and Complete Screen/Route Inventory
- **Guidelines:** Material 3 Expressive, NetNest Violet/Coral.
- **Supported Screens (In-Scope for Phase 8):**
  - **Onboarding:** Welcome flow.
  - **Cloud Auth:** Firebase Sign-In / Sign-Up.
  - **Dashboard Shell:** Empty state when no box connected.
  - **Box Connection:** Automatic LAN Discovery screen, Manual IP entry fallback.
  - **Local Box Auth:** Setup new Admin and Login.
  - **Box Management:** Profiles, Devices, Policies, Rules, Schedules, Activity, Settings.
- **Unsupported/Excluded Screens:**
  - Physical Ownership / Hardware PIN Pairing (Deferred to Phase 13).
  - Remote Box management over the internet.

## 14. Screen-to-API-to-ViewModel-to-Test Traceability
| Screen Route | ViewModel | API Dependencies | UI/UX Source | Test Acceptance |
|--------------|-----------|------------------|--------------|-----------------|
| `Route.Launch` | `LaunchViewModel` | Firebase Auth | `USER_FLOWS.md` | Routes to Onboarding/Cloud Auth or Dashboard. |
| `Route.ConnectBox` | `ConnectBoxViewModel` | Box Discovery / `/health` | `SCREEN_SPEC.md` | Discovers Box via mDNS or Manual IP fallback. |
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
- **Sprint 01:** Cloud Auth & App Shell.
  - **Task 1 (Blocking):** Wire missing `:feature:*` → `:domain:*` / `:data:*` Gradle dependencies and run build verification.
  - **Task 2:** Onboarding & Firebase Auth integration (Email/Pass + Google).
  - **Task 3:** Supabase DB setup & Firebase RLS verification.
  - **Task 4:** Dashboard Empty State & Navigation Shell.
- **Sprint 02:** Box Discovery & Local Auth.
  - **Task 1:** Automatic LAN Discovery (mDNS/NSD).
  - **Task 2:** Manual IP fallback.
  - **Task 3:** Setup Admin vs Login flow.
- **Sprint 03:** Box Management (Layer 2 & 3).
  - **Task 1:** Profiles, Policies, Devices.
  - **Task 2:** Schedules, Activity, Settings.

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
- **mDNS Auto-Discovery:** Implemented in Sprint 2 Increment 3 via `backend/deploy/netnest.service` (Avahi daemon broadcasting `_netnest._tcp` on port 8000) and Android `NsdManager` (`NsdBoxDiscoveryRepositoryImpl` in `:data:health`). Manual IP and port entry remains the guaranteed fallback.
- **Uptime metric:** No `uptime` in `/health`. (Excluded from UI)

## 21. Risks, Mitigations, Dependencies, and Owner Decisions
- **Risk:** TLS setup friction on Local Box. **Decision:** Owner approved Cleartext HTTP exclusively for debug/capstone prototype on trusted LAN. Release builds must strictly enforce TLS.
- **Risk:** Device discovery is currently unsupported by backend. **Decision:** Automatic Discovery is the primary required method for Phase 8. A Box-side mDNS change is required. Manual IP is the fallback.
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
- [x] Owner Performs Final Sign-off on Master Plan (Blocking Sprint 01)
- [x] **First Sprint 01 Task (Blocking Product Code):** Wire all missing `:feature:*` → `:domain:*` / `:data:*` dependencies and verify compile-time architecture boundaries via Gradle.

