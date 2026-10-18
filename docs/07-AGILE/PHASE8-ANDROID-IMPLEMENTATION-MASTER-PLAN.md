# NetNest Phase 8 — Comprehensive Production Roadmap & Engineering Master Plan

**Document ID:** AGILE-PLAN-008  
**Version:** 5.2 (Reconciled Parents-First 5-Tab Architecture Baseline)  
**Date:** 2026-10-17  
**Status:** ACTIVE IMPLEMENTATION BASELINE (PARENTS-FIRST REDESIGN IN PROGRESS)  
**Authority:** Governed by `docs/00-START-HERE/DECISIONS.md`, ADR-001 through ADR-018, `docs/01-REQUIREMENTS/SRS.md` (v2.0), `docs/02-ARCHITECTURE/ANDROID_SCREEN_INVENTORY_AND_UX_PLAN.md` (v3.0), `docs/04-DESIGN/PARENTS_FIRST_REDESIGN_PLAN.md`, `SPEC.md`, `openapi.yaml`, `SECURITY.md`, `TESTING.md`, `DNS.md`, and Material 3 Expressive Guidelines.

---

## 1. Executive Status & Evidence-Based Assessment

### 1.1 Verified Baseline
The project baseline has completed core foundation phases across all subsystems:
- **Appliance Linux & Networking:** Debian Linux appliance on LAN (`192.168.0.171`), NTP synchronized, Avahi mDNS publishing `_netnest._tcp` on port 8000.
- **DNS Filtering Foundation:** AdGuard Home operational on ports 53 and 80, upstream Quad9 DoH, router DHCP distributing NetNest DNS.
- **Backend Services:** FastAPI backend with JWT authentication, SQLite migrations, deterministic policy evaluator, schedule evaluator with cross-midnight support, background AdGuard activity sync (30s timer), and 94/94 passing Pytest tests.
- **Android Architecture:** 29 modular Clean Architecture components (`:core`, `:data`, `:domain`, `:feature`, `:app`), offline-first Room local Single Source of Truth (ADR-017), Android Keystore encrypted token storage, Firebase cloud parent authentication, Supabase profile persistence, and 100% passing Gradle unit tests (`testDebugUnitTest`).

### 1.2 Target Milestones for Commercial Production Completion
To achieve full scenario-based functional completion according to the upgraded SRS (v2.0), the following specific increments are actively executed:
1. **Authoritative Global DNS Filtering Control (FR-FLT-01):**
   - Backend endpoint `PUT /api/v1/system/filtering` and `GET /api/v1/system/filtering` calling AdGuard Home `POST /control/protection`.
   - Android data layer and Room sync tracking live appliance filtering state.
   - Authoritative, accessible ON/OFF switches on **both** the Dashboard Box card and the dedicated Box Profile screen, with live bidirectional synchronization.
2. **Dedicated NetNest Box Profile Management Screen (FR-BOX-07):**
   - Distinct management route (`BoxProfileRoute`) and Composable (`BoxProfileScreen.kt`).
   - Hardware identity (Box title, IP, port, API version, system health status).
   - Authenticated passcode change dialog invoking `PUT /api/v1/auth/password`.
   - Disconnect connection flow (non-destructive session end).
   - Remove/Unpair Box flow (destructive confirmation, token wipe, URL reset, Room table sanitization).
3. **Parents-First 5-Tab Navigation & Three-Layer Priority Redesign (ADR-018):**
   - Five Bottom Navigation Tabs: Home | Family | Policies | Schedules | More.
   - Family Tab combining Children profiles and LAN Devices with segmented switcher.
   - Policies and Schedules directly accessible as primary protection tabs.
   - Activity feed demoted to secondary destination with real scoped backend deletion (`DELETE /api/v1/activity`).
   - Governed by **`docs/02-ARCHITECTURE/ANDROID_SCREEN_INVENTORY_AND_UX_PLAN.md`** (v3.0) and **`docs/04-DESIGN/PARENTS_FIRST_REDESIGN_PLAN.md`**.

---

## 2. Screen & Destination Inventory (Reconciled)

| Destination / Screen | Route / Module | Primary UI Elements & Responsibilities | Implemented State | Verification Status |
| :--- | :--- | :--- | :---: | :--- |
| **Startup / App Launch** | `MainActivity.kt` (`:app`) | Session restoration, cold-start router dispatcher, splash | Code Complete | Verified in `StartupRoutingTest` |
| **Onboarding** | `OnboardingRoute` (`:feature:auth`) | 3-page horizontal carousel, dot indicator, flat surfaces | Code Complete | Verified on physical device |
| **Cloud Parent Auth** | `AuthRoute` (`:feature:auth`) | Email/password login, registration, Google Credential Manager | Code Complete | Verified on physical device |
| **Email Verification** | `AuthRoute` (`:feature:auth`) | Verification gate, resend action, reload status | Code Complete | Verified on physical device |
| **Profile Setup** | `ProfileSetupRoute` (`:feature:auth`)| Full name input, family role selector, avatar compression | Code Complete | Verified on physical device |
| **Connect Box** | `ConnectBoxRoute` (`:feature:setup`) | Hero graphic, mDNS discovery, manual IP entry, local admin auth sheet | Code Complete | Verified in unit tests |
| **Tab 1: Home** | `DashboardRoute` (`:feature:dashboard`)| Hero Box card (Global Filtering switch), Layer 3 Schedule status, telemetry grid | Code Complete | Verified in unit tests |
| **Tab 2: Family** | `DashboardRoute` (injected slots) | Segmented switcher: Children (`ProfilesScreen`) and Devices (`DevicesScreen`) | Code Complete | Verified in unit tests |
| **Tab 3: Policies** | `DashboardRoute` (`:feature:policies`)| Safety Shields (SafeSearch, YouTube Restr.), Content Categories, Custom Domains | Code Complete | Verified in unit tests |
| **Tab 4: Schedules**| `DashboardRoute` (`:feature:schedules`)| Bedtime & study hours presets, day chips, M3 TimePicker, pause/resume | Code Complete | Verified in unit tests |
| **Tab 5: More** | `DashboardRoute` (`:feature:dashboard`)| 2-column feature grid (Box Profile, Diagnostics, Router Guide, Help), Settings | Code Complete | Verified in unit tests |
| **Activity Feed** | `ActivityRoute` (`:feature:activity`)| In-memory DNS query feed, Allow/Block badges, device filter, Clear Activity | Code Complete | Verified in unit tests |
| **Box Profile Screen** | `BoxProfileRoute` (`:feature:settings`)| Box identity, health, Global Filtering Switch, Passcode, Disconnect, Unpair | Code Complete | Verified in unit tests |
| **Diagnostics Screen** | `DiagnosticsRoute` (`:feature:settings`)| Subsystem health cards (API, Database, DNS, Sync) | Code Complete | Verified in unit tests |
| **Router DNS Guide** | `RouterDnsGuideRoute` (`:feature:settings`)| Step-by-step router configuration instructions with Box IP copy | Code Complete | Verified in unit tests |
| **Help & User Guide** | `UserGuideRoute` (`:feature:settings`)| 3-layer protection explanation, DNS bypass prevention guide | In Progress | Planned in Phase 7 |

---

## 3. Prioritized Engineering Roadmap Workstreams

```mermaid
graph TD
    WS1["Workstream 1: Global DNS Filtering Backend & AdGuard Integration"] --> WS2["Workstream 2: Android Data Layer & Room State Sync"]
    WS2 --> WS3["Workstream 3: Dashboard Box Card Global Filtering Control"]
    WS3 --> WS4["Workstream 4: Dedicated NetNest Box Profile Management Screen"]
    WS4 --> WS5["Workstream 5: Passcode Change, Disconnect & Unpair Security Flows"]
    WS5 --> WS6["Workstream 6: Three-Layer End-to-End Verification & UI/UX Polish"]
```

### Workstream 1: Global DNS Filtering Backend & AdGuard Integration (FR-FLT-01)
- **Scope:**
  - Add `set_protection(enabled: bool) -> bool` to `AdGuardClient` hitting `POST /control/protection`.
  - Add `filtering_enabled: bool` to `HealthResponse` schema and `check_health()` in `health_service.py`.
  - Implement `/api/v1/system/filtering` endpoints (`GET` to check filtering status, `PUT` to toggle filtering).
  - Update `openapi.yaml` with the new schema and endpoints.
  - Write Pytest unit and integration tests covering enable, disable, and error conditions.

### Workstream 2: Android Data Layer & Room State Sync
- **Scope:**
  - Add `isFilteringEnabled: Boolean` to health/system domain models.
  - Add `setGlobalFiltering(enabled: Boolean): Result<Boolean>` and `getGlobalFiltering(): Flow<Result<Boolean>>` to domain repositories.
  - Update Retrofit services and DTOs to consume `/api/v1/system/filtering`.
  - Implement Room persistence / caching for persistent filtering status while maintaining reactive observation.

### Workstream 3: Dashboard Box Card Global Filtering Control
- **Scope:**
  - Enhance `DashboardScreen.kt` Connected Box card with an accessible, parent-friendly ON/OFF switch (`Switch`).
  - Wire switch state to `DashboardViewModel` with optimistic state update, loading indicator during network mutation, and rollback on network failure.
  - Display clear status badges ("Filtering Active" vs "Filtering Paused").
  - Guarantee that switching filtering OFF keeps the Box connected and does not disconnect or unpair.

### Workstream 4: Dedicated NetNest Box Profile Management Screen
- **Scope:**
  - Create `BoxProfileRoute` and `BoxProfileScreen.kt` in `:feature:settings` (or `:feature:setup`).
  - Display Box identity, IP address, port, API version, and health status indicators.
  - Integrate the identical authoritative Global Filtering ON/OFF switch with two-way synchronization.
  - Wire navigation in `MainActivity.kt` and `DashboardScreen.kt` (tapping Box card or Manage Box navigates to `BoxProfileRoute`).

### Workstream 5: Passcode Change, Disconnect & Unpair Security Flows
- **Scope:**
  - Implement "Change Box Passcode" dialog/sheet validating inputs, calling `PUT /api/v1/auth/password`, updating `EncryptedTokenDataStore`, and showing localized success feedback.
  - Implement "Disconnect Connection" flow resetting active connection session.
  - Implement "Remove / Unpair Box" flow with destructive confirmation dialog, clearing Keystore token, clearing DataStore URL, and executing `NetNestDatabase.clearAllTables()`.

### Workstream 6: Three-Layer End-to-End Verification & UI/UX Polish (*Status: AWAITING_USER_APPROVAL*)
- **Authority:** `docs/02-ARCHITECTURE/ANDROID_SCREEN_INVENTORY_AND_UX_PLAN.md` (v2.1 — Validated Baseline)
- **Scope & Three-Layer Priority:**
  - **Layer 1: DNS-Based Filtering (WHAT):** Authoritative Global DNS Filtering Switch (`FR-FLT-01`) + Status badge ("Filtering Active" / "Filtering Paused") on Home tab Box hero card, with secondary control on Box Profile screen. Distinctly separated from per-device protection and box connectivity.
  - **Layer 2: Policy-Based Filtering (WHO & WHAT):** Assigned Policy display and policy selection dropdown on Children tab (`ProfilesScreen`), per-device Protection Switch (`Device.enabled` - FR-DEV-03) and child profile assignment on Devices tab (`DevicesScreen`), and deep category/custom domain rule management on Content Policies screen (`PoliciesRoute` via More tab).
  - **Layer 3: Schedule-Based Filtering (WHEN):** Live schedule status banner on Home tab (validated against `schedule_evaluator.py`: active window vs upcoming countdown vs continuous 24/7 protection), and dedicated Bedtime & Schedules screen (`SchedulesRoute` via More tab) managing recurring windows, day chips, M3 TimePickers, and cross-midnight tags.
  - **Supporting Subsystems (Demoted behind Core Layers):** NetNest Box hardware profile, Router DNS setup guide, Subsystem health diagnostics, and In-App Parent User Guide accessible via structured sections in the More tab.
  - **Quality Gates:** Material 3 Expressive flat surfaces ($0\text{dp}$ elevation), generous shape tokens ($24\text{dp}$–$28\text{dp}$), centered secondary app bar with NO subtitle, 100% bilingual parity (`values` and `values-bn`), and WCAG 2.1 AA touch targets ($\ge 48\text{dp}$).
- **Hold Condition:** Implementation will commence only after explicit user review and approval of the UI/UX architecture and screen execution plan.

---

## 4. Reconciled Requirements Traceability Matrix (RTM)

| Requirement ID | Requirement Title | Source SRS ID | Primary Module | Implementation Status | Automated Test Coverage |
| :--- | :--- | :--- | :--- | :---: | :---: |
| **FR-FLT-01** | Global DNS Filtering Toggle | `SRS.md` §3.1 | `:feature:dashboard`, Backend | **In Progress** | Target: 100% |
| **FR-BOX-01** | mDNS Box Discovery | `SRS.md` §3.1 | `:domain:health`, `:feature:setup` | **ACCEPTED** | Verified (Unit + Hardware) |
| **FR-BOX-02** | Manual IP Connection | `SRS.md` §3.1 | `:feature:setup`, `:core:network` | **VERIFIED** | Verified (Unit Tests) |
| **FR-BOX-07** | Box Profile Management | `SRS.md` §3.1 | `:feature:settings`, `:app` | **In Progress** | Target: 100% |
| **FR-DEV-01** | LAN Devices Inventory | `SRS.md` §3.2 | `:feature:devices`, `:data:device` | **VERIFIED** | Verified (Unit Tests) |
| **FR-DEV-02** | Custom Device Naming | `SRS.md` §3.2 | `:feature:devices`, `:data:device` | **VERIFIED** | Verified (Unit Tests) |
| **FR-DEV-03** | Device Protection Toggle | `SRS.md` §3.2 | `:feature:devices`, Backend | **VERIFIED** | Verified (Unit Tests) |
| **FR-DEV-04** | Device Profile Assignment | `SRS.md` §3.2 | `:feature:devices`, Backend | **VERIFIED** | Verified (Unit Tests) |
| **FR-PRO-01** | Child Profiles List | `SRS.md` §3.3 | `:feature:profiles`, Room | **VERIFIED** | Verified (Unit Tests) |
| **FR-PRO-02** | Profile Create & Edit | `SRS.md` §3.3 | `:feature:profiles`, Backend | **VERIFIED** | Verified (Unit Tests) |
| **FR-PRO-03** | Profile Deletion & Cascade| `SRS.md` §3.3 | `:feature:profiles`, SQLite | **VERIFIED** | Verified (Unit Tests) |
| **FR-POL-01** | Policies Overview | `SRS.md` §3.4 | `:feature:policies`, Room | **VERIFIED** | Verified (Unit Tests) |
| **FR-POL-02** | Category Block Rules | `SRS.md` §3.4 | `:feature:policies`, AdGuard | **VERIFIED** | Verified (Unit Tests) |
| **FR-POL-03** | Custom Domain Rules | `SRS.md` §3.4 | `:feature:policies`, AdGuard | **VERIFIED** | Verified (Unit Tests) |
| **FR-SCH-01** | Weekly Schedules List | `SRS.md` §3.5 | `:feature:schedules`, Room | **VERIFIED** | Verified (Unit Tests) |
| **FR-SCH-02** | Bedtime Window Creation | `SRS.md` §3.5 | `:feature:schedules`, Evaluator | **VERIFIED** | Verified (Unit Tests) |
| **FR-SCH-03** | Cross-Midnight Handling | `SRS.md` §3.5 | Backend, `:feature:schedules` | **VERIFIED** | Verified (Unit Tests) |
| **FR-ACT-01** | DNS Query Activity Feed | `SRS.md` §3.6 | `:feature:activity`, In-memory | **VERIFIED** | Verified (Unit Tests) |
| **FR-ACT-02** | Aggregated Query Summary | `SRS.md` §3.6 | `:feature:dashboard`, Backend | **VERIFIED** | Verified (Unit Tests) |
| **FR-SYS-01** | Subsystem Health Status | `SRS.md` §3.6 | `:feature:settings`, Backend | **VERIFIED** | Verified (Unit Tests) |
| **FR-AUTH-01**| Welcome Onboarding | `SRS.md` §1 | `:feature:auth` | **ACCEPTED** | Verified on Physical Device |
| **FR-AUTH-02**| Cloud Parent Authentication| `SRS.md` §1 | `:feature:auth`, Firebase | **ACCEPTED** | Verified on Physical Device |
| **FR-AUTH-03**| Email Verification Gate | `SRS.md` §1 | `:domain:auth`, `:app` | **ACCEPTED** | Verified on Physical Device |
| **FR-AUTH-04**| Profile Setup & Role | `SRS.md` §1 | `:feature:auth`, Supabase | **ACCEPTED** | Verified on Physical Device |
| **FR-AUTH-05**| Supabase Cloud Sync & RLS | ADR-015 | `:data:auth`, PostgREST | **ACCEPTED** | Verified on Physical Device |
| **FR-AUTH-06**| 5-Tab Navigation Shell | `SRS.md` §1 | `:feature:dashboard` | **ACCEPTED** | Verified on Physical Device |
| **NFR-REL-01** | Local-First Resilience | `SRS.md` §4 | NetNest Box Local Control | **VERIFIED** | Architecture Verified |
| **NFR-REL-02** | Room Local SSOT | ADR-017 | `:core:database`, Room DAOs | **VERIFIED** | Automated Test Verified |
| **NFR-SEC-01** | Keystore Token Storage | ADR-009 | `:core:security`, MasterKey | **VERIFIED** | Automated Test Verified |
| **NFR-SEC-02** | Password Hashing (Bcrypt) | `SECURITY.md` | Backend `core/security.py` | **VERIFIED** | Automated Test Verified |
| **NFR-SEC-03** | RFC 1918 Private LAN | `SECURITY.md` | `BoxUrlValidator.kt` | **VERIFIED** | Automated Test Verified |
| **NFR-SEC-04** | Admin Logout Data Wipe | ADR-017 | `clearAllTables()` | **VERIFIED** | Automated Test Verified |
| **NFR-PERF-01**| Low-Latency DNS Budget | `SRS.md` §4 | AdGuard Home Engine | **VERIFIED** | Verified on Physical Hardware |
| **NFR-PERF-02**| Deterministic Timeouts | `SRS.md` §4 | `:core:network` OkHttp | **VERIFIED** | Automated Test Verified |
| **NFR-UX-01** | Material 3 Expressive | Design Guide | Flat surfaces, 48dp targets | **VERIFIED** | Lint & Review Verified |
| **NFR-A11Y-01**| WCAG 2.1 AA Accessibility | `ACCESSIBILITY` | Content descriptions, contrast | **VERIFIED** | Review Verified |
| **NFR-I18N-01**| Bilingual Localization | `SPEC.md` | `values` & `values-bn` parity | **VERIFIED** | 100% Resource Parity |
| **NFR-ARCH-01**| Inward Clean Architecture | `ANDROID.md` | 29-Module Dependency Graph | **VERIFIED** | Gradle Enforced |
