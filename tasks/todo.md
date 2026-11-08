# Commercial Zero-Friction Setup & Child Companion App Implementation

## Phase 1: Feature 1 & 2 — Zero-Touch Smart Shield & Anti-Bypass Guard (Appliance)
- [x] Task 1.1: Enable kernel IPv4 forwarding and implement iptables port 53 NAT redirection for child IPs in `policy_reconciliation_service.py`
- [x] Task 1.2: Add unit tests for iptables redirection logic in `test_policy_reconciliation_service.py`
- [x] Task 1.3: Deploy and verify live on Debian box (`192.168.0.171`) ensuring queries to `192.168.0.1:53` are intercepted

## Phase 2: Feature 3 — Smart Router Assistant & Live DNS Leak Diagnostic (Parent App)
- [x] Task 2.1: Implement `DnsLeakDetector` via `DnsDiagnosticRepositoryImpl` inspecting `LinkProperties.dnsServers`
- [x] Task 2.2: Add DNS Health status banner / alert card to `DashboardScreen.kt` (Emerald Shield vs. Orange Leak Alert)
- [x] Task 2.3: Implement `RouterAssistantBottomSheet` in `:feature:dashboard` with auto-detected router OUI, English copy, and 1-tap copy buttons
- [x] Task 2.4: Write unit tests in `:feature:dashboard` and `:domain:health` and verify Android compilation (`assembleDebug`)

## Phase 3: Feature 4 — ISP Lock Breaker (Smart DHCP Takeover)
- [x] Task 3.1: Add DHCP client methods in `backend/app/integrations/adguard/client.py` (`get_dhcp_status`, `set_dhcp_config`)
- [x] Task 3.2: Add `/api/v1/system/dhcp` endpoints in backend (`endpoints/system.py`) to manage AdGuard DHCP
- [x] Task 3.3: Write unit tests for DHCP endpoints in `test_system.py` (7/7 passed)
- [x] Task 3.4: Deploy updated backend to Debian appliance (`192.168.0.171`) and verify health

## Phase 4: Feature 5 — Everywhere Shield (NetNest Kids Companion App)
- [x] Task 4.1: Configure `:app-child` module in `settings.gradle.kts` and `app-child/build.gradle.kts`
- [x] Task 4.2: Implement `NetNestAccessibilityService` to intercept Android Settings (Private DNS, VPN, Uninstall) and require Parent PIN
- [x] Task 4.3: Implement `NetNestAdminReceiver` with device admin anti-uninstall protection
- [x] Task 4.4: Implement `NetNestVpnService` local loopback DNS protector to occupy single VPN slot and enforce DNS on 4G SIM data
- [x] Task 4.5: Implement PIN lock dialog (`PinChallengeActivity`) and child status screen (`ChildMainActivity`)
- [x] Task 4.6: Write unit tests for child app security components (`PinSessionManagerTest`) and verify build (`app-child:assembleDebug`)

## Phase 5: Full Verification & Commercial Physical Device Testing
- [x] Task 5.1: Run full backend pytest suite (155/155 passed, 100%)
- [x] Task 5.2: Run full Android test suites for `:app` and `:app-child`
- [x] Task 5.3: Deploy backend to Debian appliance (`192.168.0.171`) and verify active status
- [x] Task 5.4: Install `:app` and `:app-child` on Google Pixel 9 and perform physical verification (DNS Leak Banner, Router Assistant Sheet, and Kids PIN Challenge verified)
- [x] Task 5.5: Update `CURRENT_STATUS.md` and `CHANGELOG.md`

## Phase 6: 1-Tap QR Code Pairing & Dynamic Box IP Sync (Feature 5 Extension)
- [x] Task 6.1: Add `zxing-core` and Google Play Services Code Scanner to `libs.versions.toml`
- [x] Task 6.2: Implement `QrCodeGenerator` and `QrCodeImage` in `:core:ui` with unit test `QrCodeGeneratorTest`
- [x] Task 6.3: Implement `PairCompanionBottomSheet` and `PairCompanionCard` in `:feature:profiles` with unit tests in `ChildProfileViewModelTest`
- [x] Task 6.4: Implement `KidsPairingManager` in `:app-child` with unit tests `KidsPairingManagerTest` (5/5 passed)
- [x] Task 6.5: Integrate 1-tap Google Code Scanner and manual pairing dialog into `ChildMainActivity`
- [x] Task 6.6: Wire dynamic Box IP lookup into `NetNestVpnService`
- [x] Task 6.7: Verify compilation of `:app` and `:app-child` debug APKs
