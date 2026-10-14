# NetNest — Changelog

## 1.0 — Documentation Architecture Baseline

### Added

- Locked architecture decision register.
- System architecture document.
- DNS architecture document.
- Android architecture document.
- Database architecture document.
- API contract baseline.
- Testing strategy.
- Security baseline.
- Current status tracking.
- TODO tracking.

### Preserved Decisions

- NetNest is not the primary router.
- Existing router remains the Wi-Fi/router gateway.
- NetNest connects to router LAN.
- Router DNS points to NetNest.
- AdGuard Home is the DNS engine.
- Layer 1 = DNS-Based Blocking.
- Layer 2 = Policy-Based Blocking.
- Layer 3 = Schedule-Based Blocking.
- Android is the parent control application.
- Core operation is local-first.

## 1.1 — Phase 1: Linux Foundation

### Added

- Confirmed Debian 13 (trixie) environment on VirtualBox.
- Configured static hostname (`netnest`).
- Validated bridged networking with LAN IP `192.168.0.171`.
- Configured timezone (`Asia/Dhaka`) with NTP active.
- Installed required base dependencies (`git`, `curl`, `wget`, `openssh-server`, `sqlite3`, `python3`, `build-essential`).
- Verified SSH access from host machine.

## 1.2 — Phase 2: DNS Foundation

### Added

- Installed AdGuard Home as a system service.
- Configured AdGuard Home for port 53 (DNS) and port 80 (Web Interface).
- Configured Quad9 (`https://dns10.quad9.net/dns-query`) as upstream DNS with load balancing.
- Verified DNS resolution via allowed domains.
- Verified custom `user_rules` block configuration (`test-blocked-domain.com`).
- Verified client-side DNS filtering logs from host testing.

- Verified network-wide DNS filtering via Tenda router DHCP configuration.

## 1.3 — Phase 3: Backend Foundation

### Added

- FastAPI application skeleton with Pydantic settings and `api/v1` router configuration.
- Database foundation using SQLite, SQLAlchemy, and Alembic migrations.
- Base admin model and initial schema migration setup.
- Authentication implementation with raw `bcrypt` for password hashing and `pyjwt` for JWT session tokens.
- Healthcheck and login/authentication endpoints.
- Backend deployment scripts and systemd `.service` file configuration.
- Pytest suite configured with passing unit tests for healthcheck and auth endpoints.

## 1.4 — Phase 4: Layer 2 Policy Engine

### Added
- Database models for `Device`, `Profile`, `Policy`, and `Rule` with SQLAlchemy and Alembic.
- Deterministic policy evaluation service (`evaluate_request`) enforcing strict precedence between device overrides, profile policies, domains, and categories.
- Secure, authenticated API endpoints for creating, reading, updating, and deleting devices, profiles, and policies.
- Comprehensive `pytest` test suite verifying policy precedence, authentication, and endpoint logic (19 passing tests).

## 1.5 — Phase 5: Layer 3 Schedule Engine

### Added
- Created `Schedule` database model mapped to `Policy` with proper foreign key relationships, days-of-week strings, timezone logic, and strict time bounds.
- Dedicated `schedule_evaluator` service handling cross-midnight time window wrapping and spillover day boundaries.
- Native Python `tzdata` dependency for accurate IANA timezone conversions locally without internet calls.
- Layer 3 Schedule logic cleanly integrated into Layer 2 via `evaluate_request` engine (prior to Domain/Category rule evaluation).
- Authenticated `schedules` API endpoints for full CRUD.
- Total pytest suite coverage reached 29 passing tests, explicitly testing schedule boundaries.

## 1.6 — Phase 6: Activity & Health (Observability)

### Added
- Created `ActivityEvent` database model optimized with indexes (`timestamp`, `device_id`, `action`) for time-series queries.
- Added `IntegrationSyncState` model to track the AdGuard query log cursor and failures.
- Removed placeholder `/ingest` API endpoint. Activity is now synced automatically in the background directly from AdGuard Home.
- Deployed `netnest-activity-sync.service` and `netnest-activity-sync.timer` to poll the AdGuard Home HTTP API every 30 seconds.
- Implemented `AdGuardClient` HTTP adapter with `source_fingerprint` constraint for idempotent event insertion.
- Developed activity filtering service for recent events and aggregated statistical counts.
- Extended the `/api/v1/health` endpoint to return structured status for `api`, `database`, `dns_engine`, and `activity_sync`.
- Expanded backend tests to include integration adapter tests, background worker deduplication logic, and summary aggregation for activities (38 passing tests).

## 1.7 — Architecture: Hybrid Local-First

### Added
- **Decision:** Adopted Hybrid Local-First architecture (ADR-015).
- **What Changed:** Formalized the boundary between NetNest Cloud (identity, pairing, telemetry) and NetNest Box (local enforcement).
- **Why:** Full local-only architecture fails to support commercial consumer features (remote identity, subscriptions), but full cloud architecture introduces DNS latency and breaks during outages.
- **Affected Documents:** `PROJECT.md`, `DECISIONS.md`, `SRS.md`, `SPEC.md`, `ARCHITECTURE.md`, `BACKEND.md`, `DATABASE.md`, `DNS.md`, `ANDROID.md`, `API.md`, `SECURITY.md`, `TESTING.md`, `PHASE.md`, `CURRENT_STATUS.md`, `TODO.md`, `RESEARCH_NOTES.md`, `README.md`.
- **Implementation Status:** Documentation-only update. Code implementation of Cloud features is pending future phases (Phase 13).

## 1.8 — Phase 7: Android App Foundation

### Added
- Scaffolded multi-module Android architecture (`:core`, `:domain`, `:data`, `:feature`, `:app`).
- Configured Gradle version catalogs with Compose Multiplatform support.
- Prepared core utilities for Network, Database, Security, and UI.

## 1.9 — Phase 8: Android Implementation (In Progress)

### Added
- Implemented persistent Onboarding flow using DataStore (`AppSettingsRepository`).
- Wired `MainActivity` to resolve startup routing based on DataStore preferences.
- Added DataStore repository unit tests.
- Redesigned onboarding screen hero illustration layout for full-bleed edge-to-edge presentation with Material 3 Expressive standards, floating skip button, and gradient status scrim.
- Integrated `onboarding_1.png`, `onboarding_2.png`, and `onboarding_3.png` illustration assets.
- **Sprint 1 Step 1 (Firebase Authentication Repository)**:
  - Extended domain `CloudAuthRepository` with `sendPasswordResetEmail`.
  - Implemented `FirebaseAuthRepositoryImpl` implementing `CloudAuthRepository` with email/password authentication, user registration, Google ID token credential exchange, and password reset email dispatch.
  - Provided Hilt dependency injection bindings in `CloudAuthModule`.
  - Added unit test suite in `FirebaseAuthRepositoryImplTest` covering all methods and error cases (11 tests).
- **Sprint 1 Step 2 (Production-Grade Authentication UI/UX)**:
  - Designed and implemented `AuthScreen` matching Onboarding aesthetic (Violet/Coral hero header with `NetNestLogo`, 36.dp top-rounded surface sheet, 56.dp pill action buttons, spring animations, accessible input fields, password visibility toggles, Sign In / Sign Up tab switcher, Forgot Password reset flow, and branded Google Sign-In button).
  - Enhanced `AuthViewModel` with clean-architecture state handling, regex-based client validation without Android framework dependencies, and duplicate submission locking.
  - Added official vector asset `ic_google_logo.xml` and complete i18n strings in `res/values/strings.xml`.
  - Expanded `AuthViewModelTest` with 16 comprehensive unit tests covering all paths and error states.
  - Authored comprehensive Terms & Conditions and Privacy Policy for NetNest's Parental Control & Hybrid Local-First model, styled with brand Violet/Coral tokens.
  - Deployed static legal hub to GitHub Pages under public repository `VibeDevs3/NetNest-Legal` (`https://vibedevs3.github.io/NetNest-Legal/terms.html` and `https://vibedevs3.github.io/NetNest-Legal/privacy.html`).
  - Integrated accessible, styled legal disclaimer footer into `AuthScreen` using Compose `LinkAnnotation.Url` with underlined primary-accented links that open in the system browser.
  - Scaffolding `:feature:dashboard` and `DashboardScreen` adhering to Material 3 Expressive guidelines, presenting user initials avatar, "Cloud Account Active" badge, and "Connect NetNest Box" hero action.
  - Wired session restoration and post-authentication navigation in `MainActivity.kt` and `StartupRouting`, redirecting authenticated users directly to `DashboardRoute` and returning to `AuthRoute` on sign-out.
  - Upgraded Google Sign-In to Android Credential Manager (`androidx.credentials` + `GetGoogleIdOption`), replacing legacy center dialog with native Material 3 Bottom Sheet ("Choose an account for NetNest").
  - Disconnected auto-selection (`setAutoSelectEnabled(false)`) and cleared credential state upon sign-out to guarantee fresh account selection bottom sheet on subsequent sign-in attempts.
  - Verified live on physical Google Pixel 9 (`4C050DLAQ001CY`): Google Sign-In, profile display, sign-out transition, and instantaneous re-authentication confirmed with screencap artifacts.

- **Sprint 1 Step 2 Review Fixes (F-01 through F-05)**:
  - **F-01**: Eliminated startup session restoration race condition by introducing `StartupAuthState` (`Loading`, `Authenticated`, `Unauthenticated`) and deferring `NavHost` instantiation until both onboarding persistence and initial authentication state are resolved. Retained full-screen retry UI for DataStore read failures.
  - **F-02**: Implemented reusable `UiText` (`DynamicString` and `StringResource`) in `:core:ui`, eliminating hardcoded strings from `AuthViewModel` validation while preserving pure JVM testability without Android `Context` or Compose runtime dependencies.
  - **F-03**: Added localized string resource `auth_dismiss_error` for accessible error banner dismissal TalkBack content description.
  - **F-04**: Removed leftover `android.util.Log` debug logging from Google Sign-In failure catch blocks in `AuthScreen.kt`.
  - **F-05**: Extracted and precompiled `EMAIL_REGEX` in `AuthViewModel.companion object`.
- **Onboarding Navigation & Persistence**:
  - Replaced unhandled boolean Flow with typed `Result<Boolean>` and `Result<Unit>` in `AppSettingsRepository` and `DataStoreAppSettingsRepository` to prevent silent suppression of storage `IOException`s.
  - Implemented `OnboardingViewModel` ensuring persistence write completes before emitting navigation events, with concurrent submission locking and accessible Snackbar error recovery.
  - Updated `OnboardingScreen` CTA and Skip buttons to await persistence through ViewModel, disabling interactions and displaying a loading indicator during save.
  - Migrated navigation in `MainActivity` to type-safe routes (`OnboardingRoute` and `AuthRoute`), popping `OnboardingRoute` inclusive upon completion to eliminate back-stack loops.
  - Hardened startup state resolution in `MainActivity` with `StartupRouting` to prevent route flashing and distinguish loading, valid preferences, and read failures.
- **Sprint 1 Step 3 (Supabase Integration, RLS & User Profile Persistence)**:
  - **Server-Side Prerequisites & Security**: Deployed Firebase Identity Platform blocking functions (`injectSupabaseRoleOnCreate`, `injectSupabaseRoleOnSignIn`) in `us-east1` setting `{ "role": "authenticated" }`. Migrated existing Firebase accounts via claim-preserving admin script. Applied Supabase PostgreSQL schema migration with `SECURITY INVOKER` trigger `handle_profile_mutation()` enforcing canonical UTC timestamps and provider derivation. Enforced least-privilege RLS policies (`profiles_select_own`, `profiles_insert_own`, `profiles_update_own`). Verified PostgREST anon access revocation via automated HTTP probe (401, error 42501).
  - **Domain Extension (`:domain:auth`)**: Added optional `avatarUrl` to `CloudUser`. Created `UserProfile` domain model and `ProfileSyncState` sealed interface (`NotStarted`, `InProgress`, `Synced`, `Failed`). Defined `UserProfileRepository` interface, `GetUserProfileUseCase`, and `SyncUserProfileUseCase`.
  - **Data Client (`:data:auth` & `:core:network`)**: Created `SupabaseProfileDto` (kotlinx.serialization), Retrofit interface `SupabaseProfileApi`, and `SupabaseApiKeyInterceptor`. Implemented `UserProfileRepositoryImpl` with coroutine-native token injection, bounded single 401 token refresh, and empty array 200 OK `NotFound` mapping. Bound in Hilt `UserProfileModule`.
  - **Presentation Layer Integration (`:feature:auth` & `:feature:dashboard`)**: Integrated `SyncUserProfileUseCase` in `AuthViewModel` with honest `ProfileSyncState` modeling. Wired `GetUserProfileUseCase` and `SyncUserProfileUseCase` into `DashboardViewModel` with mount-triggered lazy reconciliation, cooperative cancellation re-throwing, manual `retryProfileSync()`, and sign-out state reset. Added accessible status banner with Retry button to `DashboardScreen.kt`.
  - **Verification & Live Physical Device Sign-Off**: 86 automated unit tests passing across all Android modules (`:app`, `:feature:auth`, `:feature:dashboard`, `:data:auth`, `:domain:auth`, `:core:network`); 15 migration script tests passing; `assembleDebug` clean build. Live physical-device verification on Google Pixel 9 confirmed Google Sign-In, profile row creation in Supabase `public.profiles` (`uzpuznfycivdpwvoozfc`), post-login Dashboard navigation, and disappearance of the retry banner upon successful sync. Sprint 1 Step 3 final review complete.

## Change Log Rule

Every architecture-affecting change must include:

1. date;
2. decision/reference;
3. what changed;
4. why it changed;
5. affected documents;
6. affected tests;
7. migration/compatibility notes where applicable.

Do not use this file as a replacement for the decision register.
