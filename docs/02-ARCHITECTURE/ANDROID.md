# NetNest — Android Architecture

**Version:** 1.0  
**Status:** Production Baseline  
**Platform:** Android  
**Architecture:** Multi-Module + Feature-Based Clean Architecture + MVVM  
**UI:** Jetpack Compose

---

## 1. Architecture Decision

NetNest Android application will use:

> **Multi-Module + Feature-Based Clean Architecture + MVVM + Jetpack Compose**

These are complementary architectural decisions:

- **Multi-Module** defines project/module boundaries.
- **Feature-Based Architecture** organizes the application around product capabilities.
- **Clean Architecture** defines dependency and responsibility boundaries.
- **MVVM** is used inside the presentation layer.
- **Jetpack Compose** is used for UI development.

This architecture is the production baseline for the Android application.

---

## 2. Technology

The Android application should use:

- Kotlin
- Jetpack Compose
- Android Jetpack
- ViewModel
- Kotlin Coroutines
- Kotlin Flow / StateFlow
- Navigation
- Hilt for dependency injection
- Retrofit or equivalent HTTP client
- Kotlinx Serialization or equivalent JSON serialization
- Android Keystore for secure credential/token storage
- JUnit
- Compose UI testing
- Android instrumentation testing

Exact library versions must be selected from currently supported stable releases during implementation.

---

## 3. Application Responsibility

The NetNest Android application is the parent/admin control interface.

The Android application does NOT perform DNS filtering itself.

The NetNest Box is responsible for:

- DNS filtering
- Policy enforcement
- Schedule enforcement
- Device/profile management
- Activity collection
- Local data storage
- Backend API
- AdGuard Home integration

The Android application is responsible for:

- Cloud identity authentication (Parent Account)
- Local NetNest Box pairing and authentication
- Setup
- Device management
- Profile management
- Policy configuration
- Schedule configuration
- Activity viewing
- System status
- Parent-facing UX

---

## 4. Main Product Features

The Android application must support:

### Setup

- Discover NetNest Box
- Connect to NetNest Box
- Authenticate
- Configure initial settings
- Guide the parent through router DNS configuration
- Verify DNS configuration
- Discover connected devices

### Dashboard

- System status
- Number of devices
- Active profiles
- Active policies
- Current restrictions
- Recent activity
- DNS/service health

### Devices

- Device discovery
- Device listing
- Device naming
- Device details
- Device registration
- Device profile assignment
- Device enable/disable state

### Profiles

- Create child profile
- Edit child profile
- Delete child profile
- Assign devices
- Configure profile policies
- Configure schedules

### Policies

- Domain blocking
- Domain allowing
- Category blocking
- Custom rules
- Parental protection
- Safe browsing where supported
- Safe search where supported
- Policy enable/disable

### Schedules

- Daily schedule
- Weekly schedule
- Bedtime
- Study time
- Custom schedule
- Cross-midnight schedule
- Schedule enable/disable
- Temporary override

### Activity

- DNS activity
- Blocked requests
- Allowed requests
- Device activity
- Category information
- Timestamp
- Policy/rule source where available

### System Status

- NetNest availability
- DNS service status
- Backend status
- Storage status
- Network status
- Uptime
- Version information

---

# 5. Multi-Module Architecture

The Android project should use a modular structure.

Recommended structure:

```text
android/
├── app/
│
├── core/
│   ├── common/
│   ├── network/
│   ├── security/
│   └── ui/
│
├── domain/
│   ├── model/
│   ├── repository/
│   └── usecase/
│
└── feature/
    ├── setup/
    ├── auth/
    ├── dashboard/
    ├── devices/
    ├── profiles/
    ├── policies/
    ├── schedules/
    ├── activity/
    └── systemstatus/
```

The exact Gradle module naming may use the project's preferred convention, but the responsibility boundaries must remain equivalent.

---

# 6. Module Responsibilities

## app

The `app` module is the application composition root.

Responsibilities:

- Application startup
- Navigation composition
- Dependency injection composition
- Feature wiring
- Application-level configuration
- Manifest configuration

The `app` module must NOT become a dumping ground for business logic.

Business logic belongs in the appropriate domain or feature module.

---

## core/common

Contains shared non-feature-specific functionality.

Examples:

- Result types
- Common extensions
- Common constants
- Date/time utilities
- Shared error models
- Common coroutine utilities
- General helper functionality

Do not put feature-specific business logic here.

---

## core/network

Contains shared networking infrastructure.

Responsibilities:

- HTTP client
- API configuration
- Serialization
- Interceptors
- Network error mapping
- Request/response infrastructure
- Connectivity handling

It should not contain feature-specific business rules.

---

## core/security

Contains security-related Android functionality.

Responsibilities:

- Secure token storage
- Android Keystore integration
- Credential protection
- Secure session storage
- Security-related utilities

Sensitive information must not be stored using plain SharedPreferences.

---

## core/ui

Contains reusable UI components.

Examples:

- Common buttons
- Input components
- Loading components
- Error components
- Dialogs
- Common screens
- Theme
- Typography
- Reusable design components

Feature-specific UI should remain inside the relevant feature module.

---

# 7. Domain Module

The domain module contains application business logic and abstractions.

Structure:

```text
domain/
├── model/
├── repository/
└── usecase/
```

## domain/model

Contains business models.

Examples:

```text
Device
Profile
Policy
Schedule
ActivityEvent
SystemStatus
AuthSession
```

Domain models should not depend on:

- Compose
- Android UI
- Retrofit
- Room
- Concrete API DTOs
- AdGuard implementation details

---

## domain/repository

Contains repository interfaces.

Example:

```kotlin
interface DeviceRepository {
    suspend fun getDevices(): Result<List<Device>>
    suspend fun registerDevice(deviceId: String): Result<Device>
    suspend fun assignProfile(
        deviceId: String,
        profileId: String
    ): Result<Unit>
}
```

The domain layer defines the contract.

Concrete implementations belong in the data layer.

---

## domain/usecase

Contains application use cases.

Examples:

```text
GetDevicesUseCase
RegisterDeviceUseCase
AssignProfileUseCase
CreateProfileUseCase
UpdatePolicyUseCase
CreateScheduleUseCase
GetActivityUseCase
GetSystemStatusUseCase
```

Use cases should represent meaningful application operations.

Avoid creating useless use cases that only wrap one function without adding domain value.

---

# 8. Feature-Based Organization

The application should be organized around product features.

Recommended features:

```text
feature/
├── setup/
├── auth/
├── dashboard/
├── devices/
├── profiles/
├── policies/
├── schedules/
├── activity/
└── systemstatus/
```

Each feature owns its presentation and feature-specific data implementation.

---

# 9. Feature Internal Structure

A feature should follow a consistent structure.

Example:

```text
feature/devices/
├── presentation/
│   ├── DeviceScreen.kt
│   ├── DeviceViewModel.kt
│   └── DeviceUiState.kt
│
├── domain/
│   ├── GetDevicesUseCase.kt
│   └── AssignProfileUseCase.kt
│
└── data/
    ├── DeviceRepositoryImpl.kt
    ├── DeviceApi.kt
    └── DeviceDto.kt
```

Depending on the final project dependency graph, shared domain use cases may live in the global `domain` module instead.

The important requirement is clear responsibility separation.

---

# 10. Clean Architecture

The application follows:

```text
Presentation
      ↓
Domain
      ↓
Data
```

Detailed flow:

```text
Compose UI
      ↓
ViewModel
      ↓
Use Case
      ↓
Repository Interface
      ↓
Repository Implementation
      ↓
Remote API / Local Storage
```

---

## Presentation Layer

Contains:

- Compose UI
- ViewModels
- UI state
- UI events
- Navigation-facing presentation logic

Presentation must not directly access the API client.

---

## Domain Layer

Contains:

- Business rules
- Use cases
- Domain models
- Repository interfaces

Domain must remain independent from Android UI and concrete infrastructure.

---

## Data Layer

Contains:

- Repository implementations
- API clients
- DTOs
- Data mapping
- Local storage
- Network data sources

The data layer implements contracts defined by the domain layer.

---

# 11. Presentation Layer

Jetpack Compose is the primary UI framework.

Screens should be mostly declarative.

Example:

```kotlin
@Composable
fun DevicesScreen(
    uiState: DevicesUiState,
    onEvent: (DevicesEvent) -> Unit
) {
    // UI rendering
}
```

The screen should render state and send user events.

Business logic should not be embedded inside Composable functions.

---

# 12. ViewModel Architecture

Each major screen/feature should have an appropriate ViewModel.

Example:

```kotlin
class DevicesViewModel(
    private val getDevicesUseCase: GetDevicesUseCase
) : ViewModel() {

    private val _uiState =
        MutableStateFlow(DevicesUiState())

    val uiState: StateFlow<DevicesUiState> =
        _uiState.asStateFlow()
}
```

ViewModels are responsible for:

- Loading data
- Calling use cases
- Handling UI events
- Managing UI state
- Handling errors
- Coordinating screen-level operations

ViewModels must NOT:

- Contain raw SQL
- Directly implement HTTP requests
- Depend on Compose UI
- Contain repository implementation details

---

# 13. UI State

Screens should expose explicit UI states.

Example:

```kotlin
data class DevicesUiState(
    val isLoading: Boolean = false,
    val devices: List<Device> = emptyList(),
    val error: UiError? = null
)
```

The UI should explicitly handle:

```text
Loading
Success
Empty
Error
```

Avoid ambiguous state handling.

---

# 14. Data Layer

The data layer communicates with NetNest Box.

Typical flow:

```text
Android App
    ↓
HTTP API
    ↓
NetNest FastAPI Backend
    ↓
Service Layer
    ↓
Database / AdGuard / System Services
```

The Android application must use the documented API contract.

API contract source:

```text
/docs/03-IMPLEMENTATION/API.md
```

Do not invent API endpoints during Android implementation if they are already defined in the API documentation.

---

# 15. Repository Pattern

Repositories abstract data sources from the rest of the application.

Example:

```kotlin
interface ProfileRepository {
    suspend fun getProfiles(): Result<List<Profile>>

    suspend fun createProfile(
        profile: Profile
    ): Result<Profile>

    suspend fun updateProfile(
        profile: Profile
    ): Result<Profile>
}
```

Implementation:

```text
ProfileRepository
        ↓
ProfileRepositoryImpl
        ↓
ProfileApi
        ↓
NetNest Backend
```

Repositories are responsible for:

- Data retrieval
- Data mapping
- Error mapping
- Remote/local coordination where required

Repositories should not contain UI logic.

---

# 16. API Communication

The application communicates with the NetNest backend through the documented REST API.

Base API:

```text
/api/v1
```

API responsibilities include:

- Authentication
- Devices
- Profiles
- Policies
- Schedules
- Activity
- System status
- Administration

The API contract is defined in:

```text
docs/03-IMPLEMENTATION/API.md
```

Every API response should be mapped into appropriate application/domain models.

Do not expose backend DTOs directly throughout the UI.

---

# 17. Authentication

Authentication is local to the NetNest system.

The Android application should:

1. Connect to NetNest.
2. Authenticate using the admin credential.
3. Receive a session/token.
4. Store sensitive token material securely.
5. Attach the token to authorized requests.
6. Handle token/session expiry.
7. Require re-authentication when necessary.

**Future Architecture (Hybrid Local-First):**
- Parent Account / Cloud identity is an additional identity context.
- Local NetNest Box authentication remains required for local network-control operations.
- Secure pairing between the app and Box is future design/TBD.
- The exact relationship between cloud identity and local Box credentials is not yet specified.

Sensitive credentials must not be:

- Logged
- Hardcoded
- Stored in plaintext
- Included in analytics
- Stored in ordinary preferences

Use Android Keystore-backed secure storage.

---

# 18. Local Storage & Offline-First Architecture (ADR-017)

Room is the Android application's local source of truth for persisted UI data. All new persisted features must be designed offline-first.

### Data Access Principles
- **Room as Local SSOT:** ViewModels and Compose screens observe local persisted data strictly through repository interfaces exposing Room-backed reactive streams (`Flow<T>`).
- **Remote-to-Room-to-UI Flow:** Remote API responses (from NetNest Box or NetNest Cloud) flow through repositories into Room before reaching the UI. The presentation layer never consumes remote responses directly for persisted data.
- **Dependency Boundaries:** Domain models remain pure Kotlin without Room or Retrofit dependencies. Room entities and DAOs reside in `:core:database` and concrete `:data:*` modules.

### Authoritative Data Ownership Boundaries
- **NetNest Cloud Authoritative:** Parent Account, display name, family role, avatar URL, provider identity. Synced into Room (`UserProfileEntity`) and in-memory session.
- **NetNest Box Authoritative:** Network Devices, Child Profiles, Policies, Rules, Schedules. Synced into Room (`DeviceEntity`, etc.).
- **App-Owned Local Settings:** Box connection configuration (validated Box base URL, manual IP, discovery method) stored in DataStore / Room.
- **Transient Real-Time Health:** Box reachability and health checks (`/health`) are transient in-memory state (`StateFlow`), never persisted as current truth in Room.
- **Activity History:** DNS query logs remain in-memory only; never persisted in Room.

### Offline Resilience & Synchronization
- Previously synchronized data remains viewable offline. UI states explicitly model `Loading`, `Content (Live)`, `Content (Stale / Offline)`, and `Error`.
- Local mutations staged while offline use optimistic updates with pending-sync flags (`SyncStatus.PENDING_SYNC`) and are reconciled upon reconnection.
- WorkManager is reserved for persistent, deferrable background sync tasks.
- Logging out clears sensitive Room tables (`clearAllTables()`) while preserving non-sensitive connection settings.

---

# 19. Networking and Discovery

Initial setup needs to discover NetNest on the local network.

Possible mechanisms include:

- mDNS
- Local network discovery
- Known local endpoint
- QR/setup information if implemented

The final mechanism must be verified during implementation.

The application should provide a fallback path if automatic discovery fails.

Example user experience:

```text
Discover NetNest
      ↓
Connect
      ↓
Authenticate
      ↓
Verify Network
      ↓
Continue Setup
```

Discovery failure must produce a useful recovery message.

Do not show raw networking errors to normal users unless necessary.

---

# 20. Feature Communication

Feature modules should not directly access another feature's internal implementation.

For example:

```text
Devices
Profiles
Policies
Schedules
```

should communicate through:

- Domain contracts
- Shared domain models
- Navigation routes
- Public feature interfaces
- Application-level orchestration where required

Avoid:

```text
Feature A → Feature B internal ViewModel
```

Avoid circular dependencies.

---

# 21. Dependency Rules

The following rules are mandatory.

### Rule 1

UI must not directly call API clients.

### Rule 2

UI must not directly access repositories.

### Rule 3

ViewModels must not contain database implementation.

### Rule 4

Domain must not depend on Compose.

### Rule 5

Domain must not depend on concrete networking libraries.

### Rule 6

Feature modules must not create circular dependencies.

### Rule 7

Shared functionality belongs in appropriate core/domain modules.

### Rule 8

Feature-specific implementation should remain inside its feature module.

### Rule 9

The app module is the composition root.

### Rule 10

Business logic must not be hidden inside Composable functions.

---

# 22. Core Module Rules

`core/common`

Contains general shared utilities.

`core/network`

Contains networking infrastructure.

`core/security`

Contains secure storage and security infrastructure.

`core/ui`

Contains reusable UI components and theme.

Do not use `core` as a dumping ground.

If functionality is only useful to one feature, keep it inside that feature.

---

# 23. Navigation

Navigation should be implemented using Jetpack Navigation Compose or the project's approved navigation solution.

Recommended high-level destinations:

```text
Setup
Auth
Dashboard
Devices
Profiles
Policies
Schedules
Activity
System Status
Settings
```

Navigation arguments should use stable identifiers rather than passing large objects through navigation.

Example:

```text
devices/{deviceId}
profiles/{profileId}
policies/{policyId}
```

The destination can load the authoritative data using the identifier.

---

# 24. Error Handling

Errors must be represented explicitly.

Possible categories:

```text
NetworkUnavailable
AuthenticationFailed
SessionExpired
DeviceNotFound
ValidationError
ServerError
DiscoveryFailed
Timeout
DnsConfigurationError
UnknownError
```

The UI must convert technical errors into understandable user-facing messages.

Example:

Bad:

```text
HTTP 500 Internal Server Error
```

Better:

```text
NetNest could not complete the request.
Please check that the NetNest Box is powered on and connected.
```

Debug logs may contain technical details, but production UI should remain user-friendly.

---

# 25. Security

Android security requirements include:

- Android Keystore for sensitive secrets
- Secure session/token storage
- No plaintext passwords
- No hardcoded credentials
- No sensitive logs
- Minimal Android permissions
- Input validation
- Safe URL/network handling
- Secure API communication where supported
- Session expiry
- Authentication state protection

The application must not request unnecessary permissions.

---

# 26. Android Permissions

Only required permissions should be requested.

Potential permissions depend on the final implementation.

Examples may include:

- Local network access
- Network state information

Avoid:

- Contacts
- SMS
- Location
- Camera
- Microphone
- Photos
- Social login permissions

unless a future feature explicitly requires them.

The current NetNest product does not require these permissions for its core functionality.

---

# 27. UX Requirements

The application is intended for parents, not network engineers.

UX should prioritize:

- Simple wording
- Clear status
- Clear actions
- Minimal technical jargon
- Useful error recovery
- Confirmation for destructive actions
- Predictable navigation
- Visible loading state
- Clear success state
- Clear failure state

Do not expose unnecessary backend/network complexity.

---

# 28. Setup UX

The setup flow should guide the parent through the complete installation.

Recommended flow:

```text
1. Power on NetNest
2. Connect NetNest to router LAN
3. Open NetNest App
4. Discover NetNest
5. Connect to NetNest
6. Authenticate
7. Identify NetNest local IP
8. Guide parent through router DNS configuration
9. Verify DNS configuration
10. Discover connected devices
11. Register/name devices
12. Create child profiles
13. Assign devices
14. Configure policies
15. Configure schedules
16. Finish setup
```

The application should provide router-specific instructions where feasible.

The application should verify whether DNS traffic is actually reaching NetNest before declaring setup successful.

---

# 29. Testing Strategy

Android testing must include:

## Unit Tests

Test:

- Use cases
- ViewModels
- State transformations
- Validation
- Error mapping
- Repository behavior

## Repository Tests

Test:

- API success
- API failure
- Mapping
- Authentication errors
- Network failures

## API Integration Tests

Verify Android client compatibility with the NetNest backend.

## Compose UI Tests

Test:

- Setup flow
- Login
- Dashboard
- Device management
- Profile management
- Policy configuration
- Schedule configuration
- Activity
- Error states

## Architecture Tests

Verify:

- Dependency boundaries
- No forbidden dependencies
- No feature circular dependencies

## Security Tests

Verify:

- Sensitive values are not logged
- Token storage is secure
- Session expiration works
- Unauthorized API requests are handled correctly

---

# 30. Build and Dependency Management

The project should use a reproducible Gradle build.

Requirements:

- Version-controlled Gradle configuration
- Version catalog where appropriate
- Stable dependency versions
- No unnecessary dependencies
- Dependency updates reviewed
- Release builds reproducible

Avoid adding a library simply because it provides a small convenience feature.

Every major dependency should have a clear purpose.

---

# 31. Code Quality

The Android codebase should maintain:

- Kotlin coding conventions
- Consistent naming
- Small focused classes
- Clear responsibilities
- No duplicated business logic
- No dead code
- No unnecessary abstractions
- No giant ViewModels
- No giant Composable functions
- No hardcoded credentials
- No magic configuration values where avoidable

Use static analysis/linting where appropriate.

---

# 32. State and Concurrency

Use Kotlin Coroutines and Flow/StateFlow.

UI state should be lifecycle-aware.

Avoid:

- Blocking the main thread
- Unstructured background work
- Coroutine leaks
- Shared mutable state without synchronization

Long-running or asynchronous work must have explicit lifecycle ownership.

ViewModels should use their lifecycle-aware coroutine scope.

---

# 33. Offline and Failure Behavior

The Android application must handle temporary backend/network failure gracefully.

Examples:

```text
NetNest offline
Network disconnected
Backend unavailable
DNS service unavailable
Session expired
Request timeout
```

The UI should:

1. Detect the failure.
2. Show a clear message.
3. Provide a recovery action where appropriate.
4. Avoid corrupting local UI state.
5. Retry only when retry is safe.

Do not silently assume a configuration change succeeded.

After a mutation, the application should verify the authoritative backend state where appropriate.

---

# 34. Logging

Logs must be useful for debugging without exposing sensitive information.

Never log:

- Passwords
- Authentication tokens
- Session secrets
- Sensitive personal data

Logs should include useful technical context such as:

```text
Feature
Operation
Success/failure
Error category
Request correlation information where available
```

Production logging must remain privacy-conscious.

---

# 35. Architecture Quality Gate

The Android implementation is considered architecturally acceptable only when:

- Multi-module structure is implemented.
- Feature-based organization is maintained.
- Clean Architecture boundaries are respected.
- MVVM is used for presentation.
- Compose is used for UI.
- UI does not call API directly.
- ViewModels do not contain infrastructure logic.
- Domain remains platform-independent where practical.
- Repositories abstract data access.
- Authentication is secure.
- Sensitive storage uses Android Keystore.
- Errors are explicitly modeled.
- Setup flow is complete.
- DNS configuration verification exists.
- Tests cover critical features.
- No feature circular dependencies exist.
- No hardcoded credentials exist.
- No sensitive logs exist.
- API contract matches backend documentation.

---

# 36. Architecture Change Rule

This architecture is the production baseline.

Do not change:

```text
Multi-Module
Feature-Based
Clean Architecture
MVVM
Jetpack Compose
```

without a documented architectural reason.

If a change becomes necessary:

1. Identify the problem.
2. Explain why the current architecture cannot solve it cleanly.
3. Evaluate impact.
4. Update the relevant architecture documentation.
5. Update affected implementation documents.
6. Update tests.
7. Record the decision in:

```text
docs/00-START-HERE/DECISIONS.md
```

Do not silently introduce a different architecture.

---

# 37. Source of Truth

Android implementation must follow these documents:

```text
/AGENTS.md
/CLAUDE.md

/docs/00-START-HERE/PROJECT.md
/docs/00-START-HERE/DECISIONS.md

/docs/01-REQUIREMENTS/SRS.md
/docs/01-REQUIREMENTS/SPEC.md

/docs/02-ARCHITECTURE/ARCHITECTURE.md
/docs/02-ARCHITECTURE/ANDROID.md
/docs/02-ARCHITECTURE/BACKEND.md
/docs/02-ARCHITECTURE/DNS.md
/docs/02-ARCHITECTURE/DATABASE.md

/docs/03-IMPLEMENTATION/API.md
/docs/03-IMPLEMENTATION/TESTING.md
/docs/03-IMPLEMENTATION/SECURITY.md
```

When documents conflict, follow the project's documented source-of-truth hierarchy.

Do not silently choose an architecture that contradicts the locked decisions.

---

# 38. Final Android Architecture

The final NetNest Android architecture is:

```text
Android
│
├── Multi-Module Architecture
│
├── Feature-Based Organization
│
├── Clean Architecture
│
├── MVVM
│
└── Jetpack Compose
```

Core dependency flow:

```text
Compose UI
     ↓
ViewModel
     ↓
Use Case
     ↓
Repository Interface
     ↓
Repository Implementation
     ↓
Remote API / Local Storage
```

Final decision:

> **NetNest Android uses Multi-Module, Feature-Based Clean Architecture with MVVM and Jetpack Compose.**
