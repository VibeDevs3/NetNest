# Architecture & Implementation Plan: Option A — Family Protection & Client-Isolated UX

## Executive Summary & Problem Context

NetNest is a parental control system, not an enterprise network firewall.
Parents reported confusion and poor UX with the current labels:
- The Home screen showed a large toggle: **"Global DNS Filtering"** with subtitle *"Filtering active across all home devices"*, and the Box card badge displayed `● House Protected`.
- Meanwhile, the Children screen showed a per-child **"DNS Protection"** toggle.
- This creates two major problems:
  1. **Mental Model Collision:** Parents fear NetNest will block YouTube, social media, or games on Dad's phone, Mom's laptop, or the living room Smart TV.
  2. **Backend Leak Risk:** Unassigned policies in `policy_reconciliation_service.py` were previously capable of emitting global block rules (`||domain^`) without `$client=`, potentially blocking adult devices on the LAN.

## Approved Resolution (Option A)

1. **Client Isolation by Default:** Unassigned devices on the LAN (parents, smart TVs, guests) are 100% unrestricted. Content and service blocks apply ONLY to devices assigned to a Child Profile with DNS Protection turned ON.
2. **Harmonized Home Screen Copy:**
   - Pill: `● Protection Active` (instead of `House Protected`).
   - Section Title: **"Family Protection"** (instead of `Global DNS Filtering`).
   - Subtitle: Dynamic, reassuring copy:
     - With children: *"Protecting {childName} ({count} devices) · Unassigned devices browse unrestricted."*
     - No children/devices yet: *"Ready · Assign devices to children to activate protection. Other devices browse unrestricted."*
     - Paused: *"Protection paused until {time} · All devices browsing unrestricted."*
   - Control: Master Protection Switch + Quick Pause buttons (15m, 30m, 1h).
3. **Harmonized Settings Screen Copy:**
   - Card Title: **"Family Protection Engine"**
   - Active: *"Active · Enforcing parental rules on assigned child devices. Unassigned devices browse unrestricted."*
   - Paused: *"Paused · All devices browsing unrestricted without parental restrictions."*
4. **Backend Rule Compilation Guard:**
   - `policy_reconciliation_service.py`: Delete global rule emission for unassigned policies. All content, category, service, and custom domain rules must be client-scoped with `$client={ip}`.

---

## Detailed Task Breakdown

### Task 1: Backend Policy Reconciliation Guard
**Files:** `backend/app/services/policy_reconciliation_service.py`, `backend/tests/services/test_policy_reconciliation_service.py`
- [ ] Remove global block rule compilation for unassigned policies in `compile_adguard_rules`.
- [ ] Ensure all content/category/service rules require an assigned device IP.
- [ ] Keep anti-circumvention rules network-wide (DoT bootstrap blocking).
- [ ] Update unit tests in `test_policy_reconciliation_service.py` and verify with pytest.
- [ ] Deploy backend to Debian appliance (`192.168.0.171`).

### Task 2: Home Dashboard UI & Copy Harmonization
**Files:** `android/feature/dashboard/src/main/res/values/strings.xml`, `android/feature/dashboard/src/main/java/com/vibedevs3/netnest/feature/dashboard/ui/DashboardScreen.kt`, `android/feature/dashboard/src/test/...`
- [ ] Update strings in `strings.xml`:
  - `dashboard_global_filtering_label` -> "Family Protection"
  - `dashboard_home_status_protected_pill` -> "Protection Active"
  - Dynamic subtitle strings explaining that unassigned devices browse unrestricted.
- [ ] Update `HomeBoxProtectionStrip` in `DashboardScreen.kt` to display dynamic summary of protected children and unassigned devices.
- [ ] Update dashboard tests.

### Task 3: Settings Box Profile UI & Copy Harmonization
**Files:** `android/feature/settings/src/main/res/values/strings.xml`, `android/feature/settings/src/main/java/com/vibedevs3/netnest/feature/settings/boxprofile/BoxProfileScreen.kt`
- [ ] Update strings in `strings.xml`:
  - `box_profile_filtering_card_title` -> "Family Protection Engine"
  - `box_profile_filtering_card_desc_active` -> "Active · Enforcing parental rules on assigned child devices. Unassigned devices browse unrestricted."
  - `box_profile_filtering_card_desc_paused` -> "Paused · All devices browsing unrestricted without parental restrictions."
- [ ] Update settings tests.

### Task 4: Build, Test & Physical Device Deployment
- [ ] Run test suites across affected modules.
- [ ] Run `:app:assembleDebug`.
- [ ] Deploy to Pixel 9 and capture screenshot to verify live UX.
