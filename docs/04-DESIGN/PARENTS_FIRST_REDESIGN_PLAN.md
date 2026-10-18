# NetNest Android Parents-First UI/UX Redesign — Master Implementation Plan & Tasks

**Document ID:** PLAN-UX-001  
**Version:** 1.0 (Master Execution Plan)  
**Date:** 2026-10-17  
**Status:** ACTIVE EXECUTION  
**Authority:** Governed by `docs/00-START-HERE/DECISIONS.md`, ADR-001 through ADR-017, `docs/01-REQUIREMENTS/SRS.md` (v2.0), `docs/04-DESIGN/ANDROID_UI_INVENTORY.txt`, and user-approved execution mandate in `session-ses_eb5e.md`.

---

## 1. Executive Summary & Core Decisions

The mission of this initiative is a comprehensive, production-grade UI/UX redesign of every in-scope screen in the NetNest Android app, transforming it into a modern, clear, reassuring, and highly usable parental protection experience. It re-architects information architecture, layout, interaction flows, accessibility, visual consistency, and discoverability of the Three Protection Layers.

### 1.1 Locked Decisions (Approved 2026-10-17)

1. **[D-NAV] Target Navigation IA:**
   - **5 Bottom Navigation Tabs:** **Home | Family | Policies | Schedules | More**.
   - **Layer 1 (DNS Filtering)** is anchored on **Home**.
   - **Layer 2 (Policy-Based Filtering)** is anchored on **Family** (WHO) and **Policies** (WHAT).
   - **Layer 3 (Schedule-Based Filtering)** is anchored on **Schedules** (WHEN) and highlighted on **Home**.
   - **Activity** is demoted from a bottom tab to a secondary screen reachable from More, Home (recent blocked events), Child Detail, and Device Detail sheets.
   - **Family Tab** hosts combined Children and Devices management with a stateful segmented switcher (`FamilySegment.CHILDREN` vs `FamilySegment.DEVICES`) owned by `DashboardViewModel`, avoiding illegal cross-feature module dependencies.
   - Primary tabs use `NetNestTopAppBar` (left-aligned title, no back arrow); secondary screens use `NetNestSecondaryTopAppBar` (centered title, back arrow, strictly **NO subtitle**).

2. **[D-CLR] Clear Activity Real Deletion:**
   - Real, authenticated backend endpoint `DELETE /api/v1/activity` supporting:
     * Clear All
     * Clear by Device (`device_id`)
     * Clear by Child (`profile_id` mapped to device set)
   - Follows ADR-017: Activity data remains in-memory on Android without Room persistence.

3. **[D-CAD] Phase-Boundary Verification & Device Acceptance Pauses:**
   - Automated unit test and build gates after every screen/module modification.
   - Physical-device acceptance checklists provided at 5 key milestones:
     * **Pause A:** Foundations + Home Screen
     * **Pause B:** Family Tab (Children & Devices)
     * **Pause C:** Policies + Schedules + Activity (including Clear Activity)
     * **Pause D:** More Tab Hub + Secondary Screens
     * **Pause E:** Final Acceptance & Release Gate

4. **[D-PRT] Prototype Reconciliation:**
   - Primary hue: `#7C3AED` (matching onboarding and auth branding).
   - Strictly flat: 0dp elevation, zero drop shadows, zero blurs across all in-scope cards, dialogs, and sheets.
   - Prototype mock telemetry, persona inconsistencies, and unbacked features are discarded in favor of real backend data contracts.
   - Canonical outlined/filled icon pairs for all bottom-navigation items.

---

## 2. Design System Baseline (Material 3 Expressive Flat)

- **Surface Elevation:** `0.dp` across all cards, dialogs, and sheets. No drop shadows.
- **Corner Radii Hierarchy:**
  * Hero containers: `24.dp`
  * Standard cards and content tiles: `20.dp`
  * Bottom sheets and dialogs: `28.dp`
  * Chips, pills, and filter buttons: `12.dp` or `16.dp`
  * Action buttons: `16.dp` or pill (`CircleShape`)
- **Touch Targets:** Minimum `48.dp x 48.dp` for every interactive element.
- **Color & Semantic Tokens:** Centralized in `:core:ui` (`MaterialTheme.netnestExtendedColors.statusOnline`, `statusWarning`, `statusOffline`).
- **Typography:** Dual scale (emphasized for headers/CTAs, baseline for content).
- **Localization:** 100% bilingual parity in English (`res/values/strings.xml`) and Bengali (`res/values-bn/strings.xml`).

---

## 3. Target Navigation & Information Architecture

```
                       ┌─────────────────────────┐
                       │   NetNest Android App   │
                       └────────────┬────────────┘
                                    │
    ┌──────────────┬────────────────┼──────────────┬──────────────┐
    ▼              ▼                ▼              ▼              ▼
[Tab 1: HOME]  [Tab 2: FAMILY] [Tab 3: POLICIES] [Tab 4: SCHED] [Tab 5: MORE]
  • Layer 1      • Segment:       • Safety        • Bedtime      • Feature Grid
    DNS Switch     Children         Shields         Presets        (2-column)
  • Layer 3      • Segment:       • Content       • Active       • Settings
    Schedule       Devices          Categories      Downtime       Section
    Live State   • Child Detail   • Custom        • Pause /      • Help & User
  • Live Tele-     Sheet            Domain          Resume         Guide
    metry Grid   • Device Detail    Rules           Dialogs      • Admin
  • Attention      Sheet          • Inheritance   • Cross-         Sign-Out
    Alerts       • Assignment       Clarity         Midnight
```

---

## 4. Phase-by-Phase Task Breakdown

### Phase 0: Living UI Inventory (COMPLETED)
- [x] Comprehensive census in `docs/04-DESIGN/ANDROID_UI_INVENTORY.txt`.
- [x] Documented all 11 in-scope destinations, 8 sheets, 11 dialogs, 2 menus, and 6 UI states.

### Phase 1: Foundations & Navigation (IN PROGRESS)
- [x] Update `DashboardTab.kt`: HOME, FAMILY, POLICIES, SCHEDULES, MORE.
- [x] Create vector assets: `ic_nav_{family,policies,schedules}_{filled,outlined}.xml`.
- [x] Implement `FamilySegment.kt` and wire segment switcher in `DashboardScreen.kt`.
- [x] Rewire `MainActivity.kt`: Family tab hosts `ProfilesScreen` + `DevicesScreen` slots with `showTopBar = false`; Policies and Schedules hosted directly as tabs.
- [x] Update tests: `DashboardTabTopBarTest.kt`, `FamilySegmentTest.kt`, `DashboardViewModelTest.kt`.
- [ ] Add missing reusable primitives in `:core:ui` (`NetNestStatusPill`, `NetNestSectionHeader`, `NetNestGridCard`, promoted `NetNestSettingsRow`, `NetNestHelpSheet`).
- [ ] Update documentation: `docs/02-ARCHITECTURE/ANDROID_SCREEN_INVENTORY_AND_UX_PLAN.md` to v3.0, `docs/00-START-HERE/DECISIONS.md`, and `docs/07-AGILE/PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md`.
- [ ] Verify Gradle build and unit tests.

### Phase 2: Home Screen Full Redesign
- [ ] Redesign `HomeTabContent` in `DashboardScreen.kt`:
  * Truthful overall protection summary (Layer 1 DNS + Box reachability + Layer 3 Schedule).
  * Global DNS protection toggle with clear, reassuring parent explanation.
  * Attention alerts (unassigned devices, offline box, pending sync).
  * Family overview / children glance card.
  * Devices needing setup quick-action card.
  * Quick-pause protection selector (15m, 30m, 1h, Resume).
  * Recent blocked security events preview card.
  * Remove redundant "Protection Hub" navigation cards.
- [ ] Handle all 6 states: Unconfigured, Unreachable, Ready/Empty, Loading, Content, Error.
- [ ] Ensure 100% bilingual string coverage in English and Bengali.
- [ ] Automated verification: unit tests and `assembleDebug`.
- [ ] **PAUSE A:** Physical-device acceptance checklist.

### Phase 3: Family Tab (Children & Devices)
- [ ] Redesign `ProfilesScreen.kt` and `DevicesScreen.kt`:
  * Smooth segmented button switcher with preserved tab/filter context.
  * Family Overview Header Card with protection summary.
  * Redesigned `ProfileCard`: pastel avatar initials, policy shield pill, linked device count, 48dp touch targets.
  * Redesigned `DeviceCard`: multi-vector device category icon, online status dot, friendly name + detected model subtitle, protection switch, policy override badge.
- [ ] Implement new Bottom Sheets:
  * `ChildDetailBottomSheet`: child info, assigned policy, linked device list with unassign action, edit/delete actions.
  * `DeviceDetailBottomSheet`: device specs, IP/MAC, profile assignment picker, policy override switcher, rename/delete actions.
- [ ] Add unassigned/offline/unprotected device callouts.
- [ ] Bilingual localization and automated unit tests.
- [ ] **PAUSE B:** Physical-device acceptance checklist.

### Phase 4: Policies Screen Redesign
- [ ] Redesign `PoliciesScreen.kt`:
  * Plain-language explanation of Content Filtering and Safety Shields.
  * Safety Shields Card: SafeSearch (Google/Bing/DuckDuckGo), YouTube Restricted Mode with clear parent explanations.
  * Content Categories Card: Adult, Gambling, Social Media, Gaming toggles with parent descriptions.
  * Custom Domain Rules List: blocked/allowed domains with clean delete affordances.
  * Redesigned `AddRuleBottomSheet.kt` with validation and domain sanitization.
- [ ] Scope & inheritance clarity: explain how child profiles and devices inherit or override rules.
- [ ] Bilingual localization and automated unit tests.

### Phase 5: Schedules Screen Redesign
- [ ] Redesign `SchedulesScreen.kt`:
  * `SchedulesHeroCard`: current active downtime or next upcoming schedule window.
  * Preset cards: Bedtime (21:30–07:00), Study Hours (08:30–15:30), Family Dinner (18:30–20:30).
  * `ScheduleItemCard`: active status badge ("Active Now", "Upcoming", "Paused"), cross-midnight indicator, assigned child profile pill.
- [ ] Redesign `ScheduleFormBottomSheet.kt`:
  * Day-of-week selection chips (>=48dp touch targets).
  * Start and end time pickers (`NetNestTimePickerDialog`).
  * Cross-midnight visual reassurance ("Spans overnight to the next morning").
  * Profile/device scope selector.
- [ ] Redesign `PauseScheduleDialog`: duration chips (15m, 30m, 1h, 2h) and resume actions.
- [ ] Bilingual localization and automated unit tests.

### Phase 6: Activity Feed & Real Clear Activity
- [ ] Backend Implementation:
  * Implement `DELETE /api/v1/activity` endpoint in `backend/app/api/v1/endpoints/activity.py`.
  * Support optional query parameters: `device_id` and `profile_id`.
  * Implement `clear_activity()` in `backend/app/services/activity_service.py`.
  * Update `backend/openapi.yaml`.
  * Add backend pytest coverage in `backend/tests/api/test_activity.py`.
- [ ] Android Data & Domain Layers:
  * Add `deleteActivity(deviceId, profileId)` to `ActivityApi`, `ActivityRepository`, and `ActivityRepositoryImpl`.
  * Create `ClearActivityUseCase` in `:domain:activity`.
  * Unit test use cases and repository.
- [ ] Android Presentation Layer (`:feature:activity`):
  * Child and Device filter chips.
  * Search bar for filtering domains.
  * "Clear Activity" action button in top bar or header with confirmation dialog.
  * ClearActivityConfirmationDialog: explains scope (all, child, or device).
  * Real deletion execution, feedback snackbar, and instant list refresh.
  * Maintain ADR-017 in-memory cache architecture (no Room persistence).
- [ ] **PAUSE C:** Physical-device acceptance checklist.

### Phase 7: More Tab Hub & Parent Help / User Guide
- [ ] Redesign `MoreTabContent` in `DashboardScreen.kt`:
  * 2-column compact feature grid (20dp cards, 0dp elevation, outlined icons):
    1. Content Policies
    2. Bedtime & Schedules
    3. Box Hardware Profile
    4. Router DNS Setup Guide
    5. System Diagnostics
    6. Parent Help & User Guide
  * Separate conventional settings section below grid:
    * Account & Profile
    * Language switcher
    * Legal (Terms of Service, Privacy Policy)
    * App version & build information
    * Sign Out action with explicit confirmation dialog (`SignOutConfirmDialog`).
- [ ] Create dedicated `UserGuideScreen.kt` in `:feature:settings`:
  * Visual explainer for the Three Protection Layers.
  * Guide to preventing DNS bypass (Private DNS, DoH, VPN).
  * Router DNS troubleshooting steps.
  * Bilingual in English and Bengali.
- [ ] Register `UserGuideRoute` in `SettingsNavigation.kt` and wire in `MainActivity.kt`.

### Phase 8: Secondary Screens & Modal Flows
- [ ] Redesign `BoxProfileScreen.kt`:
  * Hardware specs card (IP, port 53, latency, firmware).
  * Global DNS filtering switch with live state.
  * Change Admin Passcode dialog unification.
  * Disconnect session and Unpair Box actions with confirmation dialogs.
- [ ] Redesign `DiagnosticsScreen.kt`:
  * System health overview card with qualitative status.
  * Subsystem breakdown cards (API, SQLite, DNS Engine, Sync Service).
  * Connection latency telemetry and refresh action.
- [ ] Redesign `RouterDnsGuideScreen.kt`:
  * Box IP address hero card with one-tap copy button.
  * Interactive step-by-step setup checklist with persistent checked state.
  * Live DNS verification probe card with immediate status feedback.
- [ ] Redesign `ConnectBoxScreen.kt`:
  * Fast Pair auto-discovery card.
  * Manual IP connection form with clean validation.
  * Local Admin Setup / Login bottom sheet (`AdminAuthBottomSheet`).
- [ ] **PAUSE D:** Physical-device acceptance checklist.

### Phase 9: Cross-Cutting Quality Sweep
- [ ] Accessibility pass:
  * Verify all icon buttons and interactive controls have meaningful `contentDescription`.
  * Fix `NetNestLogo` contentDescription.
  * Verify touch targets are at least `48.dp x 48.dp`.
- [ ] Bilingual audit:
  * Verify 100% parity between `res/values/strings.xml` and `res/values-bn/strings.xml` across all modules.
  * Verify long Bengali strings do not clip, overflow, or break card layouts.
- [ ] Eliminating dead controls and hardcoded elements:
  * Remove any unused UI fallbacks or mock strings.
  * Replace remaining hardcoded colors with `MaterialTheme.colorScheme` or `MaterialTheme.netnestExtendedColors`.
- [ ] Verify 6 states for every screen (Loading, Content, Empty, Error, Offline, Unconfigured).

### Phase 10: Final Audit & Release Gate
- [ ] Run full Android automated test suite: `.\gradlew testDebugUnitTest`.
- [ ] Run production debug compilation: `.\gradlew :app:assembleDebug`.
- [ ] Run backend pytest test suite: `python -m pytest`.
- [ ] Update documentation: `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`, `docs/06-STATUS/DOCUMENTATION_INVENTORY.txt`.
- [ ] Prepare comprehensive completion report and final acceptance checklist.
- [ ] **PAUSE E:** Final physical-device acceptance gate.

---

## 5. Physical-Device Acceptance Checklists

### Pause A: Foundations & Home Screen
1. Bottom navigation displays 5 tabs: Home, Family, Policies, Schedules, More.
2. Tapping tabs switches content instantly without back-stack accumulation.
3. Home screen displays connected NetNest Box hero card with live Global DNS switch.
4. Toggling Global DNS switch updates status badge and reflects live state.
5. Home displays Layer 3 Schedule status (Active Downtime or Upcoming window).
6. Home displays Protection & Network Telemetry grid (Queries Today, Blocked Threats, Protected Devices).
7. Quick Pause Protection selector works (15m, 30m, 1h, Resume).

### Pause B: Family Tab (Children & Devices)
1. Family tab segmented button switches cleanly between "Children" and "Devices".
2. Children segment displays child profiles with avatar initials, assigned policy pill, and device count.
3. Tapping a child profile opens `ChildDetailBottomSheet`.
4. Creating/editing a child profile updates Room database and refreshes UI.
5. Devices segment displays network devices with recognized category icons, friendly names, and IP addresses.
6. Tapping a device opens `DeviceDetailBottomSheet`.
7. Per-device protection toggle updates device state instantly.

### Pause C: Policies, Schedules & Activity Feed
1. Policies tab displays Safety Shields (SafeSearch, YouTube Restricted) and Content Categories.
2. Adding/removing custom domain rules works and validates domain syntax.
3. Schedules tab displays Bedtime and Study Hours presets with overnight indicators.
4. Creating a schedule with cross-midnight range saves and displays accurate active times.
5. Pausing a schedule shows amber "Paused until HH:mm" badge with instant Resume action.
6. Navigating to Activity feed from More displays real-time DNS queries.
7. Filtering activity by device or child narrows the query stream.
8. Tapping "Clear Activity" prompts confirmation dialog; confirming sends `DELETE /api/v1/activity` and clears the feed.

### Pause D: More Tab Hub & Secondary Screens
1. More tab displays 2-column compact feature grid with outlined icons.
2. Tapping "Box Profile" opens `BoxProfileScreen` with centered top bar (NO subtitle).
3. Tapping "Diagnostics" opens `DiagnosticsScreen` with live subsystem latencies.
4. Tapping "Router DNS Guide" opens `RouterDnsGuideScreen` with one-tap IP copy and DNS verification probe.
5. Tapping "Help & User Guide" opens `UserGuideScreen` with Three-Layer explanations and bypass prevention guide.
6. Tapping "Sign Out" opens confirmation dialog; confirming securely logs out admin session and clears cached data.

### Pause E: Final Acceptance Gate
1. Complete app navigation functions smoothly across all screens with zero visual glitches.
2. English and Bengali localization displays accurately on all screens.
3. TalkBack reads all interactive controls with clear labels.
4. App handles Box disconnection gracefully with offline banners and retry options.
5. All automated unit and backend tests pass with 100% green status.
