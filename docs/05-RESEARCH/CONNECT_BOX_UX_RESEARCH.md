# Research: Connect NetNest Box UX & Discovery Architecture

**Document ID:** RES-004  
**Date:** 2026-10-16  
**Status:** COMPLETE  
**Author:** NetNest Engineering & UX Architecture  
**Target Audience:** Android Engineers, UX Designers, QA Engineers  

---

## 1. Executive Summary

This research document analyzes industry best practices for local hardware discovery and onboarding companion mobile applications (such as home router managers, smart home hubs, and companion devices) to inform the redesign of the **Connect NetNest Box** experience in the NetNest Android application.

Our primary users are parents and guardians in Bangladesh. The design must be approachable, calm, trustworthy, accessible, and free of technical networking jargon (e.g. CIDR notation, socket bindings, mDNS TXT records).

---

## 2. Industry Product Analysis & Patterns

### 2.1 eero (Home Mesh Router Onboarding)
* **Sources:** [eero Support & Setup Documentation](https://support.eero.com)
* **Observed Flow:**
  1. *Physical guidance:* Visual depiction of plugging in power and Ethernet with micro-copy instructing the user to stay on the same home network.
  2. *Active Searching:* An animated, pulsing graphic paired with reassuring copy (*"Looking for your eero..."*). No technical fields are shown.
  3. *Immediate Positive Feedback:* The animation transforms into a distinct success state (*"Found your eero"*) displaying the hardware model and a clear "Continue" button.
  4. *Graceful Degradation:* If discovery times out (15–30 seconds), eero transitions to an empathetic troubleshooting screen (*"We couldn't find an eero on your network"*) with physical checks (power light status, Wi-Fi connection) and an alternative manual entry path (serial number / barcode).
* **Lessons for NetNest:**
  - Never trap the user in an infinite loading spinner.
  - Separate automatic discovery from manual entry.
  - Provide actionable physical checks when discovery fails (e.g., "Is your Box powered on?", "Are phone and Box on the same Wi-Fi?").

### 2.2 TP-Link Tether (Router Companion App)
* **Sources:** [TP-Link Tether App Documentation](https://www.tp-link.com/support/faq/1206/)
* **Observed Flow:**
  1. Opens with a card-based search scanning local broadcast/multicast domains.
  2. Lists all discovered router/extender devices with human-readable names and local IP addresses.
  3. Allows tapping any discovered router to initiate connection and verify management port access.
  4. Surfaces a dedicated "Add Manually" option in the top app bar or bottom overflow if the router is on a separate VLAN or broadcast is blocked.
* **Lessons for NetNest:**
  - When multiple NetNest Boxes exist on a network (e.g. test environments or multi-unit homes), present a clear, selectable list with device name and LAN IP.
  - Keep manual setup reachable via a clean secondary action, but do not clutter the primary discovery view with input text fields.

### 2.3 Google Fast Pair & Companion Device Architecture
* **Sources:** [Google Fast Pair Specifications](https://developers.google.com/nearby/fast-pair/spec_overview), [Android Developers Companion Device Manager](https://developer.android.com/guide/topics/connectivity/companion-device-pairing)
* **Core Principles:**
  - *Zero-Redundancy Handoff:* Once the hardware is identified, transition smoothly into feature configuration without re-prompting.
  - *Contextual Permissions:* Request local network / multicast permissions in-flow with clear user value rationale.
  - *Progressive Disclosure:* Limit initial onboarding to the critical path (identifying and verifying the appliance). Advanced diagnostics (database health, DNS query latency) belong in system diagnostics, not the primary connection screen.
* **Lessons for NetNest:**
  - The initial Connect Box screen must focus on a single user goal: **finding and connecting the parent's Box**.
  - Technical diagnostic chips (e.g. "API Operational", "Database Healthy", "DNS Filtering Active") should only be shown during manual troubleshooting or verification, not as clutter on the first-run search screen.

### 2.4 Android Network Service Discovery (`NsdManager`)
* **Sources:** [Official Android Network Service Discovery Guide](https://developer.android.com/connectivity/connect-devices-wirelessly/nsd)
* **Architecture Best Practices:**
  - *Multicast Lock:* Android devices (especially Samsung, Xiaomi, and Pixel with battery optimizations) drop incoming multicast packets unless a `WifiManager.MulticastLock` is held during active discovery. The lock must be released as soon as discovery stops.
  - *Lifecycle Safety:* `NsdManager.stopServiceDiscovery()` must be called when the user navigates away or discovery times out to conserve radio power and prevent resource leaks.
  - *Resolution Throttling:* Resolve candidates sequentially or manage resolve listeners cleanly, as legacy Android platforms queue resolution requests.
  - *Validation Gate:* Discovering an mDNS packet (`_netnest._tcp`) proves that a service is advertising, but **does not guarantee the backend API is ready**. The client must perform a lightweight `/api/v1/health` HTTP probe before declaring a candidate ready for connection.

---

## 3. What Patterns Are NOT Applicable to NetNest

1. **Bluetooth Low Energy (BLE) Pairing:**
   - Products like eero and Fast Pair use BLE for out-of-box provisioning before Wi-Fi is configured. NetNest connects via existing home Ethernet/LAN where the Box already has a DHCP lease. No Bluetooth hardware or permissions are required.
2. **Cloud Relay Pairing:**
   - Cloud pairing and remote tunneling are explicitly deferred to Phase 13. All Increment 3 communication is strictly local LAN.
3. **Automatic Silent Connection without User Confirmation:**
   - In environments with multiple servers (e.g., testing or multi-box setups), the app must show the candidate box and allow the parent to confirm before binding the host.

---

## 4. Derived User Journey (10 Distinct Stages)

```
[1. Unconfigured Initial State] 
         │ (Tap "Search for Box" or auto-start)
         ▼
[2. Discovery In Progress] ──(Timeout 12s)──► [6. No Box Found (Empty State)]
         │                                            │ (Retry / Manual)
         ▼ (Compatible Box Found)                     ▼
[3. Discovered Candidates List]              [10. Manual Connection Screen]
         │ (User taps "Connect")                      │ (Validate Host & Port)
         ▼                                            ▼
[4. Candidate Verifying / Probing] ◄──────────────────┘
         │
         ├───(Probe Fails)──► [8. Connection / Server Error]
         │                              │ (Retry)
         ▼ (Health Check 200 OK)        ▼
[5. Connection Verified & Saved]
         │
         ▼
[9. Connected State (Banner / Disconnect)]
```

| Stage | UI Treatment | Key Actions |
|---|---|---|
| **1. Unconfigured** | Hero vector illustration, calm heading (*"Find your NetNest Box"*), explanatory text. | Primary: *"Search for Box"*, Secondary: *"Connect manually"*. |
| **2. Searching** | Circular progress indicator, pulsing radar/search aura, reassuring copy (*"Searching your home Wi-Fi..."*). | Cancel scan, Navigate back. |
| **3. Candidates Found** | Clean card list of discovered boxes (Service name, LAN IP, port). | Select Box to connect. |
| **4. Verifying** | Progress spinner next to selected candidate; probing `/api/v1/health`. | Non-interactive brief wait. |
| **5. Verified & Saved** | Success checkmark banner; active Box IP saved to DataStore; emits navigation event. | Continue to Dashboard. |
| **6. No Box Found** | Card-free empty illustration (`ic_empty_box`), comforting copy, practical checks. | *"Try Searching Again"*, *"Connect Manually"*. |
| **7. Permission Denied** | Informative banner explaining why Local Network / Multicast permission is needed. | *"Open Settings"*, *"Enter IP Manually"*. |
| **8. Probe Failed** | Inline error banner (*"Cannot reach Box at 192.168.0.x"*). | *"Retry"*, *"Check IP address"*. |
| **9. Already Connected** | Clean active connection banner showing configured URL with status. | *"Disconnect Box"*, *"Switch Box"*. |
| **10. Manual Setup** | Dedicated secondary screen: IP input, Port input (default 8000), inline validator, Test button, Save button. | Top bar back arrow to return to auto-discovery. |

---

## 5. Decision Summary

1. **Restructure Screen Architecture:** Decouple `ConnectBoxScreen` into an automatic discovery experience, moving the technical manual IP/Port form to a dedicated secondary route `ManualConnectBoxRoute` (`ManualConnectBoxScreen`).
2. **Card-Free Hero & Empty States:** Use authentic, scalable Android XML Vector Drawables resting directly on container backgrounds.
3. **Bilingual Localization:** Supply complete, culturally natural English and Bengali strings for all 10 stages in `res/values/strings.xml` and `res/values-bn/strings.xml`.
4. **Resilient Multicast Lifecycle:** Manage `WifiManager.MulticastLock` and coroutine-scoped resolution in `NsdBoxDiscoveryRepositoryImpl`.
5. **Strict Host Isolation:** Use isolated unauthenticated `OkHttpClient` for candidate health probing without attaching cloud or local tokens.
