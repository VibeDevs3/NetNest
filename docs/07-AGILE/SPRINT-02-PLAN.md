# NetNest — Sprint 02 Implementation Plan: Box Connectivity, Local Auth & Device Management

**Sprint:** 02  
**Document Version:** 2.0 (Reconciled with ADR-015, Master Plan & Current Implementation)  
**Date:** 2026-10-15  
**Author:** Senior Software Architect & Agile Lead  
**Status:** Planned — Pending Owner Review & Approval  
**Authority:** Governed by `docs/00-START-HERE/DECISIONS.md` and `docs/07-AGILE/PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md`  

---

## 1. Sprint Objective & Deliverables

### Objective
Establish the live local communication link between the NetNest Android application and the local NetNest Box appliance. **Sprint 02 prioritizes reliable Box connection and local Box Admin authentication first.** Full Child Profiles, Policies, Schedules, and DNS Activity log functionality remain outside this increment and are deferred to Sprint 03.

Allow the parent to connect to the Box via LAN using **Manual IP entry (primary reliable fallback) alongside Automatic mDNS Discovery**, authenticate as the Local Box Admin (`POST /api/v1/auth/setup` or `POST /api/v1/auth/login`), store local session tokens securely with host scoping, transition the Dashboard from Unconnected to Connected state, refactor the application to support screen-specific Top Bars, and deliver the Devices management vertical slice (`GET /devices`, `PUT /devices/{id}`).

### Key Deliverables
1. **Dynamic Network Layer (`:core:network`):** Dynamic host resolution replacing the hardcoded `192.168.0.171` IP with DataStore-backed runtime Base URL configuration, strict host scheme/format validation, and token host-scoping security in `AuthInterceptor`.
2. **Screen-Specific Top Bar Architecture (`:feature:dashboard`, `:core:ui`):** Decoupled Top Bar architecture replacing the static Scaffold header with dedicated, screen-specific Top Bars for `Children`, `Devices`, `Activity`, and `More`, preserving the rich profile-oriented header for `Home`.
3. **Connect Box Secondary Flow (`:feature:setup` / `:feature:dashboard`):** Standalone route without bottom navigation bar, featuring Manual IP entry as primary fallback, health probe verification (`GET /health`), and mDNS network discovery.
4. **Local Box Admin Authentication (`:domain:auth`, `:data:auth`, `:feature:setup`):** Domain and data integration for `/auth/setup` (first-time admin creation) and `/auth/login` (returning admin login), with session validation via `GET /auth/me`. Correctly disambiguates 401 Unauthorized (invalid/missing credentials) from uninitialized Box state.
5. **Connected Dashboard Transition (`:feature:dashboard`):** Real-time observation of Box connection state and health metrics, switching the UI from unconnected placeholders to live appliance status.
6. **Devices Management Screen (`:feature:devices`):** List LAN devices, view online/protection status, rename devices, and toggle device protection.

---

## 2. Scope, Dependencies & Exclusions

### In-Scope
- **Sprint 2 Priority:** Reliable Box connection and local Box Admin authentication first.
- Dynamic Base URL switching, LAN reachability validation, and strict endpoint scheme/host validation (local LAN IPv4/hostnames only; forbidding cloud/public targets for local endpoints).
- Token host-scoping in `AuthInterceptor`: tokens are tied to the configured Box host and never leaked to foreign hosts.
- Top Bar architectural refactoring (screen-specific headers for all tabs).
- Full-screen `ConnectBoxRoute` with Back arrow, title, and action, supporting Manual IP fallback and mDNS discovery.
- Disambiguation of Setup Admin (`POST /auth/setup`), Login (`POST /auth/login`), and Session Validation (`GET /auth/me`).
- Local token storage in `EncryptedTokenDataStore`.
- Connected Dashboard state rendering real Box status.
- Devices List, Device detail/rename dialog, enable/disable toggle.
- Unit and MockWebServer integration tests for all increments.

### Non-Goals & Exclusions (Deferred to Sprint 03 / Phase 13)
- Full Child Profile creation and Policy domain rules (Deferred to Sprint 03; foundation models prepared).
- Schedules and DNS Activity log viewing (Sprint 03).
- Remote management over WAN (Phase 13).
- Hardware PIN physical pairing (Phase 13).
- Uptime metric display (Excluded by design; backend does not supply uptime in `/health`).

### Prerequisites & Dependencies
- Sprint 01 complete (Firebase Auth, Supabase Profile Sync, Bottom Navigation Shell verified).
- NetNest Box API reachable on LAN (VirtualBox Debian 13 VM or physical SBC on port 8000).

---

## 3. Screen-by-Screen Incremental Implementation Breakdown

To ensure agile predictability, clean review checkpoints, and verifiable testing, Sprint 02 is broken down into 6 self-contained increments.

---

### Increment 1: Dynamic Box Host & Network Layer (`:core:network`, `:domain:auth`, `:data:auth`)
- **Problem:** `NetworkModule.kt` currently has hardcoded `.baseUrl("http://192.168.0.171:8000/api/v1/")`. If the Box IP changes or during initial setup, requests cannot reach the correct host. Furthermore, `AuthInterceptor` attaches the bearer token without validating whether the request is destined for the configured Box host, creating a token leakage risk across host switches.
- **Tasks:**
  1. Add `boxBaseUrl: Flow<String?>` and `setBoxBaseUrl(url: String): Result<Unit>` to `AppSettingsRepository` and `DataStoreAppSettingsRepository`.
  2. Implement strict endpoint validation and normalization:
     - Supported schemes: `http` (local LAN/debug) and `https`.
     - Permitted hosts: RFC 1918 private IPv4 (`192.168.0.0/16`, `10.0.0.0/8`, `172.16.0.0/12`), loopback (`127.0.0.1`, `localhost`), and local network hostnames (e.g. `*.local`).
     - Disallowed: public internet IPs, cloud domains, and non-http(s) schemes.
     - Normalized path suffix: automatically ensure `/api/v1/` trailing format.
  3. Implement `DynamicHostInterceptor` in `:core:network` that intercepts outgoing Box API requests and dynamically swaps the scheme, host, and port based on the active `boxBaseUrl`.
  4. Enforce Token Host-Scoping in `AuthInterceptor`: only attach `Authorization: Bearer <token>` if `request.url.host` matches the configured Box host. If the user changes the Box host, existing tokens are not sent to the new host unless re-authenticated.
  5. Support cleartext HTTP on local subnets (`192.168.x.x`, `10.x.x.x`, `172.16.x.x`) per `network_security_config.xml`.
- **Acceptance Criteria:**
  - *Scenario 1 (Dynamic Host Switching):* Given a configured `boxBaseUrl` of `http://192.168.1.100:8000/api/v1/`, When any Retrofit Box API call is dispatched, Then `DynamicHostInterceptor` redirects the request to `192.168.1.100` on port `8000`.
  - *Scenario 2 (Invalid Host Rejection):* Given an external/public URL like `http://example.com/api/v1/` or invalid scheme `ftp://192.168.1.10`, When `setBoxBaseUrl` is called, Then it returns a failure `Result` and does not save the URL.
  - *Scenario 3 (Token Host Isolation):* Given a saved token for Box host `192.168.0.171`, When a request is dispatched to `192.168.1.100` (or any other host), Then `AuthInterceptor` does NOT attach the bearer token.
- **Verification:** Unit tests with MockWebServer testing URL rewriting, host validation, and token isolation.

---

### Increment 2: Screen-Specific Top Bar Refactoring (`:feature:dashboard`, `:core:ui`)
- **Problem:** `DashboardScreen.kt` currently renders a single static `TopAppBar` at the root Scaffold. All tabs share this identical header, violating the UX requirement for screen-specific Top Bars and profile-oriented Home headers.
- **Tasks:**
  1. Refactor `DashboardScreen.kt` Scaffold: remove the rigid global `TopAppBar`.
  2. Implement screen-specific Top Bars:
     - **Home:** Profile-oriented header (User Avatar, "Hello, [Name]", Cloud sync pill, Box connection card).
     - **Children:** `NetNestTopAppBar` with title "Children & Profiles", subtitle "Manage family members", optional action: "Add Child".
     - **Devices:** `NetNestTopAppBar` with title "Devices", subtitle "Network inventory", action: "Refresh".
     - **Activity:** `NetNestTopAppBar` with title "Activity", subtitle "DNS logs", action: "Filters".
     - **More:** `NetNestTopAppBar` with title "Settings & More", subtitle "App and appliance configuration".
  3. Ensure the Bottom Navigation Bar remains visible across all 5 primary tabs.
- **Acceptance Criteria:**
  - *Scenario 1 (Header per Tab):* Given the user is on the Dashboard, When selecting between Home, Children, Devices, Activity, and More, Then each tab renders its distinct title, subtitle, and appropriate actions.
  - *Scenario 2 (Home Profile Display):* Given a signed-in parent with name and avatar, When on the Home tab, Then the profile-oriented header displays the user's avatar, localized greeting, and cloud sync indicator.
- **Verification:** Unit and UI composable tests verifying top bar state switching on tab selection.

---

### Increment 2.1: Profile Role & Parent-Friendly Home Header (`:feature:auth`, `:domain:auth`, `:data:auth`, `:feature:dashboard`, `:core:ui`)
- **Problem:**
  1. Complete Your Profile lacked a relationship/role selector, preventing parents/guardians from establishing their family role.
  2. The Home Top Bar displayed generic placeholder greetings ("Welcome back") and an unnecessary "Cloud Account Active" pill, instead of parent-focused identification with the user's role displayed directly beneath their name.
  3. Avatar image loading on Home Top Bar relied on initials badges even when profile avatars were uploaded.
- **Tasks:**
  1. Add domain model `FamilyRole` (`FATHER`, `MOTHER`, `GUARDIAN`, `BROTHER`, `SISTER`, `OTHER`) with storage keys and localized string mapping.
  2. Add `role` column to Supabase `public.profiles` via database migration `20261015000000_profile_role.sql` with RLS preservation.
  3. Update `UserProfile`, `SupabaseProfileDto`, `UserProfileRepositoryImpl`, and `SyncUserProfileUseCase` with role support.
  4. Add required `Relationship to the family` Material 3 `ExposedDropdownMenuBox` to `ProfileSetupScreen.kt` with placeholder "Select your role" and required-field validation.
  5. Restore role in `ProfileSetupViewModel` from existing profile prefetch and `SavedStateHandle`.
  6. Refactor `HomeTopAppBar.kt`:
     - Load avatar with Coil `SubcomposeAsyncImage` and smooth circular clipping, with gradient initials badge fallback.
     - Display user name prominently (`titleLarge`, `FontWeight.Bold`).
     - Display localized family role directly underneath the name (`bodyMedium`, `onSurfaceVariant`). Omit line gracefully if role is null.
     - Remove "Welcome back" greeting.
     - Remove "Cloud Account Active" pill entirely (`actions = {}`).
- **Acceptance Criteria:**
  - *Scenario 1 (Role Selection Required):* Given the user is on Profile Setup, When attempting to complete setup without selecting a relationship, Then validation blocks submission with "Please select your relationship to the family".
  - *Scenario 2 (Role Persistence & Sync):* Given a selected role (e.g. Father), When profile setup completes, Then the role is persisted in Supabase `public.profiles` and restored on subsequent logins/reloads.
  - *Scenario 3 (Home Top Bar Hierarchy):* Given a signed-in user with display name and role, When viewing the Home tab, Then the top bar displays their profile photo (or initials), bold name, and localized role underneath, with zero extraneous greeting or status pills.
- **Verification:** Unit tests in `ProfileSetupViewModelTest`, `DashboardViewModelTest`, and `UserProfileRepositoryImplTest`. Full debug build `assembleDebug` passing.

---

#### Increment 3: Connect Box UX Redesign, mDNS Auto-Discovery & Devices Screen (`:feature:setup`, `:domain:health`, `:data:health`, `:feature:devices`, `:core:ui`, `:app`)
- **Problem:** Tapping "Connect Box" required a friendly, approachable secondary screen tailored for Bangladeshi parents, automatic mDNS box discovery with manual fallback, strict secondary top bar compliance (no subtitles), card-free empty states across the application, and the ADR-017 Room SSOT Devices screen.
- **Offline-First Architecture Specification (ADR-017):**
  - **Authoritative Data Owner:** App-owned for connection configuration (`boxBaseUrl`); Box-owned for instantaneous reachability (`GET /api/v1/health`); Box-owned for discovered devices (`GET /api/v1/devices`), with Room as local single source of truth (`DeviceDao` / `DeviceEntity`).
  - **Local Storage:** `boxBaseUrl` stored in DataStore (`AppSettingsRepository`). Reachability check (`/health`) is **transient in-memory StateFlow**; it is never written to Room as proof of permanent reachability. Devices are stored in Room (`devices` table) and observed reactively via `Flow<List<Device>>`.
  - **Data Flow & UI Observation:** UI observes `AppSettingsRepository.boxBaseUrl`, `DeviceRepository.observeDevices()`, and `ConnectBoxViewModel.uiState`.
  - **Offline / Failure Behavior:** If network is unreachable or Box fails to respond, UI displays explicit card-free empty states (`NetNestEmptyState`) or connection error states. Previous saved Box URL is retained unless explicitly disconnected.
- **Tasks:**
  1. Linux SBC mDNS Service: Created `backend/deploy/netnest.service` publishing `_netnest._tcp` on port 8000 with TXT records (`name=NetNest Box`, `version=1.0.0`, `api=/api/v1`).
  2. Android mDNS Discovery Engine: Implemented `DiscoveredBox`, `BoxDiscoveryRepository`, and `DiscoverBoxesUseCase` in `:domain:health`. Implemented `NsdBoxDiscoveryRepositoryImpl` in `:data:health` using Android `NsdManager` with `WifiManager.MulticastLock`, candidate deduplication, 12s scan timeout, and `/api/v1/health` probe validation. Added multicast permissions in `AndroidManifest.xml`.
  3. Secondary Top Bar Enforcement & Card-Free Empty States: Refactored `NetNestSecondaryTopAppBar` in `:core:ui` to strictly enforce: centered title, back navigation arrow on left, optional action on right, and **NO subtitle beneath the title**. Built reusable `NetNestEmptyState` component with vector illustrations (`ic_empty_box.xml`, `ic_empty_devices.xml`, `ic_empty_children.xml`, `ic_empty_activity.xml`).
  4. Redesigned Connect Box Screen: Redesigned `ConnectBoxScreen.kt` in `:feature:setup` for Bangladeshi parents with approachable tone and plain language. Features active connection banner with disconnect button, mDNS auto-discovery with discovered box list and one-tap connection, and manual IP/port entry fallback with `/health` validation chip breakdown. Full English and Bengali (`values-bn/strings.xml`) localization.
  5. Devices Screen Implementation: Built `DevicesScreen` in `:feature:devices` observing Room `DeviceDao`/`DeviceRepository.observeDevices()` Flow per ADR-017 SSOT. Renders card-free empty state when unconnected (`ic_empty_box`), card-free empty state when connected with no devices (`ic_empty_devices`), and populated list of devices with online status indicators, IP/MAC details, assigned profile name, and protected/paused badges. Tested in `DevicesViewModelTest`.
  6. Dashboard Integration & Empty States: Updated `DashboardScreen.kt` with `devicesTabContent` slot injected from `:app`'s `MainActivity.kt` (preserving `:feature:*` module isolation). Replaced card-wrapped placeholders in Children and Activity tabs with `NetNestEmptyState`. Added full Bengali localization in `:feature:dashboard` and `:app`.
- **Acceptance Criteria:**
  - *Scenario 1 (Secondary Top Bar Title):* Given any secondary screen (e.g., Connect Box), When displayed, Then it renders a back arrow on the left, a centered title, and strictly NO subtitle beneath the title.
  - *Scenario 2 (mDNS Auto-Discovery):* Given a NetNest Box on the local network broadcasting Avahi mDNS, When entering Connect Box screen, Then it is detected within 12 seconds and displayed in the discovered boxes list.
  - *Scenario 3 (Manual IP Fallback):* Given a manual IP entry (e.g. `192.168.0.171:8000`), When testing connection, Then `/api/v1/health` is probed and status chips confirm API, Database, and DNS engine health.
  - *Scenario 4 (Connected Box Banner & Disconnect):* Given an active Box connection, When viewing Connect Box screen, Then an active connection banner appears with a working "Disconnect Box" button.
  - *Scenario 5 (Devices Screen Room Observation):* Given the Devices tab on Dashboard, When Box is connected, Then devices are observed from Room Flow, displaying online status, IP/MAC, profile name, and protection badges. If unconnected or empty, card-free empty states (`ic_empty_box` / `ic_empty_devices`) are displayed.
  - *Scenario 6 (Card-Free Empty States in Children/Activity):* Given unconnected state on Children or Activity tabs, When viewed, Then they display card-free `NetNestEmptyState` with vector illustrations directly on the surface.
- **Verification:** 100% automated unit tests passing across `:domain:health`, `:data:health`, `:feature:setup`, `:feature:devices`, `:feature:dashboard`, and `:app`. Full production debug build `assembleDebug` passing with Exit Code 0. Pending owner physical-device acceptance.

---

### Increment 4: Local Box Admin Authentication (`:domain:auth`, `:data:auth`, `:feature:setup`)
- **Problem:** Once the Box IP is reachable, the app must authenticate as Local Admin (`/auth/setup` if new box, `/auth/login` if existing).
- **Offline-First Architecture Specification (ADR-017):**
  - **Authoritative Data Owner:** NetNest Box is authoritative for local Admin credentials and session issuance.
  - **Local Storage:** Host-scoped JWT stored in `EncryptedTokenDataStore`. Never persisted as permanent proof of active authorization; validated on app launch or session restoration.
  - **401 Unauthorized from `GET /auth/me`:** Indicates missing, expired, or invalid credentials. It does **NOT** indicate that the Box is uninitialized.
  - **Uninitialized Box:** Calling `POST /api/v1/auth/setup` with password returns `200 OK` and issues initial JWT.
  - **Initialized Box:** Calling `POST /api/v1/auth/setup` returns `400 Bad Request` ("Admin account already exists"). The app prompts for `POST /api/v1/auth/login`.
- **Tasks:**
  1. Extend `AuthApi` with `setup(adminCreate: AdminCreate)` and `getMe()`.
  2. Implement `AuthRepository.setup(password: String)` and `AuthRepository.checkSession()`.
  3. Implement connection/auth verification flow in `ConnectBoxScreen`:
     - Step 1: Probe `GET /health` to confirm engine reachability.
     - Step 2: Probe `GET /auth/me` with cached token (if present).
     - Step 3: Present Setup vs Login forms based on response.
  4. Save issued JWT in `EncryptedTokenDataStore` scoped to the current Box host.
- **Acceptance Criteria:**
  - *Scenario 1 (First-time Setup):* Given an uninitialized Box, When the parent enters a strong admin password, Then `POST /auth/setup` succeeds, the JWT is stored, and the app transitions to Connected.
  - *Scenario 2 (Existing Admin Login):* Given an initialized Box, When the parent enters the correct password, Then `POST /auth/login` returns a JWT and session is established.
  - *Scenario 3 (401 Disambiguation):* Given a Box that already has an admin, When `/auth/me` returns 401, Then the app prompts for login rather than assuming the box is uninitialized.
- **Verification:** Unit tests in `AuthRepositoryImplTest` for setup, login, 400 Admin Exists, and 401 Unauthorized handling.

---

### Increment 5: Connected Dashboard State (`:feature:dashboard`)
- **Problem:** Once connected and authenticated, `DashboardScreen` must reflect the connected state rather than showing the "Connect NetNest Box" hero card and unconnected placeholders.
- **Offline-First Architecture Specification (ADR-017):**
  - **Authoritative Data Owner:** NetNest Box (`/health` and status).
  - **Local Storage:** Transient connection state in `DashboardUiState`. Stale cached data is flagged if connection drops.
- **Tasks:**
  1. Add `isBoxConnected: Boolean` and `boxHealth: HealthUiModel?` to `DashboardUiState`.
  2. Update `DashboardViewModel` to observe Box reachability when `boxBaseUrl` is present.
  3. Update `Home` tab: replace the "Connect Box" card with the "Box Active & Protecting" summary card (showing Engine status, active IP, and protection toggle).
  4. Update `Children`, `Devices`, and `Activity` tabs: hide the unconnected placeholder card when `isBoxConnected == true`.
- **Acceptance Criteria:**
  - *Scenario 1 (Connected Dashboard):* Given a valid Box connection and session, When the Home tab loads, Then it displays the active protection status, Box IP, and DNS engine health.
  - *Scenario 2 (Tab Placeholders Cleared):* Given `isBoxConnected == true`, When navigating to Children or Devices, Then the "Connect NetNest Box" banner is absent.
- **Verification:** Unit tests in `DashboardViewModelTest` testing state transitions between unconnected and connected modes.

---

### Increment 6: Devices Screen Vertical Slice (`:feature:devices`, `:domain:device`, `:data:device`, `:core:database`)
- **Problem:** Devices tab currently displays only an unconnected placeholder.
- **Offline-First Architecture Specification (ADR-017):**
  - **Authoritative Data Owner:** NetNest Box (`/api/v1/devices`).
  - **Local Source of Truth:** Room `DeviceEntity` and `DeviceDao` (`observeAll(): Flow<List<DeviceEntity>>`).
  - **UI Observation:** `DevicesViewModel` observes `GetDevicesUseCase()` returning `Flow<List<Device>>` emitted directly from Room.
  - **Remote Synchronization:** Background sync calls `DeviceApi.getDevices()`, maps DTOs to `DeviceEntity`, and calls `DeviceDao.insertAll()`. Room updates emit to the UI.
  - **Offline Mutations:** Toggling protection updates local Room entity immediately with pending sync flag, then executes `PUT /api/v1/devices/{id}`. On failure, rolls back or shows retry.
- **Tasks:**
  1. Complete `DeviceRepositoryImpl`: implement `getDevices(): Flow<Result<List<Device>>>` (Room SSOT) and `updateDevice(id, update): Result<Device>`.
  2. Implement `GetDevicesUseCase` and `UpdateDeviceUseCase` in `:domain:device`.
  3. Build `DevicesViewModel` with `DevicesUiState` (Loading, Empty, Content, Offline Stale Data, Error).
  4. Build `DevicesScreen` in `:feature:devices`:
     - Screen-specific Top Bar (Title: "Devices", Subtitle: "Connected LAN devices", Refresh icon).
     - Search / filter chip bar (All, Protected, Blocked).
     - Device card: Device name, IP address, MAC/Identifier, Protection Switch, Profile pill.
     - Device rename dialog.
- **Acceptance Criteria:**
  - *Scenario 1 (List Devices):* Given connected Box with 3 LAN devices, When Devices tab is opened, Then all 3 devices are displayed from Room with correct protection toggles.
  - *Scenario 2 (Toggle Protection):* Given a device in the list, When toggling protection, Then local Room cache updates immediately and `PUT /devices/{id}` is executed.
  - *Scenario 3 (Offline Devices):* Given the app is offline, When opening Devices tab, Then previously cached devices are displayed with an explicit "Offline / Stale Data" indicator.
- **Verification:** Unit tests in `DevicesViewModelTest` and `DeviceRepositoryImplTest` with MockWebServer and in-memory Room database.

---

## 4. Architectural Rules & Technical Standards

1. **Top Bar Decoupling:** Reusable component architecture (`NetNestTopAppBar`) with screen-specific title, subtitle, navigation icon, and actions. No hardcoded global title across different destinations.
2. **Global Room Cache Policy:** API is SSOT. Writes hit the API first; Room caches results on HTTP 2xx. Offline reads display cached data with an explicit "Stale / Offline" banner.
3. **Dual Token Separation & Host Scoping:** Local Box JWT (`EncryptedTokenDataStore`) is completely distinct from Firebase Cloud Auth tokens. Never send Firebase tokens to the local Box, and never send Local Box JWTs to Supabase. Local Box tokens are scoped to the active Box host and must never be sent to any other host.
4. **Endpoint Validation:** Local Box URLs must be validated before persistence. Only RFC 1918 private IPv4 addresses, loopback, or local hostnames (`.local`) with HTTP/HTTPS schemes are permitted. External cloud endpoints are rejected.
5. **Zero Hardcoded Strings:** All titles, descriptions, buttons, and error messages must be extracted to `res/values/strings.xml`.
6. **Typed Error Handling:** Use cases return `Result<T>`. ViewModels expose explicit `UiState` with `Loading`, `Content`, `Empty`, and `Error` states.


---

## 5. Testing & Quality Gates

### Unit & Integration Testing Strategy
- **JUnit 5 + Coroutines Test + Turbine:** Every ViewModel and UseCase must have unit tests covering loading, success, failure, and edge cases.
- **MockWebServer:** Test Retrofit endpoints (`/health`, `/auth/setup`, `/auth/login`, `/devices`) for schema parsing, 401 unauthorized handling, and connection timeouts.
- **UI Semantic Testing:** Compose tests verifying Top Bar content and Back navigation behavior.

### Sprint Exit Quality Gate
Before requesting Owner review:
1. `.\gradlew testDebugUnitTest` passes project-wide with 0 failures.
2. `.\gradlew assembleDebug` compiles cleanly with zero warnings treated as errors.
3. Physical Device Test Checklist provided to Owner for verification on a real Android device.

---

## 6. Definition of Done (DoD)

Sprint 02 is complete only when:
1. User can enter the NetNest Box IP or scan via mDNS and successfully verify connection.
2. User can set up initial Admin credentials or log in with an existing password.
3. Local Box session token is saved securely in `TokenDataStore`.
4. Dashboard switches to the Connected State displaying real Box health.
5. All 5 primary destinations have screen-specific Top Bars (Home profile header, Children, Devices, Activity, More).
6. Devices screen renders real devices from the Box API and allows renaming and toggling protection.
7. 100% automated tests passing and `assembleDebug` succeeds.
8. Status documentation (`CURRENT_STATUS.md`, `CHANGELOG.md`, `TODO.md`) updated.
