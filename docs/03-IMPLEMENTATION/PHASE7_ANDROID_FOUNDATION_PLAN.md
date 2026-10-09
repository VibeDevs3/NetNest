# NetNest Phase 7 — Android Foundation Plan

## Goal Description
This document establishes the definitive plan for Phase 7: Android App Foundation. Based on an exhaustive audit of the project documentation, OpenAPI contract, UI prototypes, and actual repository state, it outlines a rigorous, evidence-based strategy to implement the NetNest Android application following the Hybrid Local-First architecture.

## User Review Required
> [!IMPORTANT] 
> **Build Environment Constraints:** The `gradle-daemon-jvm.properties` enforces Java 21 (`toolchainVersion=21`) for the Gradle Daemon. The app requires `compileSdk = 37` to satisfy `core-ktx:1.19.1`. We will upgrade `sourceCompatibility` and `targetCompatibility` to `JavaVersion.VERSION_21` to align with the daemon. `compileSdk` controls API access during the build, while explicitly keeping `targetSdk = 36` prevents Android from applying preview/experimental runtime behavior limits to users.

> [!WARNING]
> **Online-Only Mutations:** Offline mutations are disabled for Phase 7. All changes to protection-affecting configurations (devices, policies, schedules) will require an active connection to the NetNest Box.

---

## Proposed Changes / Architecture Plan

### 1. Executive Summary and Scope
Phase 7 scaffolds the NetNest Android application utilizing an Android-native stack (Retrofit, Hilt, Room). It introduces strict SSOT data separation between the Box and the Android cache, explicitly defines AES/GCM hardware-backed token storage without assuming lockscreen invalidation, and implements the Material 3 Expressive design system. Cloud Identity and Safe Search features are excluded (deferred).

### 2. Evidence and Source Inventory
- **Audit Documents:** `PROJECT_CONTEXT_AUDIT.md`, `UNIFIED_PROJECT_CONTEXT.md`, `DOCUMENTATION_CONFLICTS.md`.
- **API Contract:** `docs/03-IMPLEMENTATION/openapi.yaml` (Local Box REST API).
- **UI/UX:** Prototype HTML exports (`Prototype/`) and Material 3 Expressive guidelines.
- **Android Configuration:** `android/app/build.gradle.kts`, `libs.versions.toml`, `gradle-wrapper.properties` (Gradle 9.4.1), and `gradle-daemon-jvm.properties` (JDK 21).

### 3. Verified Current-State Findings
- **API Capabilities:** Box API exposes `/auth`, `/devices`, `/profiles`, `/policies`, `/schedules`, and `/activity`. (Support for POST/PUT/DELETE is verified across endpoints).
- **Authentication:** `openapi.yaml` mandates `OAuth2PasswordBearer` (JWT) for all endpoints *except* `/health`, `/auth/setup`, and `/auth/login` which have `security: []`.
- **Build Incompatibilities:** Gradle requires JDK 21. Current `build.gradle.kts` specifies Java 11 and `compileSdk = 36`, causing compilation and IDE resolution failures with `core-ktx:1.19.1`.

### 4. Stack Re-Evaluation (Android-Native vs KMP)
- **Networking:** Retrofit + OkHttp. Retrofit offers seamless Coroutines integration, robust annotation-based API contracts, and OkHttp interceptors. Ktor is heavier and unnecessary as we are not sharing KMP domain layers yet.
- **DI:** Hilt (Pinned to `2.51.1`). Hilt provides compile-time safety and integrates natively with ViewModels/Navigation Compose. Dagger 2.51.1 natively supports KSP 2.x and modern Kotlin versions.
- **Database:** Android Room (Pinned to `2.6.1`). Fully native, feature-complete, excellent Flow integration. Both Room and Hilt are fully validated against Kotlin 2.2.10 via KSP.
- **Navigation:** Compose Navigation 3 (Pinned to `3.0.0`). It natively supports type-safe routes using `@Serializable` and pairs perfectly with Kotlin `2.2.10`.
- **KSP Versioning:** The exact KSP version `2.3.9` is pinned as the `com.google.devtools.ksp:symbol-processing-gradle-plugin` to correctly process annotations under Kotlin 2.2.10 (KSP 2.x decoupled format).

### 5. SSOT and Data Ownership Separation
The Android app is **not** the source of truth for protection configurations. 
- **NetNest Box (API/DB):** The authoritative Single Source of Truth (SSOT). It owns devices, profiles, policies, schedules, and activity enforcement.
- **Android Room (Local DB):** A reactive cache (observable data source) purely for fast UI rendering. It mirrors the Box state.

### 6. Offline Reads, Online Mutations, and API Refresh
- **Offline Reads:** ViewModels observe `Flow<T>` from Room. If the Box is unreachable, the UI renders the last known cached data.
- **Stale-Data Indicators:** If background sync fails, the UI displays an "Offline" banner indicating the state may be stale.
- **Refresh Behavior:** Pull-to-refresh triggers a Box sync. Room automatically emits the new state to the UI.
- **Mutation Refresh Strategy:** Because POST/PUT/DELETE API endpoints (e.g. `POST /policies/{id}/rules`) return success codes (e.g. 201/204) rather than the entire updated tree, a successful mutation requires the repository to fire a subsequent background `GET` (e.g. `GET /policies`) to hydrate the Room cache.
- **Mutation Failures:** If offline, the mutation is blocked immediately. If the API errors, a Snackbar alerts the user. The Room cache is strictly untouched.

### 7. Keystore-Backed AES/GCM Token Storage Lifecycle
`EncryptedSharedPreferences` is deprecated. The JWT will be securely stored using `androidx.datastore:datastore-preferences` combined with `AndroidKeyStore`.
- **Key Creation:** A master AES key is generated in `AndroidKeyStore` using `KeyGenParameterSpec` with `PURPOSE_ENCRYPT | PURPOSE_DECRYPT` and `BlockMode.GCM`, `EncryptionPadding.NONE`. *Crucially, we do NOT set `setUserAuthenticationRequired(true)`.* Therefore, lockscreen changes or biometric wipes will *not* silently invalidate the AES key, keeping the background authentication flow reliable.
- **IV Handling:** A unique Initialization Vector (IV) is generated for *every* encryption operation. The payload written to DataStore is serialized as `[IV_LENGTH: 1 byte] + [IV] + [Ciphertext]` encoded in Base64.
- **Recovery/Corruption:** If decryption fails (`AEADBadTagException` due to tampering/corruption), the encrypted DataStore token is explicitly wiped. The user is forced to re-authenticate.
- **Backup Exclusion:** The DataStore file holding the token must be explicitly excluded via `android:dataExtractionRules` so tokens do not migrate to new devices.
- **Cleanup on Expiry:** When a `401 Unauthorized` is received or the user logs out, the DataStore token is cleared, the Room DB is wiped (to prevent data leaks), and the user is routed to the login screen. 

### 8. API Integration Mapping
- `AuthRepository`: `POST /auth/setup`, `POST /auth/login` (Unauthenticated). `GET /auth/me`, `GET /health` (Bearer Auth).
- `DeviceRepository`: `GET/POST /devices`, `GET/PUT/DELETE /devices/{id}`
- `ProfileRepository`: `GET/POST /profiles`, `GET/PUT/DELETE /profiles/{id}`
- `PolicyRepository`: `GET/POST /policies`, `GET/PUT/DELETE /policies/{id}`, `POST /policies/{id}/rules`, `DELETE /policies/rules/{id}`
- `ScheduleRepository`: `GET/POST /schedules`, `GET/PUT/DELETE /schedules/{id}`
- `ActivityRepository`: `GET /activity`, `GET /activity/summary`

---

## 9. Ordered Implementation Tasks

- [ ] **Task 1: Environment & Build Configuration**
  - *Action:* Update `app/build.gradle.kts` to `compileSdk = 37` (keeping `targetSdk = 36`). Update `sourceCompatibility` and `targetCompatibility` to `JavaVersion.VERSION_21`. Setup KSP (`2.3.9`).
  - *Acceptance:* `./gradlew assembleDebug` completes with 0 build errors. `./gradlew lintDebug` produces 0 fatal/error violations.

- [ ] **Task 2: Core Modules & Dependency Injection**
  - *Action:* Create the `:core:*` modules. Wire Hilt `@HiltAndroidApp` (`2.51.1`) in `:app`.
  - *Acceptance:* The dependency graph compiles and a mock string can be successfully `@Inject`ed into `MainActivity`.

- [ ] **Task 3: Design System Base**
  - *Action:* Implement `NetNestTheme` with Violet (`#7C3AED`) and Coral (`#FB7185`), typography, and Navigation Compose (`2.10.2`) foundation.
  - *Acceptance:* Compose `@Preview` validates the color and typography tokens match the HTML UI specification.

- [ ] **Task 4: Secure Datastore & AES/GCM Lifecycle**
  - *Action:* Implement the `AndroidKeyStore` cipher manager (without lockscreen constraints) and token DataStore. 
  - *Acceptance:* Unit tests successfully encrypt a mock token, append the unique IV, and decrypt it. A simulated `AEADBadTagException` triggers the explicit wipe-and-logout sequence.

- [ ] **Task 5: Network, Room & Repositories**
  - *Action:* Implement Retrofit (`2.11.0`), OkHttp (`4.12.0`), Room (`2.6.1`). Map the offline-read/online-write patterns.
  - *Acceptance:* A successful mocked `POST` mutation correctly triggers the follow-up `GET` sync and updates the Room cache.

- [x] **Task 6: Authentication Infrastructure & Interceptors**
  - *Action:* Implement `AuthInterceptor` to inject secure tokens, configure `NetworkModule`, and create `:data:auth` / `:domain:auth` for API integration of `/auth/login` and token lifecycle.
  - *Acceptance:* Unit tests via MockWebServer prove `Authorization: Bearer` is injected without logging secrets, unauthenticated endpoints are excluded, and `401 Unauthorized` triggers token clearance. E2E API tests yield 200 OK.

- [x] **Task 7: Foundation Verification & Integration**
  - *Action:* Verify the end-to-end integration of the Android Foundation layer (DI, Network, Database, Security). Do not implement product UI screens.
  - *Acceptance:*
    1. **Hilt DI:** Core networking, database, and security dependencies are successfully injected into a central component (e.g., a dummy test or entry point).
    2. **Retrofit/OkHttp & Room:** Repositories correctly compile with integrated local (Room) and remote (Retrofit) sources.
    3. **Secure Token Lifecycle:** The authentication interceptor correctly reads from `EncryptedTokenDataStore` without thread-blocking issues.
    4. **Authentication State:** A clear path exists for UI/Navigation to observe token clearance (e.g., on `401 Unauthorized`).
    5. **Navigation Integration:** Navigation Compose infrastructure is present and compiles.
    6. **Error Handling:** Domain `Result` or `Either` types map correctly across layer boundaries.
    7. **Build & Test:** `./gradlew assembleDebug`, `./gradlew lintDebug`, and `./gradlew testDebugUnitTest` complete with 0 errors across all modules.

## 10. Phase 7 Definition of Done
- SDK 37 is utilized strictly for compilation; Java 21 aligns daemon and compilation; versions are strictly pinned to compatible KSP/Kotlin releases.
- Hardware-backed AES/GCM Keystore implementation handles unique IVs and corruption scenarios securely, explicitly avoiding unintended lockscreen invalidation.
- Room acts exclusively as a local cache; SSOT belongs strictly to the Box.
- Real API integration tests confirm 200 OK communication with the Box backend using explicitly documented `OAuth2PasswordBearer` JWT tokens.
- Automated Lint passes with 0 error violations.

---
*Awaiting review and approval to begin execution.*
