# NetNest — DNS Architecture

## 1. Purpose

DNS is the primary network enforcement mechanism for NetNest.

## 2. Engine

AdGuard Home is the baseline DNS engine.

NetNest must integrate through a dedicated adapter/service boundary.

## 3. DNS Responsibilities

The DNS subsystem must support:

- domain blocking;
- category-oriented filtering where supported;
- custom blocklists;
- custom allowlists;
- parental protection where supported;
- safe browsing/search capabilities where supported;
- upstream forwarding;
- caching;
- health reporting;
- cloud independence (DNS evaluation and activity logging must function autonomously during cloud outages);
- activity integration.

## 4. Policy Context

The DNS engine alone does not define the complete NetNest policy model.

NetNest maintains:

- devices;
- profiles;
- policies;
- schedules;
- overrides.

The integration layer converts applicable state into DNS-enforceable rules.

## 5. Important Limitation

DNS filtering is not equivalent to complete traffic inspection.

NetNest must explicitly document that users may bypass DNS-based enforcement through mechanisms such as:

- manually configured DNS;
- encrypted DNS;
- VPN;
- proxy;
- mobile data;
- other alternate network paths.

The capstone must not claim universal bypass prevention.

## 6. Failure Handling

If DNS configuration synchronization fails:

- persisted NetNest state must remain consistent;
- the failure must be observable;
- retry behavior must be bounded and safe;
- the system must not silently report that a rule is active when the DNS engine has not accepted it.

## 7. Testing

DNS tests must cover:

- allowed domain;
- blocked domain;
- allowlist precedence;
- category rule;
- profile-specific rule;
- schedule activation/deactivation;
- restart persistence;
- upstream failure;
- configuration reconciliation.

## 8. Verified Implementation (Phase 2 & Phase 6)

As of Phase 2, the DNS foundation is implemented using **AdGuard Home**:
- **Listening Interfaces**: Port 53 (DNS) and Port 80 (Web UI/API).
- **Upstream DNS**: Quad9 (`https://dns10.quad9.net/dns-query`).
- **Client Path**: Confirmed verifiable query logs per client IP from the network.
- **Router Integration**: Network-wide enforcement is verified. The physical router (Tenda) DHCP primary DNS server is configured to point to the NetNest VM (`192.168.0.171`).

As of Phase 6, Activity Sync is implemented:
- **Mechanism**: A dedicated systemd timer (`netnest-activity-sync.timer`) triggers a background worker every 30 seconds. The worker uses the AdGuard HTTP API (`GET /control/querylog`) with Basic authentication.
- **Mapping**: AdGuard's `FilteringReason` is mapped deterministically to `ALLOW` or `BLOCK` actions. `FilteredBlockedService` events correctly resolve to their respective NetNest categories.
- **Failure Behavior**: The sync operation handles network unavailability, authentication errors, and schema changes gracefully. Failures are stored in `integration_sync_state` and exposed via the `/api/v1/health` endpoint without crashing the sync worker or API.

## 9. Granular Service & Schedule Modes (ADR-019 Evolution)

To support specific child app restrictions and context-aware schedules:
- **Service Domain Bundling:** High-priority services (`youtube`, `tiktok`, `instagram`, `facebook`, `roblox`, `discord`) are mapped to authoritative domain bundles in `policy_reconciliation_service.py` and compiled into AdGuard syntax per client IP (`||domain^$client=<ip>`).
- **Context-Aware Schedule Enforcement:**
  - `BEDTIME`: Reconciler compiles full restriction rules for the client.
  - `STUDY_MODE`: Reconciler selectively compiles rules targeting recreational entertainment, gaming, and social media while educational resources (`khanacademy.org`, school domains) remain unblocked.
- **Per-Profile Temporary Bonus Time:** When `profile.paused_until > now`, schedule restrictions for that child's assigned client IPs are temporarily skipped during compilation, restoring automatically upon expiration.
