# ADR-017 — Room as Local Source of Truth and Offline-First Architecture

**Status:** APPROVED  
**Date:** 2026-10-15  
**Context:** NetNest Android Application (Phase 8, Sprint 2 and beyond)  
**Deciders:** NetNest Engineering & Architecture  

---

## 1. Context & Problem Statement

The initial prototype design of NetNest Android treated Room as an ephemeral cache while treating remote APIs as the direct source of truth for UI display. In mobile environments—especially for home network appliances operating over local Wi-Fi and intermittent cloud connectivity—this direct-remote approach creates fragile user experiences: blank screens during network blips, race conditions between background refreshes and UI composition, and loss of responsiveness when a parent manages policies or inspects device state.

Furthermore, NetNest operates under a **Hybrid Local-First Architecture** (ADR-015) spanning three distinct authority boundaries:
1. **NetNest Cloud (Supabase/Firebase)**: Authoritative remote owner of parental identity, cloud profile, family roles, and account metadata.
2. **NetNest Box (Local Appliance / AdGuard)**: Authoritative remote owner of network devices, policy definitions, filtering rules, and schedule enforcement.
3. **Android Client**: The primary management interface operated by the parent.

To guarantee resilience, predictability, and immediate UI responsiveness across all connection states, the application architecture must formally establish Room as the **local source of truth** for persisted UI data while maintaining clear remote authority boundaries.

---

## 2. Decision

**Room is the Android application's local source of truth for persisted UI data. All new persisted features must be designed offline-first.**

The remote endpoints (Supabase Cloud and NetNest Box API) remain the authoritative **remote owners** of their respective domains. However, inside the Android client, the presentation layer (ViewModels and Composables) must never consume or await remote network responses directly for persisted data. Instead, UI data flows strictly from Room streams (`Flow<T>`), and remote synchronization writes into Room before reaching the UI.

---

## 3. Architecture Principles

### 3.1 Principle A — Data Access & Dependency Boundaries
- **Unidirectional Reactive Data Flow**: ViewModels and Compose screens observe local persisted data strictly through repository interfaces exposing Room-backed streams (`Flow<T>`).
- **Remote-to-Room-to-UI**: Remote API responses for locally persisted entities must flow through data-layer repositories, validate or map schemas, and upsert directly into Room. Room then emits updated data to observing ViewModels via reactive Flows.
- **Strict Clean Architecture Boundaries**:
  - `:domain:*` modules define entity models, repository interfaces, and use cases. They have zero dependencies on Room, SQLite, Retrofit, or Android framework types.
  - `:data:*` modules implement repository interfaces, own Room database instances, entities, DAOs, and network clients.
  - `:feature:*` modules depend only on `:domain` and `:core:ui`. Feature ViewModels consume domain repository interfaces/use cases and must never import Room or Retrofit types directly.
- **Selective Room Modularization**: Room dependencies and schemas belong in `:core:database` and concrete `:data:*` modules. Room dependencies are **not** added indiscriminately to feature or domain modules.

### 3.2 Principle B — Authoritative Data Ownership Matrix

To prevent dual-master divergence and conflicting writes, every data category has a single authoritative remote owner:

| Data Category | Authoritative Remote Owner | Local Android Source of Truth | Cache / Persistence Strategy |
|---|---|---|---|
| **Parent Identity & Profile** (UID, display name, family role, avatar URL, provider) | **NetNest Cloud** (Firebase Auth + Supabase DB) | Room (`UserProfileEntity`) + In-memory session | Prefetched on auth; persisted in Room; synchronized via `SyncUserProfileUseCase`. Read offline. |
| **Box Connection Settings** (Box IP, normalized base URL, discovery method) | **App-Owned** (Local Android Client) | DataStore / Room (`BoxConnectionConfig`) | Persisted locally on device; isolated per host; retained across sessions until explicit disconnect or reset. |
| **Box Health & Reachability** (latency, API status, DNS engine state) | **NetNest Box** (`/api/v1/health`) | Transient In-Memory State (`StateFlow`) | **Never persisted as current truth in Room**. Real-time probe results represent instantaneous health; cached health must be explicitly labeled `Stale / Offline`. |
| **Local Admin Auth Token** (JWT session) | **NetNest Box** (`/api/v1/auth/login`) | Encrypted DataStore / Keystore | Host-scoped token storage. Invalidation occurs on host change or 401. Never treated as proof of current authorization without validation. |
| **Network Devices** (MAC, IP, name, assigned profile, blocked status) | **NetNest Box** (`/api/v1/devices`) | Room (`DeviceEntity`) | Offline-read supported; Box-authoritative sync; optimistic UI updates for user actions backed by outbox/pending-sync state. |
| **Child Profiles & Policies** (Bedtime, blocking rules, category filters) | **NetNest Box** (`/api/v1/profiles`, `/api/v1/policies`) | Room (`ProfileEntity`, `PolicyEntity`) | Offline-read supported; updates staged locally with pending sync flags and reconciled upon Box reconnection. |
| **DNS Activity Logs** (Raw query history, real-time requests) | **NetNest Box** (`/api/v1/activity`) | In-Memory Only | Streamed on demand; excluded from persistent local Room storage to prevent unbounded disk growth and privacy leakage. |

### 3.3 Principle C — Offline Behavior, Synchronization & Error Handling
1. **Offline Availability**:
   - Previously synchronized profiles, devices, and policies remain viewable when disconnected from LAN or internet.
   - UI states must explicitly distinguish between `Loading`, `Content (Live)`, `Content (Stale / Offline)`, and `Error`.
2. **Explicit Synchronization Semantics**:
   - Background or foreground refresh fetches remote state, performs diffing/reconciliation, and writes to Room.
   - If a sync fails due to network outage, Room retains existing data; the repository surfaces a non-fatal `SyncStatus.Offline` or `SyncStatus.Failed(error)` event while the UI continues rendering Room data.
3. **Mutations and Pending Sync**:
   - User modifications that support offline execution (e.g. toggling device protection) update Room immediately with an explicit `SyncStatus.PENDING_SYNC` flag (optimistic update).
   - A dedicated synchronization worker or repository sync loop executes the remote API mutation.
   - On success: The entity in Room is marked `SyncStatus.SYNCED` with the server-returned timestamp and ID.
   - On server validation failure (4xx): The local change is rolled back or flagged as `SyncStatus.CONFLICT_ERROR` with actionable parent remediation (never silently dropped).
4. **WorkManager Usage**:
   - WorkManager is reserved for **persistent, deferrable background sync** (e.g., periodic device reconciliation, syncing queued policy mutations after prolonged disconnection).
   - Interactive, user-initiated actions (e.g. tapping "Save" in UI) use coroutines within `viewModelScope` with immediate feedback and timeout policies, falling back to WorkManager enqueueing only if background execution is required.
5. **Session & Security Teardown**:
   - Per approved security policies (ADR-009, ADR-015), logging out of a NetNest Box or cloud account clears sensitive cached records from Room (`clearAllTables()`), while non-sensitive connection configurations (saved Box host IP) remain in DataStore.

---

## 4. Consequences & Impact

### Positive
- **Instant UI Rendering**: Screens load instantly from Room without waiting for LAN ping or Cloud HTTP round-trips.
- **Robust Offline Resilience**: Parents can review child profiles, device assignments, and active policies even when away from home or during network outages.
- **Predictable Data Flow**: Eliminates duplicate network calls, fragmented in-memory caches, and UI state tearing.
- **Testability**: Presentation layers can be tested against in-memory Room databases or fake repository streams with zero network mocks.

### Negative / Trade-offs
- **Schema Migrations**: Schema updates to local tables require explicit Room migration strategies (`AutoMigration` or manual `Migration`).
- **Sync Complexity**: Handling optimistic updates, outbox queuing, and server conflicts requires disciplined repository design compared to raw fire-and-forget network calls.

---

## 5. Compliance & Implementation Strategy

- **Increment 3 (Connect Box)**:
  - Connection configuration (manual IP, base URL) is persisted in `AppSettingsRepository` (DataStore / Room).
  - Reachability check (`/health`) is transient in-memory state; it is **not** written to Room as permanent reachability.
  - Box authentication token is host-scoped and isolated.
- **Increment 4+ (Devices, Profiles, Policies)**:
  - All entities are modeled in Room tables with sync metadata (`updatedAt`, `syncState`).
  - Read queries return `Flow<List<T>>` directly from Room DAOs.
  - Remote fetch operations upsert into Room.
