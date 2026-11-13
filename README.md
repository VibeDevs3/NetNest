<p align="center">
  <img src="docs/04-DESIGN/logo/netnest-logo-symbol-512.png" width="108" alt="NetNest Logo">
</p>

<h1 align="center">NetNest</h1>

<p align="center">
  <strong>Hybrid Local-First Parental Network Guardian & DNS Appliance</strong><br>
  Enterprise-grade parental controls for the network you already own.<br>
  No router replacement. Zero kid browsing history uploaded to the cloud.
</p>

<p align="center">
  <a href="https://github.com/VibeDevs3/NetNest/actions"><img src="https://img.shields.io/badge/build-passing-brightgreen?style=flat-square" alt="Build Status"></a>
  <a href="android/"><img src="https://img.shields.io/badge/Android-16%20%7C%20Compose%20M3%20Expressive-blue?style=flat-square&logo=android" alt="Android"></a>
  <a href="backend/"><img src="https://img.shields.io/badge/Backend-FastAPI%20%7C%20Python%203.11+-009688?style=flat-square&logo=fastapi" alt="FastAPI"></a>
  <a href="docs/02-ARCHITECTURE/DNS.md"><img src="https://img.shields.io/badge/DNS-AdGuard%20Home%20Engine-43a047?style=flat-square" alt="DNS Engine"></a>
  <a href="docs/00-START-HERE/PROJECT.md"><img src="https://img.shields.io/badge/Architecture-Hybrid%20Local--First-orange?style=flat-square" alt="Architecture"></a>
  <a href="https://vibedevs3.github.io/NetNest-Legal/privacy.html"><img src="https://img.shields.io/badge/Privacy-Zero%20Activity%20Cloud%20Sync-purple?style=flat-square" alt="Privacy"></a>
</p>

<p align="center">
  <a href="#product-walkthrough">Product Walkthrough</a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="#how-it-works">How It Works</a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="#three-layer-enforcement">Three-Layer Filtering</a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="#tech-stack">Tech Stack</a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="#quick-start">Quick Start</a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="https://vibedevs3.github.io/NetNest-Legal/terms.html">Terms</a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="https://vibedevs3.github.io/NetNest-Legal/privacy.html">Privacy</a>
</p>

---

## Overview

Most parental control solutions force families into an unacceptable compromise: either replace your primary home router with a proprietary, expensive gateway, or install invasive client software on every child device that tech-savvy kids easily bypass via VPNs or safe-mode uninstalls.

**NetNest solves this at the network layer with a hybrid local-first architecture:**

1. **The router stays the router.** Your existing router handles Wi-Fi, DHCP, NAT, and Internet routing. You simply set your router's primary DNS address to NetNest One.
2. **The NetNest One appliance decides lookups.** An energy-efficient local Linux hardware appliance (Raspberry Pi, SBC, or Debian mini-PC) connected via LAN runs an embedded AdGuard Home engine, FastAPI control plane, and policy reconciliation daemon.
3. **The Android companion app gives parents total control.** Parents manage family profiles, bedtime schedules, 1-tap app bans (YouTube, TikTok, Roblox), and live network diagnostics over LAN or offline cache.
4. **Zero lookup logging leaves your home.** Child browsing history, device MACs, and query telemetry are stored locally in SQLite on the appliance flash (with automated 30-day rolling rollups) and never exported to any cloud database. Cloud identity (Firebase / Supabase) exists strictly for parent account authentication.

---

## How It Works

```text
                             INTERNET WAN
                                  │
                    ┌─────────────┴─────────────┐
                    │    Existing Home Router   │
                    │   (Wi-Fi, DHCP, NAT)      │
                    │   DNS Server: 192.168.1.50│
                    └─────────────┬─────────────┘
                                  │ LAN Switch / Wi-Fi
         ┌────────────────────────┼────────────────────────┐
         │ Ethernet               │ Wi-Fi                  │ Wi-Fi
         ▼                        ▼                        ▼
┌──────────────────┐    ┌──────────────────┐    ┌──────────────────┐
│   NetNest One    │    │  Parent Devices  │    │  Child Devices   │
│   (192.168.1.50) │    │  (Unrestricted)  │    │  (Enforced rules)│
├──────────────────┤    └──────────────────┘    └──────────────────┘
│ • Port 53 DNS    │
│ • AdGuard Home   │
│ • FastAPI Engine │◄────────────────────── Parent Companion App
│ • SQLite Store   │                          (Kotlin + Jetpack Compose)
└──────────────────┘
```

1. Any client on the home Wi-Fi issues a DNS query to the router.
2. The router forwards the query to the **NetNest One** appliance on the LAN.
3. NetNest reconciles the request across its **Three Cumulative Quality Gates**.
4. Allowed domains resolve immediately with low latency; blocked domains return `0.0.0.0` or a sinkhole IP.

---

## Three-Layer Enforcement

Decisions follow a strict, cumulative, non-overriding order. A later layer can only **narrow** what an earlier layer allows:

```text
  ┌────────────────────────────────────────────────────────┐
  │ Layer 1: DNS-Based Blocking (What is blocked?)         │
  │ • AdGuard Home core engine                             │
  │ • Malicious malware, phishing, and adult shield lists  │
  │ • Enforced SafeSearch (Google, Bing, YouTube, DuckGo)  │
  └──────────────────────────┬─────────────────────────────┘
                             ▼
  ┌────────────────────────────────────────────────────────┐
  │ Layer 2: Policy-Based Blocking (Who is affected?)      │
  │ • Child profiles linked to device MAC / IP mappings    │
  │ • Service blocking: YouTube, TikTok, Instagram, Roblox │
  │ • Custom domain allow/block lists per child            │
  └──────────────────────────┬─────────────────────────────┘
                             ▼
  ┌────────────────────────────────────────────────────────┐
  │ Layer 3: Schedule-Based Blocking (When is it active?)  │
  │ • Recurring bedtimes & school downtime windows         │
  │ • Cross-midnight schedule evaluation                   │
  │ • On-demand parental bonus time windows (15m, 30m, 1h) │
  └──────────────────────────┬─────────────────────────────┘
                             ▼
                     FINAL DNS DECISION
```

---

## Product Walkthrough

### 1. Appliance Discovery & Secure Passcode Pairing
When launched for the first time, NetNest auto-discovers the appliance via mDNS (`_netnest._tcp`). The parent sets an 8-character appliance passcode. This passcode is verified directly on the box, establishing an authenticated hardware session token.

| First Launch Empty State | Secure Passcode Creation | Appliance Hardware Profile |
| :---: | :---: | :---: |
| <img src="docs/readme/home-empty.png" width="230" alt="Home before a box is paired"> | <img src="docs/readme/connect.png" width="230" alt="Create the NetNest One passcode"> | <img src="docs/readme/box.png" width="230" alt="NetNest One profile, online"> |
| *Clear state prompting to pair NetNest One on the home Wi-Fi.* | *Appliance passcode setup. Enforces min 8 characters and rate-limiting.* | *Real-time appliance health, firmware version, and router DNS guide.* |

---

### 2. Home Dashboard & Network Telemetry
Home acts as the central command post. It displays real-time appliance connectivity, an emergency global filtering pause, active child profiles, bedtime schedules, and daily DNS traffic telemetry.

| Unified Parent Dashboard | Daily Traffic & Threat Graph |
| :---: | :---: |
| <img src="docs/readme/home.png" width="240" alt="Home with family profiles and a DNS leak warning"> | <img src="docs/readme/traffic.png" width="240" alt="Bedtime schedule and DNS traffic"> |
| *Single-pane control: active protection switch, quick pause, and proactive router DNS leak warnings.* | *24-hour visual traffic telemetry showing total lookups vs blocked malicious/restricted domains.* |

---

### 3. Child Profiles, App Bans & Custom Rules
Parents create age-tailored profiles (Toddler, Kid, Teen), assign discovered network devices, ban popular apps by service categories with a single tap, or fine-tune access with custom domain allow/block rules.

| Family Profiles Directory | Profile Creation Wizard | Child Rules & Service Bans | Domain Rules Editor |
| :---: | :---: | :---: | :---: |
| <img src="docs/readme/children.png" width="220" alt="Children list"> | <img src="docs/readme/add-child.png" width="220" alt="Create a child profile"> | <img src="docs/readme/child.png" width="220" alt="Child profile with blocked apps"> | <img src="docs/readme/rule.png" width="220" alt="Block a domain"> |
| *At-a-glance view of children, their age stages, and active bedtimes.* | *Intuitive creation flow with age-appropriate defaults.* | *1-tap app bans for streaming, social media, and gaming.* | *Granular domain exceptions (allow/block) with instant propagation.* |

---

### 4. Automated Network Device Inventory
Every phone, tablet, gaming console, smart TV, and IoT gadget connected to your router is automatically fingerprinted via multi-protocol discovery (mDNS, ARP, DHCP sniffing, UPnP, and OUI lookups).

| Discovered Network Devices | Hardware & Device Profile | Account & System Settings |
| :---: | :---: | :---: |
| <img src="docs/readme/devices.png" width="230" alt="Device list"> | <img src="docs/readme/device.png" width="230" alt="Device details"> | <img src="docs/readme/more.png" width="230" alt="More screen"> |
| *Real-time list of online devices with assignment status.* | *Detailed hardware specs: Vendor, MAC, IP, and assigned child profile.* | *Account management, router setup guides, and system diagnostics.* |

---

## Core Capabilities

- **🚀 Zero Hardware Replacement:** Plugs into any standard LAN Ethernet port; no changes to your Wi-Fi SSID, passwords, or DHCP server required.
- **🛡️ 3-Layer Filter Stack:** DNS rules, child/device policy mapping, and time-based schedules combine deterministically.
- **⏱️ Bedtime & Downtime Schedules:** Automated recurring schedules with cross-midnight support and instant temporary bonus windows.
- **🔎 Multi-Protocol Device Recognition:** Classifies devices (Apple, Android, Windows, PlayStation, Xbox, IoT) using multi-tier heuristics.
- **🚨 Router DNS Leak Detection:** Real-time diagnostics alert parents if their router's secondary DNS is bypassing NetNest.
- **🔒 Hardened Local Security:** SQLite-backed rate limiting (5 failed attempts = 5-minute lockout), cryptographic password hashing, HTTP security headers, and RFC 1918 private LAN CORS restriction.
- **🔄 Instant Invalidation & Re-Auth:** When an appliance session expires or the passcode changes, the app catches HTTP 401 and prompts an inline re-authentication sheet without kicking the parent out of their cloud account.

---

## Transparent Engineering Boundaries

Honest engineering requires stating what the system **does not** do:

- **It will not replace your router:** The router continues handling Wi-Fi radios, routing, DHCP leases, and WAN traffic.
- **It cannot stop mobile cellular data:** Protection applies to devices connected to your home network. Client-side companion software is required if filtering is desired off-home.
- **It does not intercept external VPNs or DoH/DoT over WAN:** If a device uses an encrypted third-party VPN or manual Private DNS server that bypasses LAN port 53, standard router firewall rules (blocking outgoing UDP/TCP port 53 to other IPs and known DoH servers) are recommended to maintain full enforcement.
- **Appliance Unplugged Fallback:** If both primary and secondary router DNS point exclusively to NetNest One and the appliance is powered off, DNS resolution pauses until the box is powered back on (or router DNS is reverted).

---

## Tech Stack

| Layer | Technologies | Key Highlights |
| :--- | :--- | :--- |
| **Android Companion App** | Kotlin 2.2, Jetpack Compose, Material 3 Expressive, Navigation 3 | Clean Architecture (`:feature` → `:domain` ← `:data`), Hilt DI, Offline-First Room DB, Coroutines/Flow, Turbine |
| **Appliance Backend** | Python 3.11+, FastAPI, SQLAlchemy 2.0, Alembic, SQLite, Pydantic v2 | High-throughput async API, WAL-mode SQLite, background synchronization daemons, persistent lockout |
| **DNS Core Engine** | AdGuard Home | High-performance C/Go DNS server with filtering lists, regex matching, SafeSearch, and native query logs |
| **Cloud Authentication** | Firebase Authentication, Supabase PostgREST | Strict identity boundary: used solely for parent sign-in and cross-device profile metadata sync |

---

## Quick Start & Developer Guide

### Prerequisites
- **Appliance / Backend:** Python 3.11+ (or 3.12+), `sqlite3`, `curl`
- **Android App:** Android Studio Ladybug / Meerkat+, JDK 21, Android SDK 35/37

### 1. Running the Local Appliance API

```bash
# Clone the repository
git clone https://github.com/VibeDevs3/NetNest.git
cd NetNest/backend

# Create virtual environment and install dependencies
python -m venv .venv

# Windows
.venv\Scripts\activate
# macOS / Linux
# source .venv/bin/activate

pip install -e ".[dev]"

# Configure environment and run database migrations
copy .env.example .env   # On macOS/Linux: cp .env.example .env
alembic upgrade head

# Start the development server
uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
```

Run backend unit and integration tests:
```bash
pytest -v
```

### 2. Building the Android Companion App

```bash
cd NetNest/android

# Run unit tests across all modules
./gradlew testDebugUnitTest

# Assemble debug APK
./gradlew :app:assembleDebug
```

Output APK will be located at:
`android/app/build/outputs/apk/debug/app-debug.apk`

---

## Appliance Deployment

To deploy updates directly onto a live Debian / Linux NetNest One appliance over SSH:

```bash
python scripts/deploy_backend.py
```

The script automatically packages the backend, transfers it via SCP, applies pending Alembic migrations, reloads systemd units (`netnest-backend.service`, `netnest-activity-sync.timer`), and verifies the live HTTP health check.

---

## Project Structure & Architecture Docs

```text
NetNest/
├── android/                   # Android Companion App (Multi-module)
│   ├── app/                   # App composition root & navigation host
│   ├── core/                  # Core designsystem, network, database, security
│   ├── data/                  # Data layer implementations & remote APIs
│   ├── domain/                # Pure Kotlin domain models, usecases & repo interfaces
│   └── feature/               # Feature slices: auth, dashboard, profiles, devices, settings
├── backend/                   # NetNest One Appliance Control Plane
│   ├── alembic/               # Database migrations (SQLite)
│   ├── app/                   # FastAPI application, models, schemas, services
│   └── tests/                 # 100% automated pytest suite
├── docs/                      # Authoritative Project Documentation
│   ├── 00-START-HERE/         # Project Constitution & Architectural Decision Records (ADRs)
│   ├── 01-REQUIREMENTS/       # SRS & Functional Specifications
│   ├── 02-ARCHITECTURE/       # DNS, Database, Backend, and Android Architecture
│   ├── 04-DESIGN/             # Brand guidelines, M3 design system, and UI/UX specs
│   └── 06-STATUS/             # Changelog, current status, and roadmap tracking
└── scripts/                   # Hardware deployment & maintenance automation
```

---

## Contributing

We welcome contributions adhering to production-grade engineering standards:

1. **Architecture Rule:** Inward Clean Architecture (`:feature` → `:domain` ← `:data`). No feature module may import another feature module directly.
2. **Commit Standard:** Strict [Conventional Commits](https://www.conventionalcommits.org/) (`feat:`, `fix:`, `refactor:`, `test:`, `chore:`, `docs:`).
3. **Quality Gates:** 100% test passing target, zero compilation warnings treated as errors, and accessibility review for user-facing changes.

---

## Legal & Contact

NetNest is engineered by **VibeDevs3**.

- **Terms of Service:** [https://vibedevs3.github.io/NetNest-Legal/terms.html](https://vibedevs3.github.io/NetNest-Legal/terms.html)
- **Privacy Policy:** [https://vibedevs3.github.io/NetNest-Legal/privacy.html](https://vibedevs3.github.io/NetNest-Legal/privacy.html)
- **Security & Support:** support@netnest.app · security@netnest.app
