# NetNest — Architecture Decision Register

**Status:** LOCKED  
**Version:** 1.0  
**Authority:** Project architecture baseline

This document records decisions that an implementation agent MUST treat as authoritative unless a deliberate architecture change is approved and documented.

## ADR-001 — Product Architecture

NetNest is a dedicated local parental-control appliance plus a parent Android application.

NetNest is **not** the home's primary router in the locked prototype architecture.

## ADR-002 — Existing Router Remains the Home Router

The user's existing Wi-Fi router continues to provide Wi-Fi, DHCP and normal network connectivity.

NetNest connects to the router's LAN.

## ADR-003 — DNS Integration

The router is configured once so that NetNest's local IP is advertised as DNS to LAN clients through DHCP.

Devices therefore normally obtain NetNest as their DNS resolver without per-device DNS configuration.

## ADR-004 — DNS Engine

AdGuard Home is the DNS filtering engine.

NetNest's own policy/domain model remains above the DNS engine through an adapter boundary. Android must not manipulate raw AdGuard configuration directly.

## ADR-005 — Three-Layer Product Model

The official model is:

- Layer 1 = DNS-Based Blocking
- Layer 2 = Policy-Based Blocking
- Layer 3 = Schedule-Based Blocking

Meaning:

- Layer 1 answers **what** is blocked.
- Layer 2 answers **who** is affected.
- Layer 3 answers **when** the policy is active.

These definitions MUST NOT be reinterpreted.

## ADR-006 — Local-First Resilience

Core parental-control functionality must work locally and enforce policies without disruption during cloud outages.

## ADR-007 — Android Client

The parent application is Android-only for the capstone baseline.

Technology baseline: Kotlin + Jetpack Compose.

## ADR-008 — Backend

Technology baseline:

- Python
- FastAPI
- Pydantic
- SQLite
- Alembic or equivalent migrations
- Pytest
- systemd

## ADR-009 — Authentication

The local administrative interface requires authenticated access.

Passwords must use a strong salted password hash. Plaintext passwords and hardcoded secrets are prohibited.

## ADR-010 — Scope Boundary

DNS filtering is the core network enforcement mechanism.

The product MUST NOT claim that DNS-only enforcement prevents all VPN, proxy, mobile-data, manually configured DNS, DoH/DoT, or other bypass mechanisms.

## ADR-011 — Device Identity

Device/profile association must use an explicit, documented identity model. The implementation must account for modern client behavior such as changing MAC addresses and must not assume permanent MAC identity without qualification.

## ADR-012 — Policy Precedence

Policy evaluation must be deterministic, testable and documented. Conflicts between global, profile, device, allowlist, blocklist and schedule rules must never be resolved implicitly.

## ADR-013 — No Silent Architecture Changes

An implementation agent MUST NOT change any locked decision because a different implementation appears easier.

A proposed change must first:

1. identify the affected decision;
2. explain the technical reason;
3. identify affected requirements and tests;
4. update this register;
5. update dependent documentation;
6. only then implement the approved change.

## ADR-014 — Source of Truth

When documents conflict, the agent must STOP and report the conflict rather than silently choosing a convenient interpretation.

## ADR-015 — Hybrid Local-First Architecture

NetNest officially adopts a Hybrid Local-First Architecture.

- A fully cloud-controlled architecture is not desired due to latency, privacy concerns, and reliability during internet outages.
- A zero-cloud architecture is insufficient for commercial product direction (subscription management, roaming identity).
- Therefore, NetNest Cloud provides Parent Account/Identity, authentication services, pairing metadata, product analytics, and crash/error telemetry.
- The NetNest Box remains the authoritative local control plane. Core parental-control functionality (DNS filtering, policy evaluation, schedule enforcement) must continue working locally even if the cloud is temporarily unavailable.



## Phase 8: Cloud Identity & Flow Decisions
- **User Flow:** Locked sequence: Onboarding -> Firebase Cloud Auth -> Dashboard (No Box) -> Connect Box (Discovery/IP) -> Local Box Auth -> Box Management.
- **Cloud Identity:** Firebase Authentication (Email/Pass, Google) replaces Supabase Auth as the primary cloud identity provider.
- **Cloud Database:** Supabase PostgreSQL is for cloud app data. It will verify Firebase JWTs via RLS.
- **Local vs Cloud Separation:** NetNest Box API remains authoritative for all local DNS, policy, and schedule data. This data is not migrated to Supabase.


## ADR-016 - Feature-by-Feature Implementation Workflow
Every new feature MUST follow a strict sequential workflow:
1. **Documentation Review:** Relevant documentation must be reviewed before every feature.
2. **Adherence:** Both implementation architecture and approved UI/UX design must be followed.
3. **Immutability of Contracts:** Approved backend contracts, architecture, and designs must not be changed without explicit owner approval.
4. **Honest Reporting:** Mock implementations must never be described as verified live integrations.
5. **Acceptance Gates:** The next feature cannot begin until the owner explicitly accepts the current feature.
6. **External Setup:** Firebase and Supabase setup must be guided step by step when first required.

## ADR-017 — Room as Local Source of Truth and Offline-First Architecture
Room is the Android application's local source of truth for persisted UI data. All new persisted features must be designed offline-first.
- **Data Access:** ViewModels and screens observe local persisted data strictly through repository interfaces and Room-backed reactive streams (`Flow<T>`). Remote responses flow through repositories into Room before reaching the UI.
- **Data Ownership:**
  - NetNest Cloud is authoritative for Parent Account and Profile data (synced into Room).
  - NetNest Box is authoritative for Network Devices, Profiles, Policies, and Schedules (synced into Room).
  - App-owned data (Box connection settings) is persisted locally in DataStore/Room.
  - Box reachability and health checks (`/health`) are transient in-memory state, never persisted as current truth.
  - Activity query logs remain in-memory and are never stored in Room.
- **Offline Resilience:** Previously synchronized entities remain accessible offline. Optimistic UI mutations are staged with pending-sync states and reconciled upon reconnection. Detailed specification in [ADR-017](ADR-017-ROOM-OFFLINE-FIRST-ARCHITECTURE.md).

## ADR-018 — Parents-First 5-Tab Navigation Architecture & Three-Layer Priority
The NetNest Android application adopts a parents-first information architecture prioritizing the Three Protection Layers:
1. **Five Bottom Navigation Tabs:** **Home | Family | Policies | Schedules | More**.
   - **Tab 1: Home** — Layer 1 Global DNS protection + Layer 3 Schedule live status summary + telemetry grid.
   - **Tab 2: Family** — Layer 2 Policy-Based Filtering (WHO): combines Children profiles and LAN Devices with a stateful segmented switcher owned by `DashboardViewModel`.
   - **Tab 3: Policies** — Layer 2 Policy-Based Filtering (WHAT): Content Categories, Safety Shields, Custom Domains.
   - **Tab 4: Schedules** — Layer 3 Schedule-Based Filtering (WHEN): Bedtime, Study Hours, Active Downtime, Pause/Resume.
   - **Tab 5: More** — 2-column compact feature grid + settings section + Help/User Guide + Sign Out.
2. **Activity Observability Demotion:** Activity query logs are demoted from a permanent bottom tab to a secondary screen reached from More, Home (recent blocked events), Child Detail, and Device Detail sheets.
3. **Clear Activity Scoped Deletion:** Real authenticated deletion via backend `DELETE /api/v1/activity`, scoped to All, Device (`device_id`), or Child (`profile_id` mapped to device set). In accordance with ADR-017, Activity data remains in-memory on Android without Room persistence.

## ADR-019 — Granular Service Blocking & Context-Aware Schedules (Study Mode vs. Bedtime & Per-Child Bonus Time)

**Status:** APPROVED  
**Date:** 2026-11-06  
**Context:**  
Parents need to block specific high-friction services (e.g., YouTube Shorts, TikTok, Instagram, Roblox) without blocking all social media or typing complex CDN domains manually. Furthermore, children require internet access for educational tasks during afternoon homework hours, necessitating distinct schedule contexts:
- **Study Mode:** Restricts recreational services, social media, and gaming while preserving educational and research access.
- **Bedtime (Full Downtime):** Suspends all recreational internet access.
- **Per-Child Bonus Time:** Provides a one-tap "+30 min" / "+1 hour" temporary schedule override per child, managed with an authoritative expiration timestamp on the Box clock.

**Decisions:**
1. **Predefined Service Models (Layer 2):** The backend maintains curated domain bundles for top child services (`youtube`, `tiktok`, `instagram`, `facebook`, `roblox`, `discord`). In SQLite, service rules are stored with `type="SERVICE"` or normalized to service keys and compiled into AdGuard client-scoped rules (`||domain^$client=<ip>`).
2. **Context-Aware Schedule Modes (Layer 3):** The `Schedule` entity supports `mode`: `BEDTIME` (full restriction window) vs. `STUDY_MODE` (filters entertainment/social/gaming while allowing general educational access).
3. **Per-Child Bonus Time:** An authenticated endpoint (`POST /api/v1/profiles/{id}/pause`) sets `paused_until` on the child profile. The backend periodic reconcile daemon respects this override and automatically resumes schedule enforcement when expired.
4. **Offline-First Android Integration (ADR-017):** Service blocks, schedule modes, and bonus time are mirrored into Room entities, ensuring instant optimistic UI response on `ChildProfileScreen`.

## ADR-020 — NetNest Lite (ESP32) Edition & Multi-Appliance Strategy

**Status:** APPROVED  
**Date:** 2026-11-15  
**Context:**  
In Bangladesh and emerging markets, global RAM shortages and import duties have driven Linux Single Board Computer (Raspberry Pi / Orange Pi) costs to ৳6,000 – ৳10,000+ BDT, creating a severe economic adoption barrier for families whose home Wi-Fi routers cost only ৳1,500 – ৳2,500 BDT. To achieve mass-market commercial scale, a low-cost appliance tier is required.

**Decisions:**
1. **Two-Tier Appliance Architecture:** NetNest officially supports two hardware appliance tiers:
   - **NetNest Lite (ESP32):** Target BOM ~৳350 – ৳450 BDT, retail ৳999 – ৳1,299 BDT. Runs bare-metal FreeRTOS/lwIP UDP port 53 DNS filtering, per-device client IP toggling (guest bypass default, selective child protection), custom domain blacklisting (up to 500 domains), and SNTP bedtime schedules.
   - **NetNest Pro (Linux SBC):** Target retail ৳6,500 – ৳9,500 BDT. Runs full Debian, Python FastAPI, SQLite, and AdGuard Home with 500,000+ regex list filtering and 30-day deep query analytics.
2. **Clean Architecture Compatibility:** The Android companion app auto-detects appliance flavor via mDNS (`flavor=esp32` vs. `flavor=linux`) and dynamically tailors presentation surfaces without modifying core domain use cases.
3. **Preservation of the Three Protection Layers:** NetNest Lite continues to honor the Three Protection Layers:
   - Layer 1 (WHAT): Custom domain blacklist + optional compact Bloom filter.
   - Layer 2 (WHO): Granular per-device toggle via incoming UDP client IP (`udp.remoteIP()`).
   - Layer 3 (WHEN): Bedtime/downtime schedules evaluated via internal SNTP clock (UTC+6 Dhaka).
4. **Documentation & Specification Root:** All NetNest Lite research, BOM, firmware architecture, API contracts, and roadmaps are maintained in `/esp32-lite/`.
