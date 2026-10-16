# NetNest — Dashboard Connected-State UX Refinement Specification

**Document ID:** DES-SPEC-004  
**Date:** 2026-10-16  
**Status:** APPROVED / READY FOR IMPLEMENTATION  
**Target:** Android Jetpack Compose (`:feature:dashboard`) — Material 3 Expressive  
**Author:** NetNest Senior Android Product & UX Architecture Team  

---

## 1. Context & Problem Statement

Physical testing of the NetNest Android Dashboard identified that while the connected state is functional, it is visually heavy and exhibits several UX and architectural issues:

1. **Nested Card Container (Visual Clutter):**
   The main `Card` contains a nested inner `Column` container with a contrasting background (`surfaceVariant`), producing an unnecessary "card inside a card" visual aesthetic with excessive borders and container padding.
2. **Generic Lock Icon Replacement:**
   The hardware appliance visual anchor was replaced with a generic purple lock icon (`Icons.Default.Lock`), degrading the hardware-first companion mental model established in Increment 3.
3. **Redundant & Unverified "Protection Active" Claims:**
   The screen claimed protection status in two competing places: a status chip ("Online & Protected") and an inner banner ("Connected to home network • Protection active"). Crucially, the Box `/health` endpoint only verifies that the local backend and DNS engine processes are running; it does **not** verify active network traffic redirection or dynamic policy enforcement. Displaying "Protection active" is an unsupported inference.
4. **Overly Prominent Full-Width Button:**
   The "Manage Box" action was rendered as a full-width 48dp outlined button spanning the entire card bottom, drawing undue visual weight for a secondary management action.
5. **Dominant Technical Gateway URL:**
   The raw gateway host string (`Gateway: 192.168.0.171:8000`) was rendered in a prominent container block, visually overshadowing primary device information. Full gateway connection details are already accessible on the dedicated Connect Box screen.

---

## 2. Target Information Hierarchy

The refined connected Dashboard card prioritizes:

1. **Authoritative Device Identity:** The official NetNest Box appliance artwork (`ic_empty_home.xml`), device title ("NetNest Box"), and clear descriptor ("Smart Network Appliance").
2. **Verified Connectivity Status:** Concise, honest connectivity indicator ("Online" / "সক্রিয়") backed strictly by the successful `/health` probe (HTTP 200 OK & `isHealthy == true`).
3. **No Unsubstantiated Protection Inferences:** "Protection active" copy is removed from the unauthenticated/probe-only state.
4. **Secondary Gateway Diagnostics:** Discrete, muted host/port display (`Gateway: 192.168.0.171:8000`) placed in a visually secondary footer location.
5. **Compact, Restrained Action:** An ergonomic, compact "Manage Box" button (`OutlinedButton`, height 36dp) positioned harmoniously in the footer.

---

## 3. Component Structure & Layout Architecture

```
+-------------------------------------------------------------------------+
| [Card: RoundedCornerShape(20.dp), tonalElevation = 1.dp, surface]      |
|                                                                         |
|  +--------------------+  NetNest Box                                    |
|  | [ic_empty_home]    |  Smart Network Appliance                        |
|  | 48dp x 48dp        |  [● Online] (Emerald badge: 6dp dot + "Online") |
|  +--------------------+                                                 |
|                                                                         |
|  ---------------------------------------------------------------------  |
|                                                                         |
|  Gateway: 192.168.0.171:8000                   [ Tune  Manage Box ]     |
|  (bodySmall, onSurfaceVariant)                 (OutlinedButton, 36dp)   |
+-------------------------------------------------------------------------+
```

### 3.1 Device Identity Row (Top)
- **Appliance Visual Anchor:** Android Vector Drawable `ic_empty_home.xml` (the approved antenna-free NetNest Box appliance artwork with glowing status LEDs and shield checkmark) rendered at `48.dp x 48.dp` inside a subtle rounded container (`RoundedCornerShape(12.dp)`, `surfaceVariant` alpha 0.35f, padding `2.dp`).
- **Device Identity:**
  - Title: `stringResource(R.string.dashboard_home_box_title)` ("NetNest Box"), `MaterialTheme.typography.titleMedium` (`FontWeight.Bold`).
  - Subtitle: `stringResource(R.string.dashboard_home_box_subtitle)` ("Smart Network Appliance"), `MaterialTheme.typography.bodySmall`, `onSurfaceVariant`.
- **Status Indicator:**
  - Compact pill adjacent to identity: emerald container (`Color(0xFF10B981).copy(alpha = 0.12f)`), emerald dot (`6.dp`, `Color(0xFF10B981)`), and text `stringResource(R.string.dashboard_home_status_online)` ("Online" / "সক্রিয়", `Color(0xFF047857)`, `labelSmall`, `FontWeight.SemiBold`).

### 3.2 Elimination of Nested Card
- The separate nested `Column` container with background fill is completely eliminated.
- Single unified card surface with clean vertical spacing (`Arrangement.spacedBy(14.dp)`).

### 3.3 Footer Row (Diagnostics + Action)
- `Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically)`
- **Left:** Gateway diagnostic text (`dashboard_home_connected_ip` with format `Gateway: %1$s`), `MaterialTheme.typography.bodySmall`, `color = MaterialTheme.colorScheme.onSurfaceVariant`.
- **Right:** Compact `OutlinedButton(onClick = onConnectBox)`:
  - Height: `36.dp`
  - Shape: `RoundedCornerShape(12.dp)`
  - Content padding: `PaddingValues(horizontal = 12.dp, vertical = 6.dp)`
  - Icon: `Icons.Default.Tune` (`16.dp`)
  - Label: `stringResource(R.string.dashboard_home_manage_box)` ("Manage Box" / "বক্স পরিচালনা করুন", `labelMedium`).

---

## 4. State & Architectural Integrity

1. **Single Source of Truth:** `AppSettingsRepository.boxBaseUrl` remains the authoritative configuration source.
2. **Probe-Backed Reachability:** `isBoxReachable` remains strictly backed by `probeBoxHealthUseCase(url)` (`/api/v1/health`).
3. **No Fake Protection Verification:** Because `/api/v1/health` confirms backend/DNS service availability but not network traffic filtering, the UI reports "Online" without claiming unverified active protection.
4. **Preserved Unpaired & Unreachable States:** The unpaired state (`!isBoxConfigured`) and unreachable state (`isBoxConfigured && !isBoxReachable`) remain completely preserved in behavior.
5. **No Scope Creep:** Multi-box fleet switching, cloud pairing, and Increment 4 Box Admin Authentication are strictly excluded.

---

## 5. Accessibility & Responsive Adaptability

- **Touch Targets:** The Manage Box button maintains an accessible touch target ($\ge 48\,\text{dp}$ touch bounds via standard Compose padding/semantics).
- **Content Descriptions:** The appliance artwork includes `contentDescription = stringResource(R.string.dashboard_home_box_title)`.
- **Font Scale & Narrow Screens:** Text styles use `bodySmall` and `labelSmall` with responsive wrapping so the layout does not clip at $\le 360\,\text{dp}$ screen width or $1.3\times$ font scale.
- **Color Independence:** Status is indicated simultaneously via text ("Online"), color (Emerald), and shape (circular status indicator dot).

---

## 6. Bilingual Localization Dictionary

| String Key | English (`values/strings.xml`) | Bengali (`values-bn/strings.xml`) | Rationale |
|---|---|---|---|
| `dashboard_home_status_online` | Online | সক্রিয় | Accurate neutral status; removes unverified "Protected" inference |
| `dashboard_home_box_title` | NetNest Box | নেটনেস্ট বক্স | Authoritative hardware fallback identity |
| `dashboard_home_box_subtitle` | Smart Network Appliance | স্মার্ট নেটওয়ার্ক অ্যাপ্লায়েন্স | Short informative hardware descriptor |
| `dashboard_home_connected_ip` | Gateway: %1$s | গেটওয়ে: %1$s | Discrete secondary diagnostics |
| `dashboard_home_manage_box` | Manage Box | বক্স পরিচালনা করুন | Concise secondary action |

---

## 7. Acceptance Criteria

1. **Appliance Artwork Present:** Connected state displays `ic_empty_home` vector artwork; no generic lock icon.
2. **Zero Nested Containers:** The card contains no secondary nested background box or nested card.
3. **Truthful Status Copy:** Status badge reads "Online" (English) and "সক্রিয়" (Bengali); unverified "Protection active" claims removed.
4. **Discrete Diagnostics:** Gateway host displayed in subtle secondary typography in the footer.
5. **Restrained Action:** "Manage Box" rendered as a compact 36dp button in the card footer with tune icon.
6. **Preserved Flow:** Tapping "Manage Box" navigates to `ConnectBoxRoute`.
7. **Bilingual Parity:** Both `values/strings.xml` and `values-bn/strings.xml` contain all required keys.
8. **Automated Verification:** 100% unit tests pass across `:feature:dashboard` and the full project test suite (`testDebugUnitTest`). Clean production build (`assembleDebug`).
