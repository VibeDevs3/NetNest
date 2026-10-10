# NetNest Phase 8 — Research and Planning (Final Technical Review)

## 1. Executive Summary and Review Status
This document provides the rigorously reviewed implementation roadmap for Phase 8 (Android Product Features). An independent audit was conducted against the repository's codebase, `openapi.yaml`, `SRS.md`, `libs.versions.toml`, and architectural ADRs. The plan separates verified capabilities from unresolved protocol designs, corrects terminology, and removes unverified assumptions. Phase 8 local features are ready for implementation, pending owner approval of the explicit decisions listed at the end.

## 2. Verified Facts and Evidence
The following claims are strictly supported by the current repository:
- **Phase 7 Completion**: *Partially Verified*. The test `RealBoxApiIntegrationTest.kt` exists. However, due to `adb` being unavailable in the current CLI environment, execution could not be performed in this specific session. The repository history (commit `f5a01c2`) provides historical pass evidence, and the necessary code structure exists.
- **Android Modules**: *Partially Verified*. The `app`, `core:*`, `data:*`, and `domain:*` modules exist. However, **no `:feature:*` modules exist yet**. The claim that `:feature -> :domain <- :data` modules *already exist* was incorrect; it is an architectural rule that will be implemented in Phase 8.
- **Dependency Versions**: *Verified*. `libs.versions.toml` confirms AGP `9.2.1`, Kotlin `2.2.10`, Compose BOM `2026.02.01`, Hilt `2.56.2`, Retrofit `2.11.0`, and Room `2.6.1`.
- **API Endpoints**: *Verified*. `openapi.yaml` confirms `/health`, `/auth/setup`, `/auth/login`, `/devices`, `/profiles`, `/policies`, `/policies/{policy_id}/rules` (POST), `/policies/rules/{rule_id}` (DELETE), `/schedules`, and `/activity`.
- **Cleartext HTTP**: *Verified*. `android:usesCleartextTraffic="true"` is explicitly restricted to `app/src/debug/AndroidManifest.xml` and is not present in the main production manifest.
- **Authentication**: *Verified*. `AuthInterceptor` is implemented to inject Bearer tokens. Token storage uses `androidx.datastore` and `AndroidKeyStore`.

## 3. Conflicts, Assumptions, and Unresolved Questions
- **Navigation 3 Ambiguity**: *Corrected*. The repository (`libs.versions.toml`) pins `androidx.navigation:navigation-compose:2.10.2`. Navigation Compose 2.8+ introduced type-safe routes (`@Serializable`). We must use 2.10.2 with type-safe routes. The colloquial term "Navigation 3" was a misnomer for type-safe routes in Compose.
- **Room as Cache**: *Verified as an Architectural Rule, not a coded feature yet*. Since no UI features exist, Room's role as a cache is an enforced boundary constraint for Phase 8, rather than pre-existing UI logic.
- **Discovery Mechanism**: *Unresolved*. There is no `/discovery` endpoint. The App must rely on mDNS (requiring undefined backend support) or manual IP entry.
- **Requirement IDs**: *Corrected*. The repository's `SRS.md` is a condensed summary and does not contain explicit `REQ-UI-XX` IDs. Task planning has been updated to map directly to `SRS.md > Android` feature sections.

## 4. Architecture and Security Review
- **Cleartext LAN Transport**: The debug build uses cleartext HTTP. For a local MVP, Let's Encrypt DNS-01 validation requires owning a public domain and running a cloud worker to distribute certificates to the local Box—this is operationally excessive. Self-signed TLS introduces severe certificate-trust friction on Android.
  - *Threat Model*: Token interception on a user's private home network.
  - *Recommendation*: Remain on cleartext HTTP for the capstone prototype (Debug only). Explicit owner approval is required to leave this vulnerability in place for testing.
- **Module Boundaries**: The existing Clean Architecture (`:domain` <- `:data`) fully supports Phase 8. We will create the `:feature:*` modules during implementation.

## 5. Cloud Provider Comparison (Evidence Status: Verified Oct 10, 2026)
- **Firebase Authentication** (Source: https://firebase.google.com/pricing):
  - *Pricing/Limits*: $0 for up to 50K MAU (Email/Social). Phone Auth (SMS) is NOT free and requires the pay-as-you-go Blaze plan.
  - *Integration*: Native Google Sign-In, official mature Android SDK. Backend Admin SDK supports FastAPI.
  - *Drawbacks*: Vendor lock-in, data sovereignty concerns.
- **Supabase Auth** (Source: https://supabase.com/pricing):
  - *Pricing/Limits*: $0 for up to 50K MAU. Built-in email sending is strictly limited to 2/hr (requires custom SMTP for production). Project pauses after 1 week of inactivity.
  - *Integration*: Community-led `supabase-kt` SDK. Requires manual OAuth2 intent wiring for Google Sign-In.
  - *Drawbacks*: Inactivity pauses make it risky for prototypes without active traffic.
- **Custom Auth (OIDC/Keycloak)**: Rejected for capstone scope due to operational complexity.

## 6. Discovery, Setup, Authentication, and Pairing Analysis
**Separation of Concerns:**
1. **Local Box Auth**: (Implemented) Grants a local JWT via `POST /auth/login` to manage the Box over LAN.
2. **Cloud Identity**: (Pending) Authenticates the Parent Account against Firebase/Supabase.
3. **Box Ownership / Pairing**: (Pending) Cryptographically binds a Parent Account to a specific Local Box hardware ID.

**Discovery Options:**
- *mDNS (Zeroconf)*: High UX, but flaky across consumer routers with client isolation. Requires Box-side Avahi broadcasting.
- *Manual IP Entry*: Failsafe fallback. Requires no Box-side API changes.
- *Recommendation*: Implement manual IP entry first to unblock Phase 8 Setup.

**Setup Flow vs API**:
- `openapi.yaml` requires `POST /auth/setup` to create the initial admin. If it returns `400 Admin account already exists`, the Box is initialized.
- **Rogue Pairing Threat**: If anyone on the LAN can pair an uninitialized Box, an attacker can hijack it.
- **Proof of Possession**: NetNest is headless. Pairing must require a physical action (e.g., entering a PIN printed on the Box label) to prove physical access. *Do not invent this protocol here; Owner must design it.*

## 7. Corrected Dependency Graph and Proposed Implementation Order
The implementation must follow strict API dependency order. Setup must precede Auth, Auth must precede Dashboard.

1. **Task 8.1: Setup & Discovery** (Find Box -> `POST /auth/setup` if uninitialized).
2. **Task 8.2: Local Authentication UI** (`POST /auth/login` -> Store Local JWT).
3. **Task 8.3: Dashboard Shell** (Requires Local JWT; provides bottom-nav navigation shell).
4. **Task 8.4: Profiles & Policies UI** (Independent domain model; core value).
5. **Tasks 8.5 & 8.6: Devices & Schedules UI** (Depend on Profiles/Policies for assignment).
6. **Tasks 8.7 & 8.8: Activity & System Settings UI** (Standalone observability).

*All tasks can proceed using the Local Box API. Cloud integration is strictly decoupled and can wait.*

## 8. Task-by-Task Implementation Plan and Acceptance Criteria

**Task 8.1: Discovery & Setup Wizard**
- **Requirement Source**: `SRS.md > Android > Discovery`, `Setup wizard`
- **API Dependencies**: `POST /auth/setup`, `GET /health`.
- **Missing API**: No explicit `/discovery` endpoint.
- **UI States**: IP Entry Form, Loading, Error (Connection Refused), Success.
- **Security**: Validates IP input.
- **Criteria**: User enters Box IP. App checks `/health`. If successful, app attempts `POST /auth/setup`. If `400` is returned, Box is initialized (proceed to Login).

**Task 8.2: Local Authentication UI**
- **Requirement Source**: `SRS.md > Android > Dual Authentication (Local Box)`
- **API Dependencies**: `POST /auth/login`.
- **UI States**: Idle, Loading, Error (401), Success.
- **Security**: Password masking, token storage in `EncryptedTokenDataStore`.
- **Criteria**: Successful login stores JWT and navigates to Dashboard.

**Task 8.3: Dashboard UI & Shell**
- **Requirement Source**: `SRS.md > Android > Dashboard`
- **API Dependencies**: `GET /health`, `GET /activity/summary`.
- **UI States**: Loading, Offline (Room cached data), Stale Data (Background sync failed), Success.
- **Criteria**: Bottom navigation shell is locked to the screen. Displays Box uptime and query stats.

**Task 8.4: Profiles & Policies UI**
- **Requirement Source**: `SRS.md > Android > Profiles`, `Policies`
- **API Dependencies**: `GET/POST/PUT/DELETE /profiles`, `/policies`, `/policies/{id}/rules` (POST), `/policies/rules/{id}` (DELETE).
- **UI States**: Empty (No profiles), List, Editor form, Loading, Error, Offline.
- **Criteria**: User can create a Profile, assign a Policy, and add Domain block rules. Room cache updates correctly on `201 Created` via a subsequent `GET`.

**Task 8.5: Devices UI**
- **Requirement Source**: `SRS.md > Android > Devices`
- **API Dependencies**: `GET/PUT /devices`.
- **UI States**: Empty, List, Device details, Offline.
- **Criteria**: Lists LAN devices. Allows renaming and assigning to a Profile.

**Task 8.6: Schedules UI**
- **Requirement Source**: `SRS.md > Android > Schedules`
- **API Dependencies**: `GET/POST/PUT/DELETE /schedules`.
- **UI States**: Empty, List, Time-picker form, Offline.
- **Criteria**: Creates bedtime schedules linked to a policy.

**Task 8.7: Activity UI**
- **Requirement Source**: `SRS.md > Android > Activity`
- **API Dependencies**: `GET /activity`.
- **UI States**: Empty, Paginated list, Offline.
- **Criteria**: Shows recent DNS queries and blocked domains.

**Task 8.8: System Settings UI**
- **Requirement Source**: `SRS.md > Android > System status`
- **API Dependencies**: `GET /health`.
- **UI States**: Success, Offline.
- **Criteria**: Displays Box IP and backend/DNS engine health.

## 9. Risk Register
| Risk | Severity | Likelihood | Mitigation | Owner Decision Required |
|---|---|---|---|---|
| mDNS Discovery failure due to router client isolation | High | Medium | Implement Manual IP entry as the primary failsafe. | Approve Manual IP Discovery fallback. |
| Rogue Pairing on uninitialized Box | Critical | Low | Require PIN entry from a physical Box label during setup. | Approve Pairing Protocol design. |
| Cleartext Token Interception on LAN | Medium | Low | Accept risk for prototype; use TLS in production. | Approve Cleartext LAN transport. |
| Cloud Provider API Limits/Inactivity Pauses | Medium | Low | Keep usage below 50K MAU. | Select Provider (Phase 13). |

## 10. Explicit Owner Decisions
The following decisions require explicit owner approval. **None of these block Phase 8 local implementation**, but they block Phase 13 Cloud integration.

**Decision 1: Discovery Mechanism**
- *Options*: mDNS only, Manual IP only, mDNS with Manual IP fallback.
- *Recommendation*: Manual IP fallback required for MVP.
- *Blocks Phase 8?*: No (Task 8.1 will use Manual IP).

**Decision 2: Local Transport Security**
- *Options*: Cleartext HTTP, Self-Signed TLS, Let's Encrypt DNS-01.
- *Recommendation*: Cleartext HTTP for the capstone prototype (Debug only).
- *Blocks Phase 8?*: No.

**Decision 3: Proof of Physical Ownership (Pairing)**
- *Options*: Hardware PIN printed on Box, Physical button press.
- *Recommendation*: Hardware PIN verified by the Local Box during Setup.
- *Blocks Phase 8?*: No.

**Decision 4: Cloud Identity Provider**
- *Options*: Firebase Auth, Supabase Auth.
- *Recommendation*: Defer to Phase 13.
- *Blocks Phase 8?*: No.
