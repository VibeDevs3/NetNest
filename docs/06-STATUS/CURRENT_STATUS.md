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
  - **Email Verification Flow Implementation (Complete & Verified):**
    - **Domain Layer (`:domain:auth`):** Added `isEmailVerified: Boolean` and `provider: String` to `CloudUser`. Created domain exception `EmailVerificationDispatchException(val user: CloudUser, cause: Throwable)`. Extended `CloudAuthRepository` with `sendEmailVerification(): Result<Unit>` and `reloadUser(): Result<CloudUser>`.
    - **Data Layer (`:data:auth`):** Implemented `sendEmailVerification()` and `reloadUser()` in `FirebaseAuthRepositoryImpl`. In `signUpWithEmail()`, dispatched initial email verification and caught dispatch failures in `EmailVerificationDispatchException`. Added reactive state refresh via `userRefreshTrigger` merged with `currentUser` Flow. Mapped provider ID from `FirebaseUser.providerData`.
    - **Feature Layer (`:feature:auth`):** Added `AuthMode.VERIFY_EMAIL` and state flags (`isVerificationEmailSent`, `isCheckingVerification`, `isResendingEmail`, `pendingVerificationEmail`, `statusMessage`). Added `VerifyEmailContent` Composable matching Material 3 Expressive standards with status banner, inline error banner, "I've verified my email" check button, "Resend verification email" button, and "Sign out / Use another account" action. Prevented premature Supabase profile sync on sign-up; triggered sync only after verification is confirmed in `checkEmailVerification()`. Preserved immediate Google profile sync and bypass of verification gate. Added full i18n support in `res/values/strings.xml`.
    - **App Layer (`:app`):** Hardened `StartupRouting.determineStartDestination` to gate unverified password accounts (`!isEmailVerified && provider == "password"`), routing them to `AuthRoute` so `AuthViewModel` presents `AuthMode.VERIFY_EMAIL` on startup and cold restoration, while routing verified users and Google users directly to `DashboardRoute`.
    - **Automated Verification:** All unit tests passing across all modules (including updated `FirebaseAuthRepositoryImplTest`, `AuthViewModelTest`, `StartupRoutingTest`, and `DashboardViewModelTest`). Full debug build `assembleDebug` completed successfully with Exit Code 0.
  - **Sprint 1 — Sign-up Name, Profile Picture Upload & Image Compression (Complete & Verified):**
    - **Storage Schema & Public Bucket Migration (Task 1):** Authored `supabase/migrations/20261014000000_avatar_storage.sql` establishing dedicated public `avatars` bucket (`public = true`, 150KB size limit, `image/webp` MIME type) with strict user-isolated mutation RLS policies (`(storage.foldername(name))[1] = auth.jwt()->>'sub'`). Public asset downloads via `/storage/v1/object/public/avatars/{userId}/avatar.webp` bypass RLS by design for direct CDN delivery, while PostgREST table queries and internal upsert existence checks on `storage.objects` are owner-isolated.
    - **Client-Side Image Compression (Task 2):** Implemented lightweight, non-blocking pure Android compressor (`ImageCompressor`, `BitmapCompressorEngine`, `ImageCompressorPolicy`) in `:core:common:media` with zero third-party image dependencies. Features two-pass bounds decoding (`inSampleSize`), centered square 1:1 cropping, 256×256 max dimension downscaling, and progressive lossy WebP encoding targeting 50–100 KB (150 KB ceiling). Unit tested in `ImageCompressorTest`.
    - **Storage Remote API & Repository (Task 3):** Defined `AvatarStorageRepository` in `:domain:auth` and optional `avatarUrl` parameter in `SyncUserProfileUseCase`. Implemented Retrofit client `SupabaseStorageApi` and `AvatarStorageRepositoryImpl` in `:data:auth` with JWT authorization, bounded single retry, and public URL generation (`${baseUrl}storage/v1/object/public/avatars/{userId}/avatar.webp`). Updated `SupabaseApiKeyInterceptor` to preserve custom request/response headers. Verified with `AvatarStorageRepositoryImplTest` and `SyncUserProfileUseCaseTest`.
    - **Full Name Auth Integration (Task 4):** Updated `CloudAuthRepository.signUpWithEmail` and `FirebaseAuthRepositoryImpl` to update Firebase `displayName` via `UserProfileChangeRequest` during registration. Verified with `FirebaseAuthRepositoryImplTest`.
    - **Presentation Layer & UI Updates (Tasks 5 & 6):** Extended `AuthUiState` with `fullName`, `selectedAvatarBytes`, and `isAvatarUploading`. Implemented name validation (2–70 characters, non-blank) and avatar state management in `AuthViewModel`. Implemented process death resilience caching pending compressed avatar bytes to `context.cacheDir/pending_avatar_${uid}.webp`, uploading only after email verification is confirmed in `checkEmailVerification()`. If avatar upload fails, account access is preserved and profile sync proceeds gracefully without an avatar. Cache files are cleaned up upon upload, fallback, or `signOut()`. Created `AvatarPicker` composable in `AuthScreen` with photo picker (`PickVisualMedia`), circular preview, remove badge, compression progress indicator, and Full Name input field.
    - **Dedicated Profile Setup Screen & Streamlined Sign-up UX (Complete & Verified):**
      - **Root UX Fix:** Solved the bottom-sheet scrolling and soft keyboard overlap issues by removing the avatar picker and Full Name fields from the `AuthScreen` Create Account modal bottom sheet. The bottom sheet is now streamlined to only collect `Email`, `Password`, and `Confirm Password`.
      - **Domain & Data Layers (`:domain:auth` & `:data:auth`):** Added `updateProfile(displayName: String?, photoUrl: String? = null): Result<CloudUser>` to `CloudAuthRepository`. Implemented in `FirebaseAuthRepositoryImpl` using `UserProfileChangeRequest` with reactive `userRefreshTrigger` state propagation, and in `MockCloudAuthRepository`. Verified with `FirebaseAuthRepositoryImplTest`.
      - **Feature ViewModel & State (`:feature:auth`):** Created `@HiltViewModel` `ProfileSetupViewModel` with `ProfileSetupUiState`, `SavedStateHandle` process-death restoration for `fullName`, disk caching for pending avatar bytes (`context.cacheDir/pending_avatar_${uid}.webp`), 2–70 character validation, Supabase Storage avatar upload, Firebase profile update, and Supabase profile synchronization. Implemented upload error recovery with "Continue without photo" fallback to prevent permanent lockout. Refactored `AuthViewModel` to remove avatar/name fields and emit `isNavigateToProfileSetup = true` when email verification succeeds for users without a display name. Verified with 14 unit tests in `ProfileSetupViewModelTest` and updated `AuthViewModelTest`.
      - **Material 3 Expressive UI (`:feature:auth`):** Created dedicated full-screen `ProfileSetupScreen` with NetNest branding, localized strings (`profile_setup_title`, `profile_setup_subtitle`, `profile_setup_continue_button`, `profile_setup_continue_without_photo`, `profile_setup_avatar_upload_failed`, `profile_setup_sign_out_button`), circular `AvatarPicker` (with PhotoPicker and `ImageCompressor` integration), `OutlinedTextField` for Full Name, animated inline error banners, primary "Continue" button with loading spinner, and "Sign out" action. Ensures responsive vertical scroll and bounded max width (480.dp) for all screen densities.
      - **Navigation & Startup Routing (`:app`):** Added `ProfileSetupRoute` in `AuthRoute.kt`. Updated `StartupRouting.determineStartDestination` to route verified password users with blank/null `displayName` directly to `ProfileSetupRoute` upon app launch or session restoration, while preserving immediate `DashboardRoute` navigation for Google Sign-In and existing verified users. Wired `composable<ProfileSetupRoute>` and navigation callbacks into `MainActivity.kt`. Verified with `StartupRoutingTest`.
      - **Automated Verification:** All unit tests passing project-wide (`.\gradlew testDebugUnitTest` Exit Code 0, 0 failures across all modules). Production debug build `.\gradlew assembleDebug` succeeded with Exit Code 0.
  - **Sprint 1 Step 4 (App Shell & Navigation Shell — Complete & Verified):**
    - **Navigation Model & Assets (`:feature:dashboard`):** Created `DashboardTab` enum modeling the 5 Material 3 navigation destinations (`HOME`, `CHILDREN`, `DEVICES`, `ACTIVITY`, `MORE`) with localized label string resource IDs and vector drawables (`ic_nav_home.xml`, `ic_nav_children.xml`, `ic_nav_devices.xml`, `ic_nav_activity.xml`, `ic_nav_more.xml`).
    - **State Management & ViewModel (`:feature:dashboard`):** Added `selectedTab: DashboardTab = DashboardTab.HOME` to `DashboardUiState` and `selectTab(tab: DashboardTab)` to `DashboardViewModel`. Tested initial state and transitions in `DashboardViewModelTest`.
    - **Material 3 Navigation Shell (`:feature:dashboard`):** Added `NavigationBar` to `DashboardScreen.kt` Scaffold hosting all 5 tabs. Rendered:
      - `Home`: Preserved complete dashboard view (User initials avatar, greeting, email, sync reconciliation status with retry action, Box connection hero card, DNS protection overview, protected devices placeholder).
      - `Children`, `Devices`, `Activity`: Display localized, clear unconnected-state placeholder cards with feature descriptions and "Connect Box" CTA triggering `onConnectBox` (with zero premature Box API calls).
      - `More`: Implemented secondary hub featuring "Upcoming Box Features" (Schedules, Rules, System Status with "Requires Box" pill), "Legal & Privacy" (Terms & Conditions and Privacy Policy links opening via `LocalUriHandler`), "About NetNest" (Version 1.0.0 Local MVP and Hybrid Local-First architecture), and primary "Sign Out" button with loading indicator.
    - **Automated Verification:** All unit tests passing project-wide (`.\gradlew testDebugUnitTest` Exit Code 0, 0 failures across all modules). Production debug build `.\gradlew assembleDebug` succeeded with Exit Code 0.
    - **Bottom Navigation Bar Redesign & Outlined/Filled Icon States (Complete & Verified):**
      - Created `NetNestBottomNavigationBar.kt` in `:feature:dashboard:ui:components` implementing the `DIUBottomNavigationBar` reference layout: 0.5dp top outline divider (12% alpha), transparent `NavigationBar` with `.navigationBarsPadding()`, `3.dp` tonal elevation, active/inactive icon toggling with adaptive sizing (24.dp active, 22.dp inactive), `FontWeight.Bold`/`Medium` label typography, and primary-tinted item indicators.
      - Updated `DashboardTab.kt` to bind `selectedIcon` and `unselectedIcon` for all 5 destinations (`Home`, `Children`, `Devices`, `Activity`, `More`), maintaining backwards-compatible accessors.
      - Integrated 10 custom vector drawables (`ic_nav_{home,children,devices,activity,more}_{filled,outlined}.xml`), replacing legacy single-state drawables.
      - Connected `NetNestBottomNavigationBar` to `DashboardScreen.kt` Scaffold `bottomBar` slot.
      - Automated verification: 100% tests passing project-wide (`testDebugUnitTest` passing with Exit Code 0 across 568 actionable tasks; `:feature:dashboard:testDebugUnitTest` passing). Production debug build `assembleDebug` succeeded with Exit Code 0 (868 actionable tasks).
  - **Sprint 2 Increment 1 (Dynamic Box Host & Network Layer — Complete & Verified):**
    - **Dynamic Base URL & Network Infrastructure (`:core:network`):** Removed hardcoded `192.168.0.171:8000` base URL from `NetworkModule.kt`, setting a configurable placeholder `http://127.0.0.1:8000/api/v1/`. Implemented `DynamicHostInterceptor` which dynamically intercepts outgoing Box API requests and rewrites `scheme`, `host`, and `port` to match the active Box base URL supplied by `BoxHostProvider`.
    - **Strict Endpoint Scheme & Host Validation (`BoxUrlValidator` in `:core:network`):** Created `BoxUrlValidator` enforcing that configured Box URLs must be local LAN targets (RFC 1918 private IPv4 `10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`, link-local `169.254.0.0/16`, loopback `127.0.0.0/8`, `localhost`, or local hostnames `*.local` / single-label local hostnames) with HTTP/HTTPS schemes. Rejects public internet IPs (e.g. `8.8.8.8`) and cloud/public domains (e.g. `google.com`, `api.netnest.io`). Normalizes ports (defaulting to 8000) and ensures `/api/v1/` trailing path.
    - **Token Host-Scoping Security (`AuthInterceptor` in `:core:network`):** Updated `AuthInterceptor` to inject `BoxHostProvider` and verify `request.url.host.equals(configuredHost, ignoreCase = true)` before attaching `Authorization: Bearer <token>`. Guarantees credentials are never leaked to foreign, untrusted, or external hosts.
    - **Configuration Storage & Host-Change Credential Isolation (`:domain:auth` & `:data:auth`):** Added `boxBaseUrl: Flow<Result<String?>>`, `getBoxBaseUrl()`, `setBoxBaseUrl(url)`, and `clearBoxBaseUrl()` to `AppSettingsRepository`. Implemented in `DataStoreAppSettingsRepository` with DataStore persistence (`box_base_url`), `BoxUrlValidator` validation, and automatic token invalidation (`tokenDataStore.clearToken()`) if the configured Box host changes. Bound `BoxHostProvider` in `CloudAuthModule`.
    - **Automated Verification:** 100% unit tests passing across `:core:network` (`BoxUrlValidatorTest`, `DynamicHostInterceptorTest`, `AuthInterceptorTest`) and `:data:auth` (`DataStoreAppSettingsRepositoryTest`). 100% unit tests passing project-wide (`.\gradlew testDebugUnitTest` Exit Code 0 across 568 actionable tasks). Production debug build `.\gradlew assembleDebug` succeeded with Exit Code 0 (860 actionable tasks).
  - **Sprint 2 Increment 2 (Screen-Specific Top Bar Refactoring — Complete & Verified):**
    - **Reusable Top App Bar Primitives (`:core:ui:components`):** Created `NetNestTopAppBar` (standard primary left-aligned Material 3 `TopAppBar` with title, optional subtitle, and actions) and `NetNestSecondaryTopAppBar` (modal / secondary `CenterAlignedTopAppBar` with back arrow navigation icon, centered title, optional subtitle, and actions). Added localized string resource `top_bar_back` in `:core:ui`.
    - **Profile-Oriented Home Header (`HomeTopAppBar` in `:feature:dashboard:ui:components`):** Implemented dedicated `HomeTopAppBar` showing user initials avatar with gradient badge, welcome greeting, user display name, and active cloud account status pill. Removed duplicate profile greeting card from `HomeTabContent` body to eliminate redundant UI.
    - **Screen-Specific Top Bar Configuration (`:feature:dashboard`):** Decoupled the rigid global Scaffold top bar in `DashboardScreen.kt`. Tabs now independently render distinct TopAppBars:
      - `Home`: `HomeTopAppBar` with user profile header and cloud status pill.
      - `Children`: `NetNestTopAppBar` with title `Children Profiles` and subtitle `Family members & bedtime rules`.
      - `Devices`: `NetNestTopAppBar` with title `Network Devices` and subtitle `Hardware discovery & assignment`.
      - `Activity`: `NetNestTopAppBar` with title `DNS Activity` and subtitle `Real-time queries & security events`.
      - `More`: `NetNestTopAppBar` with title `Settings & More` and subtitle `System status, rules & account`.
    - **Tab Metadata & Strings (`DashboardTab.kt` & `strings.xml`):** Added `topBarTitleResId` and `topBarSubtitleResId` to `DashboardTab` enum. Added all localized title and subtitle string resources to `feature:dashboard:res:values:strings.xml`.
    - **Automated Verification:** Added unit test suite `DashboardTabTopBarTest` covering title and subtitle resources, unique icon states, and tab definitions across all 5 destinations. 100% unit tests passing project-wide (`.\gradlew testDebugUnitTest` Exit Code 0 across 568 actionable tasks). Production debug build `.\gradlew assembleDebug` succeeded with Exit Code 0 (860 actionable tasks).
  - **Sprint 2 Increment 2.1 (Profile Role & Parent-Friendly Home Header — Complete & Verified):**
    - **Family Role Domain Model (`FamilyRole.kt` in `:domain:auth`):** Created `FamilyRole` enum representing `father`, `mother`, `guardian`, `brother`, `sister`, `other` with `storageKey` and safe parser `fromStorageKey(key)`. Added `role: String?` and `familyRole: FamilyRole?` to `UserProfile`. Added optional `role` parameter to `SyncUserProfileUseCase`.
    - **Supabase Migration & Data Mapping (`20261015000000_profile_role.sql` & `:data:auth`):** Added `role TEXT NULL` column and updated `handle_profile_mutation()` trigger in Supabase PostgreSQL migration. Added `@SerialName("role") val role: String? = null` to `SupabaseProfileDto` and mapped to/from domain entity. Tested in `UserProfileRepositoryImplTest`.
    - **Complete Your Profile Relationship Selector (`:feature:auth`):** Implemented Material 3 `ExposedDropdownMenuBox` with `PrimaryNotEditable` anchor in `ProfileSetupScreen.kt` labeled "Relationship to the family", placeholder "Select your role", and required field validation ("Please select your relationship to the family"). Added `setRole(role)` to `ProfileSetupViewModel` with `SavedStateHandle` restoration and profile prefetch restoration. Tested in `ProfileSetupViewModelTest`.
    - **Parent-Friendly Home Header (`HomeTopAppBar.kt` in `:feature:dashboard`):**
      - Integrated Coil `SubcomposeAsyncImage` to render remote avatar photos with smooth circular clipping and gradient `InitialsBadge` fallback.
      - Displayed user's display name prominently (`titleLarge`, `FontWeight.Bold`).
      - Displayed localized family role directly underneath the name (`bodyMedium`, `onSurfaceVariant`); gracefully omitted line if role is null.
      - Removed "Welcome back" greeting.
      - Removed "Cloud Account Active" pill entirely (`actions = {}`).
      - Updated `DashboardViewModel` and `UserUiModel` to reconcile role and avatarUrl. Tested in `DashboardViewModelTest`.
  - **Authentication Routing Fix (Google Sign-In & Cold Start Profile Completeness — Complete & Verified):**
    - **Profile Completeness Domain Model (`UserProfile.kt` in `:domain:auth`):** Added domain property `isProfileComplete` requiring both non-blank `displayName` and valid non-null `familyRole` (avatar remains optional).
    - **Single Post-Auth Routing Use Case (`DeterminePostAuthDestinationUseCase` in `:domain:auth`):** Created `DeterminePostAuthDestinationUseCase` returning sealed `PostAuthDestination` (`VerifyEmail`, `ProfileSetup`, `Dashboard`) based on email verification and Supabase profile completeness.
    - **Auth Flow Unification (`AuthViewModel.kt` in `:feature:auth`):** Replaced divergent Google and email routing with unified `handlePostAuthDestination()`. Eliminated premature `syncUserProfileUseCase` in `signInWithGoogle` that previously corrupted existing Supabase profiles by wiping `role`.
    - **Cold Startup & Session Restoration (`MainActivity.kt` & `StartupRouting` in `:app`):** Updated `StartupAuthState` to hold `UserProfile?` and `StartupRouting.determineStartDestination` to gate `DashboardRoute` on `profile.isProfileComplete` for both Google and Email accounts. Added graceful profile load error handling with retry UI.
    - **Automated Verification:** 100% tests passing across `:domain:auth` (`DeterminePostAuthDestinationUseCaseTest`), `:feature:auth` (`AuthViewModelTest`), and `:app` (`StartupRoutingTest`). Full production debug build `assembleDebug` succeeded with Exit Code 0.
  - **Google Avatar Prefill & Retention in Profile Setup (Complete & Verified):**
    - **Avatar Picker Coil Integration (`AvatarPicker.kt` in `:feature:auth`):** Integrated Coil `SubcomposeAsyncImage` into `AvatarPicker` with `remoteAvatarUrl: String? = null` parameter, circular clipping, progress spinner on load, fallback person icon, and contextual action buttons ("Change photo" and "Remove photo" when either a remote photo or local bitmap exists). Added `libs.coil.compose` to `:feature:auth/build.gradle.kts`.
    - **ViewModel State & Process Death Resilience (`ProfileSetupViewModel.kt`):** Added `remoteAvatarUrl: String? = null` to `ProfileSetupUiState`. Prefilled Google profile image (`user.avatarUrl`) or existing Supabase profile image (`profile.avatarUrl`). Added `KEY_AVATAR_REMOVED` in `SavedStateHandle` and `avatarExplicitlyRemoved` tracking to ensure explicit avatar removal survives process death and does not accidentally repopulate.
    - **Zero Redundant Uploads & Explicit Deletion (`SyncUserProfileUseCase.kt` & `ProfileSetupViewModel.kt`):** If the user keeps their Google photo, setup persists the remote URL directly to Supabase and Firebase without re-uploading bytes to storage. If the user removes the avatar, `clearAvatar = true` is passed to `SyncUserProfileUseCase`, preventing fallback to `user.avatarUrl`. If custom bytes are selected, local photo takes precedence and is uploaded to Supabase Storage.
    - **Automated Verification:** 100% unit tests passing across `:domain:auth` (`SyncUserProfileUseCaseTest`) and `:feature:auth` (`ProfileSetupViewModelTest` with 5 new dedicated test cases). Full production debug build `assembleDebug` succeeded with Exit Code 0 (860 actionable tasks).
  - **Sprint 2 Resumption, ADR-017 & Increment 3 (Connect Box Redesign, mDNS Auto-Discovery & Devices Screen — Complete & Verified):**
    - **ADR-017 Architecture Lock (`docs/00-START-HERE/ADR-017-ROOM-OFFLINE-FIRST-ARCHITECTURE.md`):** Formally locked Room as the local source of truth for persisted UI data across the NetNest Android application. Codified three authoritative data ownership categories (Cloud-owned vs Box-owned vs App-owned), enforced repository-mediated reactive Flow observation, defined transient in-memory modeling for network probes (Box `/health` is never persisted as permanent reachability), and defined offline mutation/WorkManager boundaries. Updated `DECISIONS.md`, `ANDROID.md`, `PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md`, and `SPRINT-02-PLAN.md`.
    - **Avahi mDNS Service Definition (`backend/deploy/`):** Created `netnest.service` defining `_netnest._tcp` on port 8000 with TXT records (`name=NetNest Box`, `version=1.0.0`, `api=/api/v1`) and documented deployment steps in `backend/deploy/README.md`.
    - **mDNS Auto-Discovery Engine (`:domain:health` & `:data:health`):** Implemented `DiscoveredBox`, `BoxDiscoveryRepository`, and `DiscoverBoxesUseCase`. Built `NsdBoxDiscoveryRepositoryImpl` leveraging Android `NsdManager` with `WifiManager.MulticastLock`, candidate deduplication, 12s scan timeout, and `/api/v1/health` probe validation. Added `CHANGE_WIFI_MULTICAST_STATE` and `ACCESS_NETWORK_STATE` permissions.
    - **Card-Free Empty States & Secondary Top Bar Rule Enforced (`:core:ui`):** Refactored `NetNestSecondaryTopAppBar` to strictly enforce: centered title, back navigation arrow on left, optional action on right, and **NO subtitle beneath the title**. Built reusable `NetNestEmptyState` component with vector illustrations (`ic_empty_box.xml`, `ic_empty_devices.xml`, `ic_empty_children.xml`, `ic_empty_activity.xml`).
    - **Redesigned Connect Box Screen (`:feature:setup`):** Designed for Bangladeshi parents (calm, approachable, plain language, clear next steps). Features active connection banner with status and disconnect button, mDNS auto-discovery with discovered box list and one-tap connection, and manual IP/port entry fallback with `/health` validation chip breakdown. Fully localized in English and Bengali (`values-bn/strings.xml`). Tested in `ConnectBoxViewModelTest`.
    - **Devices Screen Implementation (`:feature:devices`):** Built `DevicesScreen` observing Room `DeviceDao`/`DeviceRepository.observeDevices()` Flow per ADR-017 SSOT. Renders card-free empty state when unconnected (`ic_empty_box`), card-free empty state when connected with no devices (`ic_empty_devices`), and populated list of devices with online status indicators, IP/MAC details, assigned profile name, and protected/paused badges. Tested in `DevicesViewModelTest`.
    - **Dashboard Shell & Empty States (`:feature:dashboard` & `:app`):** Updated `DashboardScreen.kt` with `devicesTabContent` slot injected from `:app`'s `MainActivity.kt` (preserving `:feature:*` module isolation). Replaced card-wrapped placeholders in Children and Activity tabs with `NetNestEmptyState`. Added full Bengali localization in `:feature:dashboard` and `:app`.
    - **Increment 3 Post-Implementation Review Audit & Fixes (Complete & Verified):**
      - **Area 1 (Real mDNS Discovery):** Verified `backend/deploy/netnest.service` as a valid Avahi XML service definition (`_netnest._tcp`, port 8000, TXT records: `name=NetNest Box`, `version=1.0.0`, `api=/api/v1`). Expanded `backend/deploy/README.md` with operational deployment commands, file permissions, firewall rules (`5353/udp` and `8000/tcp`), VirtualBox Bridged Adapter requirement (NAT blocks multicast), AP isolation caveats, and `avahi-browse -rt _netnest._tcp` verification. Updated `NsdBoxDiscoveryRepositoryImpl.kt` to extract advertised Avahi TXT records and enforced structured concurrency by replacing unmanaged `CoroutineScope(Dispatchers.IO).launch` with `this@callbackFlow.launch(Dispatchers.IO)`.
      - **Area 2 (Empty-State Illustrations):** Audited `ic_empty_box.xml`, `ic_empty_devices.xml`, `ic_empty_children.xml`, and `ic_empty_activity.xml`. Confirmed they are custom-crafted Android XML Vector Drawables (200x200dp viewport, multi-path, layered, M3 palette) rendered via `Image(painter = painterResource(...), contentScale = ContentScale.Fit, modifier = Modifier.size(160.dp))` resting directly on the container background without card wrappers. They provide density-independent, crisp vector graphics across all screen densities without bitmap blur or pixelation.
      - **Area 3 (Real Devices Synchronization):** Traced UI -> Room pipeline: UI refresh action -> `DevicesViewModel.refreshDevices()` -> `DeviceRepository.syncDevices()` -> `DeviceApi.getDevices()` -> `DeviceDao.insertAll()` -> Room Flow `deviceDao.observeAll()` -> `DevicesViewModel.observePersistedDevices()` -> UI. Wrapped `syncDevices()` and `addDevice()` in `withContext(Dispatchers.IO)` in `DeviceRepositoryImpl.kt` for guaranteed background thread execution. Added 2 dedicated unit tests in `DeviceRepositoryImplTest.kt` verifying Room persistence on successful GET and cache preservation on failure. Documented that live synchronization returns HTTP 401 until Increment 4 (Local Box Admin Authentication) saves an active Box JWT.
      - **Area 4 (Material 3 Expressive & Accessibility Compliance):** Verified `NetNestSecondaryTopAppBar` strictly enforces centered title, back navigation icon, and zero subtitle. Added accessibility semantics to the online/offline status indicator dot in `DeviceCard` (`DevicesScreen.kt`) using localized string resources (`devices_status_online` / `devices_status_offline`). Verified host isolation: candidates are probed using an isolated `OkHttpClient` instance without auth tokens or global configuration mutation.
    - **Sprint 2 Increment 3 Hardening, Companion UX Research, Vector Hero Artwork & E2E Debian Deployment (Complete & Verified):**
      - **Documentation Inventory & Audit (`docs/06-STATUS/DOCUMENTATION_INVENTORY.txt`):** Updated the authoritative inventory with ADR-017, companion UX research, illustration specifications, and deployment guides. Codified the permanent 13-step documentation-first workflow into `AGENTS.md`.
      - **Companion UX Research (`docs/05-RESEARCH/CONNECT_BOX_UX_RESEARCH.md`):** Analyzed consumer smart home companion patterns (Google Fast Pair, eero, TP-Link Tether, Android NSD), derived the 10-stage user journey, and established the calm, non-technical mental model tailored for Bangladeshi parents.
      - **Vector Hero Artwork & Design Token System (`ic_connect_box_hero.xml` & `ILLUSTRATION_SPEC.md`):** Designed and handcrafted a production-grade 240x240dp Android XML Vector Drawable with layered gradients, ambient glow, status LEDs, and protective shield emblem (zero raster blur across all densities). Authored `ILLUSTRATION_SPEC.md` defining strict palette and vector criteria.
      - **Dedicated Manual Connection Route (`ManualConnectBoxRoute.kt` & `ManualConnectBoxScreen.kt`):** Decoupled the manual IP/port entry form from auto-discovery into an isolated secondary route. Strictly adheres to `NetNestSecondaryTopAppBar` (centered title, back arrow, NO subtitle). Features isolated input validation, `/health` diagnostic chip breakdown, and "Save & Connect" action.
      - **Polished Automatic Discovery Screen (`ConnectBoxScreen.kt` in `:feature:setup`):** Features hero first-run state with `ic_connect_box_hero`, calm searching state with animated indicator and timeout fallback, discovered candidate list with targeted verifying spinner (`selectedBox`), card-free empty states (`ic_empty_box`), and quick navigation to manual connect. Complete bilingual localization in English and Bengali.
      - **Real Debian VM Deployment & Live Multicast Verification (`192.168.0.171`):**
        - Verified VirtualBox Bridged Adapter on physical Ethernet/LAN.
        - Installed `avahi-daemon` and `avahi-utils` on the Debian VM via SSH (`root@192.168.0.171`).
        - Deployed `/etc/avahi/services/netnest.service` publishing `_netnest._tcp` on port 8000 with TXT records `name=NetNest Box`, `version=1.0.0`, `api=/api/v1`.
        - Verified Avahi mDNS resolution across LAN from Windows host (`Resolve-DnsName netnest.local` -> `192.168.0.171`).
        - Verified live FastAPI backend `/api/v1/health` responds with HTTP 200 OK (`status: ok`).
      - **Automated Verification:** 100% unit tests passing across all affected modules (`:feature:setup`, `:feature:devices`, `:data:health`, `:app`). Production debug build `.\gradlew assembleDebug` succeeded with Exit Code 0 (874 actionable tasks).
  - **Production-Quality UI/UX Redesign, Material 3 Expressive Compliance & Connect Box Flow Correction (Complete & Verified):**
    - **Single-Focus Dashboard Home State (`DashboardScreen.kt` & `DashboardViewModel.kt`):** Replaced 3 stacked redundant placeholder cards ("Hardware Disconnected", "Family protection inactive", "Protected devices placeholder") with a clean, purposeful, single-focus empty state when unconfigured (`ic_empty_home.xml`), complete with title, description, and prominent "Connect NetNest Box" primary action button. When configured, renders active protection status card ("Protected & Online", emerald status dot, gateway URL, manage button) or unreachable card with a retry probe button.
    - **100% Transparent Vector Artwork Standard (`core:ui`):** Removed all opaque background discs and circular backdrops (`#F3EDF7`, `#F5F3FF`, `#EDE9FE`) from all 6 vector drawables (`ic_connect_box_hero.xml`, `ic_empty_home.xml`, `ic_empty_box.xml`, `ic_empty_devices.xml`, `ic_empty_children.xml`, `ic_empty_activity.xml`). All vectors are now 100% transparent, seamlessly blending into dynamic color palettes, light, and dark themes.
    - **Secondary Top App Bar Subtitle Elimination:** Audited all secondary screens and top bars in `DashboardScreen.kt`, `ConnectBoxScreen.kt`, and `ManualConnectBoxScreen.kt`. Strictly enforced: centered title, back arrow on the left, optional right actions, and **NO subtitle**.
    - **Candidate Duplicate Elimination in Connect Box (`ConnectBoxViewModel.kt`):** Implemented `isSameEndpoint(url1, url2)` normalizing URLs and comparing hostname and port. Filtered configured Box out of auto-discovery candidate results (`state.discoveredBoxes.filterNot { isSameEndpoint(...) }`). A configured Box will never appear as a new "Ready to connect" candidate.
    - **Visible Connection Verification (`ConnectBoxViewModel.kt`):** Tapping "Connect" on a candidate immediately triggers `isSaving = true` and `selectedBox = box` (showing an inline verifying spinner), then executes `probeBoxHealthUseCase(box.baseUrl)`. Connection URL is saved to `AppSettingsRepository` ONLY if the health probe succeeds (HTTP 200 OK & healthy). If the probe fails, sets an unreachable error message and aborts saving.
    - **Dashboard Production UX Redesign & Top Bar Plus Action (Complete & Verified):**
      - **Original Hardware Appliance Vector Artwork (`ic_empty_home.xml` in `:core:ui`):** Redesigned the home hero illustration to accurately depict a modern, compact white plastic NetNest network appliance with rounded corners, subtle lavender/purple accent lines, glowing status LEDs (Power/Online emerald, LAN cyan, DNS violet), and center protective shield emblem. **Completely eliminated all router antenna elements.** 100% transparent background.
      - **Top Bar Plus Action Affordance (`HomeTopAppBar.kt` & `DashboardScreen.kt` in `:feature:dashboard`):** Added an accessible "Add / Switch Box" `IconButton` (`Icons.Default.Add`) to the Home Top App Bar, providing parents an immediate touch affordance (>= 48dp) to pair or switch a NetNest Box at any time directly from the dashboard.
      - **Single-Box Architectural Boundary Honest Documentation (`DASHBOARD_DESIGN_SPECIFICATION.md`):** Formally documented that the NetNest local MVP supports a single active configured Box in `AppSettingsRepository`. The Top Bar "+" action safely triggers the pair/switch flow without inventing unsupported multi-box fleet switching UI.
      - **Refined Unpaired First-Run Screen (`DashboardScreen.kt`):** Replaced oversized full-width button with a well-proportioned, centered Material 3 button ("Pair a Box" / "বক্স সংযুক্ত করুন", height 48dp, rounded 20dp). Updated headline to "No NetNest Box paired" / "কোনো নেটনেস্ট বক্স সংযুক্ত নেই" and added calm, reassuring explanatory copy.
      - **Polished Device-Centric Connected Presentation (`DashboardScreen.kt`):** Replaced generic status card with a dedicated hardware appliance card: appliance visual badge, authoritative device identity ("NetNest Box"), emerald green "Online & Protected" status chip backed by real `/health` probe, clean network details without raw URL as headline, and a prominent "Manage Box" action.
      - **Hardened Unreachable State (`DashboardScreen.kt`):** Warning card with clean host display, working "Retry Connection" button with inline progress spinner during live probe, and "Manage Box" fallback.
      - **Bilingual Localization (English & Bengali):** Added string keys in `values/strings.xml` and `values-bn/strings.xml` across all new and updated strings.
      - **Dashboard Connected-State UX Refinement (Complete & Verified):**
      - **Design Specification & Registration (`DASHBOARD_CONNECTED_STATE_REFINEMENT.md`):** Authored Document ID `DES-SPEC-004` establishing single cohesive hardware appliance card, 48x48dp `ic_empty_home.xml` vector thumbnail, verified "Online" / "সক্রিয়" reachability badge (removing unverified protection claims), and bottom footer row with discrete gateway diagnostics and compact 36dp `OutlinedButton`. Registered in `DOCUMENTATION_INVENTORY.txt`.
      - **Elimination of Nested Cards & Visual Noise (`DashboardScreen.kt`):** Replaced nested card-in-card hierarchy with a single `Card` (`RoundedCornerShape(20.dp)`, `1.dp` tonal elevation) resting comfortably on the dashboard background with zero nested container backgrounds.
      - **Hardware Anchor Thumbnail (`DashboardScreen.kt`):** Integrated antenna-free appliance vector artwork `ic_empty_home.xml` into a 48x48dp rounded anchor container (`RoundedCornerShape(12.dp)`), establishing immediate physical hardware identity.
      - **Verified Status Badge & Honest Terminology (`DashboardScreen.kt`, `strings.xml`, `values-bn/strings.xml`):** Updated status badge to a clean emerald dot (7dp) and "Online" / "সক্রিয়" label (`dashboard_home_status_online`). Removed unverified claims ("Online & Protected" / "Protection active") since `/api/v1/health` verifies daemon process health rather than client-side DNS filtering enforcement.
      - **Discrete Diagnostics & Compact Action Footer (`DashboardScreen.kt`):** Positioned secondary gateway diagnostics (`dashboard_home_connected_ip`) in a discrete footnote label on the bottom-left, paired with a compact 36dp M3 `OutlinedButton` with settings icon on the bottom-right (`dashboard_home_manage_box`), meeting M3 Expressive touch-target standards without visually dominating the screen.
      - **Dashboard Unpaired State Refinement & Official Hardware Asset (Complete & Verified):**
        - **Official Hardware Appliance Asset (`img_netnest_box.png` in `:core:ui`):** Embedded the official, realistic white mini-PC appliance hardware render (`img_netnest_box.png`, 779×229, transparent background with soft contact shadow) in `drawable-nodpi/`, replacing vector drawing `ic_empty_home.xml` on the first-run Home tab.
        - **NetNestEmptyState Extensibility (`NetNestEmptyState.kt`):** Added optional `illustrationModifier: Modifier` parameter defaulting to `size(160.dp).padding(bottom = 20.dp)`, enabling custom wide-aspect sizing (`size(width = 240.dp, height = 110.dp)`) while maintaining backwards compatibility across all screens.
        - **Direct Action-Oriented Copy (`strings.xml` & `values-bn/strings.xml`):** Updated `dashboard_home_unpaired_description` to `"Connect your NetNest Box to start protecting your home network"` in English and `"আপনার হোম নেটওয়ার্ক সুরক্ষিত রাখতে নেটনেস্ট বক্স সংযুক্ত করুন"` in Bengali.
        - **Plus Icon on Pair Button (`DashboardScreen.kt`):** Replaced settings icon on the primary "Pair a Box" button with a plus icon (`Icons.Default.Add`), visually aligning with the top app bar add action.
      - **Dashboard Unpaired State Card Container & Pill Button Refinement (Complete & Verified):**
        - **Zero-Elevation Flat Card Container (`DashboardScreen.kt`):** Enclosed the unpaired empty state inside a flat `Card` (`shape = RoundedCornerShape(20.dp)`, `containerColor = MaterialTheme.colorScheme.surface`, `elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)`), eliminating both drop shadows and tonal elevation while providing a clean surface boundary directly over the background.
        - **Updated 3D Appliance Artwork (`img_netnest_box.png`):** Integrated the newly provided 3D NetNest Box appliance artwork featuring the front-facing NetNest brand emblem, floating `+` orb, radiating translucent blue radio waves, and clean contact shadows (889×584, processed with edge noise filtering and optimal 16px bounding box padding).
        - **M3 Pill-Shaped Pair Button (`DashboardScreen.kt`):** Updated the "Pair a Box" button to `shape = CircleShape` (48dp height capsule/pill) with `Icons.Default.Add`, matching modern Material 3 Expressive pill button guidelines.
      - **Dashboard Connected/Paired Card Refinement (Complete & Verified):**
        - **New 3D Appliance Hardware Asset (`img_netnest_box_connected.png` in `:core:ui`):** Embedded the realistic 3D NetNest Box appliance render (isometric view with purple shield emblem, front status LED, and side ventilation holes; 836×583) into `drawable-nodpi/` for the connected card.
        - **Dual Status Chips (Connected + Protected):** Implemented two compact status chips side by side on a single horizontal row directly below "NetNest Box" using `FlowRow`:
          1. **Connected Chip:** Restrained emerald green container with `ic_wifi` vector icon (13dp) and "Connected" / "সংযুক্ত" label, backed by real `/health` reachability probes.
          2. **Protected Chip:** Dedicated `BoxProtectionStatus` model (`PROTECTED`, `NOT_PROTECTED`, `UNAVAILABLE`) with `ic_shield_check` and `ic_shield` icons. In Increment 3, truthfully defaults to `UNAVAILABLE` ("Unavailable" / "অনুপলব্ধ" with neutral surfaceVariant styling) because backend `/api/v1/health` reports process liveness without exposing DNS filtering enforcement (which requires Increment 4 Box Admin JWT auth). When verified active, displays "Protected" / "সুরক্ষিত" in brand violet (`#7C3AED`); when disabled, displays "Not protected" / "সুরক্ষিত নয়" in error styling.
        - **Centered Right Arrow Navigation:** Added centered right arrow `IconButton` (`Icons.AutoMirrored.Filled.ArrowForward`) and full card clickability (`onConnectBox`).
        - **Bilingual Localization:** Added and verified English and Bengali string keys for `dashboard_home_status_protected`, `dashboard_home_status_not_protected`, and `dashboard_home_status_protection_unavailable`.
      - **Sprint 2 Increment 3 Physical-Device Feedback, State Reconciliation & Live-State Fixes (Complete & Verified):**
        - **State Decoupling & Honest Presentation (`ConnectBoxUiState.kt` & `ConnectBoxScreen.kt`):** Completely decoupled configured Box connection state (`BoxConnectionState`: `NOT_CONFIGURED`, `CHECKING`, `REACHABLE`, `UNREACHABLE`) from mDNS discovery state (`BoxDiscoveryStatus`: `IDLE`, `SCANNING`, `COMPLETED_WITH_RESULTS`, `COMPLETED_NO_RESULTS`, `CANCELLED`, `ERROR`). When a configured Box is unreachable, the screen renders an honest `UnreachableConnectionCard` with a retry connection button, inline spinner, host details, and option to search for another Box, eliminating the false "Connected to NetNest Box" banner.
        - **Controlled Discovery Lifecycle & Timeout Fix (`ConnectBoxViewModel.kt` & `NsdBoxDiscoveryRepositoryImpl.kt`):** Fixed auto-discovery so it only initiates on launch if no Box is configured (`configuredUrl == null`). When a Box is configured, candidates are hidden until the user explicitly requests "Search for another Box". In `NsdBoxDiscoveryRepositoryImpl`, the 12s timeout handler now unconditionally emits `DiscoveryState.Results(discoveredMap.values.toList())`, terminating infinite scanning spinners. Active discovery is cancelled immediately on candidate selection, manual connection, or disconnect.
        - **Material 3 Pull-to-Refresh on Dashboard Home (`DashboardScreen.kt`, `DashboardViewModel.kt`, `DashboardUiState.kt`):** Wrapped `HomeTabContent` in Material 3 `PullToRefreshBox(isRefreshing = uiState.isRefreshing, onRefresh = { viewModel.refreshDashboard(isPullToRefresh = true) })`. Added `isRefreshing` and `lastCheckedTimestamp` to `DashboardUiState`.
        - **Lifecycle ON_RESUME Revalidation (`DashboardScreen.kt` & `DashboardViewModel.kt`):** Added a `DisposableEffect` observing `Lifecycle.Event.ON_RESUME` (using `androidx.lifecycle.compose.LocalLifecycleOwner`) to trigger `viewModel.onResumeRevalidate()`. Debounced to > 5s or if currently unreachable, automatically updating Box reachability when parents return to the app without requiring an app restart.
        - **Truthful Protection Copy & Bilingual Parity:** Verified that `/api/v1/health` probes only verify process liveness and not DNS filtering rules; enforced truthful protection label `dashboard_home_status_protection_unavailable` ("Protection unavailable" in English, "সুরক্ষার অবস্থা জানা নেই" in Bengali). Added all corresponding strings in `values/strings.xml` and `values-bn/strings.xml`.
        - **Secondary Top App Bar Rule Preserved:** Verified centered title, back arrow on left, and zero subtitle across all screens.
        - **Automated Verification:**
          - `:feature:setup:testDebugUnitTest`: 6 dedicated new unit tests in `ConnectBoxViewModelTest` covering connection states, retry connection probe, discovery cancellation on connect/disconnect, and explicit candidate search.
          - `:feature:dashboard:testDebugUnitTest`: 34 unit tests passed (including 3 new tests in `DashboardViewModelTest` verifying pull-to-refresh lifecycle and `onResumeRevalidate` debounce).
          - Full project test suite `testDebugUnitTest`: 597 tasks, 100% passed with zero regressions.
       - **Workstream 1: Shared Design System & Navigation Foundations (Complete & Verified):**
         - **M3 Expressive Color Tokens & Semantic Hierarchy (`Color.kt` & `Theme.kt` in `:core:ui`):** Centralized `NetNestExtendedColors` data class providing semantic tokens for `statusOnline`, `statusWarning`, `statusOffline` and their corresponding container and on-container colors for both light and dark themes. Wired into Compose hierarchy via `LocalNetNestExtendedColors` and `MaterialTheme.netnestExtendedColors`.
         - **Elimination of Drop Shadows & Flattened Card Surfaces:** Removed all decorative elevation and drop shadows (`shadowElevation = 8.dp`, `tonalElevation = 3.dp`) from bottom sheets in `OnboardingScreen.kt`, `AuthScreen.kt`, and `ProfileSetupScreen.kt` (flattened with `surfaceContainer` and `0.dp` elevation). Replaced `ElevatedCard` in `DevicesScreen.kt` with flat `Card` (0dp elevation, `containerColor = surfaceContainerLow`).
         - **Semantic Color Replacement in Devices (`DevicesScreen.kt`):** Replaced hardcoded green (`Color(0xFF2E7D32)`) with `MaterialTheme.netnestExtendedColors.statusOnline`.
         - **Hardcoded Google Client ID Removal & Graceful Handling (`AuthScreen.kt`):** Eliminated fallback hardcoded Web Client ID string (`"716828785207-uv0al2jjut5osk85jt1qcp0jca4r7d9b.apps.googleusercontent.com"`). If `default_web_client_id` resource ID is missing or 0, gracefully sets localized error `auth_error_google_client_id_missing` and returns cleanly.
         - **Bilingual Localization:** Added English and Bengali strings for `auth_error_google_client_id_missing` across `values/strings.xml` and `values-bn/strings.xml`.
         - **Navigation & Top App Bar Verification:** Verified that primary tab screens adhere to the primary layout contract (left-aligned title via `NetNestTopAppBar` with bottom navigation) and secondary screens adhere to the secondary contract (`NetNestSecondaryTopAppBar` with centered title, back arrow on left, and zero subtitle).
         - **Build & Test Verification:**
           - `:core:ui:assembleDebug`: BUILD SUCCESSFUL.
           - `:feature:auth:testDebugUnitTest`: 100% passed.
           - `:feature:devices:testDebugUnitTest`: 100% passed.
           - `:app:assembleDebug`: BUILD SUCCESSFUL.
           - Full project `testDebugUnitTest`: 597 tasks, 100% passed with zero regressions.
        - **Workstream 2: Core Journey Consistency & Structural UI/UX Corrections (Complete & Verified):**
          - **Contradictory Tab State Elimination (`DashboardScreen.kt`):** Replaced hardcoded unconnected empty states in `DashboardTab.CHILDREN` and `DashboardTab.ACTIVITY` with dedicated, responsive `ChildrenTabContent` and `ActivityTabContent` composables observing active Box reachability (`!uiState.isBoxConfigured`, `uiState.isBoxConfigured && !uiState.isBoxReachable`, and `uiState.isBoxConnected`).
          - **Standardized 6 UI States Flow:**
            1. **Unconfigured / First-Run (`!isBoxConfigured`):** Renders clean `NetNestEmptyState` with `ic_empty_children`/`ic_empty_activity` and primary "Connect Box" action.
            2. **Unreachable / Offline (`isBoxConfigured && !isBoxReachable`):** Renders "NetNest Box Unreachable" state with host diagnostics, retry connection button, and inline spinner during live probe.
            3. **Connected & Empty / Ready (`isBoxConnected`):** Children tab renders "No Profiles Yet" with "Create Child Profile" CTA button; Activity tab renders "Live DNS Feed Ready" with live "Monitoring Active" emerald pulse chip and "Refresh Activity" action.
            4. **Loading State:** Smooth progress spinners on retry and initial reachability checks.
            5. **Pull-to-Refresh:** Integrated Material 3 `PullToRefreshBox` across both Children and Activity tabs.
          - **Flat Surface Elevation (0dp):** Flattened the connected hardware appliance presentation card in `DashboardScreen.kt` to `defaultElevation = 0.dp`.
          - **Bilingual Localization (English & Bengali):** Added string keys in `values/strings.xml` and `values-bn/strings.xml` across all new and updated strings (`dashboard_children_connected_empty_title`, `dashboard_children_connected_empty_desc`, `dashboard_children_create_profile_button`, `dashboard_children_unreachable_title`, `dashboard_children_unreachable_desc`, `dashboard_activity_connected_empty_title`, `dashboard_activity_connected_empty_desc`, `dashboard_activity_monitoring_active`, `dashboard_activity_refresh_button`, `dashboard_activity_unreachable_title`, `dashboard_activity_unreachable_desc`).
          - **Automated Verification:**
            - `:feature:dashboard:testDebugUnitTest`: Updated `DashboardConnectedStateStringsTest` verifying all new resource IDs and bilingual string values; 100% passing.
            - Full project `testDebugUnitTest` (723 tasks): 100% passed with zero regressions across all 29 modules.
            - Full project `:app:assembleDebug`: BUILD SUCCESSFUL in 35s.
- **Documentation Reviewed:** `PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md` (v4.5 Full Product Production Roadmap & Engineering Master Plan), `DECISIONS.md`, `ADR-017-ROOM-OFFLINE-FIRST-ARCHITECTURE.md`, `SPRINT-02-PLAN.md`, `SPRINT-02-AUDIT-REPORT.md`, `CONNECT_BOX_UX_RESEARCH.md`, `ILLUSTRATION_SPEC.md`, `DESIGN_SPECIFICATION_V2.md`, `DASHBOARD_DESIGN_SPECIFICATION.md`, `DASHBOARD_CONNECTED_STATE_REFINEMENT.md`.
- **Build/Test Evidence:** All unit tests passing project-wide (`testDebugUnitTest` passing with Exit Code 0, 723 actionable tasks). Production debug build `assembleDebug` passing with Exit Code 0. Backend pytest passing with Exit Code 0 (38 passed, 2 warnings).
- **Sprint 2 Status:** WORKSTREAM 2 COMPLETE & VERIFIED. Core Journey Consistency & Structural UI/UX Corrections delivered with contextual Box-connected states, pull-to-refresh on Children/Activity tabs, 0dp flat elevations, and 100% automated test pass rate. Ready for owner physical-device verification.
## Phase 8 Feature-by-Feature Implementation Rule
Every feature MUST be implemented end to end (UI, domain logic, backend/API integration, database, authentication, authorization, error handling, tests).
- A fresh documentation review is required before every feature.
- Mock implementations must never be described as verified live integrations.
- The next feature cannot begin until the owner explicitly accepts the current feature.

## Rule

Never mark a component complete because code merely exists. Completion requires passing its relevant tests and acceptance criteria.
