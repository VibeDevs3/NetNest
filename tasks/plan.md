# Architecture & Implementation Plan: Commercial Zero-Friction Setup & Dual-IP Router Shield

## Executive Summary & Root-Cause Context

NetNest is targeting a commercial launch for consumer parents in Bangladesh, where **over 80% of parents are non-technical**.

### The Core Commercial Dilemma
- In Bangladesh, home networks are fragmented across **100+ router & ONU models**:
  - **Locked GPON ONUs (50%+):** Huawei (HG8145V5), ZTE (F660/F670L), V-SOL, BDCOM installed by local ISPs with locked admin credentials or disabled DNS settings.
  - **Diverse Budget Routers (40%+):** Tenda (F3, F6, TX2), TP-Link (Archer, WR841N), Netis, Mercusys, D-Link, Totolink, Xiaomi.
  - **The Tenda & Router Quirks:** When parents configure DNS on Tenda/TP-Link routers, entering the same IP in Primary and Secondary DNS fails validation with: *"Primary and Secondary DNS cannot be the same"*. If Secondary DNS is left blank, the router silently inserts its own IP (`192.168.0.1`), allowing native apps to bypass filtering via secondary failover.
- **The Child Tampering Reality:**
  - Children bypass Wi-Fi filters by switching to 4G SIM mobile data or enabling Android Private DNS (DoT) in Settings.

---

## The 6 Commercial Product Features Matrix

| # | Feature Name | Target Problem in Bangladesh | Implementation Layer |
|---|---|---|---|
| **1** | **Zero-Touch Smart Shield** | Parents cannot/will not log into router | NetNest Appliance (Debian) |
| **2** | **Anti-Bypass Guard** | Apps bypass via Secondary DNS / Google DNS | Appliance iptables NAT Redirection |
| **3** | **Smart Router Assistant & Multi-Vector Leak Detector** | Confusing router UIs, DoT, & silent DNS leaks | Parent Android App (`:feature:dashboard`) |
| **4** | **ISP Lock Breaker (Smart DHCP Takeover)** | Locked Huawei/ZTE/V-SOL fiber GPON ONUs | Backend API + AdGuard DHCP Engine |
| **5** | **Everywhere Shield (NetNest Kids App)** | 4G SIM data bypass & settings tampering | Child Companion Android App (`:app-child`) |
| **6** | **Dual-IP Virtual DNS Appliance** | Tenda/TP-Link "Primary & Secondary cannot be same" | Appliance IP Alias (`.171` + `.172`) + App Assistant |

---

## Detailed Task Breakdown (Feature 6: Dual-IP DNS Appliance)

### Task 1: Appliance Persistent Secondary Virtual IP (`192.168.0.172`)
**Description:** Implement automatic detection and secondary IP alias binding on the NetNest Box. When the appliance starts up on a LAN IP (e.g. `192.168.0.171`), it binds a virtual alias IP (`192.168.0.172`) on `enp0s3:1`. Both IPs listen on port 53 (DNS) and port 8000 (API).
**Acceptance criteria:**
- [x] Debian appliance binds `192.168.0.172/24` to `enp0s3:1`.
- [ ] `sync_secondary_virtual_ip()` integrated into `policy_reconciliation_service.py` with non-blocking Linux fallback.
- [ ] Secondary IP responds to DNS queries on port 53 via AdGuard Home.
- [ ] Persistent across reboots via `/etc/network/interfaces.d/netnest-secondary.cfg`.
- [ ] Unit tests added in `test_policy_reconciliation_service.py`.

### Task 2: Parent Android App Smart Router Assistant Dual-IP Support
**Description:** Update `RouterAssistantBottomSheet.kt` and `DnsDiagnosticRepositoryImpl.kt` so the parent app computes and displays the paired Secondary DNS IP (`boxIp + 1`).
**Acceptance criteria:**
- [ ] `RouterAssistantBottomSheet.kt` displays:
  - **Primary DNS:** `192.168.0.171` [1-Tap Copy]
  - **Secondary DNS:** `192.168.0.172` [1-Tap Copy]
  - Explicit Bengali/English hint: *"Tenda and TP-Link routers require different Primary and Secondary IPs. NetNest provides two distinct IPs that both route to your Box."*
- [ ] `DnsDiagnosticRepositoryImpl.kt` accepts either `boxIp` or `secondaryBoxIp` in `linkProperties.dnsServers`, correctly diagnosing `SHIELDED` when both are present.
- [ ] Unit tests updated in `:data:health` and `:feature:dashboard`.

### Task 3: Physical Device & Tenda Router Live Verification
**Description:** Deploy backend update to Debian appliance, build updated APK to Google Pixel 9, guide user to enter Primary = `192.168.0.171` and Secondary = `192.168.0.172` into Tenda router portal, and verify apps (YouTube, Meta) are blocked with 0 leaks.
**Acceptance criteria:**
- [ ] Tenda router saves Primary `192.168.0.171` and Secondary `192.168.0.172` without validation error.
- [ ] NetNest Parent App displays green shield: **"100% DNS Shielded"**.
- [ ] YouTube, Instagram, Facebook are completely blocked on the home network.
