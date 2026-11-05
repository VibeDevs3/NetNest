# NetNest Android UI/UX Architecture & Three-Layer Feature Placement Plan

**Document ID:** ARCH-UX-008  
**Version:** 3.0 (Parents-First 5-Tab Navigation Baseline)  
**Date:** 2026-10-17  
**Status:** APPROVED & ACTIVE (Governed by ADR-018)  
**Authority:** Governed by `docs/00-START-HERE/DECISIONS.md`, ADR-001 through ADR-018, `docs/01-REQUIREMENTS/SRS.md` (v2.0), `docs/02-ARCHITECTURE/ANDROID.md`, backend SQLite schema (`Policy`, `Rule`, `Schedule`, `Profile`, `Device`), `schedule_evaluator.py`, `docs/04-DESIGN/ANDROID_UI_INVENTORY.txt`, and `docs/07-AGILE/PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md`.

---

## 1. Executive Summary & Protection-First Architecture

NetNest is a commercial, local-first parental control ecosystem designed for **parents, not network engineers**.

The NetNest Android application is built upon **five parents-first bottom navigation tabs** (governed by ADR-018):
1. **Home** (Layer 1 Global DNS protection + Layer 3 Schedule live status summary + telemetry grid)
2. **Family** (Layer 2 Policy-Based Filtering WHO: combines Children profiles and LAN Devices with a stateful segmented switcher)
3. **Policies** (Layer 2 Policy-Based Filtering WHAT: Content Categories, Safety Shields, Custom Domains)
4. **Schedules** (Layer 3 Schedule-Based Filtering WHEN: Bedtime, Study Hours, Active Downtime, Pause/Resume)
5. **More** (2-column compact feature grid + settings section + Help/User Guide + Sign Out)

Activity query logs are demoted from a permanent bottom tab to a secondary screen reachable from More, Home (recent blocked events), Child Detail, and Device Detail sheets. This architecture ensures that **NetNest's Three Core Protection Layers** receive the highest visual and operational priority across these screens, taking precedence over secondary capabilities such as diagnostics, hardware administration, account management, and general troubleshooting:

- **Layer 1: DNS-Based Filtering (WHAT)** — Global DNS protection, AdGuard Home filtering status, and authoritative network-wide blocking.
- **Layer 2: Policy-Based Filtering (WHO & WHAT)** — Content categories (Adult, Gambling, Social, Gaming), custom domain rules (Allow/Block), device protection toggles, and child profile policy assignments.
- **Layer 3: Schedule-Based Filtering (WHEN)** — Recurring temporal constraints (Bedtime, Study Hours), cross-midnight windows, and schedule status linked to policies.

---

## 2. Technical Validation & Semantics Reconciliation

### 2.1 Schedule Activation Semantics (SRS vs. `schedule_evaluator.py`)

A rigorous code-level audit of `backend/app/services/schedule_evaluator.py` reveals the exact activation semantics that govern Layer 3:

1. **Policy-Schedule Relationship:**
   - Schedules belong to a `Policy` (`Schedule.policy_id`), **not directly to a Child or Device**.
   - When a child profile is assigned a policy (`Profile.policy_id`), all devices assigned to that child inherit that policy and its associated schedules.
2. **Schedule Evaluation Logic (`is_policy_active`):**
   - **Case A: No Enabled Schedules:** If a policy has no enabled schedules (`not schedules`), `is_policy_active` returns `True`. **Meaning: The policy's filtering rules apply 24/7 (Continuous Protection).**
   - **Case B: One or More Enabled Schedules:** If a policy has enabled schedules, `is_policy_active` returns `True` **only while at least one schedule window is currently active**. Outside those schedule windows, `is_policy_active` returns `False`.
   - **Case C: Outside Schedule Window:** When `is_policy_active` is `False`, `policy_evaluator.py` returns `ALLOW`, and `policy_reconciliation_service.py` omits client-specific blocking rules for those devices from AdGuard Home.
3. **Cross-Midnight Evaluation Logic (`_is_schedule_active`):**
   - When `start_time >= end_time` (e.g., `21:30` to `07:00`):
     - Evaluated as active if:
       1. Today is an active day AND `current_time >= start_time` (evening segment).
       2. Yesterday was an active day AND `current_time < end_time` (morning segment).
4. **Correction Regarding "Normal Access Resumes":**
   - Phrasing such as *"Normal access resumes"* or *"Internet unblocked"* is technically inaccurate and dangerous. If a 24/7 content policy (e.g. Adult content block) is active, adult content is **never** permitted.
   - **Accurate Parent-Facing Terminology:**
     - When schedule is active: `"Bedtime Schedule in effect until 6:30 AM"` (or `"Study Hours active"`).
     - Outside schedule window: `"Bedtime Schedule inactive (starts tonight at 9:30 PM)"`.
     - When no schedules exist: `"Continuous Protection (24/7 filtering active)"`.

---

### 2.2 Truth in Status: Distinguishing Protection Dimensions & Limitations

To maintain parent trust and avoid false security claims, the UI strictly distinguishes 4 independent states:

```
┌────────────────────────────────────────────────────────────────────────────────────────┐
│                          INDEPENDENT PROTECTION DIMENSIONS                             │
├────────────────────────────────┬───────────────────────────────────────────────────────┤
│ 1. Global Filtering State     │ Box AdGuard engine state (Active vs Paused).          │
│    (Layer 1)                   │ Controls whether DNS sinkhole is actively filtering.  │
├────────────────────────────────┼───────────────────────────────────────────────────────┤
│ 2. Device Protection State     │ Per-device setting (`Device.enabled`).                │
│    (Layer 2)                   │ When OFF, NetNest skips policy rules for that device. │
├────────────────────────────────┼───────────────────────────────────────────────────────┤
│ 3. Box Connectivity            │ HTTP reachability of NetNest Box on LAN.              │
│    (Appliance Health)          │ If disconnected, Box continues filtering locally.     │
├────────────────────────────────┼───────────────────────────────────────────────────────┤
│ 4. DNS-Bypass Limitations      │ External bypass vectors (Private DNS, DoH, VPN).      │
│    (Parent Education)          │ Devices using encrypted DNS bypass LAN DNS filtering. │
└────────────────────────────────┴───────────────────────────────────────────────────────┘
```

- **Protection Disclaimer:** The UI must never claim *"All home devices are 100% secure"*. Instead, the Home screen states:
  - *"Global DNS filtering is active on your home network."*
  - *"8 of 10 devices protected"* (accurately reflecting the count of devices where `Device.enabled == True`).
  - Contextual help icon (`Icons.Outlined.Info`) explaining: *"NetNest filters network-routed DNS. To prevent tech-savvy kids from bypassing protection, disable 'Private DNS' and VPN apps in their device settings."*

---

## 3. Data Sources and UX States for Every Home Metric & Status

Every metric and message on the Home tab is backed by an authentic API endpoint and database model with explicit handling for all states:

### 3.1 Global DNS Filtering Control (`FR-FLT-01`)
- **Data Source:**
  - Local SSOT: `BoxProfileRepository` / `HealthRepository` cached in Room (`isFilteringEnabled: Boolean`).
  - Network Source: `GET /api/v1/system/filtering` returns `{"filtering_enabled": bool}`.
  - Mutation: `PUT /api/v1/system/filtering` with `{"enabled": bool}`.
- **States:**
  - *Loading:* Switch disabled with mini spinner; status pill displays *"Checking status..."*.
  - *Content (Active ON):* Green badge *"Filtering Active"*, switch checked.
  - *Content (Paused OFF):* Amber badge *"Filtering Paused"*, switch unchecked.
  - *Stale / Offline:* Box unreachable over HTTP. Switch disabled; pill displays *"Filtering Active (Offline/Cached)"* with alert icon.
  - *Error:* Network failure during toggle rollback to prior state with snackbar *"Unable to reach NetNest Box to update filtering"*.

### 3.2 Live Schedule Status Banner (Layer 3 Status)
- **Data Source:**
  - Local SSOT: Room `ScheduleDao.observeAll()` and `PolicyDao.observeAll()`.
  - Calculation: Evaluated locally in `DashboardViewModel` against device clock and schedule timezone using `schedule_evaluator` logic.
- **States:**
  - *Loading:* Subtle shimmer over banner container.
  - *Active Window:* Indigo card with Moon icon: `"Bedtime Schedule in effect until 6:30 AM"`.
  - *Inactive Window:* Neutral card with Clock icon: `"Next: Bedtime starts tonight at 9:30 PM"`.
  - *Empty (No Schedules):* Card displays `"Continuous Protection — No scheduled downtime rules configured"`.
  - *Stale / Offline:* Evaluated against Room cache with subtle note: *"Schedule running on local clock"*.
  - *Error:* Banner gracefully hidden if Room schedule query fails.

### 3.3 Blocked & Allowed Queries Today (`FR-ACT-02`)
- **Data Source:**
  - Network Source: `GET /api/v1/activity/summary` with `start_time` set to today's start in UTC (`ActivitySummaryResponse(total_queries, blocked_queries, allowed_queries, blocked_by_category)`).
- **States:**
  - *Loading:* Shimmer placeholder over numbers.
  - *Content:* Formatted integer strings (e.g., Blocked: `"142"`, Total: `"1,248"`).
  - *Empty:* Display `"0"` if no queries recorded today.
  - *Stale / Offline:* Displays last cached summary with secondary label *"Updated [timestamp]"* or *"(Offline)"*.
  - *Error:* Displays `"—"` with a small retry icon button.

### 3.4 Protected Devices Metric (`FR-DEV-01`)
- **Data Source:**
  - Local SSOT: Room `DeviceDao.observeAll()`. Calculated directly as `val protectedCount = devices.count { it.enabled }` and `val totalCount = devices.size`.
- **States:**
  - *Loading:* Shimmer placeholder.
  - *Content:* `"8 of 10 devices protected"`.
  - *Empty:* `"0 devices discovered"` with action *"Verify Router DNS Setup"*.
  - *Stale / Offline:* Renders Room-persisted count with subtle offline indicator dot.
  - *Error:* Handled safely by Room reactive Flow (defaults to empty list).

---

## 4. Prioritized Three-Layer Feature Placement Matrix
 
```
┌────────────────────────────────────────────────────────────────────────────────────────┐
│                              THE 5 PARENTS-FIRST TABS                                  │
├──────────────────┬─────────────────┬─────────────────┬────────────────┬────────────────┤
│     1. HOME      │    2. FAMILY    │   3. POLICIES   │  4. SCHEDULES  │    5. MORE     │
├──────────────────┼─────────────────┼─────────────────┼────────────────┼────────────────┤
│ [Layer 1]        │ [Layer 2: WHO]  │ [Layer 2: WHAT] │ [Layer 3: WHEN]│ [Hub & Set.]   │
│ Global DNS       │ Segmented:      │ Safety Shields  │ Bedtime        │ 2-Column Grid: │
│ Filtering Switch │ Children &      │ (SafeSearch &   │ & Study Hours  │ • Box Profile  │
│ & Status Badge   │ LAN Devices     │ YouTube Restr.) │ Active Windows │ • Diagnostics  │
│                  │                 │                 │                │ • Router Guide │
│ [Layer 3]        │ Child Cards     │ Content         │ Cross-Midnight │ • Help & User  │
│ Live Bedtime &   │ displaying      │ Categories      │ Overnight Info │   Guide        │
│ Schedule Status  │ Policy Badge    │ (Adult, Games)  │                │                │
│ Banner           │                 │                 │ Pause/Resume   │ Settings:      │
│                  │ Device Cards    │ Custom Domain   │ Controls       │ • Account      │
│ Telemetry Grid   │ with Protection │ Rules (Allow /  │                │ • Language     │
│ (Queries/Blocks) │ & Overrides     │ Block List)     │ Preset Chips   │ • Sign Out     │
└──────────────────┴─────────────────┴─────────────────┴────────────────┴────────────────┘
```

### Detailed Mapping by Protection Layer

| Layer | Primary Placement | Essential Visible Controls | Secondary Shortcut | Destination Screen | Grounding & API Contract |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Layer 1: DNS-Based Filtering (WHAT)** | **Home Tab** | 1. Global Filtering Switch (`FR-FLT-01`)<br>2. Status Badge ("Filtering Active" vs "Filtering Paused")<br>3. Box connection subtitle | Box Profile screen via More tab | Operates directly in place on **Home** | `PUT /api/v1/system/filtering`<br>`HealthResponse.filtering_enabled`<br>AdGuard `POST /control/protection` |
| **Layer 2: Policy-Based Filtering (WHO & WHAT)** | **Family Tab** (WHO) & **Policies Tab** (WHAT) | 1. Child cards display assigned policy name<br>2. Segment switcher (Children vs Devices)<br>3. Device Protection Switch (`FR-DEV-03`)<br>4. Safety Shields toggles<br>5. Content Categories | Quick action from Child/Device detail sheets | **Policies Tab** & **Family Tab** | `Policy`, `Rule`, `Profile.policy_id`, `Device.profile_id`, `Device.enabled`, `/api/v1/policies`, `/api/v1/devices/{id}` |
| **Layer 3: Schedule-Based Filtering (WHEN)** | **Home Tab** & **Schedules Tab** | 1. Home Live Schedule Status Banner<br>2. Schedules Tab with Bedtime presets & Pause/Resume | Tap Home banner to switch to Schedules tab | **Schedules Tab** | `Schedule` (`policy_id`, `days`, `start_time`, `end_time`, `timezone`, `enabled`, `paused_until`), `/api/v1/schedules` |

---

## 5. Screen Inventory & Reorganized More Tab

The 5 tabs are maintained with clean, prioritized hierarchy:

```
Tab 1: HOME (Pulse & Live Controls)
├── Hero Card: Connected NetNest Box (Global DNS Switch + Status Badge)
├── Layer 3 Live Status Banner (Current Schedule State)
└── Quick Metrics Grid (Blocked Queries Today, Safe Queries, Protected Devices)

Tab 2: FAMILY (Family Governance - WHO)
├── Segmented Button Switcher: [ Children | Devices ]
├── Segment 1: Children Profiles
│   ├── Child Profile Cards (Avatar, Name, Age Tag, Assigned Policy Name, Device Count)
│   ├── ProfileFormBottomSheet (Name, Avatar, Age Group, Policy Selector Dropdown)
│   └── ChildDetailBottomSheet (Linked devices, policy reassignment, delete confirm)
└── Segment 2: LAN Devices
    ├── Dynamic Vendor Icon (Phone, Laptop, TV)
    ├── Friendly Custom Name (FR-DEV-02) + Hostname Subtitle
    ├── Layer 2: Device Protection Switch (FR-DEV-03 - Device.enabled)
    └── DeviceDetailBottomSheet (Profile assignment, policy override, delete confirm)

Tab 3: POLICIES (Rules Governance - WHAT)
├── Safety Shields Card (SafeSearch, YouTube Restricted Mode, In-App Ads & Tracker Shield)
├── Predefined Blocked Services Card (YouTube, TikTok, Instagram, Facebook, Roblox, Discord)
├── Content Categories Card (Adult, Gambling, Social Media, Gaming, Streaming, P2P toggles)
├── Custom Domain Rules Card (Allow / Block list with quick deletion)
└── AddRuleBottomSheet (Domain input, category/service mapping, validation)

Tab 4: SCHEDULES (Temporal Governance - WHEN)
├── SchedulesHeroCard (Current active downtime or next upcoming window)
├── Preset Chips (Bedtime 21:30–07:00, Study Hours 16:00–18:00, Dinner 18:30–20:30)
├── Context Mode Switcher (Bedtime Full Downtime vs. Study Mode Distraction Filtering)
├── Bonus Time Quick Actions (Grant +30 min / +60 min temporary override with auto-restore)
├── ScheduleItemCard (Active status pill, cross-midnight indicator, assigned child profile)
├── ScheduleFormBottomSheet (Day selection, time pickers, overnight helper)
└── PauseScheduleDialog (Duration selector: 15m, 30m, 1h, 2h + instant resume)

Tab 5: MORE (Administrative Hub & Secondary Access)
├── 2-COLUMN COMPACT FEATURE GRID:
│   ├── 1. Content Policies (Direct tab switch / shortcut)
│   ├── 2. Bedtime & Schedules (Direct tab switch / shortcut)
│   ├── 3. Activity Feed (Secondary Route: ActivityRoute)
│   ├── 4. Box Hardware Profile (Secondary Route: BoxProfileRoute)
│   ├── 5. Router DNS Setup Guide (Secondary Route: RouterDnsGuideRoute)
│   ├── 6. System Diagnostics (Secondary Route: DiagnosticsRoute)
│   └── 7. Parent Help & User Guide (Secondary Route: UserGuideRoute)
└── SETTINGS SECTION:
    ├── Account & Profile
    ├── Language Switcher (English / বাংলা)
    ├── Legal (Terms of Service, Privacy Policy)
    ├── App Version & Build
    └── Sign Out with Confirmation Dialog
```

---

## 6. Verification Status Separation (Code-Verified vs. Hardware-Tested vs. In-Progress)

To eliminate any ambiguity between documentation claims, verified code, and pending work:

| Capability | Code-Verified in Repo | Hardware-Tested on LAN | Implementation Status |
| :--- | :---: | :---: | :---: |
| **Backend API Services & Database Migrations** | 77/77 Pytest tests passing | Verified on Debian VM (`192.168.0.171`) | **COMPLETE** |
| **AdGuard Home Engine & DNS Resolution** | Mocked in Pytest suite | Ports 53 & 80 verified on LAN | **COMPLETE** |
| **Fast Pair mDNS & Manual IP Connect** | Unit tests passing | Verified on real Android hardware | **COMPLETE** |
| **Room Local Database & Offline-First DAOs** | Room tests passing | Verified on physical device | **COMPLETE** |
| **Cloud Parent Auth & Supabase Sync** | Unit tests passing | Verified on physical device | **COMPLETE** |
| **Global Filtering Backend (`/api/v1/system/filtering`)** | Pytest verified | Verified on live AdGuard instance | **COMPLETE** |
| **Global Filtering Android UI Binding (FR-FLT-01)** | Data layer verified | Pending Composable UI binding | **IN PROGRESS** |
| **Dedicated Box Profile Management (FR-BOX-07)** | Domain use case verified | Pending UI wiring & unpair dialog | **IN PROGRESS** |
| **Three-Layer UI/UX Screen Polish (Workstream 6)** | Plan formulated (ARCH-UX-008) | Awaiting User Approval | **APPROVAL BLOCKED** |

---

## 7. Unresolved Risks & Mitigations

1. **DNS-over-HTTPS (DoH) / Private DNS Bypass Risk:**
   - *Risk:* Modern Android (Android 9+) and iOS devices enable "Private DNS" or iCloud Private Relay by default, which routes DNS queries over encrypted TLS to third-party resolvers (Google, Cloudflare, Apple), bypassing NetNest's LAN DNS.
   - *Mitigation:* Documented prominently in the Parent User Guide with step-by-step instructions for disabling Private DNS on children's devices. Additionally, AdGuard Home blocks known DoH bootstrap domains (`dns.google`, `cloudflare-dns.com`).
2. **Appliance Clock Desynchronization:**
   - *Risk:* If the NetNest Box clock drifts, cross-midnight bedtime schedules may activate at the wrong hour.
   - *Mitigation:* The Linux appliance runs `systemd-timesyncd` synchronized via NTP, and system diagnostics (`FR-SYS-01`) reports Box system time.
3. **Optimistic UI Switch Rollback:**
   - *Risk:* When a parent toggles Global Filtering on Home, a momentary network blip could leave the UI in an inconsistent state.
   - *Mitigation:* ViewModel implements optimistic update with automatic rollback and user notification if the network call fails within the 5-second timeout window.

---

## 8. Explicit Hold Condition

**Implementation remains strictly paused.**

All application code, ViewModels, and Composables remain untouched. This validated plan is submitted for your explicit review and approval.
