# NetNest — Sprint 02 Comprehensive Audit Report

**Document Version:** 1.0  
**Date:** 2026-10-15  
**Author:** Senior Software Architect, Android Engineer, Backend Engineer & QA Lead  
**Status:** Audit Complete — Pending Owner Review & Approval  
**Authority:** Follows ADR-001 through ADR-016, Master Plan, and Agile Operating Model  

---

## 1. Executive Summary & Audit Mission

This audit establishes the rigorous technical and architectural foundation required before entering Sprint 02. The NetNest project operates under an Agile, test-driven, production-grade standard. Sprint 01 successfully completed and verified the Cloud Authentication and Application Shell baseline (Firebase Authentication, Google Sign-In, Supabase PostgreSQL RLS user profile sync, image compression, dedicated profile setup, and the 5-tab Material 3 navigation shell).

Before writing code for Sprint 02, this audit inspects all 405 discovered documentation files, the backend implementation, database schemas, OpenAPI contracts, Android source modules, network layers, navigation architecture, and test suites. It resolves critical sequencing conflicts between the historical sprint drafts and the authoritative implementation master plan, defines the architectural requirements for screen-specific Top Bars, and establishes a safe, incremental implementation roadmap.

---

## 2. Problem Statement in the Bangladesh Context

To design resilient, practical software, the engineering choices must directly reflect the physical and socio-economic realities of the target deployment environment in Bangladesh:

1. **Hardware & Router Heterogeneity:**
   - Most Bangladeshi households utilize entry-level to mid-range ISP-provided Wi-Fi routers (e.g., Tenda F3/N301, TP-Link Archer C20/C6, Netis, D-Link).
   - These routers have limited firmware capabilities, often lack advanced VLAN or mDNS reflector capabilities, and frequently suffer from DHCP leasing quirks.
   - NetNest avoids router replacement (ADR-002) and connects via standard Ethernet LAN, acting as the designated DHCP DNS resolver (`192.168.0.171`).

2. **Economic Constraints (Zero Mandatory Subscription / Low-Cost Hardware):**
   - Western commercial solutions (Circle Home Plus, Bark Home, Gryphon) charge $10–$20/month USD recurring subscriptions and rely on expensive hardware ($100–$250).
   - In Bangladesh, recurring international card subscriptions are a severe barrier. NetNest is designed for cost-sensitive households, deploying on low-cost Linux SBCs (Orange Pi One / Debian VirtualBox) with local-first functionality and zero required recurring fees for core protection.

3. **Power Instability & Internet Disconnects (Local-First Resilience):**
   - Frequent load-shedding and ISP fiber cuts are common in urban and semi-urban Bangladesh.
   - Under a pure cloud architecture, parental controls fail when the WAN connection drops. Under NetNest's Hybrid Local-First model (ADR-015), the local NetNest Box is the authoritative DNS control plane. Even if international WAN or cloud identity servers are unreachable, local LAN DNS blocking, schedules, and device policies continue enforcing uninterrupted.

4. **Multiple Children & Multi-Generational Device Sharing:**
   - Single households frequently share tablets or laptops between siblings of different age brackets (e.g., a 7-year-old child and a 16-year-old teenager).
   - Per-child profiles (Layer 2) allowing device grouping and custom policy rules are essential.

---

## 3. Comprehensive System Architecture & Component Verification

### 3.1 Overall System Topology
```text
[ WAN / Internet ]
        |
[ Existing Home Router ] (Wi-Fi AP, DHCP Server, NAT Gateway)
   ├── LAN IP: 192.168.0.1
   ├── DHCP DNS Advertised: 192.168.0.171
   │
   ├── [ Client Devices ] (Android, iOS, Windows, Laptops, Smart TVs)
   │        └── Queries DNS via 192.168.0.171
   │
   └── [ NetNest Box (Debian 13 Linux / SBC) ]
            ├── Fixed LAN IP: 192.168.0.171
            ├── Port 53: AdGuard Home (Upstream: Quad9 DNS-over-HTTPS)
            ├── Port 8000: FastAPI Local Management API (systemd)
            ├── Database: SQLite (netnest.db) with Alembic migrations
            └── Worker: AdGuard Activity Sync Timer (systemd)
```

### 3.2 Dual-Boundary Architecture (Hybrid Local-First)
- **NetNest Cloud Boundary (Firebase + Supabase):**
  - Handles parent authentication (Firebase Auth), multi-device account recovery, cloud profile persistence (`public.profiles` in Supabase PostgreSQL), and future remote pairing.
  - Protected via Supabase Row-Level Security (RLS) validating Firebase JWTs.
- **NetNest Box Boundary (Local Appliance):**
  - Authoritative for all local parental controls: Device discovery, Profiles, Policies, Rules, Schedules, and DNS Activity logs.
  - None of this sensitive local browsing history or internal network inventory is sent to the cloud.

---

## 4. Implementation State Classification

| Area / Feature | Status | Evidence & Verification Details |
|---|---|---|
| **Linux Appliance Foundation** | **Implemented & Verified** | Debian 13 (trixie) on VirtualBox, static hostname `netnest`, LAN IP `192.168.0.171`, NTP `Asia/Dhaka`, systemd services active. |
| **DNS Engine & Filtering** | **Implemented & Verified** | AdGuard Home active on port 53 & 80, upstream Quad9 DoH, router DHCP configured, live client DNS queries filtering verified. |
| **Backend API (FastAPI)** | **Implemented & Verified** | FastAPI on port 8000, SQLite database with 6 Alembic migrations, complete OpenAPI contract matching `docs/03-IMPLEMENTATION/openapi.yaml`, 100% pytest suite passing. |
| **AdGuard Adapter & Activity Sync** | **Implemented & Verified** | `AdGuardClient`, mapper, automated ingestion worker via systemd timer syncing query logs to SQLite `activity` table. |
| **Android Toolchain & Modules** | **Implemented & Verified** | Kotlin 2.2.x, Compose Multiplatform compiler, Gradle Version Catalog, Hilt DI, 14 clean modules (`:app`, `:core:*`, `:domain:*`, `:data:*`, `:feature:*). |
| **Onboarding & Welcome** | **Implemented & Verified** | 3-page interactive pager, DataStore persistence, back-stack popping, verified on Google Pixel 9. |
| **Firebase Cloud Authentication** | **Implemented & Verified** | Email/Password with verification link gate, Google Sign-In with Credential Manager account sheet, session auto-restoration. |
| **Profile Setup & WebP Compression** | **Implemented & Verified** | Dedicated full-screen setup, client-side WebP compressor (256x256 max, 50-100KB target), Supabase public bucket avatar upload, error recovery. |
| **Supabase Profile Integration & RLS** | **Implemented & Verified** | Firebase blocking functions setting custom claim `role: authenticated`, Supabase `profiles` table with trigger, RLS owner policies verified via 401 anon probe. |
| **5-Tab Material 3 Navigation Shell** | **Implemented & Verified** | Home, Children, Devices, Activity, More with NetNestBottomNavigationBar (outline/filled dynamic icons, 0.5dp divider, 3dp tonal elevation). |
| **Box Automatic Discovery (mDNS/NSD)** | **Planned but Not Implemented** | Box currently lacks Avahi/mDNS responder; Android `:feature:setup` has no discovery scanner. Manual IP is current fallback. |
| **Box Connection & IP Configuration** | **Partially Implemented** | Backend IP `192.168.0.171:8000` hardcoded in `NetworkModule.kt`; dynamic DataStore host switching not yet wired in Android client. |
| **Local Box Admin Auth (`/auth/setup`, `/auth/login`)** | **Partially Implemented** | Backend endpoints exist and tested; Android `AuthApi` has `login()` only with hardcoded `"admin"` username. `/auth/setup` and `/auth/me` not yet wired into UI/repository. |
| **Profiles Feature (`/profiles`)** | **Planned but Not Implemented** | Backend complete; Android `:domain:profile`, `:data:profile`, `:feature:profiles` scaffolded but contain no UI or use cases. |
| **Policies & Domain Rules (`/policies`)** | **Planned but Not Implemented** | Backend complete; Android `:feature:policies` scaffolded without UI or domain logic. |
| **Devices Management (`/devices`)** | **Partially Implemented** | Backend complete; Android has `Device.kt`, `DeviceRepository.kt`, `DeviceApi.kt`, `DeviceRepositoryImpl.kt` scaffolded, but `:feature:devices` UI is empty placeholder. |
| **Schedules Engine (`/schedules`)** | **Planned but Not Implemented** | Backend complete; Android `:feature:schedules` scaffolded without UI or domain logic. |
| **Activity History & Logs (`/activity`)** | **Planned but Not Implemented** | Backend complete; Android `:feature:activity` scaffolded without UI or domain logic. |
| **System Settings & Health (`/health`)** | **Partially Implemented** | Backend complete; Android `:feature:settings` scaffolded; Dashboard calls `/health` domain model via placeholder. |

---

## 5. Resolution of Sprint Planning & Roadmap Conflicts

### 5.1 The Fundamental Roadmap Conflict
A critical sequencing conflict exists between historical documentation and the authoritative implementation sequence:
- **Historical Roadmap (`PHASE8_AGILE_ROADMAP.md` & original `SPRINT-02-PLAN.md`):**
  - Assigned **Profiles, Policies & Devices** to Sprint 02, and **Schedules, Activity & Settings** to Sprint 03.
  - It assumed Sprint 01 had already completed Box Discovery and Local Box Login.
- **Authoritative Master Plan (`PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md`, Section 15):**
  - Records Sprint 01 as **Cloud Auth & App Shell** (which is what was actually implemented and approved).
  - Assigns **Box Discovery & Local Box Auth** to Sprint 02.
  - Assigns **Box Management (Profiles, Policies, Devices, Schedules, Activity)** to subsequent sprints.

### 5.2 Architectural Reality & Dependency Proof
1. **Technical Impossibility of Skipping Box Connection:**
   - The endpoints `GET /profiles`, `POST /policies`, and `PUT /devices` reside on the **Local NetNest Box** (`http://<box-ip>:8000/api/v1/`).
   - Every one of these endpoints requires `Authorization: Bearer <local_jwt_token>`, which is issued **only** by `POST /auth/login` on the NetNest Box.
   - Furthermore, the app cannot communicate with the Box until the user establishes LAN connectivity (entering or discovering the Box IP address).
2. **Current App State:**
   - The Android app currently boots into the **Unconnected Dashboard State**. The Children, Devices, and Activity tabs present **"Connect NetNest Box"** calls to action.
   - If Sprint 02 attempted to build the Profiles or Devices screens without the Box connection and local authentication infrastructure, those screens could not execute a single real API request or display real live data.

### 5.3 Recommended Sprint 2 Resolution (The "Connect Box & Local Auth" Gateway)
To maintain architectural integrity, avoid mock-only dead code, and adhere to the Master Plan:
- **Sprint 02 Primary Mission:** **Box Connectivity, Local Authentication & Initial Device Management.**
  - **Milestone A:** Dynamic Box Connection (LAN Reachability, Manual IP entry with validation, DataStore persistence, and mDNS discovery preparation).
  - **Milestone B:** Local Box Admin Setup & Login (`POST /auth/setup`, `POST /auth/login`, `GET /auth/me`, secure token persistence in `TokenDataStore`).
  - **Milestone C:** Transition from Unconnected Dashboard to Connected Dashboard (observing real Box health via `GET /health` and real connection state).
  - **Milestone D:** Devices Management vertical slice (`GET /devices`, `PUT /devices/{id}` rename & enable toggle), proving the local authenticated Box integration end-to-end.
- **Sprint 03 Scope:** Full Child Profiles, Custom Policies, Domain Blocking Rules, Schedules, and DNS Activity Logging.

---

## 6. UI & Navigation Architecture Audit (Phase Four Requirements)

### 6.1 Audit of Existing Navigation & Top Bar Implementation
An audit of `DashboardScreen.kt` reveals a key structural discrepancy against UX requirements:
- **Discrepancy:** `DashboardScreen` currently implements a single, rigid `TopAppBar` at the root `Scaffold` level (showing the NetNest logo, "NetNest Guard" title, and Cloud Active pill). When the user switches bottom navigation tabs (`Home`, `Children`, `Devices`, `Activity`, `More`), the top bar remains identical and static.
- **Requirement Violation:** UX specifications dictate that:
  1. **Home/Dashboard** must have a dedicated profile-oriented header displaying the user avatar, greeting, name, and notifications/status action.
  2. **Children, Devices, Activity, and More** must each have their own screen-specific Top Bar configuration with custom titles, subtitles, and action icons (e.g., Add Child FAB/action, Scan/Refresh devices, Activity filter chips).
  3. **Secondary/Detail Screens** (Child Detail, Device Detail, Connect Box, Settings) must NOT show the bottom navigation bar and must provide a standard Top Bar with Left Back Arrow, Center Title, and Right Action.

### 6.2 Architectural Refactoring Strategy
1. **Decouple Top Bar from Dashboard Scaffold:**
   - Remove the fixed global `TopAppBar` from `DashboardScreen.kt`.
   - Let each destination Composable provide or configure its own header or top bar inside its content area, or hoist a dynamic `TopBarConfig(title, subtitle, navigationIcon, actions)` to the parent Scaffold.
2. **Dedicated Profile Header for Home:**
   - Preserve and elevate the rich profile header on `Home` (Initials/WebP avatar, "Hello, [Name]", Cloud sync indicator, Box connection card).
3. **Screen-Specific Top Bars for Secondary Tabs:**
   - `Children`: Title "Children & Profiles", subtitle "Manage family members", action: "Add Child".
   - `Devices`: Title "Devices", subtitle "Network inventory", action: "Refresh / Filter".
   - `Activity`: Title "DNS Activity", subtitle "Live query logs", action: "Filters".
   - `More`: Title "Settings & More", subtitle "App and appliance configuration".
4. **Full-Screen Secondary Routes:**
   - `ConnectBoxRoute`: Standalone route without bottom bar. Top bar has Back button, "Connect NetNest Box" title, and Help action.

---

## 7. Technical Debt & Architectural Constraints

1. **Hardcoded IP in `NetworkModule.kt`:**
   - `Retrofit.Builder().baseUrl("http://192.168.0.171:8000/api/v1/")` is hardcoded.
   - **Resolution:** Implement a dynamic host interceptor or dynamic Retrofit baseUrl provider driven by `AppSettingsRepository.boxBaseUrl`.
2. **Missing Box Discovery Responder:**
   - The backend does not advertise mDNS. The Android NSD scanner will timeout unless the Box advertises `_netnest._tcp`.
   - **Resolution:** Build robust Manual IP fallback as the primary reliable mechanism, while implementing Android NSD client code ready to bind to mDNS when the Box service is active.
3. **Cleartext HTTP Restriction in Android:**
   - Android blocks cleartext HTTP by default.
   - `network_security_config.xml` correctly allows cleartext traffic to local LAN IP subnets (`192.168.0.0/16`, `10.0.0.0/8`, `172.16.0.0/12`) for debug builds. Release builds will require TLS.

---

## 8. Summary of Open Decisions Requiring Owner Approval

1. **Sprint 02 Scope Approval:**
   - Approve re-aligning Sprint 02 to **Box Connectivity, Local Box Admin Auth & Initial Device Management**, unlocking real communication with the NetNest Box, and scheduling Profiles & Policies for Sprint 03.
2. **Top Bar Refactoring Approval:**
   - Approve replacing the static root `TopAppBar` in `DashboardScreen.kt` with screen-specific top bar configurations for `Children`, `Devices`, `Activity`, and `More`, while retaining the profile-oriented header for `Home`.
3. **Box Connection UX Flow:**
   - Approve the Connect Box flow: tapping "Connect Box" opens a dedicated full-screen secondary flow (Manual IP entry + mDNS scanner -> Health check probe -> Admin Setup or Login -> Return to Connected Dashboard).
