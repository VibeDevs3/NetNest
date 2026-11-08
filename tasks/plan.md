# Implementation Plan: Commercial-Grade 3-Layer Blocking & Apps/Games Engine Overhaul

## Executive Summary & Root-Cause Analysis

NetNest's 3-layer parental control model was designed around:
- **Layer 1:** DNS-based baseline blocking (clean DNS, malware, threat intelligence).
- **Layer 2:** Policy-based blocking (Adult content, categories, custom domains, apps & games).
- **Layer 3:** Schedule-based blocking (Bedtime, study time, downtime routines).

However, a thorough architectural and codebase audit revealed **critical architectural flaws and implementation gaps** that caused the blocking system to leak:

1. **Missing Game Signatures (Ghost Toggles):**
   - In Android `ChildProfileScreen.kt`, parents are presented with toggles for `roblox`, `pubg`, `freefire`, `fcmobile`, and `efootball`.
   - In `backend/app/services/policy_reconciliation_service.py`, `SERVICE_DOMAINS` **only contained 6 services** (`youtube`, `tiktok`, `instagram`, `facebook`, `roblox`, `discord`).
   - `pubg`, `freefire`, `fcmobile`, and `efootball` were completely absent! Toggling them created database rules with target `"pubg"`, but during AdGuard compilation `SERVICE_DOMAINS.get("pubg", [])` returned `[]`. **Zero DNS rules were compiled, leaving these games 100% unblocked.**

2. **Catastrophic Schedule (Layer 3) Inversion:**
   - In `schedule_evaluator.py`, `is_policy_active()` returned `False` when the current time was outside the schedule window.
   - In `policy_reconciliation_service.py:132`, if `is_policy_active()` returned `False`, the loop executed `continue`—**skipping all child policy compilation during daytime!**
   - As a result, when a parent set a Bedtime schedule (e.g. 21:00 to 07:00), **all adult filtering, YouTube blocks, and game blocks were completely disabled during the day (07:00 to 21:00)**! At night, the policy rules turned on, but only the individual category rules were applied rather than pausing the internet.

3. **Toy Category Blocklists (10 Domains vs. 1.5M+ Real World Domains):**
   - `CATEGORY_DOMAINS` hardcoded only 10 domains per category (e.g., `pornhub.com`, `xvideos.com`).
   - Commercial solutions (NextDNS, CleanBrowsing, eero Secure) use live, community-verified threat intelligence and categorized blocklists covering millions of domains, CDNs, and mirrors.

4. **QUIC / HTTP/3 Evasion (UDP Port 443):**
   - Modern mobile apps (YouTube, TikTok, Instagram, mobile games) use QUIC (HTTP/3 over UDP). If QUIC is not blocked in AdGuard Home, apps can reuse pre-established UDP sessions or fall back to direct IP connections, bypassing local DNS inspection.

5. **Private DNS (DoT) & Apple iCloud Private Relay Evasion:**
   - Android 9+ enables "Private DNS" by default (`dns.google`, `cloudflare-dns.com`), and iOS 15+ includes "iCloud Private Relay" (`mask.icloud.com`).
   - If bootstrap domains for DoH/DoT/Private Relay are not blocked on LAN port 53, phones silently circumvent the local AdGuard DNS server entirely.

6. **Underutilization of AdGuard Home's Native Engine:**
   - AdGuard Home has an embedded, actively maintained `blocked_services` database for major services (YouTube, TikTok, Facebook, Instagram, Discord, Roblox, Steam, Twitch, etc.) and native client profiles (`/control/clients/add`). NetNest was only writing naive text rules to `user_rules`.

---

## How Commercial Parental Control Services (NextDNS, Control D, eero Secure, Circle) Achieve 100% Enforcement

```
┌─────────────────────────────────────────────────────────────────────────────────┐
│                           COMMERCIAL ARCHITECTURE MATRIX                        │
├──────────────────────┬──────────────────────────────────────────────────────────┤
│ Feature              │ Commercial Implementation (NextDNS, Control D, eero)     │
├──────────────────────┼──────────────────────────────────────────────────────────┤
│ App & Game Blocking  │ Multi-vector signature blocking: lobby servers, auth APIs,│
│                      │ matchmaking gateways, patch CDNs, and telemetry endpoints.│
├──────────────────────┼──────────────────────────────────────────────────────────┤
│ Anti-Circumvention   │ - Block QUIC (UDP 443) -> forces TLS/TCP SNI & DNS.       │
│                      │ - Block DoH/DoT hostnames (dns.google, cloudflare-dns)   │
│                      │ - Block Apple Private Relay (mask.icloud.com)            │
├──────────────────────┼──────────────────────────────────────────────────────────┤
│ Category Filtering   │ Subscriptions to automated feeds (OISD, CleanBrowsing,   │
│                      │ StevenBlack, HaGeZi) with millions of vetted domains.    │
├──────────────────────┼──────────────────────────────────────────────────────────┤
│ Layer Decoupling     │ - Layer 1 (Clean DNS) & Layer 2 (Policy): 24/7 active.   │
│                      │ - Layer 3 (Schedule/Bedtime): Total internet blackout    │
│                      │   (||*^$client=IP) during curfew; 24/7 policy restored.  │
├──────────────────────┼──────────────────────────────────────────────────────────┤
│ Client Identity      │ Persistent client registry binding IP + MAC address      │
│                      │ via AdGuard Home /control/clients/add API.               │
└──────────────────────┴──────────────────────────────────────────────────────────┘
```

---

## Architectural Blueprint for NetNest

```mermaid
flowchart TD
    subgraph Client Device (Child Phone / Tablet)
        App["App / Game / Browser"] --> DNSReq["DNS Query (Port 53)"]
        App -.->|Blocked: UDP 443| QUIC["QUIC / HTTP3 (Blocked by NetNest)"]
        App -.->|Blocked: DoT / DoH| PrivDNS["Private DNS / iCloud Relay (Blocked)"]
    end

    subgraph NetNest Appliance (Debian 192.168.0.171)
        DNSReq --> AG["AdGuard Home Engine"]
        
        subgraph Layer 1: Clean DNS & Anti-Bypass
            AG --> L1A["Anti-Circumvention Rules<br/>(dns.google, mask.icloud.com, block_quic)"]
            AG --> L1B["Comprehensive Threat Feeds<br/>(AdGuard DNS + OISD / CleanBrowsing)"]
        end

        subgraph Layer 2: 24/7 Child Policy
            AG --> L2A["Native Blocked Services<br/>(YouTube, TikTok, Roblox, Discord, etc.)"]
            AG --> L2B["High-Fidelity Game Signatures<br/>(PUBG, Free Fire, FC Mobile, eFootball)"]
            AG --> L2C["SafeSearch & SafeBrowsing Rewrites"]
        end

        subgraph Layer 3: Schedule / Bedtime Curfew
            AG --> L3["Schedule Evaluator<br/>Bedtime Active? -> ||*^$client=IP (Total Pause)<br/>Bedtime Inactive? -> Normal Access + 24/7 Layer 2"]
        end
    end

    subgraph NetNest Backend (FastAPI)
        DB[("SQLite Database")] --> PRS["policy_reconciliation_service.py"]
        PRS -->|Sync Persistent Clients| AGClients["AdGuard /control/clients/add"]
        PRS -->|Push Filter Rules| AGRules["AdGuard /control/filtering/set_rules"]
    end
```

---

## Proposed Implementation Phases

### Phase 1: High-Fidelity App & Game Signatures + AdGuard Native Services
- **Task 1.1: Complete Game Signatures in Backend (`SERVICE_DOMAINS`):**
  - **PUBG Mobile (Tencent / Krafton / Level Infinite):**
    `pubgmobile.com`, `gpubgm.com`, `pubg.com`, `krafton.com`, `proximabeta.com`, `levelinfinite.com`, `gcloudcs.com`, `cloudshield.tencent.com`, `intlgame.com`, `tpns.tencent.com`, `vrmatrix.com`, `midasbuy.com`, `igamebuy.com`.
  - **Free Fire (Garena):**
    `freefiremobile.com`, `freefire.com`, `garena.com`, `garenanow.com`, `ff.garena.com`, `dpub.freefiremobile.com`, `dl.dir.freefiremobile.com`, `client.freefiremobile.com`, `ff.akamaized.net`, `ffcdn.freefiremobile.com`.
  - **EA Sports FC Mobile (formerly FIFA Mobile):**
    `ea.com`, `ea-sports.com`, `origin.com`, `fifa.com`, `fut.ea.com`, `tiberius.ea.com`, `pin-api.ea.com`, `gosredirector.ea.com`, `nucleus.ea.com`, `biware.com`.
  - **eFootball (Konami):**
    `konami.net`, `konami.com`, `konamiam.com`, `konami.jp`, `pes.konami.net`, `efootball.konami.net`, `e-football.konami.net`, `my.konami.net`, `prog.konami.net`.
- **Task 1.2: Expand Social Media Signatures:**
  - YouTube: Add all regional TLDs and media CDNs (`yt3.ggpht.com`, `youtubei.googleapis.com`, `youtubekids.com`).
  - TikTok: Add API and video CDNs (`byteoversea.com`, `ibytedtos.com`, `tiktokv.com`, `tiktokcdn.com`).
  - Instagram & Facebook: Add Graph API, CDN, and messaging gateways (`cdninstagram.com`, `igcdn.com`, `fbcdn.net`, `messenger.com`).
- **Task 1.3: Enable QUIC Blocking (`block_quic`):**
  - Add `set_dns_config(block_quic=True)` to `AdGuardClient` to block HTTP/3 UDP 443 evasion.

### Phase 2: Decouple Layer 2 (24/7 Protection) & Fix Layer 3 (Bedtime Blackout)
- **Task 2.1: Refactor `policy_reconciliation_service.py`:**
  - Layer 2 policies (Adult, SafeSearch, SafeBrowsing, Apps, Games, Domain Rules) are **ALWAYS compiled 24/7** for enabled child profiles.
  - Layer 3 schedules (Bedtime, Study Time) are evaluated independently:
    - If a child device is currently inside an active bedtime/curfew window (and not paused/bonus time), inject an authoritative total internet pause rule:
      `||*^$client=<child_ip>`
    - If outside the schedule window, the total pause rule is omitted, and the child enjoys normal internet with full Layer 2 policy enforcement.
- **Task 2.2: Refactor `schedule_evaluator.py`:**
  - Add explicit helper `is_curfew_active(db, policy_id, eval_time)` to clearly distinguish a curfew blackout from policy enabling.

### Phase 3: Anti-Circumvention Shield (Private DNS, DoH, Apple Private Relay)
- **Task 3.1: Add Bootstrap Blocking Rules in `policy_reconciliation_service.py`:**
  - Block Private DNS / DoT / DoH discovery:
    - `||dns.google^`
    - `||cloudflare-dns.com^`
    - `||one.one.one.one^`
    - `||dns.quad9.net^`
    - `||dns.adguard-dns.com^`
  - Block Apple iCloud Private Relay:
    - `||mask.icloud.com^`
    - `||mask-h2.icloud.com^`
    - `||mask-api.icloud.com^`
  - When these hostnames return NXDOMAIN on LAN DNS, Android and iOS gracefully fall back to the LAN DNS server (NetNest / AdGuard Home) instead of bypassing it.

### Phase 4: Persistent Client Registry Binding in AdGuard Home
- **Task 4.1: Implement AdGuard `/control/clients/add` & `/control/clients/update`:**
  - Add client management methods in `AdGuardClient`:
    - `add_client(client_data: dict)`
    - `update_client(client_data: dict)`
    - `get_clients()`
  - For each child device, sync a persistent client with:
    - `name`: Child Name + Device Name
    - `ids`: `[device.ip_address, device.network_identifier]` (IP + MAC)
    - `filtering_enabled`: True
    - `parental_enabled`: `policy.parental_control_enabled`
    - `safesearch_enabled`: `policy.safe_search_enabled`
    - `safebrowsing_enabled`: `policy.safe_browsing_enabled`
    - `blocked_services`: list of native AdGuard services matching blocked rules (e.g. `["youtube", "tiktok", "roblox", "discord", "facebook", "instagram"]`).

### Phase 5: Automated Testing & Physical VM Verification
- **Task 5.1: Backend Unit Tests:**
  - Test game domain expansion for `pubg`, `freefire`, `fcmobile`, `efootball`.
  - Test that Layer 2 policy rules stay active during the day even when Bedtime schedule is configured.
  - Test that Bedtime schedule injects `||*^$client=...` during curfew hours.
  - Test anti-circumvention rules generation.
  - Test AdGuard client sync.
- **Task 5.2: Target VM Deployment:**
  - Deploy updated backend to Debian box (`192.168.0.171`).
  - Verify live AdGuard rules compilation and persistent client binding.
  - Perform live DNS lookup verification with `nslookup` / `dig` from child IP.
- **Task 5.3: Android Build & Documentation:**
  - Verify Android `:app:assembleDebug` and tests.
  - Update `CURRENT_STATUS.md` and `CHANGELOG.md`.
