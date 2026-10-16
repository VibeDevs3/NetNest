# NetNest — Dashboard Production UI/UX Design Specification (V3)

**Document ID:** DES-SPEC-003  
**Date:** 2026-10-16  
**Status:** APPROVED / IN-PROGRESS  
**Target:** Android Jetpack Compose (Material 3 Expressive)  
**Author:** NetNest Senior Android Product & UX Architecture Team  

---

## 1. Executive Summary & Companion App Research

Based on physical device feedback and comparative analysis of leading smart home and companion network applications (Google Home / Fast Pair, eero, TP-Link Tether, and Nest WiFi):

1. **Hardware-Centric Identity over Network Abstraction:**
   Parents do not think in terms of "gateways" or "IP addresses". They think of the physical hardware appliance plugged into their home router. A companion app must feature the actual physical device visual (compact white appliance, no antennas) rather than generic Wi-Fi router icons.
2. **Balanced Visual Hierarchy in Unpaired State:**
   The unpaired first-run screen must have a single focal point: centered hardware appliance illustration, a clear reassuring headline ("No NetNest Box paired"), concise explanatory copy, and a well-proportioned, accessible primary button ("Pair a Box"). The button must not dominate the entire screen width as an oversized rectangular slab.
3. **Paired State Presentation:**
   The paired dashboard screen must present the device identity ("NetNest Box"), an authoritative online status indicator backed by real health probes, subtle network diagnostic info (never raw URL as primary headline), an appliance visual anchor, and a clear "Manage Box" action.
4. **Top Bar Action Affordance:**
   An accessible plus (`+`) icon button in the Top App Bar allows parents to pair or switch their NetNest appliance at any time directly from the Home tab.

### 1.1 Multi-Box Architectural Analysis & Honest Scope Documentation

- **Current Backend & Data Model Capability:**
  The NetNest backend currently operates as a single standalone local appliance per home network. The local Android data layer (`AppSettingsRepository`) persists a single `boxBaseUrl: Flow<Result<String?>>`.
- **Top Bar Plus Action Semantics:**
  Tapping the Top Bar `+` icon triggers the standard Connect Box flow (`ConnectBoxRoute`). If a Box is already paired, this flow allows the parent to discover and switch to a different NetNest Box or re-pair the existing Box.
- **Architectural Boundary:**
  Multi-box fleet management (multiple boxes under a single account) is a Phase 13 Cloud feature. We strictly document this single-box appliance boundary without fabricating multi-device switching tabs.

---

## 2. Complete 6 UX States Matrix

| State ID | State Name | Trigger / Condition | Visual Representation | Primary Action |
|---|---|---|---|---|
| **ST-01** | **Unpaired / First-Run** | `isBoxConfigured == false` | Flat Card (`surface` color, `RoundedCornerShape(20.dp)`, `0.dp` elevation & zero drop shadow) containing `img_netnest_box.png` (889×584 appliance render with brand logo, floating + orb, beacon waves), headline, and "Connect your NetNest Box to start protecting your home network" | "Pair a Box" with `+` icon (M3 Pill `Button` with `CircleShape`, height 48dp, centered) |
| **ST-02** | **Paired & Online** | `isBoxConfigured == true && isBoxReachable == true` | Single-row Card: 3D NetNest Box appliance graphic (`img_netnest_box_connected.png`), "NetNest Box" title, "Connected" badge with `ic_wifi` icon (no dot), right-center right arrow button (no gateway IP, no separate manage box button) | Right arrow button / card tap triggers Box management (`onConnectBox`) |
| **ST-03** | **Unreachable / Warning** | `isBoxConfigured == true && isBoxReachable == false && !isCheckingReachability` | Error Container Card: Warning icon, "NetNest Box Unreachable", explanation with host, retry option | "Retry Connection" (`Button`) + "Manage Box" (`OutlinedButton`) |
| **ST-04** | **Checking Reachability** | `isCheckingReachability == true` | Subtle spinner in retry button or non-intrusive progress bar; preserves paired card context | Actions disabled during probe |
| **ST-05** | **Profile Sync Pending** | `profileSyncState is ProfileSyncState.Failed` | Top banner with info icon, "Profile sync pending", and "Retry" button | Retry sync button |
| **ST-06** | **Transient Message** | `errorMessage != null` | Standard M3 Snackbar at bottom of screen with automatic dismissal | Auto-dismiss / tap |

---

## 3. Material 3 Expressive Tokens & Specifications

### 3.1 Color Palette
- **Primary / Brand Accent:** `MaterialTheme.colorScheme.primary` (`#7C3AED` NetNest Violet)
- **Secondary Warmth:** `MaterialTheme.colorScheme.secondary` (`#FB7185` NetNest Coral)
- **Verified Online Indicator:** Emerald Green (`Color(0xFF10B981)`) with soft glow container
- **Warning / Offline:** `MaterialTheme.colorScheme.error` (`#EF4444`) and `errorContainer` (`#FEE2E2` / dark equivalent)
- **Surface & Background:** `MaterialTheme.colorScheme.surface` and `MaterialTheme.colorScheme.background`

### 3.2 Typography Tokens
- **Screen Hero Headline:** `MaterialTheme.typography.headlineSmall` (24sp, FontWeight.Bold)
- **Device Identity Title:** `MaterialTheme.typography.titleMedium` (16sp, FontWeight.Bold)
- **Body Guidance:** `MaterialTheme.typography.bodyMedium` (14sp, FontWeight.Normal, `onSurfaceVariant`)
- **Status Badges & Labels:** `MaterialTheme.typography.labelMedium` (12sp, FontWeight.SemiBold)
- **Diagnostic / Host Subtext:** `MaterialTheme.typography.bodySmall` (12sp, FontWeight.Normal, `onSurfaceVariant`)

### 3.3 Geometry & Elevation
- **Cards:** `RoundedCornerShape(24.dp)` with `2.dp` tonal elevation (Unpaired container: flat Card `RoundedCornerShape(20.dp)` with `0.dp` elevation and zero drop shadow)
- **Buttons:** `CircleShape` (Pill) or `RoundedCornerShape(20.dp)` with min height `48.dp`, min touch target `48.dp x 48.dp`
- **Pills / Status Badges:** `RoundedCornerShape(12.dp)` or `CircleShape`
- **Horizontal Screen Padding:** `20.dp`

---

## 4. Vector Artwork Specification (`ic_empty_home.xml`)

- **Format:** Android Vector Drawable (`240dp x 240dp`, viewport `240 x 240`).
- **Appliance Form Factor:**
  - Modern, compact white/light plastic casing (`#F8FAFC`, `#E2E8F0`, `#CBD5E1`).
  - Sleek horizontal form factor with rounded bevels (`CornerRadius 12`).
  - **NO ANTENNAS** (NetNest is a plug-in Ethernet/LAN appliance, not a Wi-Fi router).
  - Subtle status LEDs: Power/Online (Emerald `#10B981`), Wi-Fi/LAN link (Cyan `#38BDF8`), Protection (Violet `#7C3AED`).
  - Center protective shield emblem in brand purple and emerald.
- **Ambient Aura:**
  - Radiating protective beacon arcs in translucent violet (`#7C3AED`) and soft cyan (`#38BDF8`).
  - Clean floating protective sparkle stars in coral rose (`#FB7185`) and cyan (`#38BDF8`).
- **Background:**
  - **100% Transparent** (no colored solid boxes, no tinted oval backplates).

---

## 5. Bilingual Localization Dictionary

| String Resource ID | English (`values/strings.xml`) | Bengali (`values-bn/strings.xml`) |
|---|---|---|
| `dashboard_home_unpaired_headline` | No NetNest Box paired | কোনো নেটনেস্ট বক্স সংযুক্ত নেই |
| `dashboard_home_unpaired_description` | Connect your NetNest Box to start protecting your home network | আপনার হোম নেটওয়ার্ক সুরক্ষিত রাখতে নেটনেস্ট বক্স সংযুক্ত করুন |
| `dashboard_home_pair_box_button` | Pair a Box | বক্স সংযুক্ত করুন |
| `dashboard_home_add_box_content_desc` | Pair or switch NetNest Box | নেটনেস্ট বক্স সংযুক্ত বা পরিবর্তন করুন |
| `dashboard_home_box_title` | NetNest Box | নেটনেস্ট বক্স |
| `dashboard_home_status_online` | Online | সক্রিয় |
| `dashboard_home_connected_details` | Connected to home network • Protection active | হোম নেটওয়ার্কে সংযুক্ত • সুরক্ষা ব্যবস্থা সক্রিয় |
| `dashboard_home_manage_box` | Manage Box | বক্স পরিচালনা করুন |
| `dashboard_home_box_unreachable_title` | NetNest Box Unreachable | নেটনেস্ট বক্স পাওয়া যাচ্ছে না |
| `dashboard_home_box_unreachable_desc` | Cannot connect to your NetNest Box at %1$s. Check power and home network. | %1$s ঠিকানায় নেটনেস্ট বক্সের সাথে সংযোগ স্থাপন করা যাচ্ছে না। পাওয়ার ও হোম নেটওয়ার্ক পরীক্ষা করুন। |
| `dashboard_home_retry_connection` | Retry Connection | পুনরায় চেষ্টা করুন |

---

## 6. Acceptance Criteria

1. **Unpaired State:** Centered white appliance graphic (no antennas), concise headline, calm description, and a balanced M3 button (`Pair a Box`). No oversized full-width slab button.
2. **Paired State:** Device-centric card featuring appliance visual anchor, "NetNest Box" headline, emerald "Online & Protected" badge, subtle host details, and "Manage Box" action.
3. **Top Bar Plus Action:** Accessible "+" icon button present on the Home tab, with localized content description, initiating the pair/switch flow.
4. **Unreachable State:** Clear warning card with working "Retry Connection" button (with spinner during probe) and "Manage Box" option.
5. **No Collateral Regressions:** Google Auth, Profile setup, Navigation, Devices screen integration, and unit tests continue passing 100%.
