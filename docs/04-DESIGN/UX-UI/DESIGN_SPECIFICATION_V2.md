# NetNest — Production UI/UX Design Specification (V2)

**Document ID:** DES-SPEC-002  
**Date:** 2026-10-16  
**Status:** APPROVED / IN-PROGRESS  
**Target:** Android Jetpack Compose (Material 3 Expressive)  
**Author:** NetNest Senior Android Product & UX Architecture Team  

---

## 1. Executive Summary & Problem Diagnosis

Physical device testing revealed critical discrepancies between documented intent and real user experience:
1. **Home/Dashboard Screen Noise:** First-run experience contained 3 stacked placeholder cards with repeated "hardware disconnected" and "family protection inactive" warnings, with no visual focal point or clear action hierarchy.
2. **Connect Box Duplicate Bug:** A configured, connected NetNest Box was rediscovered via mDNS and simultaneously presented below the active connection banner as a new candidate with an enabled "Connect" button.
3. **Missing Verification State:** Selecting a discovered Box previously bypassed health verification, saving the URL immediately without visual verification feedback.
4. **Artwork Transparency & Style Quality:** Previous drawables contained baked-in tinted circular panels (`#F3EDF7`) rather than genuine transparent backgrounds, reading as badge icons rather than cohesive product illustrations.
5. **Disorganized Hierarchy:** Inconsistent card wrapping, multiple competing CTAs, and lack of distinct connected vs. unconfigured vs. unreachable states.

---

## 2. Material 3 Expressive Foundations

### 2.1 Color Tokens & Theming
- **Primary / Authority:** `#7C3AED` (`primary`), `#6D28D9` (`onPrimaryContainer`)
- **Secondary / Parental Warmth:** `#FB7185` (`secondary`), `#E11D48`
- **Tertiary / Wi-Fi & Safety:** `#38BDF8` (`tertiary`), `#0284C7`
- **Surface & Background:** Dynamic container colors from `MaterialTheme.colorScheme`
- **Error & Attention:** `#EF4444` (`error`), `#FEE2E2` (`errorContainer`)
- **Success / Verified:** `#10B981` (`Color(0xFF10B981)`)

### 2.2 Typography Scale
- **Screen Title:** `headlineSmall` (24sp, FontWeight.Bold) for modal headers and primary hero titles.
- **Section Headers:** `titleMedium` (16sp, FontWeight.SemiBold) with `onSurface`.
- **Body & Guidance:** `bodyMedium` (14sp, FontWeight.Normal) with `onSurfaceVariant` for natural, calm readability.
- **Micro-Copy & Tags:** `labelMedium` (12sp, FontWeight.Medium).

### 2.3 Component Geometry & Spacing
- **Container Radiuses:** M3 Shape Tokens: 24dp for hero containers, 16dp for interactive cards, 12dp for inputs, 20dp for primary buttons.
- **Screen Margins:** Horizontal 20dp (or 24dp for focused modals); Vertical spacing rhythm in 8dp / 16dp / 24dp multiples.
- **Touch Targets:** All interactive affordances guarantee $\ge 48\text{dp} \times 48\text{dp}$ touch bounding boxes.

---

## 3. Screen-by-Screen UX Specifications

### 3.1 Destination 1: Home / Dashboard (`DashboardTab.HOME`)

#### State 1: Unconfigured (First-Run)
- **Top Bar:** `HomeTopAppBar` preserving user avatar, display name, and family role.
- **Composition:** Purposeful, single-focus empty state.
  - Transparent hero illustration (`ic_empty_home.xml`): NetNest appliance radiating a calm protective beacon.
  - Headline: "Set up your NetNest Box" (`headlineSmall`, center-aligned).
  - Body: "Connect your home appliance to manage internet bedtime rules, block mature websites, and protect your family's devices." (`bodyMedium`, center-aligned).
  - Primary Action: Prominent "Connect NetNest Box" button (height 52dp, rounded 20dp, primary container, elevation).
- **Explicit Removal:** Deleted the 3 redundant stacked cards ("Hardware Disconnected", "Family protection inactive", "Protected devices placeholder").

#### State 2: Configured & Verified Online
- **Top Bar:** `HomeTopAppBar`.
- **Composition:**
  - Active Protection Status Card with emerald pulse dot ("Protected & Active • 192.168.0.171").
  - Quick action to open Box details or pause protection.
  - Summary link to Devices and Children tabs.

#### State 3: Configured but Unreachable (Offline Warning)
- **Composition:**
  - Amber/Error subtle card: "NetNest Box Unreachable".
  - Subtitle: "Last connected to 192.168.0.171. Check power and Wi-Fi connection."
  - Action: "Check Connection" button navigating to Connect Box.

---

### 3.2 Destination 2: Children (`DashboardTab.CHILDREN`)
- **State:** Empty (No Child Profiles).
- **Top Bar:** `NetNestTopAppBar` with title "Children Profiles" and subtitle "Family members & bedtime rules".
- **Illustration:** `ic_empty_children.xml` (Family silhouette / guardian shield, fully transparent background).
- **Headline:** "No Children Added Yet".
- **Body:** "Create profiles for your children to set bedtimes, study hours, and website content filters."
- **Action:** If Box is connected: "Add Child Profile" (disabled/future hint); If Box unconnected: "Connect NetNest Box".

---

### 3.3 Destination 3: Devices (`DashboardTab.DEVICES`)
- **State A: Box Unconnected:**
  - **Illustration:** `ic_empty_box.xml` (Appliance awaiting network connection, fully transparent).
  - **Headline:** "Connect Box to Manage Devices".
  - **Body:** "Once your NetNest Box is connected, all phones, tablets, and laptops on your home Wi-Fi will appear here."
  - **Action:** "Connect NetNest Box" button.
- **State B: Box Connected, 0 Devices Detected:**
  - **Illustration:** `ic_empty_devices.xml` (Laptops & phones radiating search waves, fully transparent).
  - **Headline:** "No Devices Discovered".
  - **Body:** "Ensure your family devices are connected to your home Wi-Fi network."
  - **Action:** "Scan for Devices" outline button with progress spinner.
- **State C: Devices Present:** Populated list of devices with online status, MAC/IP, and profile assignment.

---

### 3.4 Destination 4: Activity (`DashboardTab.ACTIVITY`)
- **State:** Empty (No Activity Recorded).
- **Top Bar:** `NetNestTopAppBar` with title "DNS Activity" and subtitle "Real-time queries & security events".
- **Illustration:** `ic_empty_activity.xml` (Shield with calm analytics waves, fully transparent).
- **Headline:** "No Activity Recorded".
- **Body:** "DNS queries and blocked security events from your family's devices will show up here in real time."
- **Action:** If Box unconnected: "Connect NetNest Box".

---

### 3.5 Destination 5: More / Settings (`DashboardTab.MORE`)
- **Nature:** Persistent Settings Screen (NOT an empty state).
- **Top Bar:** `NetNestTopAppBar` with title "Settings & More" and subtitle "System status, rules & account".
- **Content:**
  - Group 1: Hardware & Network (Box connection settings, router DNS guide).
  - Group 2: Advanced Features (Schedules, Policy Rules, System Status).
  - Group 3: Legal & Privacy (Terms of Service, Privacy Policy).
  - Group 4: Account Actions (Sign out button with loading state).

---

## 4. Connect NetNest Box: Complete Flow & State Machine

```
                  ┌──────────────────────┐
                  │   Screen Launched    │
                  └──────────┬───────────┘
                             │
            Is Box Configured in DataStore?
                   /                    \
             YES                         NO
            /                              \
   ┌───────────────────────┐       ┌───────────────────────┐
   │ Verify Reachability   │       │ Idle / First-Run Hero │
   │ (probe /health)       │       │ ("Search for Box" CTA)│
   └──────────┬────────────┘       └──────────┬────────────┘
              │                               │
        Probe Result                     Tap "Search"
       /            \                         │
    SUCCESS       FAILURE           ┌─────────▼────────────┐
      /              \              │ Discovering (mDNS)   │
┌────▼────────┐   ┌───▼──────────┐  │ 12s scan timeout     │
│ Connected   │   │ Unreachable  │  └─────────┬────────────┘
│ State Card  │   │ Warning Card │            │
└────┬────────┘   └───┬──────────┘       Candidates?
     │                │                  /          \
"Switch Box"     "Reconnect"           FOUND       NONE
     │                │                  │           │
     └─────────┬──────┘                  │           │
               ▼                         ▼           ▼
        ┌──────────────┐         ┌──────────┐ ┌──────────────┐
        │  Scan mDNS   │         │Candidate │ │ Empty State  │
        └──────────────┘         │ Cards    │ │(ic_empty_box)│
                                 └────┬─────┘ └──────────────┘
                                      │
                                 Tap "Connect"
                                      │
                                 ┌────▼─────────────────┐
                                 │ Real Probe & Verify  │
                                 │ ("Verifying...")     │
                                 └────┬─────────────────┘
                                      │
                                Success / Fail
                                /            \
                        ┌──────▼─────┐   ┌────▼────────────┐
                        │ Save to DB │   │ Inline Error    │
                        │ & Return   │   │ ("Unreachable") │
                        └────────────┘   └─────────────────┘
```

### 4.1 Endpoint Normalization & Duplicate Prevention Algorithm
When mDNS emits a `DiscoveredBox`:
1. **Normalize Configured URL:**
   $$\text{cleanConfigured} = \text{configuredUrl.trim().removeSuffix("/").lowercase()}$$
   Extract host and port: e.g., `192.168.0.171:8000`.
2. **Normalize Candidate URL:**
   $$\text{cleanCandidate} = \text{candidate.baseUrl.trim().removeSuffix("/").lowercase()}$$
   Extract candidate host and port: e.g., `192.168.0.171:8000`.
3. **Equivalence Evaluation:**
   Candidate is deemed **already connected** if:
   - `cleanConfigured == cleanCandidate`, OR
   - Candidate host address matches configured host address AND ports match.
4. **UI Filtering Rule:**
   If a discovered candidate matches the currently configured Box:
   - It is **suppressed from the candidate list**.
   - It is displayed solely as the **Active Connected Box** (or updated with current mDNS service name).
   - If other distinct boxes exist on LAN (e.g. `192.168.0.172`), they are shown under "Other Boxes on Network".

---

## 5. Asset Inventory & Verification Table

| Asset Identifier | Format | Dimensions | Background | Visual Theme |
|---|---|---|---|---|
| `ic_empty_home.xml` | Android Vector Drawable | 240x240dp | **100% Transparent** | NetNest smart appliance emitting protective safety shield waves |
| `ic_empty_box.xml` | Android Vector Drawable | 200x200dp | **100% Transparent** | NetNest hardware router with scanning radio arcs |
| `ic_empty_devices.xml` | Android Vector Drawable | 200x200dp | **100% Transparent** | Connected laptop and mobile phone with Wi-Fi radar |
| `ic_empty_children.xml` | Android Vector Drawable | 200x200dp | **100% Transparent** | Child profile avatar surrounded by guardian protection badge |
| `ic_empty_activity.xml` | Android Vector Drawable | 200x200dp | **100% Transparent** | Clean analytics chart with shield emblem and safe queries |
| `ic_connect_box_hero.xml` | Android Vector Drawable | 240x240dp | **100% Transparent** | Hero smart router with status LEDs, dual antennas, and emerald emblem |

---

## 6. Acceptance Criteria

1. **Dashboard First-Run:** Only the clean `ic_empty_home` illustration, title, description, and "Connect NetNest Box" button are displayed on Home when no Box is connected. No redundant cards.
2. **Connect Box Duplicate Fix:** When a Box is connected, it is displayed in the active connection area. It is NEVER duplicated in the candidate list.
3. **Real Verification:** Clicking "Connect" on a candidate displays "Verifying…", probes `/api/v1/health`, and only saves on HTTP 200 OK.
4. **Artwork Transparency:** Every vector asset renders with zero colored rectangle or white box background.
5. **Secondary Top Bars:** Strict compliance across all secondary screens (centered title, back arrow, NO subtitle).
6. **No Regressions:** Google Auth, Supabase profile sync, Room persistence, and bilingual localization remain 100% functional.
