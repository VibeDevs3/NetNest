# Implementation Plan: Commercial-Grade Dual-Plane Activity Logging Architecture

## Overview

In home network appliances and parental control software (eero, NextDNS, Pi-hole, Circle Home Plus, Google Family Link), logging benign `ALLOW` DNS queries row-by-row into flash storage is an anti-pattern. A typical household generates 10,000 to 50,000+ DNS queries per day. Over 99% of these are machine telemetry and benign queries (e.g., `connectivitycheck.gstatic.com`, `config.edge.skype.com`).

Writing every allowed query to SQLite:
1. **Destroys Flash Memory:** Rapidly exhausts write endurance on SD cards and eMMC chips.
2. **Bloats Databases:** Adds 100MB+ of useless text every month.
3. **Wastes Mobile Bandwidth & Battery:** Forces Android apps to sync and process thousands of useless log items.
4. **Creates Privacy Liabilities:** Logs adult household members' personal web traffic.

This plan details the implementation of a **Dual-Plane Activity Architecture**:
- **Event Plane (Discrete Logs):** Saves **ONLY `BLOCK` events** (threats, parental control policy violations, bedtime schedule triggers) with rich metadata (domain, child, device, rule, timestamp).
- **Metric Plane (Aggregated Telemetry):** Aggregates total query and blocked counts into lightweight hourly counters (24 numbers per day = 1KB) sourced from AdGuard Home's in-memory `/control/stats` engine. Zero domain strings are stored for allowed queries.

---

## Architectural Blueprint

```mermaid
flowchart TD
    subgraph AdGuard DNS Engine
        DNS["Incoming DNS Queries (10,000+/day)"] --> AG["AdGuard Home Core"]
        AG -->|Allowed Domain (99%)| RAMStats["In-Memory Stats Counters<br/>(/control/stats)<br/>Hourly Buckets: [381, 377, 537, ...]"]
        AG -->|Blocked Threat or Policy (1%)| QueryLog["AdGuard Query Log<br/>(action = BLOCK)"]
    end

    subgraph NetNest Backend (192.168.0.171)
        QueryLog -->|activity_sync_service.py| Ingestion["Strict Block-Only Ingestion<br/>(Filters action == BLOCK)"]
        Ingestion --> EventDB[("SQLite: activity_events<br/>• Only BLOCKED rows<br/>• Domain, Child, Device, Rule<br/>• ~20-50 rows/day (~5KB)")]
        
        RAMStats -->|activity_service.py| TimeseriesEngine["Timeseries & Summary Engine<br/>(Reads AdGuard /control/stats)"]
        TimeseriesEngine --> TSAPI["FastAPI: /api/v1/activity/timeseries"]
        EventDB --> FeedAPI["FastAPI: /api/v1/activity"]
    end

    subgraph Android Companion App (Pixel 9)
        TSAPI --> HomeChart["Home Tab: 24h Traffic Volume Chart<br/>(Full total curve & blocked curve)"]
        FeedAPI --> ActivityScreen["Activity Tab: High-Signal Feed<br/>(Parents only see threats & rule blocks)"]
    end
```

---

## Technical Specifications

### 1. AdGuard Client Stats API (`app/integrations/adguard/`)
- Add `AdGuardStatsResponse` schema in `schemas.py` modeling:
  - `time_units`: str ("hours" or "days")
  - `dns_queries`: list[int] (hourly query totals, length 24)
  - `blocked_filtering`: list[int] (hourly blocked counts, length 24)
  - `num_dns_queries`: int
  - `num_blocked_filtering`: int
- Add `get_stats(time_units: str = "hours")` in `AdGuardClient`.

### 2. Decoupled Timeseries & Summary Service (`app/services/activity_service.py`)
- Update `get_timeseries()`:
  - For total network volume (`range="today"`), read hourly buckets from `client.get_stats()` instead of running `COUNT(*)` across `ActivityEvent` table.
  - Slices AdGuard's 24-hour ring buffer into local timezone-aligned buckets.
  - Overlay device/profile-specific block counts from `activity_events` when filtered.
- Update `get_summary()`:
  - Returns `total_queries` and `blocked_queries` from AdGuard stats when unfiltered.
  - Returns category breakdowns from `activity_events` (where `action == "BLOCK"`).

### 3. Strict Block-Only Event Ingestion (`app/services/activity_sync_service.py`)
- Hardcode rule: `if mapped.action != "BLOCK": continue` (never persist `ALLOW` rows).
- Ensure existing unit tests validate that allowed queries are strictly ignored.

### 4. Database Storage Reclamation
- Run SQLite cleanup query `DELETE FROM activity_events WHERE action = 'ALLOW';` to purge all legacy allowed rows from SQLite on both local and the Debian appliance (`192.168.0.171`), instantly reclaiming disk space.

---

## Phase Breakdown

### Phase 1: AdGuard Client Stats & Schema Integration
- Task 1.1: Add `AdGuardStatsResponse` in `backend/app/integrations/adguard/schemas.py`.
- Task 1.2: Add `get_stats()` method in `backend/app/integrations/adguard/client.py`.
- Task 1.3: Add unit tests for `get_stats()` in `backend/tests/integrations/adguard/test_client.py`.

### Phase 2: Decoupled Timeseries & Summary Engine
- Task 2.1: Refactor `get_timeseries()` in `backend/app/services/activity_service.py` to consume AdGuard stats for total volume.
- Task 2.2: Refactor `get_summary()` in `backend/app/services/activity_service.py` to consume AdGuard stats for total counts.
- Task 2.3: Update `backend/app/api/v1/endpoints/activity.py` to inject `AdGuardClient` into timeseries and summary calls.

### Phase 3: Block-Only Ingestion Invariant & Storage Cleanup
- Task 3.1: Enforce block-only ingestion invariant in `backend/app/services/activity_sync_service.py`.
- Task 3.2: Create and execute storage reclamation script to purge legacy `ALLOW` rows from SQLite.

### Phase 4: Automated Testing & Verification
- Task 4.1: Update `backend/tests/services/test_activity_service.py` with mock stats tests.
- Task 4.2: Update `backend/tests/services/test_activity_sync_service.py` for block-only guarantees.
- Task 4.3: Run full pytest suite to verify 100% pass rate.

### Phase 5: Appliance Deployment & Acceptance
- Task 5.1: Deploy updated backend to Debian VM (`192.168.0.171`).
- Task 5.2: Execute storage cleanup on Debian VM.
- Task 5.3: Verify `/api/v1/activity/` and `/api/v1/activity/timeseries` live.
- Task 5.4: Verify Android build (`:app:assembleDebug`) and update documentation (`CURRENT_STATUS.md`, `CHANGELOG.md`).
