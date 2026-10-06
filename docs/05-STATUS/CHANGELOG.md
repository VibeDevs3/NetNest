# NetNest — Changelog

## 1.0 — Documentation Architecture Baseline

### Added

- Locked architecture decision register.
- System architecture document.
- DNS architecture document.
- Android architecture document.
- Database architecture document.
- API contract baseline.
- Testing strategy.
- Security baseline.
- Current status tracking.
- TODO tracking.

### Preserved Decisions

- NetNest is not the primary router.
- Existing router remains the Wi-Fi/router gateway.
- NetNest connects to router LAN.
- Router DNS points to NetNest.
- AdGuard Home is the DNS engine.
- Layer 1 = DNS-Based Blocking.
- Layer 2 = Policy-Based Blocking.
- Layer 3 = Schedule-Based Blocking.
- Android is the parent control application.
- Core operation is local-first.

## 1.1 — Phase 1: Linux Foundation

### Added

- Confirmed Debian 13 (trixie) environment on VirtualBox.
- Configured static hostname (`netnest`).
- Validated bridged networking with LAN IP `192.168.0.171`.
- Configured timezone (`Asia/Dhaka`) with NTP active.
- Installed required base dependencies (`git`, `curl`, `wget`, `openssh-server`, `sqlite3`, `python3`, `build-essential`).
- Verified SSH access from host machine.

## 1.2 — Phase 2: DNS Foundation

### Added

- Installed AdGuard Home as a system service.
- Configured AdGuard Home for port 53 (DNS) and port 80 (Web Interface).
- Configured Quad9 (`https://dns10.quad9.net/dns-query`) as upstream DNS with load balancing.
- Verified DNS resolution via allowed domains.
- Verified custom `user_rules` block configuration (`test-blocked-domain.com`).
- Verified client-side DNS filtering logs from host testing.

### Pending
- Manual configuration of Tenda physical router DHCP primary DNS.

## Change Log Rule

Every architecture-affecting change must include:

1. date;
2. decision/reference;
3. what changed;
4. why it changed;
5. affected documents;
6. affected tests;
7. migration/compatibility notes where applicable.

Do not use this file as a replacement for the decision register.
