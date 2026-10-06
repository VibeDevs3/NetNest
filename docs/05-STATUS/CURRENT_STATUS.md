# NetNest — Current Status

**Status:** Documentation baseline initialized  
**Version:** 1.0

## Architecture

LOCKED.

NetNest is a local parental-control appliance connected to the existing home router by LAN. Router DNS is configured to advertise NetNest as DNS.

## Three Layers

- Layer 1 — DNS-Based Blocking
- Layer 2 — Policy-Based Blocking
- Layer 3 — Schedule-Based Blocking

## Technology Baseline

### Android
Kotlin + Jetpack Compose

### Backend
Python + FastAPI + Pydantic + SQLite + migrations + Pytest

### DNS
AdGuard Home

### Appliance
Linux-based low-cost SBC

## Documentation

Completed baseline:
- PROJECT
- SRS
- SPEC
- BACKEND
- PHASE
- RESEARCH_NOTES
- AGENTS
- CLAUDE
- README

This documentation structure adds:
- DECISIONS
- ARCHITECTURE
- DNS
- ANDROID
- DATABASE
- API
- TESTING
- SECURITY
- TODO
- CHANGELOG

## Current Implementation State

**Phase 1 (Linux Foundation)**: Complete.
- OS: Debian GNU/Linux 13 (trixie) (Kernel 6.12.111-1 amd64)
- Network: Bridged (IP: 192.168.0.171/24, Gateway: 192.168.0.1)
- Hostname: netnest
- Timezone: Asia/Dhaka (NTP synchronized)
- SSH: Configured and running
- Core Dependencies: python 3.13.5, sqlite3 3.46.1, git 2.47.3

**Phase 2 (DNS Foundation)**: Complete.
- AdGuard Home: Installed and listening on ports 53 and 80.
- Upstream DNS: Quad9.
- Verified DNS: Resolved allowed domains and successfully blocked custom `user_rules` (`test-blocked-domain.com`).
- Client Verification: Confirmed query path from Windows host to VM via logs.
- Pending Manual Action: Physical router DHCP DNS configuration is still required to enforce network-wide.

Next pending phase is Phase 3 (Backend Foundation).

## Rule

Never mark a component complete because code merely exists. Completion requires passing its relevant tests and acceptance criteria.
