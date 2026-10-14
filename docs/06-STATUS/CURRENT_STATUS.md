# NetNest — Current Status

**Status:** Documentation baseline initialized  
**Version:** 1.0

## Architecture

LOCKED: Hybrid Local-First Architecture.

NetNest is a local parental-control appliance connected to the existing home router by LAN, serving as the authoritative DNS and policy engine. A distinct NetNest Cloud boundary exists solely for identity, pairing, and telemetry.

## Three Layers

- Layer 1 — DNS-Based Blocking
- Layer 2 — Policy-Based Blocking
- Layer 3 — Schedule-Based Blocking

## Technology Baseline

### Android
Kotlin + Jetpack Compose

### Backend
Python + FastAPI + Pydantic + SQLite + migrations + Pytest

### DNS
AdGuard Home

### Appliance
Linux-based low-cost SBC

## Documentation

Completed baseline:
- PROJECT
- SRS
- SPEC
- BACKEND
- PHASE
- RESEARCH_NOTES
- AGENTS
- CLAUDE
- README

This documentation structure adds:
- DECISIONS
- ARCHITECTURE
- DNS
- ANDROID
- DATABASE
- API
- TESTING
- SECURITY
- TODO
- CHANGELOG

## Current Implementation State

**Phase 1 (Linux Foundation)**: Complete.
- OS: Debian GNU/Linux 13 (trixie) (Kernel 6.12.111-1 amd64)
- Network: Bridged (IP: 192.168.0.171/24, Gateway: 192.168.0.1)
- Hostname: netnest
- Timezone: Asia/Dhaka (NTP synchronized)
- SSH: Configured and running
- Core Dependencies: python 3.13.5, sqlite3 3.46.1, git 2.47.3

**Phase 2 (DNS Foundation)**: Complete.
- AdGuard Home: Installed and listening on ports 53 and 80.
- Upstream DNS: Quad9.
- Verified DNS: Resolved allowed domains and successfully blocked custom `user_rules` (`test-blocked-domain.com`).
- Client Verification: Confirmed query path from Windows host to VM via logs. Network-wide DNS enforcement is verified via Tenda router DHCP configuration.

**Phase 3 (Backend Foundation)**: Complete.
- FastAPI skeleton established with `api/v1` versioning.
- Database: SQLite with SQLAlchemy and Alembic migrations configured.
- Authentication: Bcrypt password hashing, JWT token handling, login endpoints, rate-limiting, and secure first-run setup endpoint.
- Tests: Pytest suite created with passing unit tests.
- Deployment: `netnest-backend.service` created for systemd running as an unprivileged user.

**Phase 4 (Layer 2 Policy Engine)**: Complete.
- Database Models: `Profile`, `Device`, `Policy`, `Rule` properly mapped.
- Deterministic Evaluation: `evaluate_request` engine built to correctly cascade device overrides, profile policies, and domain/category rules.
- API Endpoints: Authenticated CRUD endpoints for Devices, Profiles, and Policies.
- Tests: 19/19 backend tests passing, fully covering the evaluator and the new models.

**Phase 5 (Layer 3 Schedule Engine)**: Complete.
- Database Models: `Schedule` model securely mapped with proper relationships and timezone support.
- Time Representation: Uses native Python `time` and timezone-aware `datetime` with `tzdata`.
- Cross-midnight & Day-of-week Logic: Handled correctly via time boundary checks and spillover day logic in the `schedule_evaluator` service.
- Evaluation Service: Separated `is_policy_active()` resolving strict WHEN constraints cleanly.
- Policy Integration: Enforces the `WHEN` logic directly in `policy_evaluator` prior to rules.
- Tests: 29/29 full backend tests passing successfully.

**Phase 6 (Activity + Health)**: Complete.
- Database Models: `ActivityEvent` optimized for time-series with `device_id`, `domain`, `action`, `category`, `matched_rule`, and `client_ip`.
- Deduplication: `source_fingerprint` constraint applied for idempotent AdGuard sync.
- Indexes: Applied on `timestamp`, `device_id`, and `action` for efficient queries.
- API Endpoints: Authenticated CRUD endpoints for Paginated Activity and Aggregated Summaries. `/ingest` removed.
- Health Check: Structured health JSON representing independent API, Database, DNS Engine availability, and Activity Sync state (cached).
- AdGuard Sync: `netnest-activity-sync` systemd oneshot timer deployed. Uses `AdGuardClient` to pull `/control/querylog`, maps rules and categories, and retains the last 30 days.
- Tests: 38/38 tests passing.

**Phase 7 (Android App Foundation)**: Complete.
- Multi-module architecture scaffolded (`:core`, `:domain`, `:data`, `:feature`, `:app`).
- Gradle version catalogs with Compose Multiplatform support.
- Core utilities (Network, Database, Security, UI) prepared.
- 100% Kotlin/Compose structure.

- **Phase 8 (Android Implementation)**: In Progress.
- **Current Feature:** Sprint 1 — Cloud Authentication Implementation (Step 1: Firebase Repository, Step 2: Auth UI/UX, Session Restoration & Review Fixes F-01 through F-05).
- **Actual State:**
  - **Step 1 (Firebase Repository):** Implemented `FirebaseAuthRepositoryImpl` implementing `CloudAuthRepository` with email/password authentication, user registration, Google ID token credential exchange, and password reset email dispatch. Bound in `CloudAuthModule` with mock fallback. Unit tested with 11 comprehensive tests in `FirebaseAuthRepositoryImplTest`.
  - **Step 2 (Auth UI & UX):** Designed and implemented production-grade `AuthScreen` matching the approved Onboarding visual identity (`#7C3AED` Violet & `#FB7185` Coral ambient header, 36.dp top-rounded surface sheet, 56.dp pill action buttons, spring animations, accessible TalkBack text, password visibility toggles, Sign In / Sign Up tab switcher, Forgot Password reset flow, and branded Google Sign-In button). Extended `AuthViewModel` with clean-architecture state handling, regex-based client validation without Android framework dependencies, and duplicate submission locking. Expanded `AuthViewModelTest` with 16 comprehensive unit tests covering all paths and error states.
  - **Legal Documents & Compliance:** Authored comprehensive, COPPA/GDPR-K aligned Terms & Conditions and Privacy Policy for NetNest's Hybrid Local-First model. Deployed via GitHub Pages to public repository `VibeDevs3/NetNest-Legal` (`https://vibedevs3.github.io/NetNest-Legal/terms.html` and `https://vibedevs3.github.io/NetNest-Legal/privacy.html`). Integrated accessible clickable link footer directly into `AuthScreen.kt` using Compose `LinkAnnotation.Url` and localized `strings.xml`.
  - **Physical Device Google Sign-In & Session Restoration (Pixel 9 Verified):**
    - Diagnosed and resolved post-auth navigation: In `MainActivity.kt`, `onAuthSuccess` was wired to navigate to `DashboardRoute` (popping `AuthRoute`), and `StartupRouting` was enhanced to check active session authentication alongside onboarding state.
    - Added immediate user emission in `FirebaseAuthRepositoryImpl.currentUser` with `distinctUntilChanged()`.
    - Scaffolding `:feature:dashboard` with `DashboardRoute`, `DashboardViewModel`, `UserUiModel`, and Material 3 Expressive `DashboardScreen` displaying user initials avatar, "Welcome back, {Name}", "Cloud Account Active" pill, "Connect NetNest Box" hero card, and working "Sign Out" action.
    - Upgraded Google Sign-In to Android Credential Manager (`androidx.credentials` + `GetGoogleIdOption`), replacing legacy dialog with native Material 3 Bottom Sheet.
    - Configured `setAutoSelectEnabled(false)` and `clearCredentialState` upon sign-out to guarantee the Google Account Picker Bottom Sheet appears on re-authentication without silent auto-selection.
  - **Step 2 Post-Implementation Review Fixes (F-01 through F-05 Completed & Verified):**
    - **F-01 (Medium — Startup Session Restoration Race Condition):** Defined `StartupAuthState` (`Loading`, `Authenticated`, `Unauthenticated`). Gated `NavHost` instantiation so that `NavHost` is not mounted while `onboardingResult == null || authState is StartupAuthState.Loading`. Prevents returning authenticated users from flashing or landing on `AuthRoute`. Preserves failure retry UI on DataStore read error. Verified via 8 unit tests in `StartupRoutingTest`.
    - **F-02 (Low — Reusable UiText Abstraction):** Created `UiText` sealed interface in `:core:ui` (`DynamicString` and `StringResource`) allowing `AuthViewModel` to emit localized string resources for validation without holding Android `Context`. Updated all validation errors and error consumers.
    - **F-03 (Low — Localized Error Dismissal):** Added `auth_dismiss_error` string resource to `res/values/strings.xml` and referenced it for the error banner close button content description.
    - **F-04 (Low — Clean Production Logging):** Removed leftover `android.util.Log` debug logging from Google Sign-In failure catch blocks in `AuthScreen.kt`. Zero `Log.` occurrences remaining in `:feature:auth`.
    - **F-05 (Low — Precompiled Email Regex):** Extracted `EMAIL_REGEX` to `AuthViewModel.companion object` as a precompiled `Regex` constant.
  - **Sprint 1 Step 3 (Supabase Integration, RLS & User Profile Persistence — Complete & Verified):**
    - **Server-Side Prerequisites (Task 3.1):** Firebase Identity Platform blocking functions deployed to `us-east1` (`injectSupabaseRoleOnCreate`, `injectSupabaseRoleOnSignIn`). Existing Firebase user directory migrated and audited (100% users have custom claim `role: "authenticated"`). Supabase PostgreSQL schema migration executed with `SECURITY INVOKER` trigger `handle_profile_mutation()` enforcing canonical UTC timestamps, provider derivation, and RLS policies (`profiles_select_own`, `profiles_insert_own`, `profiles_update_own`). PostgREST security probe verified anon access is revoked (HTTP 401, error `42501`).
    - **Domain Layer Extension (Task 3.2):** Extended `CloudUser` with optional `avatarUrl`. Implemented `UserProfile` domain entity and `ProfileSyncState` sealed interface (`NotStarted`, `InProgress`, `Synced`, `Failed`). Created `UserProfileRepository` contract and use cases `GetUserProfileUseCase` and `SyncUserProfileUseCase`. Unit tests in `GetUserProfileUseCaseTest` and `SyncUserProfileUseCaseTest` passing.
    - **Data Layer PostgREST Client (Task 3.3):** Implemented `SupabaseProfileDto` with kotlinx.serialization. Defined `SupabaseProfileApi` Retrofit service. Implemented `SupabaseApiKeyInterceptor` injecting `apikey`, `Content-Type`, and `Accept` headers. Implemented `UserProfileRepositoryImpl` with coroutine-native token injection, bounded single-attempt 401 token refresh, and empty array 200 OK `NotFound` mapping. Bound in Hilt `UserProfileModule`. Comprehensive MockWebServer tests in `UserProfileRepositoryImplTest` and `SupabaseApiKeyInterceptorTest` passing.
    - **Presentation Layer Integration (Task 3.4):** Wired `SyncUserProfileUseCase` into `AuthViewModel` with honest `ProfileSyncState` propagation and non-blocking navigation. Wired `GetUserProfileUseCase` and `SyncUserProfileUseCase` into `DashboardViewModel` with mount-triggered reconciliation, cooperative coroutine cancellation, retry action `retryProfileSync()`, and reset on sign-out. Added accessible status banner with Retry button to `DashboardScreen.kt` using `strings.xml`. Updated `DashboardViewModelTest` and `AuthViewModelTest`.
    - **Build & Automated Verification (Task 3.5):** All 86 unit tests passing across all modules (`:app`, `:feature:auth`, `:feature:dashboard`, `:data:auth`, `:domain:auth`, `:core:network`). 15 Node.js migration script tests passing. Full production debug build `assembleDebug` passing with Exit Code 0.
    - **Live Physical Device Verification (Task 3.6):** Verified on physical Google Pixel 9. Google Sign-In succeeded, authenticated user navigated to Dashboard, and the user's profile row was successfully persisted to Supabase `public.profiles` (`uzpuznfycivdpwvoozfc`). The Dashboard's "Profile sync pending" retry banner successfully dismissed, confirming active profile reconciliation and synchronization.
- **Documentation Reviewed:** `PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md`, `sprint1_step3_supabase_integration_plan.md` v1.7, `DECISIONS.md`.
- **Build/Test Evidence:** All 86 unit tests passing project-wide (`testDebugUnitTest` 86 tests, 0 failures, 0 errors, 0 skipped). 15/15 migration unit tests passing (`migrate-firebase-users.test.js`). Production debug build `assembleDebug` passing with Exit Code 0.
- **Next Action:** Step 3 Final Review complete. The deferred email-verification bug is now eligible to be addressed, or development can proceed to Sprint 1 Step 4 (App Shell & Session Management).

## Phase 8 Feature-by-Feature Implementation Rule
Every feature MUST be implemented end to end (UI, domain logic, backend/API integration, database, authentication, authorization, error handling, tests).
- A fresh documentation review is required before every feature.
- Mock implementations must never be described as verified live integrations.
- The next feature cannot begin until the owner explicitly accepts the current feature.

## Rule

Never mark a component complete because code merely exists. Completion requires passing its relevant tests and acceptance criteria.
