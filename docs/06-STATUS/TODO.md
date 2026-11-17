# NetNest — TODO

This file tracks verified outstanding work.

## Commercial Setup & Appliance Disambiguation

- [x] End-to-End NetNest Lite Discovery, Pairing & Wi-Fi Provisioning (2026-11-17):
  - [x] Corrected the `:8000` port contract so Lite URLs stay on `:80`; added explicit `NETNEST_ONE_PORT` / `NETNEST_LITE_PORT` and scheme defaults.
  - [x] Added `probeHealthFast()` short-timeout health probing for sweeps and setup-hotspot polling.
  - [x] Added `LiteSetupNetworkController` / `LiteSetupNetworkControllerImpl`: in-app `WifiNetworkSpecifier` join of `NetNest-Lite-Setup`, process binding, home-network suggestion and release.
  - [x] Added `LiteBoxLocator` / `LiteBoxLocatorImpl`: verified post-provision discovery via mDNS + `/24` sweep + `/system/info` flavor/setup-mode checks.
  - [x] Reworked discovery to retry NSD `FAILURE_ALREADY_ACTIVE`, close on timeout, probe only `:80`, and surface an exact-SSID setup-hotspot card.
  - [x] Added an always-visible "Set Up NetNest Lite" CTA on both no-box and candidates states, with joining/retry UI and gated submit.
  - [x] Rewrote hand-off with bounded ticker, home-Wi-Fi wait, login retries and passcode-screen fallback.
  - [x] Firmware: unique `netnest-lite.local` mDNS identity, health identity/mode fields, `status: healthy` in AP mode.
  - [x] Manifest permissions + LAN cleartext network security config (system trust anchors only).
  - [x] Repaired pre-existing stale test mocks/fakes; all four modules green (setup 53/53), `assembleDebug` and PlatformIO build clean.
  - [ ] Physical-device acceptance of the full Lite flow (pending ESP32 hardware / serial port).

- [x] Commercial Unified In-App Wi-Fi Provisioning & Automatic Network Hand-Off Wizard for NetNest Lite (2026-11-17):
  - [x] Dedicated `PROVISION_LITE_WIFI` and `LITE_CONNECTING_WAIT` wizard steps in `ConnectBoxUiState.kt` and `ConnectBoxViewModel.kt`.
  - [x] Automatic Wi-Fi scanning and M3 Expressive `LiteProvisioningSection` with SSID picker, signal chips, password visibility, and admin passcode confirmation.
  - [x] Atomic provisioning: dispatches Wi-Fi credentials and admin passcode setup in single action.
  - [x] Automatic network hand-off supervisor (`startLiteHandOff()`): guides user back to home Wi-Fi, scans LAN via mDNS / broadcast, auto-authenticates, and commits valid LAN URL to DataStore.
  - [x] DataStore hardening in `DataStoreAppSettingsRepository.kt`: blocks `192.168.4.1` persistence and purges legacy corrupted entries.
  - [x] Physical ESP32 flashing on `COM7` and PlatformIO firmware build.
  - [x] 100% test verification: 19/19 simulator tests, 52/52 Android setup unit tests, and clean assembleDebug.

- [x] Commercial In-App Setup, Appliance Disambiguation & Hardened Lifecycle for NetNest Lite and NetNest One (2026-11-17):
  - [x] Premature DataStore Commit resolution: transient candidate scoping in `ConnectBoxViewModel.kt` (leaves DataStore unpolluted until passcode authenticated).
  - [x] Form-urlencoded login support on ESP32 in `rest_server.cpp` (eliminated HTTP 501 / false incorrect passcode error).
  - [x] Dynamic Box Profile topbar title in `BoxProfileScreen.kt` (displays "NetNest Lite" or "NetNest One").
  - [x] M3 Expressive Appliance Selector (`[NetNest One (LAN)]` vs `[NetNest Lite (Wi-Fi)]`) in `ConnectBoxScreen.kt`.
  - [x] Native in-app Wi-Fi provisioning modal (`LiteWifiProvisioningBottomSheet`) with network scan, selection, and passcode creation.
  - [x] Full factory reset on NetNest Lite: wipes `/config/wifi.json` + deferred FreeRTOS reboot task.
  - [x] PlatformIO firmware compilation & flashing to physical ESP32 on `COM6`.
  - [x] 100% automated test coverage across Python simulator (19/19) and Android unit tests (50/50 in setup, settings passed, clean assembleDebug).

## Built-in Protection

- [x] Replace the NetNest Lite out-of-the-box blocklist with Facebook Reels, YouTube Reels, Instagram Reels, TikTok, 18+ Sites, Ads, and Virus Sites.
- [x] Mirror the built-in list in the ESP32 firmware and simulator.
- [x] Add `ads` and `malware` backend categories plus Reels service aliases.
- [x] Align the Add Domain bottom sheet: remove built-in platforms from the quick presets and reject built-in-covered domains in the ViewModel, keeping the existing sheet layout.
- [ ] Physical-device acceptance: verify the seven built-in categories render on NetNest Lite, the Add Domain presets omit YouTube/Facebook/Instagram/TikTok, and seeded domains sinkhole correctly after a factory reset.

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
- [x] **Phase 8 Product Engineering Roadmap (Master Plan v5.0):**
- [x] **Hardware-Adaptive Navigation & NetNest Lite Blocked Domains Bottom Sheet**:
  - [x] Hardware-adaptive UI in `MainScreen`: NetNest One renders 5-tab suite (`Home`, `Children`, `Devices`, `Activity`, `More`), while NetNest Lite renders 2-tab suite (`Home`, `More`) with `LiteDashboardScreen`.
  - [x] Extracted shared `HomeBoxProtectionStrip` ensuring exact visual, behavioral, and string parity between both hardware editions.
  - [x] Redesigned NetNest Lite Blocked Domains card using NetNest One dashboard hero card pattern (`NetNestHeroCard`, 32dp corners, circular icon container, `NetNestStatusPill`, trailing chevron, divider, caption, chips).
  - [x] Created `LiteBlockedDomainsBottomSheet` using `:feature:profiles` `AddDomainRuleBottomSheet` pattern (title/subtitle, globe input, popular presets with logos, pill CTA, active rules list with 1-tap delete).
  - [x] Reverted temporary experimental changes to `DevicesScreen.kt`.
  - [x] Automated unit test suite passing (`LiteDashboardViewModelTest`) and APK built via `assembleDebug`.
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
  - [x] Workstream 16: NetNest Lite Passcode Security, Setup Wizard Gates & Box Management Parity (Inverted pairing gate order in ConnectBoxViewModel to enforce checkBoxInitializedUseCase first, added PUT /api/v1/auth/password, POST /api/v1/auth/logout, POST /api/v1/system/factory-reset in ESP32 firmware and Python simulator, BoxProfileScreen integration, 100% unit tests and assembleDebug passing).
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
    - [x] Step J: Confirm every clock is 12-hour with an AM/PM marker — Home (pause strip, chart ticks, cache label, active schedule window), Schedules (row window, pause expiry, form time cards + picker), Activity log, and Diagnostics "last checked"; no screen may show "21:30". (Verified across all screens & 100% unit tests passing)
  - [x] Home Redesign Follow-ups:
    - [x] 7-day chart toggle on Network today (`range=7d&bucket=day`): dual-pill range toggle (`Today` vs `7 Days`), wired to `DashboardViewModel.selectTrafficRange()`, dynamic query totals, and daily short day-of-week axis labels.
    - [x] On-device TalkBack sweep of the new Home sections: merged chart summary sentence + clearAndSetSemantics on bar container, filtering switch description, family profile cards, schedule toggles, and recent feed rows.
    - [x] Attention-banner edge cases: unassigned-devices priority when filtering is off but devices are also unassigned (filtering off takes priority; unassigned banner surfaces once filtering is on).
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

## Commercial Zero-Friction Setup & Child Companion App

## Commercial Zero-Friction Setup & Child Companion App

- [x] **Phase 8: In-App Hardware Factory Reset & Appliance Lifecycle**:
  - [x] Backend `POST /api/v1/system/factory-reset` wipes all SQLite tables in transactional foreign key order.
  - [x] Flushes AdGuard Home custom DNS rules (`set_rules([])`), wipes individual client records, and leaves AdGuard running.
  - [x] Reverts appliance to uninitialized state (`is_initialized = false`), triggering setup wizard upon next discovery.
  - [x] Child companion app local security continues enforcing parent PIN challenge via `PinSessionManager`.
  - [x] Android `:domain:health` and `:data:health` `FactoryResetBoxUseCase` and `HealthRepository.factoryReset()` implemented.
  - [x] Android `:feature:settings` `BoxProfileScreen.kt` updated with "Factory Reset NetNest Box" button and `FactoryResetConfirmationDialog`.
  - [x] `BoxProfileViewModelTest` verified with 100% passing tests.
  - [x] Live deployed to Debian VM (`192.168.0.171`) and verified on Google Pixel 9 (`4C050DLAQ001CY`).

- [x] **Phase 1: Appliance Anti-Leak & Self-Healing LAN Interception**:
  - [x] Persistent IPv4 kernel forwarding (`net.ipv4.ip_forward = 1`) and iptables port 53 NAT PREROUTING redirection on Debian appliance (`192.168.0.171`).
  - [x] Captures and redirects all secondary DNS failover queries sent to `192.168.0.1:53` or external DNS to local AdGuard Home.
  - [x] Policy reconciliation service NAT rule sync with unit tests in `test_policy_reconciliation_service.py` (18/18 passed).
- [x] **Phase 2: Live DNS Leak Diagnostics & Router Assistant**:
  - [x] `DnsDiagnosticRepositoryImpl`: Inspects active `LinkProperties.dnsServers`, extracts default gateway, and matches gateway MAC OUI against Bangladeshi home router OUIs (Tenda, TP-Link, Netis, Mercusys, Huawei, ZTE GPON).
  - [x] `DnsHealthCard`: Material 3 Expressive status card on Dashboard displaying Shielded vs. Secondary DNS Leak Detected alert with 1-tap "Fix Router DNS" CTA.
  - [x] `RouterAssistantBottomSheet`: Step-by-step router configuration guide with auto-detected router brand, warning against leaving secondary DNS blank, 1-tap copy buttons for Primary & Secondary DNS with clipboard toast feedback, and 1-tap "Open Router Page" button.
- [x] **Phase 3: ISP Lock Breaker (Smart DHCP Takeover)**:
  - [x] Integrated AdGuard Home DHCP API into `AdGuardClient` (`get_dhcp_status`, `set_dhcp_config`).
  - [x] Added backend endpoints `GET /api/v1/system/dhcp` and `PUT /api/v1/system/dhcp` to enable AdGuard DHCP takeover when ISP locks router DNS settings.
  - [x] Added 1-tap Smart DHCP toggle in `BoxProfileScreen.kt` in `:feature:settings`.
  - [x] Backend unit tests in `test_system.py` passing (7/7 passed; full backend suite 155/155 passed).
- [x] **Phase 4: NetNest Kids Companion App (`:app-child`)**:
  - [x] Standalone child companion security application (`com.vibedevs3.netnest.kids`).
  - [x] `NetNestAccessibilityService`: Intercepts child attempts to access `com.android.settings` (Private DNS, VPN settings, package uninstallation/force stop) and triggers immediate Parent PIN challenge overlay.
  - [x] `NetNestAdminReceiver`: Device Administrator receiver protecting against application removal.
  - [x] `NetNestVpnService`: Local loopback `VpnService` that enforces DNS protection across Wi-Fi and 4G cellular data and occupies the single Android VPN slot to prevent children from running third-party bypass VPNs.
  - [x] `PinChallengeActivity`: 4-digit PIN verification overlay with numeric keypad and 60-second administrative grace period.
- [x] **Phase 5: 1-Tap QR Code Pairing & Deep Linking**:
  - [x] Implemented `QrCodeGenerator` and `QrCodeImage` in `:core:ui` utilizing ZXing core `BitMatrix` rendering.
  - [x] Added `PairCompanionCard` and `PairCompanionBottomSheet` in `:feature:profiles` displaying dynamically generated QR code (`netnest://pair?box=$boxIp&profile=$profileId&name=$name&pin=$pin`) along with monospace pairing code and 1-tap copy action.
  - [x] Integrated Google Play Services Code Scanner (`play-services-code-scanner`) into `ChildMainActivity` for zero-permission, native 1-tap camera QR scanning.
  - [x] Added `netnest://pair` deep link intent filter in `AndroidManifest.xml` and handled in `ChildMainActivity` via `onNewIntent` and `onCreate`.
  - [x] Added fallback `ManualPairingDialog` in `ChildMainActivity` allowing manual entry of Box IP, Profile ID, and Parent PIN.
- [x] **Phase 6: Dynamic NetNest Box IP Binding**:
  - [x] Created `KidsPairingManager` in `:app-child` storing encrypted pairing metadata (`boxIp`, `profileId`, `childName`, `parentPin`) and parsing URI / delimited tokens. Unit tests `KidsPairingManagerTest` (5/5 passed).
  - [x] Rewired `NetNestVpnService` to dynamically bind to the paired NetNest Box IP rather than a static fallback, providing seamless DNS filtering across Wi-Fi and 4G cellular data.
- [x] **Phase 7: Build & Regression Verification**:
  - [x] `:core:ui:testDebugUnitTest`, `:app-child:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, and `:feature:dashboard:testDebugUnitTest` all passed.
  - [x] Compiled debug APKs for `:app` and `:app-child` with zero warnings treated as errors.
- [x] **Phase 8: Hardened Anti-Bypass, PIN Management & Child UX Overhaul**:
  - [x] Multi-vector anti-bypass: `NetNestAdminReceiver.onDisableRequested()` triggers PIN challenge; `NetNestAccessibilityService` uses `GLOBAL_ACTION_HOME` and monitors Play Store, Xiaomi Security, Samsung Device Care, Settings App Info (clear data/storage, force stop), Private DNS, VPN, and Date & Time.
  - [x] Boot persistence: `BootReceiver` auto-starts `NetNestVpnService` on device boot and app update.
  - [x] Custom Parent PIN: `PinSessionManager.changePin()` with 4-digit validation, unit tests in `PinSessionManagerTest.kt`, and customizable pairing PIN in `PairCompanionBottomSheet.kt` and `ChildProfileUiState.kt`.
  - [x] Child UX Overhaul: Reassuring hero card and feature badges for the child; full PIN-locked parent settings bottom sheet with battery optimization exemption, PIN change, re-pair, and unpair actions.
- [x] **NetNest Lite (ESP32 Edition) Zero-Config Auto-Pairing & Dedicated 2-Screen Companion UI**:
  - [x] Zero-config mDNS auto-detection (`_netnest._tcp`), 1-tap pairing with automatic admin auth for non-technical parents (no manual URL/passcode entry needed).
  - [x] Dedicated 2-Screen Navigation model (`Devices / Protection` + `More`), eliminating low-RAM unsuitable child profiles, activity logs, and schedule matrices for ESP32.
  - [x] Screen 1: Top summary protection badge, per-device granular DNS protection toggle switches, and blocked domains management chips with quick-add dialog and 1-tap delete.
  - [x] Screen 2: Preserved More screen for box diagnostics, router guide, account, and sign out.
  - [x] Unit test suites (`ConnectBoxViewModelTest`, `DevicesViewModelTest`, `DataStoreAppSettingsRepositoryTest`) and full app unit test suites passing 100%. Clean `assembleDebug` build verified.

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
