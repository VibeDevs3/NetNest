# Architecture & Implementation Plan: Commercial Zero-Friction Setup & Child Companion App

## Executive Summary & Root-Cause Context

NetNest is targeting a commercial launch for consumer parents in Bangladesh, where **over 80% of parents are non-technical**.

### 1. The Core Commercial Dilemma
- In Bangladesh, home networks are fragmented across **100+ router & ONU models**:
  - **Locked GPON ONUs (50%+):** Huawei (HG8145V5), ZTE (F660/F670L), V-SOL, BDCOM installed by local ISPs with locked admin credentials or disabled DNS settings.
  - **Diverse Budget Routers (40%+):** Tenda (F3, F6, TX2), TP-Link (Archer, WR841N), Netis, Mercusys, D-Link, Totolink, Xiaomi.
  - **The Secondary DNS Leak:** If parents leave Secondary DNS blank, routers automatically insert their own IP (`192.168.0.1`), allowing native apps (YouTube, Meta) to failover and bypass NetNest.
- **The Child Tampering Reality:**
  - Modern children easily discover that Android Private DNS can be disabled with two taps in `Settings > Network & internet > Private DNS > Off`.
  - Children bypass Wi-Fi filters by switching to 4G SIM mobile data (Grameenphone, Banglalink, Robi) or downloading free VPNs (TurboVPN, SuperVPN).

---

## The 5 Commercial Product Features Matrix

| # | Feature Name | Target Problem in Bangladesh | Implementation Layer |
|---|---|---|---|
| **1** | **Zero-Touch Smart Shield** (প্লাগ অ্যান্ড প্লে প্রটেকশন) | Parents cannot/will not log into router | NetNest Appliance (Debian) |
| **2** | **Anti-Bypass Guard** (অটো বাইপাস ব্লকার) | Apps bypass via Secondary DNS / Google DNS | Appliance iptables NAT Redirection |
| **3** | **Smart Router Assistant & Leak Detector** (স্মার্ট রাউটার হেল্পার) | Confusing router UIs & silent DNS leaks | Parent Android App (`:feature:dashboard`) |
| **4** | **ISP Lock Breaker (Smart DHCP Takeover)** (আইএসপি লক ব্রেকার) | Locked Huawei/ZTE/V-SOL fiber GPON ONUs | Backend API + AdGuard DHCP Engine |
| **5** | **Everywhere Shield (NetNest Kids App)** (ঘরের বাইরেও সুরক্ষা) | 4G SIM data bypass & settings tampering | Child Companion Android App (`:app-child`) |

---

## Architectural Workflow

```mermaid
flowchart TD
    subgraph Home Network (Wi-Fi)
        Router["Home Router / GPON ONU (Any Brand)"]
        Box["NetNest Hardware Box (LAN Port)"]
        ChildDevice["Child Phone / Tablet / TV / PC"]

        ChildDevice -->|DNS Port 53 / 853| Router
        Box -->|Feature 1 & 2: Port 53 Redirection| BoxAG["AdGuard Home Engine"]
        Router -.->|Secondary DNS Leak Attempt (192.168.0.1:53)| BoxAG
        Box -->|Feature 4: Smart DHCP Server Takeover| Router
    end

    subgraph On Child Phone (Wi-Fi & 4G Mobile Data)
        KidsApp["NetNest Kids Companion App (Feature 5)"]
        KidsApp -->|Anti-Tamper Guardian| AccServ["Accessibility Service"]
        KidsApp -->|Anti-Uninstall| DevAdmin["Device Admin Receiver"]
        KidsApp -->|Everywhere Shield (4G Data)| LocalVPN["Local VpnService Loopback"]

        AccServ -->|Locks Settings / Private DNS| PINPrompt["4-Digit Parent PIN Required"]
        LocalVPN -->|Blocks Third-Party VPNs| TurboBlock["Only 1 VPN Allowed by Android OS"]
    end

    subgraph Parent Mobile App
        ParentApp["NetNest Parent App"]
        ParentApp --> Diagnostics["Feature 3: Live DNS Leak Diagnostic (Green/Orange Badge)"]
        ParentApp --> RouterGuide["Feature 3: Smart Bilingual Router Guide (Tenda/TP-Link/Netis/GPON)"]
        ParentApp --> DHCPSwitch["Feature 4: 1-Tap Smart DHCP Network Toggle"]
        ParentApp --> ChildPair["Feature 5: QR Code Pairing for NetNest Kids App"]
    end
```

---

## Ponytail Audit: Complexity & Over-Engineering Filter

Before designing the code, we run a **Ponytail Audit** to eliminate unnecessary bloat:
1. **`delete:`** Do NOT build a full enterprise MDM cloud server. Asking parents to factory-reset phones or run ADB commands will kill consumer adoption.
2. **`native:`** Use native Android `AccessibilityService` and `DeviceAdminReceiver` for tamper protection and PIN challenge—zero custom kernel drivers or root required.
3. **`reuse:`** Build the Child Companion app as `:app-child` inside the existing Android multi-module project, reusing `:core:network`, `:core:ui`, `:core:security`, and `:core:database`.
4. **`stdlib:`** Use Linux `iptables` NAT PREROUTING on the Debian appliance to intercept port 53 without running custom deep-packet inspection daemons.
5. **`yagni:`** Do not build multi-tenant cloud relays for Tier 1 LAN interception; keep local-first.

---

## Detailed Implementation Phases

### Phase 1: Feature 1 & 2 — Zero-Touch Smart Shield & Anti-Bypass Guard (Appliance)
* **Goal:** Make NetNest resilient to router misconfigurations (e.g., Secondary DNS left as `192.168.0.1`, or child configuring manual `8.8.8.8`).
* **Task 1.1: Appliance IP Forwarding & NAT Redirection (`iptables`):**
  - Enable `net.ipv4.ip_forward = 1` in `/etc/sysctl.d/99-netnest.conf`.
  - In `backend/app/services/policy_reconciliation_service.py`:
    - Add `sync_appliance_nat_redirects()` ensuring NAT PREROUTING redirection rules:
      `iptables -t nat -A PREROUTING -p udp --dport 53 -j REDIRECT --to-ports 53`
      `iptables -t nat -A PREROUTING -p tcp --dport 53 -j REDIRECT --to-ports 53`
  - Ensures any DNS query originating from a child device to the router gateway (`192.168.0.1:53`) or external DNS (`8.8.8.8:53`) is redirected directly into AdGuard Home (`127.0.0.1:53`).
* **Task 1.2: Verification on Debian Appliance (`192.168.0.171`):**
  - Verify `netfilter-persistent save` and test querying `192.168.0.1:53` from child IP `192.168.0.129`.

---

### Phase 2: Feature 3 — Smart Router Assistant & Live DNS Leak Diagnostic (Parent App)
* **Goal:** Give parents instant visual clarity on whether their home network is 100% shielded or leaking through router secondary DNS.
* **Task 2.1: Live DNS Leak Diagnostic on Dashboard (`:feature:dashboard`):**
  - In `DashboardViewModel.kt`, inspect network `DnsAddresses` via `ConnectivityManager`:
    - If `DnsAddresses` contains both NetNest Box IP and another IP (`192.168.0.1` or public DNS):
      - State: `DnsHealth.LEAK_DETECTED`
      - Render an accessible alert card: *"Secondary DNS Leak Detected — Some apps may bypass filtering. Tap to fix in 1 minute."*
    - If only NetNest Box IP is active:
      - State: `DnsHealth.OPTIMAL`
      - Render emerald green shield: *"Network 100% Shielded (সম্পূর্ণ সুরক্ষিত)"*.
* **Task 2.2: Smart Bilingual Router Guide (`:feature:setup` & `:feature:settings`):**
  - Brand auto-detection from gateway MAC OUI (Tenda, TP-Link, Netis, GPON/Generic).
  - 3-step visual cards with 1-tap copy buttons:
    - Primary DNS: `192.168.0.171` `[Copy / কপি]`
    - Secondary DNS: `192.168.0.171` `[Copy / কপি]`
    - Clear Bengali callout: *"সেকেন্ডারি ডিএনএস খালি রাখবেন না, দুটোতেই এই আইপি দিন।"*
    - Button: *"Open Router Page (রাউটার পেজ খুলুন)"* (`http://192.168.0.1`).

---

### Phase 3: Feature 4 — ISP Lock Breaker (Smart DHCP Takeover)
* **Goal:** Overcome locked ISP fiber GPON routers (Huawei, ZTE, V-SOL) where parents cannot edit DNS settings.
* **Task 3.1: Backend DHCP API Integration (`/api/v1/system/dhcp`):**
  - Add DHCP client methods in `backend/app/integrations/adguard/client.py`:
    - `get_dhcp_status()`
    - `set_dhcp_config(enabled: bool, interface: str, range_start: str, range_end: str, gateway: str, dns: str)`
  - Add API endpoints in `backend/app/api/v1/endpoints/system.py`:
    - `GET /api/v1/system/dhcp` (status, active leases)
    - `POST /api/v1/system/dhcp/enable` (enables AdGuard DHCP server with sole NetNest Box DNS)
    - `POST /api/v1/system/dhcp/disable`
* **Task 3.2: Parent App Smart DHCP Switch (`:feature:settings`):**
  - Add a 1-tap card in Settings: *"ISP Lock Breaker (Smart DHCP)"*.
  - When enabled, NetNest Box becomes the DHCP server for the home network, dispensing itself as both Primary and Secondary DNS.

---

### Phase 4: Feature 5 — Everywhere Shield (NetNest Kids Companion App)
* **Goal:** Protect child devices on 4G cellular data (Grameenphone, Banglalink, Robi) outside home Wi-Fi and prevent tampering.
* **Task 4.1: Gradle Module Setup (`:app-child`):**
  - Add `:app-child` in `android/settings.gradle.kts`.
  - Application ID: `com.vibedevs3.netnest.kids`.
  - Reuses `:core:common`, `:core:ui`, `:core:security`, `:core:network`.
* **Task 4.2: Anti-Tamper Accessibility Guardian (`NetNestAccessibilityService`):**
  - Listens for `AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED` and `TYPE_WINDOW_CONTENT_CHANGED` on `com.android.settings`.
  - Detects if the child enters:
    - `PrivateDnsModeDialog` / Private DNS settings
    - VPN settings / third-party VPN apps
    - App Info $\rightarrow$ Uninstall / Force Stop for `com.vibedevs3.netnest.kids`
  - Immediately launches full-screen Parent PIN lock overlay or performs `GLOBAL_ACTION_BACK` if unauthenticated.
* **Task 4.3: Device Admin Receiver (`NetNestAdminReceiver`):**
  - Registers `android.app.admin.DeviceAdminReceiver`.
  - Disables standard Android app uninstallation.
  - Requires 4-digit Parent PIN to request deactivation.
* **Task 4.4: Local Loopback DNS Filter (`NetNestVpnService`):**
  - Registers lightweight local `VpnService` loopback.
  - Occupies Android's single active VPN slot so rogue VPNs (TurboVPN, SuperVPN, 1.1.1.1 WARP) cannot start.
  - Routes device DNS to NetNest Box when on Wi-Fi, or NetNest secure relay on 4G SIM data.
* **Task 4.5: QR-Code Pairing Flow:**
  - Parent app generates QR code containing Child Profile ID, Box Base URL, and encrypted Parent PIN hash.
  - NetNest Kids app scans QR code to automatically provision the child device in 5 seconds.

---

### Phase 5: Automated Testing, Deployment & Verification
* **Task 5.1: Backend Tests:**
  - Unit tests for iptables rule generation in `test_policy_reconciliation_service.py`.
  - Unit tests for DHCP endpoints in `test_system.py`.
  - Ensure 100% pytest pass rate.
* **Task 5.2: Android Tests:**
  - Unit tests for `DnsLeakDetector` in `:feature:dashboard`.
  - Unit tests for PIN validation and accessibility detection in `:app-child`.
  - Ensure `:app:testDebugUnitTest` and `:app-child:testDebugUnitTest` pass.
* **Task 5.3: Physical Device Acceptance:**
  - Verify on Google Pixel 9:
    - Dashboard displays DNS Leak status correctly.
    - Router guide displays copy buttons and Bengali copy.
    - NetNest Kids blocks settings tampering and locks uninstall.
