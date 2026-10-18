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
- [ ] Implement reconciliation.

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
  - [ ] Physical-Device Acceptance Testing (Debian Box `192.168.0.171:8000`):
    - [ ] Step 1: Connect Box via IP `192.168.0.171:8000` & Admin Auth (Setup / Login with Keystore persistence).
    - [ ] Step 2: Home Tab — Verify Layer 1 Global Filtering toggle, Layer 3 Live Downtime/Schedule Status Card, and Protection & Network Telemetry Metrics Grid (Queries Today, Blocked Threats, Protected Devices count).
    - [ ] Step 3: Devices Tab — Multi-Vector Device Recognition, Rename Device, Toggle Protection (Switch), Assign Profile, and Assign Policy Override (verify override badge & precedence).
    - [ ] Step 4: Children Tab — Create Profile with assigned Policy (FilterChip selector), Edit, Toggle Protection, verify linked device counts and assigned policy shield badge.
    - [ ] Step 5: Policies Screen — Category block toggles (Adult, Social, Gaming) and Custom domain rules; verify AdGuard DNS block on port 53.
    - [ ] Step 6: Schedules Screen — Bedtime preset (21:30–07:00), cross-midnight indicator, custom window with TimePicker; verify schedule isolation and active DNS enforcement.
    - [ ] Step 7: Schedule Pause & Resume — Test "Pause Internet Restriction" with preset durations (15m, 30m, 1h, 2h); verify amber "Paused until HH:mm" card state, instant unblocking, and "Resume" restoration.
    - [ ] Step 8: Activity & Diagnostics — Live query log, subsystem status check, router DNS guide.
    - [ ] Step 9: Admin Sign Out — verify room database tables sanitized and token cleared.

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
