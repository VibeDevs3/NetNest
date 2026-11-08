# Commercial-Grade 3-Layer Blocking & Apps/Games Overhaul

## Phase 1: High-Fidelity App & Game Signatures + AdGuard Native Services
- [x] Task 1.1: Add complete multi-endpoint signatures for `pubg`, `freefire`, `fcmobile`, and `efootball` to `SERVICE_DOMAINS` in `policy_reconciliation_service.py`
- [x] Task 1.2: Expand existing signatures for `youtube`, `tiktok`, `instagram`, `facebook`, `roblox`, `discord`
- [x] Task 1.3: Add `set_dns_config(block_quic=True)` / client QUIC rule (`||*^$quic,client=...`) to prevent QUIC (UDP 443) bypass

## Phase 2: Decouple Layer 2 (24/7 Protection) & Fix Layer 3 (Bedtime Blackout)
- [x] Task 2.1: Refactor `schedule_evaluator.py` to add `is_curfew_active()`
- [x] Task 2.2: Refactor `policy_reconciliation_service.py` so Layer 2 child policies are compiled 24/7
- [x] Task 2.3: In `policy_reconciliation_service.py`, inject total internet pause rule (`||*^$client=<ip>`) only during active curfew/bedtime windows

## Phase 3: Anti-Circumvention Shield (Private DNS, DoH, Apple Private Relay)
- [x] Task 3.1: Add anti-circumvention bootstrap block rules (`dns.google`, `cloudflare-dns.com`, `mask.icloud.com`) to `policy_reconciliation_service.py`

## Phase 4: Persistent Client Registry Binding in AdGuard Home
- [x] Task 4.1: Add `add_client()`, `update_client()`, and `get_clients()` methods in `AdGuardClient`
- [x] Task 4.2: Implement persistent client sync in `policy_reconciliation_service.py` with IP + MAC binding and native `blocked_services`

## Phase 5: Automated Testing & Verification
- [x] Task 5.1: Write unit tests in `test_policy_reconciliation_service.py` and `test_schedule_evaluator.py`
- [x] Task 5.2: Run full backend pytest test suite to ensure 100% pass rate (151/151 passed)
- [x] Task 5.3: Deploy updated backend to Debian box (`192.168.0.171`) and restart systemd service
- [x] Task 5.4: Verify live AdGuard rules and DNS blocking with real queries (`dig`, `check_host`)
- [x] Task 5.5: Verify Android build (`testDebugUnitTest` & `assembleDebug`) and update documentation
