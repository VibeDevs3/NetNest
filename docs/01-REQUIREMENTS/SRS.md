# NetNest — Production-Grade Software Requirements Specification (SRS)

**Document Identifier:** SRS-NETNEST-002  
**Version:** 2.0 (Comprehensive Scenario-Based Production Specification)  
**Status:** APPROVED / AUTHORITATIVE BASELINE  
**Authority:** Governed by `docs/00-START-HERE/DECISIONS.md`, ADR-001 through ADR-017, `PROJECT.md`, `SPEC.md`, `openapi.yaml`, `SECURITY.md`, `TESTING.md`, and Material 3 Expressive Guidelines.

---

## 1. Document Overview & System Purpose

### 1.1 Purpose
NetNest is a commercial-grade, parent-friendly home network guardian appliance and Android companion application. It provides parents with transparent, non-technical, and reliable control over their children's internet access, screen time, and digital safety without requiring network engineering expertise.

### 1.2 System Topology & Architecture Constraints (Locked)
The product operates strictly under the locked **Hybrid Local-First Architecture** (ADR-001 through ADR-015):
1. **Existing Home Router Remains Gateway:** The user's existing home Wi-Fi router remains the primary router, gateway, DHCP server, NAT device, and Wi-Fi access point. NetNest is **not** a router replacement and does not act as a transparent inline bridge or default gateway.
2. **LAN Connection:** The NetNest Box connects to the home router's LAN via Ethernet and obtains a stable local IP address.
3. **DNS-Based Redirection:** The router is configured once (guided by NetNest onboarding) to distribute the NetNest Box's LAN IP address as the primary DNS server to all LAN clients via DHCP.
4. **AdGuard Home Core Engine:** The NetNest Box hosts AdGuard Home as its embedded DNS filtering engine (listening on ports 53 and 80), resolving upstream queries through Quad9 (`https://dns10.quad9.net/dns-query`).
5. **Local Authoritative Control Plane:** The local Python/FastAPI backend on the NetNest Box is the authoritative source of truth for all LAN devices, child profiles, filtering policies, schedules, and DNS query activity. All core filtering and schedule rules execute locally without cloud dependence.
6. **NetNest Cloud Identity Domain:** A distinct cloud service boundary (Firebase Auth + Supabase PostgreSQL) exists exclusively for parent account identity, multi-device login, profile metadata, and telemetry. Core network protection remains 100% operational during cloud or ISP outages.
7. **Scope Boundary & Bypass Disclosure (ADR-010):** NetNest enforces parental controls strictly at the DNS resolution layer. The product explicitly disclaims packet-level deep inspection and does not claim to prevent manual client DNS overrides, hardcoded DNS, VPNs, Tor, or cellular mobile data bypasses.

---

## 2. The Mandatory Three-Layer Product Model

All three functional layers are mandatory and cumulative in operation. None may be omitted, replaced by mocks, or treated as optional.

```text
                  Incoming Client DNS Request (e.g. "tiktok.com")
                                       │
     ┌─────────────────────────────────▼─────────────────────────────────┐
     │ Layer 1: DNS-Based Blocking (WHAT is blocked)                    │
     │ - Global Engine Status & Authoritative ON/OFF Toggle              │
     │ - Custom Global Blocklists & Allowlists                           │
     │ - Safe Search & Threat Intelligence Filtering                     │
     └─────────────────────────────────┬─────────────────────────────────┘
                                       │
     ┌─────────────────────────────────▼─────────────────────────────────┐
     │ Layer 2: Policy-Based Blocking (WHO is affected)                  │
     │ - Network Device Identity (Client IP/MAC Resolution)              │
     │ - Child Profile Assignment & Age Group Policies                   │
     │ - Category Rules (Adult, Gambling, Social, Gaming)                │
     │ - Custom Domain Overrides (Allow overrides Block)                 │
     └─────────────────────────────────┬─────────────────────────────────┘
                                       │
     ┌─────────────────────────────────▼─────────────────────────────────┐
     │ Layer 3: Schedule-Based Blocking (WHEN policy is active)          │
     │ - Appliance Authoritative Clock & Local Timezone                  │
     │ - Bedtime & Study Hours Recurring Time Windows                    │
     │ - Cross-Midnight Intervals (e.g., 21:30 to 07:00)                 │
     │ - Temporary Pause & Rule Overrides                                │
     └─────────────────────────────────┬─────────────────────────────────┘
                                       │
                         Evaluated DNS Decision
                       /                        \
                  ALLOW                          BLOCK
                    │                              │
         Resolve Upstream IP               Return 0.0.0.0
                    │                              │
                    └──────────────┬───────────────┘
                                   │
     ┌─────────────────────────────▼─────────────────────────────────────┐
     │ Observability & Telemetry Subsystem (NOT Layer 4)                 │
     │ - Background AdGuard Query Log Ingestion (30s Timer)              │
     │ - In-Memory Paged Activity History & Aggregated Summaries         │
     │ - Subsystem Health Monitoring (/api/v1/health)                    │
     └───────────────────────────────────────────────────────────────────┘
```

### Layer 1: DNS-Based Blocking (WHAT)
Defines network-wide DNS filtering capabilities. It encompasses domain allowlists, domain blocklists, category-based blocklists, and an authoritative **Global DNS Filtering ON/OFF control**. When Layer 1 is globally OFF, the appliance acts solely as an unfiltered DNS forwarder.

### Layer 2: Policy-Based Blocking (WHO)
Maps physical network clients (identified by IP and MAC addresses) to human family members (Child Profiles). It applies specific rules (e.g., blocking social media for a 10-year-old while allowing it for parents, or blocking specific services like YouTube Shorts and TikTok) using a deterministic precedence hierarchy:
$$\text{Device Override} \succ \text{Profile Custom Allow} \succ \text{Profile Custom Block} \succ \text{Specific Service Block} \succ \text{Category Block} \succ \text{Global Policy}$$
It also encompasses child safety shields: In-App Ads & Tracker Shield, Parental Controls (Adult), Safe Browsing (Malware/Phishing), and Safe Search enforcement.

### Layer 3: Schedule-Based Blocking (WHEN)
Applies temporal constraints to policies. It activates and deactivates restrictions based on time of day, day of week, and context modes:
- **Bedtime / Full Downtime:** Enforces full internet restrictions during sleeping hours.
- **Study Mode / Homework Hours:** Restricts entertainment, gaming, social media, and video streaming distractions while keeping educational resources and general search accessible.
- **Per-Child Bonus Time:** Allows a parent to grant temporary extra time (e.g., +30m, +1h) with automatic expiration and appliance-clock restoration.
The NetNest Box's hardware/OS clock is the sole authority for time evaluation, correctly accounting for cross-midnight spans and timezone differences.

---

## 3. Scenario-Based Functional Requirements

### 3.1 Global Filtering & Box Management (FR-FLT / FR-BOX)

#### FR-FLT-01: Authoritative Global DNS Filtering ON/OFF Control
- **Description:** A single authoritative global toggle controlling whether NetNest Box applies DNS filtering policies across the home network.
- **Locations:** Must be accessible from both:
  1. The **Dashboard** NetNest Box card.
  2. The dedicated **NetNest Box Profile** screen.
- **Preconditions:** The NetNest Box is configured and reachable (`isBoxConfigured == true && isBoxReachable == true`).
- **Parent/Child Scenario:**
  - *Given* a parent has configured bedtime rules and blocked social media for their children's tablets,
  - *When* the parent needs to temporarily troubleshoot home internet access or allow unrestricted access for guests and switches Global Filtering OFF,
  - *Then* the NetNest Box immediately instructs AdGuard Home (`POST /control/protection` with `enabled: false`) to stop all filtering; client devices immediately resolve all lawful domains without blocking, while the Android app remains paired and connected, and all child profiles, devices, and schedules remain fully intact.
  - *When* the parent switches Global Filtering back ON,
  - *Then* the NetNest Box re-enables AdGuard Home protection (`POST /control/protection` with `enabled: true`), immediately restoring all child profile restrictions and bedtime schedules without requiring re-configuration.
- **Behavioral Rules:**
  - Turning filtering OFF must **never** disconnect, unpair, or delete the Box.
  - The Android app must remain connected and paired while filtering is OFF.
  - Both Dashboard and Box Profile screens must observe and display the same authoritative state via reactive Flow, with immediate bidirectional synchronization.
  - Network state must be verified: `GET /control/status` returns `protection_enabled: false`.
  - The setting must persist across Box reboots, backend service restarts, and app restarts.
- **Acceptance Criteria:**
  - [x] Toggle exists on Dashboard Box card and Box Profile screen.
  - [x] Toggling OFF sends authenticated `PUT /api/v1/system/filtering` with `{"enabled": false}`.
  - [x] Toggling ON sends authenticated `PUT /api/v1/system/filtering` with `{"enabled": true}`.
  - [x] Querying blocked domain on port 53 returns valid IP when OFF, and `0.0.0.0` when ON.
  - [x] State survives backend service restart and app relaunch.

#### FR-BOX-07: Dedicated NetNest Box Profile Management
- **Description:** A dedicated management screen providing detailed appliance hardware identity, connection status, subsystem health, passcode change, disconnect, and unpair actions.
- **Navigation:** Accessible from Dashboard Home tab by tapping the Box card or "Manage Box" action button.
- **Parent Scenario:**
  - *Given* a parent is managing their home network and navigates to the NetNest Box Profile screen,
  - *When* viewing the screen,
  - *Then* the parent sees the Box identity from `GET /api/v1/system/info` (name "NetNest Box", model "NetNest One", firmware version), LAN IP address, DNS port, live health indicators (Control Plane, Local Storage, DNS Filter, Sync), and the Global Filtering switch.
  - *When* the parent selects "Change Box Passcode",
  - *Then* an authenticated bottom sheet or dialog prompts for the current passcode and new passcode (minimum 8 characters), validates inputs, updates credentials via `PUT /api/v1/auth/password`, and securely updates stored Keystore tokens without leaking secrets.
  - *When* the parent selects "Disconnect",
  - *Then* a confirmation dialog explains that the app will disconnect from the active session while retaining pairing configuration; confirming resets active session and returns to disconnected state.
  - *When* the parent selects "Unpair / Remove Box",
  - *Then* a high-attention destructive confirmation dialog warns that unpairing will erase local Box tokens and wipe cached device records; confirming clears `EncryptedTokenDataStore`, clears `box_base_url` from `AppSettingsRepository`, executes `NetNestDatabase.clearAllTables()`, and returns the app to the clean first-run unpaired state.
- **Acceptance Criteria:**
  - [x] Box Profile screen displays appliance identity, IP/port, version, and health status.
  - [x] Global DNS Filtering switch is interactive and synchronized with Dashboard.
  - [x] Change Passcode validates input, requires current passcode, and updates Keystore token upon success.
  - [x] Disconnect cleanly ends active connection without destroying pairing data.
  - [x] Remove/Unpair wipes Keystore credentials, clears configured host URL, and calls Room `clearAllTables()`.

---

### 3.2 Network Device Inventory & Management (FR-DEV)

#### FR-DEV-01: LAN Devices Inventory & Discovery
- **Description:** Real-time and persisted list of all client devices detected on the home network.
- **Parent Scenario:**
  - *Given* a family has laptops, iPhones, and Android tablets connected to home Wi-Fi,
  - *When* the parent opens the "Devices" tab on the Android app,
  - *Then* the app displays all discovered devices from Room storage (`DeviceEntity`), showing vendor name, hostname, IP address, MAC address, online/offline status dot, protection status, and assigned child profile name.
- **Acceptance Criteria:**
  - [x] Devices observed via Room reactive `Flow<List<Device>>`.
  - [x] Network pull-to-refresh triggers authenticated `syncDevices()`.
  - [x] Unconnected state renders `NetNestEmptyState` with `ic_empty_box.xml`.
  - [x] Zero devices state renders `NetNestEmptyState` with `ic_empty_devices.xml`.

#### FR-DEV-02: Device Custom Naming
- **Description:** Ability for parents to assign human-friendly nicknames (e.g. "Sarah's iPad") to technical network hostnames.
- **Parent Scenario:**
  - *Given* a device appears as `android-a1b2c3d4e5` in the devices list,
  - *When* the parent taps "Rename" and inputs "Rahim's Tablet",
  - *Then* the app performs an optimistic update in Room, executes `updateDevice(id, customName = "Rahim's Tablet")`, pushes to Box backend `PUT /api/v1/devices/{id}`, and reconciles the new name across all screens.
- **Acceptance Criteria:**
  - [x] Rename dialog validates name length (1 to 50 characters).
  - [x] Updated name appears on Device Card, Children profile details, and Activity feed.

#### FR-DEV-03: Individual Device Protection Toggle
- **Description:** Binary switch per device to pause or resume parental control enforcement for that specific client.
- **Parent Scenario:**
  - *Given* an older child needs temporary unrestricted access for school research,
  - *When* the parent toggles the protection switch OFF on the child's laptop card,
  - *Then* the backend updates `Device.enabled = false`, triggers `reconcile_policies()`, and removes client-specific block rules from AdGuard Home (`set_rules()`), while all other family devices remain protected.
- **Acceptance Criteria:**
  - [x] Instant UI switch feedback backed by optimistic Room update.
  - [x] Backend recompiles AdGuard rules without client IP filter.

#### FR-DEV-04: Device Child Profile Assignment
- **Description:** Assigning or reassigning a network device to a specific Child Profile.
- **Parent Scenario:**
  - *Given* a newly discovered gaming console is detected on Wi-Fi,
  - *When* the parent taps "Assign Profile" and selects "Tariq (Age 12)",
  - *Then* the device is linked to Tariq's profile ID in Room and backend SQLite, immediately inheriting Tariq's bedtime schedules and category blocks.
- **Acceptance Criteria:**
  - [x] Selection sheet displays all existing child profiles plus an "Unassigned" option.
  - [x] Device inherits active policy and schedule rules upon assignment.

---

### 3.3 Child Profiles & Age Group Rules (FR-PRO)

#### FR-PRO-01: Child Profiles Overview
- **Description:** Overview of all family members, their age groups, linked device counts, and active policy status.
- **Parent Scenario:**
  - *Given* a parent has two children (Amina, age 8; Farhan, age 14),
  - *When* opening the "Children" tab,
  - *Then* the screen displays profile cards for Amina and Farhan showing their avatars, age tags, number of linked devices (e.g. "2 devices"), and an active protection badge.
- **Acceptance Criteria:**
  - [x] Profiles read from Room `ProfileDao.observeAll()`.
  - [x] Shows empty state `ic_empty_children.xml` when no profiles exist.

#### FR-PRO-02: Child Profile Creation & Editing
- **Description:** Adding or updating a child profile with name, age group, and assigned policy.
- **Parent Scenario:**
  - *Given* a parent wants to add their youngest child to NetNest,
  - *When* tapping "Add Child Profile", inputting "Amina", selecting Age Group "Child (Under 10)", and choosing the "Elementary Protection" policy,
  - *Then* the app sends `POST /api/v1/profiles/` to the Box, inserts the entity into Room, and updates the UI immediately.
- **Acceptance Criteria:**
  - [x] Form validates non-empty name (2 to 50 characters).
  - [x] Created profile associates with the chosen policy in SQLite.

#### FR-PRO-03: Child Profile Deletion & Cascades
- **Description:** Deleting a child profile safely without orphaning or deleting physical devices.
- **Parent Scenario:**
  - *Given* a child profile is deleted,
  - *When* the parent confirms deletion in the confirmation dialog,
  - *Then* the profile is removed from SQLite and Room; any devices previously assigned to this profile have `profile_id` set to `null` (Unassigned) and revert to default network policy.
- **Acceptance Criteria:**
  - [x] Foreign keys handle profile deletion gracefully (`ON DELETE SET NULL`).
  - [x] Linked devices are not deleted from the network inventory.

---

### 3.4 Content Policies & Category Filtering (FR-POL)

#### FR-POL-01: Content Policies Overview
- **Description:** Viewing and configuring content filtering policies.
- **Parent Scenario:**
  - *Given* a parent opens "Content Policies" from the More tab,
  - *When* viewing a policy (e.g. "Child Default"),
  - *Then* the parent sees active category toggles (Adult, Gambling, Social Media, Gaming) and custom domain rules.
- **Acceptance Criteria:**
  - [x] Policy entities observed from Room `PolicyDao`.
  - [x] Displays total active block rules and category summaries.

#### FR-POL-02: Category Rules (Adult, Gambling, Social, Gaming, Streaming, P2P)
- **Description:** High-level toggle switches for pre-curated content categories.
- **Parent Scenario:**
  - *Given* a parent wants to block social media on school nights,
  - *When* the parent toggles "Social Media" to blocked in the policy,
  - *Then* the backend creates/enables category rule `type = "CATEGORY", target = "social", action = "BLOCK"`, recompiles AdGuard rules via `reconcile_policies()`, and blocks TikTok, Facebook, Instagram, Snapchat, and Twitter on all assigned child devices.
- **Acceptance Criteria:**
  - [x] Toggling category persists in `rules` table.
  - [x] AdGuard Home receives compiled domain rules for the category scoped to client IP.

#### FR-POL-03: Custom Domain Rules (Allow & Block)
- **Description:** Adding specific custom domain exceptions (e.g. block `distraction.com`, allow `khanacademy.org`).
- **Parent Scenario:**
  - *Given* a school educational site is inadvertently flagged by a generic filter,
  - *When* the parent adds an ALLOW rule for `khanacademy.org`,
  - *Then* the backend compiles rule `@@||khanacademy.org^$client=...`; AdGuard Home's exception engine ensures this site resolves even if a higher-level category would otherwise restrict it.
- **Acceptance Criteria:**
  - [x] Domain validation rejects invalid formats, IP addresses, and URLs with paths.
  - [x] Allowlist rules use AdGuard `@@||` syntax and take precedence over blocklist rules.

#### FR-POL-04: Specific Service Blocking (YouTube, TikTok, Instagram, Facebook, Roblox, Discord)
- **Description:** One-tap, parent-friendly toggles for popular distracting apps and short-form video platforms without requiring parents to know technical domain names.
- **Parent Scenario:**
  - *Given* a parent wants to block TikTok and YouTube Shorts on their child's tablet while keeping WhatsApp open for family messages,
  - *When* the parent opens Child Profile and toggles "TikTok" and "YouTube" to blocked,
  - *Then* the backend compiles client-scoped domain bundles (e.g. for TikTok: `tiktok.com`, `tiktokv.com`, `tiktokcdn.com`, `byteoversea.com`, `musical.ly`) into AdGuard Home rules for that child's device IP (`$client=...`), leaving other devices unaffected.
- **Acceptance Criteria:**
  - [ ] UI provides quick toggles for top services: YouTube, TikTok, Instagram, Facebook, Roblox, Discord.
  - [ ] Backend stores service block rules with `type = "SERVICE"` or maps to curated domain bundles.
  - [ ] AdGuard Home enforces service blocking per client IP.

#### FR-POL-05: In-App Ads & Tracker Shield
- **Description:** Profile-level shield that filters intrusive advertising networks and behavioral trackers within children's mobile games and apps.
- **Parent Scenario:**
  - *Given* a child plays free games with predatory advertising and telemetry,
  - *When* the parent enables the "In-App Ads & Trackers" shield for the child's profile,
  - *Then* the appliance blocks known ad/tracking CDN domains for the child's assigned devices without disrupting gameplay.
- **Acceptance Criteria:**
  - [ ] Shield toggle accessible in Child Profile and Policies.
  - [ ] Backend applies ad and tracker domain blocks scoped to child devices.

---

### 3.5 Bedtime & Time Window Schedules (FR-SCH)

#### FR-SCH-01: Context-Aware Schedules (Bedtime Downtime vs. Study Mode)
- **Description:** Time-windowed parental rules controlling when internet restrictions engage, supporting both full downtime (Bedtime) and study-focused distraction filtering (Study Mode).
- **Parent Scenario:**
  - *Given* a parent wants study hours (16:00 to 18:00) to block social media and gaming while leaving homework websites accessible, and bedtime (21:30 to 07:00) to restrict all recreational internet,
  - *When* configuring schedules on the child's profile,
  - *Then* the schedule engine evaluates active time windows against the Box's local clock:
    - During **Study Mode**, entertainment and social services are blocked while school domains remain open.
    - During **Bedtime**, all recreational access is suspended.
- **Acceptance Criteria:**
  - [x] Cross-midnight intervals (e.g. 21:30 to 07:00) evaluated deterministically without inversion bugs.
  - [x] Days of week mask (`[0, 1, 2, 3, 4]`) respected based on start day.
  - [ ] Schedule mode selector (Bedtime vs. Study Mode) available in UI and backend model.

#### FR-SCH-02: Temporary Schedule Overrides & Per-Child Bonus Time
- **Description:** Temporarily granting extra internet time (e.g., "Grant 30 minutes" / "Grant 1 hour") for a specific child during active downtime.
- **Parent Scenario:**
  - *Given* bedtime has started but a child is finishing a school project,
  - *When* the parent taps "Grant 30 Min" on the child's profile card,
  - *Then* a temporary override timestamp (`paused_until`) is set on the Box backend for that child; schedule restrictions are temporarily suspended and automatically re-engage when the timer expires without requiring parental intervention.
- **Acceptance Criteria:**
  - [x] Backend pause expiry is persisted on the Box and re-enforces automatically via background reconcile.
  - [ ] Quick-action bonus time chips (+30m, +1h) visible on Child Profile when downtime is active.

---

### 3.6 DNS Activity Feed & Health Diagnostics (FR-ACT / FR-SYS)

#### FR-ACT-01: DNS Query Activity Feed
- **Description:** In-memory, non-persistent paginated log of recent DNS resolution events from family devices.
- **Parent Scenario:**
  - *Given* a parent wants to know what websites were blocked on their child's tablet today,
  - *When* navigating to the "Activity" tab,
  - *Then* the screen displays a paginated chronological feed of DNS queries showing timestamp, device name, requested domain, action (`ALLOW` in neutral, `BLOCK` in coral badge), and category tag.
- **Privacy & Storage Rule (ADR-017):**
  - Raw DNS query events are **NEVER stored in Room** on the Android device to protect family privacy and avoid unbounded SQLite growth. Activity is streamed on-demand from the Box backend `/api/v1/activity`.
- **Acceptance Criteria:**
  - [x] Feed loads from Box API with pagination (`skip`, `limit`).
  - [x] Shows domain, timestamp, device name, and ALLOW/BLOCK badges.
  - [x] Filtering by action (All, Blocked Only) and device functions properly.

#### FR-SYS-01: Subsystem Health & Diagnostics
- **Description:** Real-time diagnostics for Box operational integrity.
- **Parent Scenario:**
  - *Given* a parent experiences connection difficulties,
  - *When* opening "System Health & Diagnostics" in Settings,
  - *Then* the screen shows independent health indicators: FastAPI API (`healthy`), SQLite Database (`healthy`), AdGuard DNS Engine (`healthy`), and Activity Sync Worker (`healthy` / `stale` / `failing`).
- **Acceptance Criteria:**
  - [x] Consumes `/api/v1/health` with structured breakdown.
  - [x] Transient in-memory state; not persisted in Room as permanent truth.

---

## 4. Non-Functional Requirements (NFR)

| Req ID | Dimension | Specification & Acceptance Threshold |
| :--- | :--- | :--- |
| **NFR-REL-01** | Local-First Resilience | NetNest Box must enforce all DNS policies, category blocks, and schedules during 100% loss of internet / cloud connection. Core protection never halts due to WAN outages. |
| **NFR-REL-02** | Room Local SSOT | Android UI data for Devices, Profiles, Policies, and Schedules must originate from Room reactive Streams (`Flow<T>`). ViewModels never await raw HTTP calls for persisted screen rendering. |
| **NFR-SEC-01** | Keystore Token Storage | Box administrative tokens and cloud session credentials must be stored exclusively in Android Keystore-backed encrypted storage (`EncryptedSharedPreferences` / MasterKey). Zero plaintext credentials on disk. |
| **NFR-SEC-02** | Password Hashing | Box administrative passcodes must be hashed with salted bcrypt (cost $\ge 12$). Plaintext passcodes are strictly prohibited from database, logs, and network responses. |
| **NFR-SEC-03** | RFC 1918 Isolation | Box base URL must be validated by `BoxUrlValidator` to belong strictly to private RFC 1918 ranges (`10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`, link-local, loopback). Cleartext HTTP is prohibited for non-LAN destinations. |
| **NFR-SEC-04** | Admin Logout Sanitization | Signing out or unpairing a Box must trigger `NetNestDatabase.clearAllTables()`, wiping cached network devices, child profiles, and policies from the phone. |
| **NFR-PERF-01** | DNS Latency Budget | Local cached DNS response time on NetNest Box must be $\le 15\text{ms}$. Upstream Quad9 resolution must be $\le 60\text{ms}$ under standard broadband. |
| **NFR-PERF-02** | Network Timeouts | All Android network calls to the Box must enforce strict timeouts: 3s connect, 5s read, with bounded exponential backoff retries for idempotent operations only. |
| **NFR-UX-01** | Material 3 Expressive | Flat surfaces ($0\text{dp}$ elevation), no drop shadows, centered secondary top app bars with **NO subtitle**, consistent 20dp card radii, and minimum $48\text{dp} \times 48\text{dp}$ touch targets. |
| **NFR-A11Y-01** | Accessibility | TalkBack content descriptions on all icons, vector illustrations, and status indicators. Color contrast $\ge 4.5:1$ for normal text, $\ge 3:1$ for large text and graphics. |
| **NFR-I18N-01** | Bilingual Parity | 100% string parity between English (`values/strings.xml`) and Bengali (`values-bn/strings.xml`). Zero hardcoded text in Composables. |
| **NFR-ARCH-01** | Clean Architecture | Strict inward dependency direction: `:feature:*` $\to$ `:domain:*` $\leftarrow$ `:data:*`. No feature module may depend on another feature module. Domain modules have zero Android/framework imports. |

---

## 5. Requirements Traceability Matrix (RTM)

| Requirement ID | Requirement Title | Domain / Layer | Backend Implementation | Android Presentation & Domain | Verification Test Suite |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **FR-FLT-01** | Global DNS Filtering Toggle | Layer 1 (DNS) | `PUT /api/v1/system/filtering`<br>`app/services/health_service.py`<br>`integrations/adguard/client.py` | `:domain:health`<br>`:feature:dashboard`<br>`:feature:setup` | `test_health.py`<br>`DashboardViewModelTest`<br>`BoxProfileViewModelTest` |
| **FR-BOX-01** | mDNS Auto-Discovery | Infrastructure | `deploy/netnest.service`<br>Avahi `_netnest._tcp` | `NsdBoxDiscoveryRepositoryImpl`<br>`ConnectBoxScreen.kt` | `NsdBoxDiscoveryRepositoryTest`<br>`ConnectBoxViewModelTest` |
| **FR-BOX-02** | Manual IP Connection | Infrastructure | `GET /api/v1/health` | `ManualConnectBoxScreen.kt`<br>`BoxUrlValidator.kt` | `ManualConnectBoxViewModelTest`<br>`BoxUrlValidatorTest` |
| **FR-BOX-07** | Box Profile Management | Management | `PUT /api/v1/auth/password`<br>`GET /api/v1/health` | `BoxProfileScreen.kt`<br>`BoxProfileViewModel.kt` | `test_auth.py`<br>`BoxProfileViewModelTest` |
| **FR-DEV-01** | LAN Devices Inventory | Layer 2 (Policy) | `GET /api/v1/devices`<br>`device_discovery_service.py` | `DeviceEntity`<br>`DevicesScreen.kt` | `test_devices.py`<br>`DevicesViewModelTest` |
| **FR-DEV-02** | Custom Device Naming | Layer 2 (Policy) | `PUT /api/v1/devices/{id}` | `DeviceRenameDialog.kt`<br>`DeviceRepositoryImpl.kt` | `test_devices.py`<br>`DeviceRepositoryImplTest` |
| **FR-DEV-03** | Device Protection Switch | Layer 2 (Policy) | `PUT /api/v1/devices/{id}`<br>`reconcile_policies()` | `DeviceCard.kt`<br>`DevicesViewModel.kt` | `test_devices.py`<br>`test_policy_reconciliation_service.py` |
| **FR-DEV-04** | Profile Device Assignment | Layer 2 (Policy) | `PUT /api/v1/devices/{id}` | `ProfileAssignmentSheet.kt` | `test_devices.py`<br>`DevicesViewModelTest` |
| **FR-PRO-01** | Child Profiles List | Layer 2 (Policy) | `GET /api/v1/profiles` | `ProfileEntity`<br>`ProfilesScreen.kt` | `test_profiles.py`<br>`ProfilesViewModelTest` |
| **FR-PRO-02** | Profile Create & Edit | Layer 2 (Policy) | `POST /api/v1/profiles` | `ProfileFormSheet.kt`<br>`ProfileRepositoryImpl.kt` | `test_profiles.py`<br>`ProfilesViewModelTest` |
| **FR-PRO-03** | Profile Deletion & Cascade | Layer 2 (Policy) | `DELETE /api/v1/profiles/{id}` | `ProfilesViewModel.kt` | `test_profiles.py`<br>`ProfilesViewModelTest` |
| **FR-POL-01** | Content Policies Overview | Layer 2 (Policy) | `GET /api/v1/policies` | `PolicyEntity`<br>`PoliciesScreen.kt` | `test_policies.py`<br>`PoliciesViewModelTest` |
| **FR-POL-02** | Category Block Rules | Layer 2 (Policy) | `POST /policies/{id}/rules`<br>`reconcile_policies()` | `CategoryRulesSheet.kt` | `test_policies.py`<br>`test_policy_reconciliation_service.py` |
| **FR-POL-03** | Custom Domain Rules | Layer 2 (Policy) | `POST /policies/{id}/rules`<br>`reconcile_policies()` | `DomainRulesSheet.kt` | `test_policies.py`<br>`test_policy_reconciliation_service.py` |
| **FR-SCH-01** | Weekly Schedules List | Layer 3 (Schedule) | `GET /api/v1/schedules` | `ScheduleEntity`<br>`SchedulesScreen.kt` | `test_schedules.py`<br>`SchedulesViewModelTest` |
| **FR-SCH-02** | Bedtime Window Creation | Layer 3 (Schedule) | `POST /api/v1/schedules`<br>`schedule_evaluator.py` | `ScheduleFormSheet.kt`<br>`TimePicker` | `test_schedules.py`<br>`test_schedule_evaluator.py` |
| **FR-SCH-03** | Cross-Midnight Handling | Layer 3 (Schedule) | `schedule_evaluator.py` | `ScheduleFormSheet.kt` | `test_schedule_evaluator.py`<br>`SchedulesViewModelTest` |
| **FR-ACT-01** | DNS Query Activity Feed | Observability | `GET /api/v1/activity`<br>`activity_sync_service.py` | `ActivityScreen.kt` (In-memory) | `test_activity.py`<br>`ActivityViewModelTest` |
| **FR-ACT-02** | Aggregated Summary | Observability | `GET /api/v1/activity/summary` | `DashboardScreen.kt`<br>`DashboardViewModel.kt` | `test_activity.py`<br>`DashboardViewModelTest` |
| **FR-SYS-01** | System Health Breakdown | Observability | `GET /api/v1/health`<br>`health_service.py` | `DiagnosticsScreen.kt` | `test_health.py`<br>`DiagnosticsViewModelTest` |

---

## 6. Documented Limitations & Unresolved Decisions

1. **Single-Box Scope (Local MVP):** The local Android client is architected to manage one active Box (`AppSettingsRepository.boxBaseUrl`). Multi-box fleet management across remote networks is an explicitly documented Phase 13 Cloud feature.
2. **DNS-Layer Enforcement Scope:** Encrypted DNS (DoH/DoT) or VPNs enabled directly on a child device can bypass local DNS redirection unless the router actively blocks outbound port 53 and port 853 traffic to third-party resolvers. NetNest setup documents this router configuration step.
3. **Box Uptime Display:** Neither AdGuard Home nor the local Linux daemon expose an unauthenticated system uptime counter; uptime is intentionally omitted from the UI to avoid fabricating fake hardware statistics.
