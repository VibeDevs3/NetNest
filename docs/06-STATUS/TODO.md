# NetNest — TODO

This file tracks verified outstanding work.

## Documentation

- [ ] Confirm all documentation files are synchronized.
- [ ] Add final hardware-specific setup details after board/OS selection is verified.
- [ ] Verify all external dependency versions before implementation.

## Architecture

- [x] Freeze final hardware model and supported Linux image.
- [x] Validate actual DNS configuration flow on the target router/test network. (Testing from Windows client verified; router-wide enforcement active)
- [ ] Validate device identity behavior with modern Android clients.

## Phase 2 Prerequisites

- [x] **BLOCKER**: Configure DHCP reservation/static lease on the physical router for the NetNest VM (`192.168.0.171`). (Completed by user)
- [x] **PENDING ACTION**: Manually configure the physical Tenda router's primary DHCP DNS to point to `192.168.0.171`. (Completed by user)
## Backend

- [x] Implement API foundation.
- [x] Implement database migrations.
- [x] Implement authentication/session layer.
- [x] Implement device/profile model.
- [x] Implement policy engine.
- [x] Implement schedule engine.
- [x] Implement activity logging and health check layer.
- [x] Implement AdGuard adapter.
- [x] Implement policy reconciliation & safety shields (SafeSearch, SafeBrowsing, Parental Controls, and dynamic AdGuard push).

## Cloud Identity & Pairing (Future Phase)

- [ ] Design cloud account architecture (auth/metadata).
- [ ] Design secure Box pairing protocol.
- [ ] Define telemetry privacy constraints.

## Android

- [x] Implement Welcome/Onboarding (Navigation & persistence fix implemented; pending owner physical device acceptance).
- [ ] Implement dual-authentication:
  - [x] Sprint 1 Step 1: Firebase Authentication Repository & Hilt bindings.
  - [x] Sprint 1 Step 2: Production-Grade Authentication UI & UX (Sign In, Sign Up, Password Reset, Google Sign-In, Session Restoration & Physical Device Verified).
  - [x] Sprint 1 Step 3: Supabase Firebase 3rd-Party Auth & RLS (Tasks 3.1–3.6 Complete; Live Profile Persistence Verified & Step 3 Review Finalized).
  - [x] Email Verification Flow & Routing Gate (Firebase verification dispatch, UI state/screen, delayed profile sync, startup session gate & regression tests).
  - [x] Sign-up Full Name, Profile Picture Upload & Client-Side Image Compression (Tasks 1–7 Complete; 100% test coverage & clean assembleDebug build).
  - [x] Dedicated Profile Setup Screen & Streamlined Bottom Sheet UX (Clean Account Creation sheet, full-screen Material 3 setup screen, photo upload retry/skip fallback, startup routing & 100% automated test coverage).
  - [x] Sprint 1 Step 4: App Shell & Session Management (5-tab Material 3 Navigation Shell: Home, Children, Devices, Activity, More; Unconnected state placeholders; Legal & App Info links; 100% automated test coverage & assembleDebug verified).
- [x] Phase 8 Product Engineering Roadmap (Master Plan v5.0):
  - [x] Workstream 1: Shared Design System & Navigation Foundations (M3 Expressive flat surfaces 0dp, eliminate drop shadows in Onboarding/Auth/Profile/Devices, remove hardcoded colors, replace hardcoded Google client ID with BuildConfig/localized fallback, enforce NetNestSecondaryTopAppBar with centered title and NO subtitle).
  - [x] Workstream 2: Core Journey Consistency & Structural UI/UX Corrections (Reconcile Children/Activity tabs when Box connected, 6 standard UI states per screen).
  - [x] Workstream 3: Local Box Admin Authentication & Session Security (POST /auth/setup, POST /auth/login, GET /auth/me, Keystore EncryptedTokenDataStore, 401 disambiguation).
  - [x] Workstream 4: Complete Devices Vertical Slice (Room SSOT exportSchema=true, authenticated syncDevices, Device Rename dialog, Protection toggle, Profile assign sheet, flat cards, backend ARP & AdGuard device discovery engine).
  - [x] Workstream 5: Child Profiles Management & Persistence (Room ProfileEntity/Dao, Profile CRUD, Children tab list, Add/Edit profile dialog, device linking, bilingual i18n).
  - [x] Workstream 6: Content Policies & Real AdGuard DNS Enforcement (Backend PolicyReconciliationService + AdGuardClient.set_rules, Room PolicyEntity/Rules, Category block toggles, Custom domain rules, DNS port 53 verification).
  - [x] Workstream 7: Bedtime Schedules & Time Window Enforcement (Room ScheduleEntity/Dao, Bedtime/Study windows, M3 TimePickers, cross-midnight evaluation, backend schedule sync).
  - [x] Workstream 8: DNS Activity Feed, Diagnostics, Settings & Release Hardening (In-memory /activity feed & summary, /health breakdown, router DNS guide, admin logout clearAllTables, ProGuard/R8).
  - [x] Workstream 9: Authoritative Global DNS Filtering ON/OFF (FR-FLT-01 - Synchronized control across Dashboard and Box Profile, AdGuard Home protection toggle, offline/error handling, 100% bilingual i18n).
  - [x] Workstream 10: Dedicated NetNest Box Profile Management (FR-BOX-07 - Box hardware specs, latency/status indicators, change passcode dialog, disconnect session, unpair box with destructive confirmation, 100% bilingual i18n).
  - [x] Workstream 11: Three-Layer Protection Priority & Production UI/UX Overhaul (M3 Expressive Flat 0dp NetNestCard & NetNestHeroCard, NetNestInfoDialog, More Tab 4-section production reorganization, Profile policy shield badge binding, Schedule presets i18n, 100% bilingual parity, all tests passing).
  - [x] Workstream 12: Feature 1 (Policy-Based Filtering per Child/Device) & Feature 2 (Schedule-Based Filtering per Child/Device) (Client-targeted rule isolation, device override precedence, automatic policy cloning on schedule assignment, 30s DNS rule sync, bilingual UI and 100% unit tests).
  - [x] Workstream 13: Schedule Pause / Temporary Overrides (`FR-SCH-02`) & Dashboard Layer 3 Live Schedule Status Card & Telemetry Metrics Grid (`FR-ACT-02`) (Pause duration dialog, amber paused state, instant resume, active downtime card, queries/blocked threats/protected devices telemetry grid, 100% bilingual i18n and tests).
  - [x] Workstream 14: Parents-First Material 3 Expressive UI/UX Redesign across all 11 In-Scope Screens (Flat 0dp elevation architecture, zero drop shadows, 20dp/24dp corner radii, centered NetNestSecondaryTopAppBar with NO subtitle on screens 06–11, 100% bilingual parity in English and Bengali, Quick Pause protection, device filter chips, live metrics, assembleDebug and all unit tests 100% green).
  - [x] Workstream 15: Home Dashboard Redesign — Prototype-Driven (`FR-ACT-02`, `FR-FLT-02`) (Backend `/activity/timeseries`, `/system/info`, server-authoritative pause/resume with 30s auto-resume; Room v7 traffic cache with real `MIGRATION_6_7`; `:domain:activity` + `:data:activity`; new `:core:ui` chart/layer/stat/banner/feed components; rebuilt Home composition — box strip, single attention banner, 3 protection layers, Network today with 8×3h chart, Family, Active schedules, Recently blocked, DNS boundary note; 46 new EN/BN keys with full parity; 509 unit tests and `assembleDebug` green).
  - [x] Workstream 15.1: App-Wide 12-Hour Clock (`NetNestTimeFormat` in `:core:common`) — one formatter for every clock in the app: 12-hour with AM/PM, no zero-padded hour, Latin digits on every locale, locale-aware marker normalised to upper case, verbatim fallback for unparsable input, cached and thread-safe. Migrated Home (pause strip, layer pause label, chart freshness label and axis ticks, active-schedule window/end time, recently blocked), Schedules (list rows, window, pause expiry, form time cards) — with the time picker switched to `is24Hour = false` — Activity log rows, and the Diagnostics "last checked" stamp (legacy `SimpleDateFormat` removed). New `NetNestTimeFormatTest` (22 tests); `testDebugUnitTest` 531 tests, 0 failures; backend 118 passed; `assembleDebug` and lint green. Also fixed the API timestamp contract found while verifying: `app/schemas/common.py` normalises `ActivityEventResponse.timestamp` and `ScheduleResponse.paused_until`/`created_at`/`updated_at` to timezone-aware UTC (`...Z`), because naive SQLite values made the Activity feed print raw ISO, and the client parser reads a naive timestamp as UTC for boxes not yet redeployed.
  - [x] Workstream 15.2: Add Child Profile Bottom Sheet / Modal (M3 Expressive ModalBottomSheet, interactive avatar preview/color swatches/Android photo picker, name validation, 3 age stages with descriptions, live Room device assignment checklist, CreateProfileUseCase & UpdateDeviceUseCase backend synchronization, 28 bilingual EN/BN string resources, 100% unit tests and assembleDebug passing).
  - [x] Workstream 15.3: 4-Tab Bottom Navigation & Per-Child Policy & Schedule Architecture (Restructured bottom bar to Home | Child | Devices | More, removed global Policy & Schedule tabs, decoupled Child and Device screens into independent primary destinations, implemented full M3 Expressive ChildProfileScreen with per-child policy rules, custom domains, and downtime schedules, all unit tests and assembleDebug passing).
  - [x] Workstream 15.4: UI Layout & Clipping Fixes (Fixed top bar banner clipping on Child and Devices tabs, restructured ProfileCard with full-width FlowRow badges preventing vertical text squishing, made Devices filter chip carousel horizontally scrollable, hardened DeviceCard layout, assembleDebug and all unit tests green).
  - [x] Workstream 15.5: UI Polish & Layout Clipping Resolutions (Fixed %1$d string format bug on Devices banner, eliminated horizontal filter chip carousel right-edge clip, relaxed DeviceCard text truncation to maxLines=2, added clear "Manage Rules & Schedules" affordance to ProfileCard, integrated in-list + Add Child Profile CTA button with AddChildProfileBottomSheet, all unit tests and assembleDebug passing).
  - [ ] Physical-Device Acceptance Testing — Home Redesign (Phase 12):
    - [ ] Step A: Pair/connect a Box, then verify the box strip shows real LAN IP, DNS port, filtering switch and latency (latency omitted, not `0 ms`, when the probe fails).
    - [ ] Step B: Verify the 6 UI states on Home — First-run/Idle (no Box), Loading (pre-probe), Content (reachable), Empty (no queries yet today), Error (Box unreachable card), Offline/Stale (chart labelled "Cached · as of 3:12 PM").
    - [ ] Step C: Toggle the global filtering switch off and confirm exactly one "DNS filtering is off" attention banner with a working "Turn on" action; confirm the banner disappears when filtering is on.
    - [ ] Step D: Pause protection for 15m, confirm the strip switches to "Filtering paused until 9:30 PM" (12-hour with AM/PM — never "21:30") and Layer 1 shows Paused; kill and relaunch the app to prove the pause is server-authoritative and still shown; then Resume and confirm protection returns.
    - [ ] Step E: Verify Layer 1/2/3 rows reflect real state (Active / Paused / Off / None) and each row deep-links to Policies or Schedules.
    - [ ] Step F: Verify Network today metrics (Queries, Blocked, Protected devices, Active schedules) against the box and confirm the 8-bar chart sums to the reported total.
    - [ ] Step G: Verify Family rows show child name + device count + live policy/schedule state with no invented age field; verify Active schedules and Recently blocked (max 4) lists.
    - [ ] Step H: Switch the device locale to Bengali and re-verify every Home string for truncation and correct numerals/plurals.
    - [x] Step I: Run `:core:database:connectedDebugAndroidTest` to execute `Migration6To7Test` — completed 2026-10-27 on `Pixel 9 – 17`: 2/2 tests passed, so the v6 → v7 upgrade preserves existing profiles/devices/policies/schedules.
    - [ ] Step J: Confirm every clock is 12-hour with an AM/PM marker — Home (pause strip, chart ticks, cache label, active schedule window), Schedules (row window, pause expiry, form time cards + picker), Activity log, and Diagnostics "last checked"; no screen may show "21:30".
  - [ ] Home Redesign Follow-ups (deferred, backend already supports both):
    - [ ] 7-day chart toggle on Network today (`range=7d&bucket=day`); the 24h view ships first, so `selectTrafficRange` was removed rather than left as dead code.
    - [ ] On-device TalkBack sweep of the new Home sections (chart summary, layer rows, attention banner, feed rows).
    - [ ] Attention-banner edge cases: unassigned-devices priority when filtering is off but devices are also unassigned.
  - [ ] Physical-Device Acceptance Testing (Debian Box `192.168.0.171:8000`):
    - [ ] Step 1: Connect Box via IP `192.168.0.171:8000` & Admin Auth (Setup / Login with Keystore persistence).
    - [ ] Step 2: Home Tab — Verify Layer 1 Global Filtering toggle, Layer 3 Live Downtime/Schedule Status Card, and Protection & Network Telemetry Metrics Grid (Queries Today, Blocked Threats, Protected Devices count).
    - [ ] Step 3: Devices Tab — Multi-Vector Device Recognition, Rename Device, Toggle Protection (Switch), Assign Profile, and Assign Policy Override (verify override badge & precedence).
    - [ ] Step 4: Children Tab — Create Profile with assigned Policy (FilterChip selector), Edit, Toggle Protection, verify linked device counts and assigned policy shield badge.
    - [ ] Step 5: Policies Screen — Category block toggles (Adult, Social, Gaming) and Custom domain rules; verify AdGuard DNS block on port 53.
    - [ ] Step 6: Schedules Screen — Bedtime preset (21:30–07:00), cross-midnight indicator, custom window with TimePicker; verify schedule isolation and active DNS enforcement.
    - [ ] Step 7: Schedule Pause & Resume — Test "Pause Internet Restriction" with preset durations (15m, 30m, 1h, 2h); verify amber "Paused until 9:30 PM" card state (12-hour with AM/PM), instant unblocking, and "Resume" restoration.
    - [ ] Step 8: Activity & Diagnostics — Live query log, subsystem status check, router DNS guide.
    - [ ] Step 9: Admin Sign Out — verify room database tables sanitized and token cleared.
   - [x] **Device Presence Tracking & Infrastructure Exclusion** (2026-11-07):
     - [x] Backend: Added `is_online` (Boolean, default False) and `presence_updated_at` (DateTime) to `Device` model; exposed in `DeviceResponse`.
     - [x] Backend: Alembic migration `c3d9a1f7b2e4` adds columns with defaults; downgrade drops both.
     - [x] Backend discovery: Uses ARP snapshot to determine presence, resets offline devices when snapshot available, marks candidates online, commits presence on all devices, only reconciles policies when structural changes occur.
     - [x] Backend tests: Added regression tests for presence semantics (marks seen devices online, absent devices offline, preserves presence when ARP snapshot fails).
     - [x] Android: Added `isOnline`/`presenceUpdatedAt` to `Device`, `DeviceEntity`, `DeviceDto`; Room migration 7→8.
     - [x] Android: `DevicesViewModel` tracks reachability/freshness, clears online flags on failure, uses `onScreenResumed()` for foreground refresh.
     - [x] Android: `DevicesScreen` shows "Connected now" vs "Last seen" vs "Not seen yet" with distinct unconfigured/unreachable/empty states.
     - [x] Android: `AssignDevicesDialog` shows only connected devices plus assigned-to-current-profile devices, greys out "Managed by X" devices, shows paused-protection and last-seen metadata.
     - [x] Android: `ChildrenViewModel` and `ChildProfileViewModel` inject `SyncDevicesUseCase`, scan on dialog open, map real presence/assignment/protection, use `PROFILE_ID_NONE` (0) for unassign.
     - [x] Android: Updated all affected tests (viewmodels, repository) for new constructors, fields, and sentinel value.
     - [x] Physical-device testing: Verified on physical Pixel 9 (4C050DLAQ001CY) and Debian VM (192.168.0.171). Active client devices accurately rendered, routers/box excluded.
     - [x] Backend discovery: Excluded routers, gateways, Wi-Fi APs, and NetNest appliance from discovery, API endpoints, and pruned existing records.

## Layer 2 & Layer 3 Granular Enhancements (ADR-019 Roadmap)

- [x] **Phase 1: Backend Layer 2 Service Blocking & Category Expansion:**
  - [x] Add `SERVICE_DOMAINS` for YouTube, TikTok, Instagram, Facebook, Roblox, Discord in `policy_reconciliation_service.py`.
  - [x] Add `streaming` and `p2p` domains to `CATEGORY_DOMAINS`.
  - [x] Support `rule.type == "SERVICE"` in `compile_adguard_rules()` and `policy_evaluator.py`.
  - [x] Add backend unit test suite in `tests/services/test_policy_reconciliation_service.py`.
- [x] **Phase 2: Android Domain & Data Layer Integration:**
  - [x] Add `isServiceBlocked(serviceKey)` and `blockedServices` in `ChildProfileUiState.kt`.
  - [x] Add `toggleService(serviceKey, shouldBlock)` in `ChildProfileViewModel.kt` using `AddPolicyRuleUseCase`.
  - [x] Inject `PauseScheduleUseCase` and `ResumeScheduleUseCase` into `ChildProfileViewModel.kt` for `grantBonusTime()` and `resumeScheduleProtection()`.
  - [x] Add unit tests in `ChildProfileViewModelTest.kt`.
- [x] **Phase 3: Android Presentation Layer on ChildProfileScreen:**
  - [x] Add "Blocked Apps & Services" group with YouTube, TikTok, Instagram, Facebook, Roblox, and Discord one-tap cards.
  - [x] Add "+30 min" / "+1 hr" bonus time chips and paused indicator on schedule cards.
  - [x] Add Bedtime vs. Study Mode preset selector in `AddScheduleBottomSheet`.
  - [x] Modernize dialogs to Material 3 Modal Bottom Sheets (`AddDomainRuleBottomSheet`, `AddScheduleBottomSheet`, `DeleteProfileConfirmationBottomSheet`) while preserving full-screen dialogs for `AssignDevicesDialog` and `AddChildProfileDialog`.
- [x] **Phase 4: Build & Regression Verification:**
  - [x] Run backend `pytest` suite (121/121 passed).
  - [x] Run Android `:feature:profiles:testDebugUnitTest` (all passed).
  - [x] Run Android `:domain:schedule:testDebugUnitTest` and `:data:schedule:testDebugUnitTest` (all passed).
  - [x] Run Android `:app:assembleDebug` (0 errors).

## Verification

- [ ] Unit tests.
- [ ] Integration tests.
- [ ] DNS tests.
- [ ] End-to-end tests.
- [ ] Security tests.
- [ ] Performance tests.
- [ ] Reliability/reboot tests.
- [ ] Final defense/demo build.

## Rule

Only mark an item complete after evidence exists in code/tests/documentation.
