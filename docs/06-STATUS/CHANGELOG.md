# NetNest - Changelog

## 1.10.60 - End-to-End NetNest Lite Discovery, Pairing & Wi-Fi Provisioning

### Fixed
- **Port contract (`BoxUrlValidator.kt`)**: port-less LAN URLs were always rewritten to `:8000`, so the NetNest Lite ESP32 (plain HTTP on `:80`) could never be reached. Added `NETNEST_ONE_PORT`/`NETNEST_LITE_PORT`, scheme-based defaults (80/443), and an explicit `defaultPort` parameter for manual NetNest One entry.
- **Hung network hand-off (`ConnectBoxViewModel.kt`)**: replaced the unbounded `collect()` loop and unreliable `netnest-lite.local` probe with a bounded, verified `LiteBoxLocator` that also sweeps the phone's `/24` and validates `/system/info` before accepting a box.
- **mDNS hostname collision (`config.h`, `main.cpp`)**: the ESP32 no longer claims `netnest.local` (already used by NetNest One); it advertises `netnest-lite.local` with instance name `NetNest Lite` and `flavor` TXT.
- **Unreachable Lite setup entry (`ConnectBoxScreen.kt`)**: the "Set Up NetNest Lite" action is now always available on both no-box-found and candidates-discovered states, and detected setup hotspots route straight into provisioning.
- **Pre-existing stale tests**: repaired MockK/fake implementations in `DynamicHostInterceptorTest`, `FilteringStatusUseCasesTest` and `ProbeBoxHealthUseCaseTest` so every affected module compiles and passes.

### Added
- **In-app setup access point join (`LiteSetupNetworkController.kt` / `LiteSetupNetworkControllerImpl.kt`)**: joins `NetNest-Lite-Setup` via `WifiNetworkSpecifier`, binds process traffic to it (preventing cellular hijack of `192.168.4.1`), suggests the home network back to Android, and releases cleanly on every exit path.
- **Verified post-provision discovery (`LiteBoxLocator.kt` / `LiteBoxLocatorImpl.kt`)**: mDNS + `/24` sweep + `flavor=esp32` / `is_setup_mode=false` verification, excluding the already-configured NetNest One.
- **Fast health probing (`HealthRepository.probeHealthFast`)**: cached short-timeout clients for parallel sweeps and setup-hotspot polling.
- **Health identity/mode fields (`BoxHealth.kt`, `HealthResponseDto.kt`, `rest_server.cpp`)**: `model`, `flavor`, `isSetupMode`; `/health` stays `healthy` in AP mode so setup probes succeed.
- **LAN cleartext security config (`network_security_config.xml`, `AndroidManifest.xml`)**: explicit LAN HTTP allowance with system trust anchors only; added `CHANGE_WIFI_STATE` / `CHANGE_NETWORK_STATE`.
- **Physical-device acceptance checklist** for the complete Lite pairing flow (documented in the session handoff).

### Changed
- Discovery now retries NSD `FAILURE_ALREADY_ACTIVE`, closes on timeout, probes only `:80` with 700 ms timeouts, and emits an unverified setup-hotspot card only from an exact `NetNest-Lite-Setup` SSID scan.
- Hand-off awaits home Wi-Fi, retries passcode login 3 times, and falls back to the passcode entry screen rather than failing.
- Verification: `:core:network:test`, `:domain:health:test`, `:data:health:test`, `:feature:setup:test` (53/53) all pass; `assembleDebug` and PlatformIO firmware build succeed. Physical ESP32 acceptance pending.

## 1.10.59 - Differentiate NetNest One vs NetNest Lite in Troubleshooting Checklist Copy

### Changed
- **Troubleshooting Checklist Text Disambiguation (`strings.xml`, `ConnectBoxScreen.kt`)**:
  - Updated the troubleshooting bullet points on the "No NetNest Box Found" screen to explicitly state which instructions apply to NetNest One (Ethernet) and which apply to NetNest Lite (Wi-Fi):
    - Power: Clarified DC adapter for NetNest One vs USB-C 5V for NetNest Lite.
    - Ethernet: Explicitly labeled for NetNest One ("For NetNest One: Ensure the Ethernet cable is connected to a working LAN port on your router.").
    - Wi-Fi: Added explicit item for NetNest Lite ("For NetNest Lite: Ensure it is connected to your 2.4 GHz home Wi-Fi (NetNest Lite does not use an Ethernet cable).").
    - Preserved the exact clean layout with zero added controls or segmented buttons.
- **Unified Appliance Strings for Unreachable & Empty States (`strings.xml`)**:
  - Replaced hardcoded "NetNest One" references in `UnreachableConnectionCard`, health diagnostics, and connection celebrations with model-neutral wording covering both models.

## 1.10.58 - Commercial Unified In-App Wi-Fi Provisioning & Automatic Network Hand-Off Wizard for NetNest Lite

### Added
- **Unified In-App Wi-Fi Provisioning & Network Hand-Off Wizard (`ConnectBoxScreen.kt`, `ConnectBoxViewModel.kt`, `ConnectBoxUiState.kt`)**:
  - Implemented dedicated setup wizard steps `PROVISION_LITE_WIFI` and `LITE_CONNECTING_WAIT` providing an enterprise-grade out-of-the-box provisioning experience matching consumer Wi-Fi appliances (e.g. Google Nest, eero).
  - Automatically triggers asynchronous Wi-Fi scanning on the ESP32 softAP gateway (`192.168.4.1`) upon connection, presenting available 2.4 GHz SSIDs with signal strength chips, custom SSID input, password visibility toggle, and admin passcode creation + confirmation fields.
  - Combines admin passcode creation and Wi-Fi credential provisioning in a single atomic action: commits credentials to the hardware, triggers deferred network join, and transitions to the hand-off screen.
  - Implemented animated 4-step hand-off sequence (`LITE_CONNECTING_WAIT`) with real-time feedback: prompts parent to reconnect phone to home Wi-Fi, monitors LAN connectivity, discovers the appliance on the home network via mDNS (`netnest-lite.local`) and broadcast discovery, auto-authenticates using the newly established passcode, and safely commits the real LAN URL to persistent DataStore.
- **DataStore Architectural Safeguard against Hotspot Poisoning (`DataStoreAppSettingsRepository.kt`)**:
  - Added strict guard in `setBoxBaseUrl()` rejecting any attempt to persist `192.168.4.1` with `IllegalArgumentException`.
  - Added sanitization logic in `boxBaseUrl` flow and `getBoxBaseUrl()` that filters out any legacy corrupted `192.168.4.1` entries, guaranteeing persistent storage remains clean.
- **System Info Setup State Enhancement (`rest_server.cpp`, `netnest_lite_sim.py`)**:
  - Enhanced `GET /api/v1/system/info` endpoint on ESP32 firmware and simulator to include `is_setup_mode`, `wifi_connected`, and softAP IP address, allowing instant client-side state inspection.

### Fixed
- **Premature Hotspot Commit & Dashboard Disconnection**:
  - Resolved issue where connecting to the temporary setup hotspot prompted only for an admin passcode, prematurely saved `192.168.4.1` to DataStore, and left the app broken when the phone returned to home Wi-Fi.
- **Port Re-enumeration Support**:
  - Updated firmware upload pipeline to handle USB port re-enumeration to `COM7`.

### Changed
- Refreshed PlatformIO firmware binaries staged to `esp32-lite/bin/` and flashed to physical ESP32 board over `COM7`.
- Expanded automated unit test suite in `ConnectBoxViewModelTest.kt` to cover full provisioning and hand-off state lifecycle (52/52 tests passing).

## 1.10.57 - Commercial In-App Setup, Appliance Disambiguation & Hardened Lifecycle for NetNest Lite and NetNest One

### Added
- **Native In-App Wi-Fi Provisioning Flow for NetNest Lite (`ConnectBoxScreen.kt`, `ConnectBoxViewModel.kt`)**:
  - Implemented `LiteWifiProvisioningBottomSheet` allowing non-technical parents to scan, select 2.4 GHz home Wi-Fi, enter Wi-Fi password, and establish initial Admin Passcode directly inside the Android companion app.
  - Added `ScanWifiUseCase` and `ConfigureWifiUseCase` in `:domain:health` with automatic retry on asynchronous HTTP 202 scan responses.
  - Added bilingual/English string resources in `values/strings.xml` for seamless setup.
- **Appliance Disambiguation in First-Run Hardware Guide (`ConnectBoxScreen.kt`)**:
  - Added Material 3 Expressive `ApplianceSelector` segmented control on first-run wizard: `[NetNest One (LAN)]` vs `[NetNest Lite (Wi-Fi)]`.
  - NetNest One guides users through DC power and Router LAN Ethernet connection; NetNest Lite guides users through USB-C 5V power, `NetNest-Lite-Setup` SoftAP hotspot, and direct In-App Wi-Fi setup.

### Fixed
- **Premature Box Pairing in DataStore (Issue 1)**:
  - Scoped candidate box URL and flavor to transient runtime/UI state (`candidateBaseUrl`, `candidateFlavor`) during discovery and manual connection.
  - Routed intermediate probe and initialization checks via `BoxHostProvider.setCandidateBaseUrl()` without touching persistent DataStore.
  - Commits `setBoxBaseUrl()` and `setBoxFlavor()` to DataStore **only** after Admin Passcode authentication succeeds, preventing unauthenticated boxes from rendering the Home and More dashboard tabs on app back navigation.
- **Passcode Login HTTP 501 Not Implemented on ESP32 (Issue 2)**:
  - Updated `POST /api/v1/auth/login` in `esp32-lite/firmware/src/rest_server.cpp` to support `application/x-www-form-urlencoded` inside `onRequest` using `request->getParam("password", true)`. This accommodates Retrofit's `@FormUrlEncoded` contract and fixes the false "Incorrect passcode" error banner.
- **Dynamic Box Profile Title (Issue 4)**:
  - Bound top app bar in `BoxProfileScreen.kt` dynamically to `uiState.boxName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.box_profile_title)`, accurately reflecting "NetNest Lite" or "NetNest One".
- **Incomplete Factory Reset & Wi-Fi Persistence on NetNest Lite (Issue 5)**:
  - Updated `POST /api/v1/system/factory-reset` in `rest_server.cpp` to remove `/config/wifi.json` alongside auth, policies, and device tables.
  - Converted reboot to an asynchronous FreeRTOS deferred task (`vTaskDelay(pdMS_TO_TICKS(1200)); ESP.restart();`), guaranteeing the HTTP 200 response flushes to the client before restarting into setup AP mode.

### Changed
- Refreshed PlatformIO compiled firmware binaries and staged to `esp32-lite/bin/` (Flash: 92.7%, RAM: 31.1%).
- Verified firmware on physical ESP32 board over `COM6`.

## 1.10.56 - Commercial Out-of-the-Box First-Time Setup & Captive Portal for NetNest Lite (ESP32)

### Added
- **Zero-Delay Commercial First Boot (`main.cpp`)**:
  - Removed all development/hardcoded test Wi-Fi credentials (`NetNest_Test_Network`).
  - Added instant inspection of `/config/wifi.json` on power-on: if unconfigured, boots immediately (0-second wait) into `WIFI_AP_STA` mode broadcasting `NetNest-Lite-Setup` on `192.168.4.1`.
  - Stored Wi-Fi connections feature a 15-second graceful connection window with automatic fallback to `NetNest-Lite-Setup` if the router is powered down or Wi-Fi credentials change, preventing device bricking.
- **Embedded Web Setup Portal (`web_setup_page.h`, `rest_server.cpp`)**:
  - Embedded a responsive HTML5/CSS3/JavaScript Setup Portal directly in Flash `PROGMEM` (0 bytes of dynamic heap allocation).
  - Designed with NetNest brand aesthetic (dark slate `#0b1120`, emerald `#10b981` accents) tailored for non-technical parents on mobile or desktop browsers.
  - Automatically fetches nearby Wi-Fi networks, displays signal strength bars (📶 Strong/Medium/Weak) and encryption lock indicators.
  - Supports manual SSID entry for hidden networks and optional initial 4-6 digit Admin Passcode provisioning.
  - Serves directly on `GET /` and `GET /setup`.
- **Wi-Fi Scanner REST API (`rest_server.cpp`)**:
  - Added `GET /api/v1/system/wifi/scan` using non-blocking asynchronous `WiFi.scanNetworks(true)`.
  - Returns clean JSON array of discovered networks (`ssid`, `rssi`, `secure`).
- **Captive Portal Engine & Multi-OS Detection (`rest_server.cpp`, `dns_engine.cpp`)**:
  - Intercepts OS captive portal probe requests:
    - Android: `GET /generate_204`, `GET /gen_204` (302 redirect to `/setup`).
    - Apple iOS / macOS: `GET /hotspot-detect.html` (serves setup page).
    - Microsoft Windows: `GET /ncsi.txt`, `GET /connecttest.txt` (302 redirect to `/setup`).
    - Global unmapped fallback: `onNotFound` redirects to `http://192.168.4.1/setup` in AP mode.
  - DNS Captive Interception in `dns_engine.cpp`: in Setup Hotspot mode (`WiFi.status() != WL_CONNECTED`), all Type A DNS queries resolve directly to `192.168.4.1` with `NODATA` for AAAA, triggering the instant "Sign in to network" OS notification banner on smartphones.
- **Hardware Status LED Supervisor (`main.cpp`)**:
  - Supervised GPIO 2 (`STATUS_LED_PIN`):
    - Setup Hotspot Mode: 1 Hz heartbeat blink (500ms ON / 500ms OFF).
    - Connecting to Wi-Fi: Rapid blink (200ms ON / 200ms OFF).
    - Normal Protection Mode: Solid ON indicating active filtering and protection.
- **Python Simulator & Automated Test Suite Parity (`esp32-lite/simulator/`)**:
  - Added Wi-Fi scanning (`/api/v1/system/wifi/scan`), captive portal routes, and credential submission to `netnest_lite_sim.py`.
  - Added automated unit and integration tests in `test_sim.py` (all 18 tests passing 100%).
- **Live Physical Hardware Verification**:
  - Flashed binary to connected ESP32-D0WD-V3 over `COM6` at 921,600 baud.
  - Verified live UART boot log at 115,200 baud showing 0.7s instant boot into `NetNest-Lite-Setup`, mDNS advertising, Port 80 web portal, and Core 0 DNS task.

## 1.10.55 - Commercial-Grade Device Discovery for NetNest Lite (ESP32)

### Added
- **Flash-Optimized PROGMEM OUI Engine (`esp32-lite/firmware/`)**:
  - Implemented zero-dynamic-RAM lookup table in Flash memory (`PROGMEM_OUIS`) in [`device_registry.cpp`](file:///c:/Users/USERAS/Desktop/NetNest/NetNest/esp32-lite/firmware/src/device_registry.cpp) containing 138 consumer electronics OUIs across Apple, Samsung, Xiaomi, Google, LG Electronics, Sony, Nintendo, Microsoft, Amazon, Roku, Intel, Realtek, HP, Raspberry Pi, and Espressif.
  - Hardware-disciplined design consumes ~2.2 KB of Flash with zero dynamic heap allocation on FreeRTOS.
  - IEEE 802 Locally Administered Address (LAA) bit detection (`(first_byte & 0x02) != 0`) accurately classifies modern iOS Private Wi-Fi Address and Android 10+ randomized MACs as `Mobile Device` (`smartphone`, confidence 0.40).
- **Active Subnet ARP Sweep & lwIP Integration (`esp32-lite/firmware/`)**:
  - Implemented `sweepSubnetArp()` dispatching rapid non-blocking UDP discard probes (port 9) across the local `/24` subnet (`.1` to `.254`) with cooperative RTOS task yields.
  - Queries lwIP's internal ARP table using `etharp_find_addr()` and `etharp_get_entry()` (`lwip/etharp.h`) to resolve real physical hardware MAC addresses.
  - Registered `POST /api/v1/devices/discover` and `POST /api/v1/devices/scan` endpoints in [`rest_server.cpp`](file:///c:/Users/USERAS/Desktop/NetNest/NetNest/esp32-lite/firmware/src/rest_server.cpp) to trigger active discovery sweeps on demand when requested by the Android companion app.
- **Dynamic Passive DNS Telemetry Fingerprinting**:
  - Intercepts DNS queries in [`dns_engine.cpp`](file:///c:/Users/USERAS/Desktop/NetNest/NetNest/esp32-lite/firmware/src/dns_engine.cpp) across protected and unprotected devices.
  - Automatically enriches device brand, model, and category upon encountering ecosystem domain queries (e.g. `apple.com` -> Apple iPhone/iPad, `samsung.com` -> Samsung Galaxy, `lgtvcommon.com` -> LG webOS Smart TV, `playstation.net` -> Sony PlayStation, `windowsupdate.com` -> Windows PC).
- **Infrastructure Pruning**:
  - Automatically prunes router/gateway IP (`WiFi.gatewayIP()`), NetNest appliance self IP (`WiFi.localIP()`), broadcast (`.255`), and multicast ranges so infrastructure never appears as manageable client devices.
- **Full Android `DeviceDto` Parity**:
  - Upgraded `/api/v1/devices` and `/api/v1/devices/{id}` to return the complete 16-field `DeviceDto` schema (`id`, `name`, `custom_name`, `brand`, `model`, `device_category`, `confidence_score`, `ip_address`, `network_identifier` [real MAC], `profile_id`, `override_policy_id`, `enabled`, `last_seen`, `is_online`, `created_at`, `updated_at`).
  - Added single-device lookup (`GET /api/v1/devices/{id}`) and removal (`DELETE /api/v1/devices/{id}`).
- **Simulator & Automated Tests (`esp32-lite/simulator/`)**:
  - Synchronized [`netnest_lite_sim.py`](file:///c:/Users/USERAS/Desktop/NetNest/NetNest/esp32-lite/simulator/netnest_lite_sim.py) with discovery endpoints and classification.
  - Expanded [`test_sim.py`](file:///c:/Users/USERAS/Desktop/NetNest/NetNest/esp32-lite/simulator/test_sim.py) with 7 new automated tests covering OUI classification, randomized MAC detection, infrastructure pruning, and discovery endpoints (all 17 tests passing).
- **Production Hardware Binary**:
  - Recompiled firmware with PlatformIO (`esp32dev`) with zero compilation warnings. RAM: 31.1% (101,884 bytes), Flash: 91.2% (1,195,729 bytes). Fresh `firmware.bin` staged in [`esp32-lite/bin/`](file:///c:/Users/USERAS/Desktop/NetNest/NetNest/esp32-lite/bin/firmware.bin).

## 1.10.54 - Commercial-Grade Anti-Bypass & DNS Parity (NetNest Lite & NetNest One)

### Added
- **NetNest One (AdGuard Home + Linux) Anti-Bypass Parity**:
  - Expanded `ANTI_CIRCUMVENTION_DOMAINS` in [`policy_reconciliation_service.py`](file:///c:/Users/USERAS/Desktop/NetNest/NetNest/backend/app/services/policy_reconciliation_service.py) with Firefox DoH canary (`use-application-dns.net`), additional DoT/DoH resolvers, Cloudflare WARP, and top mobile VPN endpoints (TurboVPN, SuperVPN, Thunder VPN, Proton, Nord, ExpressVPN, Psiphon, Surfshark, etc.).
  - Reconciled AdGuard Home filter rules now automatically block mobile VPN gateways and DoH auto-upgrades network-wide.
  - Verified with 167/167 passing tests in backend test suite.
- **Multi-Type Dual-Stack Sinkholing (`dns_engine.cpp`)**:
  - Full support for Type A (`0.0.0.0`), Type AAAA (`::` 16 bytes of zeros), and Type HTTPS (65) / Type SVCB (64) queries (`NODATA` NOERROR response).
  - Eliminates IPv6 bypasses and prevents browsers from discovering Encrypted Client Hello (ECH) or DNS-over-HTTPS (DoH) bootstrap endpoints.
- **Anti-Bypass Shield (Canary, DoH Resolver & VPN Interception)**:
  - Intercepts canary domains (`use-application-dns.net`, `mask.icloud.com`, `mask-h2.icloud.com`) and returns authoritative `NXDOMAIN` (RCODE=3).
  - Automatically sinkholes top encrypted DNS resolvers (`dns.google`, `cloudflare-dns.com`, `one.one.one.one`, `dns.quad9.net`, `dns.adguard.com`) and popular mobile VPN endpoints (Cloudflare WARP, TurboVPN, SuperVPN, Thunder VPN, ProtonVPN, NordVPN, ExpressVPN, Surfshark, Psiphon, Windscribe).
  - Child devices tapping "Connect" in VPN apps fail to resolve server endpoints with a connection error, with zero router configuration required from non-technical parents.
- **Strict SafeSearch Enforcement**:
  - Rewrites DNS queries for major search engines (Google, Bing, DuckDuckGo, YouTube) to their official SafeSearch VIPs for protected child devices.
- **Dual Upstream Relay with Transaction ID Validation**:
  - Integrated primary (`1.1.1.1`) and fallback (`8.8.8.8`) upstream relays with 350ms non-blocking polling timeout per upstream.
  - Strict Transaction ID matching on responses to safeguard against DNS spoofing / cache poisoning.
- **Production Hardware Binary**:
  - Built ESP32 production image via PlatformIO (`esp32-lite/bin/firmware.bin`), verified against physical hardware partition boundaries.
- **Simulator & Automated Tests**:
  - Upgraded Python simulator (`netnest_lite_sim.py`) to maintain 100% behavioral parity with firmware.
  - Expanded automated test suite (`esp32-lite/simulator/test_sim.py`) to 10 comprehensive tests covering all new DNS mechanisms.

## 1.10.53 - NetNest Lite Dashboard Empty States & Box Session Management Parity

### Added
- **Reusable Shared Dashboard Components (`ui.components`)**:
  - `HomeUnpairedCard.kt`: Card-free empty state with NetNest box icon, headline, subtitle, and "Pair NetNest Box" primary action.
  - `NetNestBoxUnreachableCard.kt`: Offline state card featuring connected box graphic, OFFLINE status pill badge, 3-step troubleshooting checklist (Power, Cable, Wi-Fi), animated "Retry Connection" button, and "Manage Box" action.
  - `BoxSessionExpiredBanner.kt`: Warning banner (`testTag("dashboard_session_expired_banner")`) notifying parents of local admin session expiration with direct tap-to-reauthenticate.
- **NetNest Lite Dashboard Parity**:
  - `LiteDashboardScreen` now renders `HomeUnpairedCard` when no box is configured (`!uiState.isBoxConfigured`).
  - `LiteDashboardScreen` renders `NetNestBoxUnreachableCard` when the configured box is unreachable (`!uiState.isBoxReachable`).
  - `LiteDashboardScreen` displays `BoxSessionExpiredBanner` when local admin session expires and opens `BoxReauthBottomSheet` for 6-digit passcode re-authentication.
  - Automatic reachability and session revalidation on `Lifecycle.Event.ON_RESUME`.
- **LiteDashboardViewModel Enhancements**:
  - Injected `AppSettingsRepository`, `ProbeBoxHealthUseCase`, optional `GetLocalAdminSessionUseCase`, and optional `LoginLocalAdminUseCase`.
  - Added reachability check flow with debounced retry, exponential backoff handling, and error mapping (`InvalidCredentialsException`, `RateLimitedException`, `BoxUnreachableException`).

### Refactor
- Refactored `DashboardScreen.kt` (NetNest One) to reuse `HomeUnpairedCard`, `NetNestBoxUnreachableCard`, and `BoxSessionExpiredBanner`, eliminating duplicate code across the two dashboard screens.
- **Material 3 Expressive LoadingIndicator Parity**:
  - Replaced legacy `CircularProgressIndicator` with Material 3 Expressive shape-morphing `LoadingIndicator` (`LoadingIndicatorDefaults.IndeterminateIndicatorPolygons`, 48dp) for initial screen loading across both `DashboardScreen` and `LiteDashboardScreen`.
  - Unified `PullToRefreshDefaults.LoadingIndicator` (`containerColor = MaterialTheme.colorScheme.primary`, `color = MaterialTheme.colorScheme.onPrimary`) across both `DashboardScreen` and `LiteDashboardScreen`.

### Verification
- `:feature:dashboard:testDebugUnitTest` passes 100% (including 17 unit tests in `LiteDashboardViewModelTest`).
- `:app:assembleDebug` builds cleanly with zero warnings or errors.
- Verified zero UI or behavioral regressions in NetNest One dashboard.

## 1.10.52 - NetNest Lite Add Domain Sheet Alignment

### Changed
- **Presets no longer offer already-blocked platforms**: Facebook, YouTube, Instagram, and TikTok were removed from the quick-pick row because the built-in Reels/TikTok categories already block them. The remaining presets (Reddit, Discord, Twitch, Netflix, Snapchat, X, Steam, Kick, 9GAG) are filtered against the built-in list at runtime.
- **ViewModel guard**: `LiteDashboardViewModel.addBlockedDomain` rejects domains covered by built-in protection, including subdomains, so a rule that the UI hides can never be created through another path.
- **Sheet layout unchanged**: the "Already included" card, input, presets, and CTA keep the previously approved design. Built-in chips and removable user chips stay in the same card, and user chips now share the built-in chip's 28 dp height.

### Refactor
- Moved `LiteBuiltInBlocklist.kt` from `ui.components` to the module's `model` package and added `liteBuiltInCategoryFor()`, a suffix matcher that mirrors the firmware's rule semantics. Both the dashboard card and the sheet now derive "is this domain built-in?" from it.

### Verification
- `:feature:dashboard:testDebugUnitTest` passes: `LiteBuiltInBlocklistTest` 9/9 (category order, union integrity, hostname validity, Reels scope, exact/subdomain/URL matching, near-miss rejection) and `LiteDashboardViewModelTest` 11/11.
- `:app:assembleDebug` passes with zero Kotlin warnings.

## 1.10.51 - Built-in Protection Blocklist Refresh

### Changed
- **Replaced the NetNest Lite out-of-the-box blocklist** with seven parent-facing categories:
  - Facebook Reels, YouTube Reels, Instagram Reels, TikTok, 18+ Sites, Ads, and Virus Sites.
- **Canonical blocklist definition (`LiteBuiltInBlocklist.kt`)**: Added `LITE_BUILT_IN_CATEGORIES` as the single source of truth for category labels and domains. `LITE_BUILT_IN_DOMAINS` is derived from it.
- **Reels scope is explicit**: DNS filtering only sees hostnames, so Reels/Shorts cannot be isolated from their parent app. The Reels categories intentionally block the full parent platform (`facebook.com`, `youtube.com`, `instagram.com`), matching the approved decision.
- **UI parity**: `LiteBlockedDomainsCard` and `LiteBlockedDomainsBottomSheet` now render the seven category chips from the canonical list. Removed the old TikTok/Roblox/Adult/Gambling/Ads chip strings.
- **ESP32 firmware (`device_registry.cpp`)**: Replaced the 8-domain pre-seed with the full 7-category list. Seeding writes `/config/policies.json` once instead of once per domain.
- **ESP32 simulator (`netnest_lite_sim.py`)**: Mirrored the firmware built-in list so simulator and hardware behave identically.
- **Backend (`policy_reconciliation_service.py`)**: Added `ads` and `malware` categories plus `facebook_reels`, `youtube_reels`, and `instagram_reels` service aliases for NetNest Pro parity.

### Verification
- `:feature:dashboard:compileDebugKotlin` and `:feature:dashboard:testDebugUnitTest` pass with zero Kotlin warnings.
- New `LiteBuiltInBlocklistTest` (5 cases) locks the contract: category order, union integrity, hostname validity, Reels parent-platform scope, and non-empty categories.
- ESP32 firmware built successfully via PlatformIO (`esp32-lite/bin/firmware.bin` refreshed).
- ESP32 simulator tests: 6/6 passing.
- Backend policy reconciliation tests: 19/19 passing.

## 1.10.50 - Hardware-Adaptive UI & NetNest Lite Blocked Domains Bottom Sheet

### Added
- **Hardware-Adaptive Navigation & Dashboard Architecture**:
  - `MainScreen` dynamically inspects paired box `hardware_type` (`NETNEST_ONE` vs `NETNEST_LITE`).
  - **NetNest One**: Full 5-tab suite (`Home`, `Children`, `Devices`, `Activity`, `More`).
  - **NetNest Lite**: Streamlined 2-tab suite (`Home`, `More`), where `Home` renders the dedicated `LiteDashboardScreen`.
- **Shared `HomeBoxProtectionStrip`**: Extracted the core protection strip from `DashboardScreen` into a shared component used identically across both NetNest One and NetNest Lite, ensuring 100% token, text, and behavioral parity.
- **Dedicated `LiteBlockedDomainsBottomSheet`**:
  - Implemented following the design pattern from `:feature:profiles` `AddDomainRuleBottomSheet`.
  - Clean header with title, subtitle, and circular close button.
  - Domain text input with globe icon and clear button.
  - Popular website quick preset filter chips with brand logos (TikTok, Reddit, Discord, Twitch, Netflix, Snapchat, X, Steam, YouTube, Facebook, Instagram, Kick, 9GAG).
  - Primary borderless CTA pill button with progress indicator when saving.
  - Active rules list displaying built-in and user-added domains with status pill badges and 1-tap delete buttons.
- **NetNest One Dashboard Card Pattern for Blocked Domains (`LiteBlockedDomainsCard`)**:
  - 32dp `NetNestHeroCard` container.
  - Left circular icon surface container with red block icon (`Icons.Rounded.Block`).
  - Title and `NetNestStatusPill` with active rule count badge.
  - Trailing chevron action button.
  - Horizontal divider, explanatory caption, and preview chips showing up to 3 domains with a "+N more" badge.
  - Entire card is clickable to trigger the new bottom sheet.

### Changed
- Reverted all previous temporary UI additions in `:feature:devices` (`DevicesScreen.kt`), keeping standard device management clean and isolated.
- Expanded `LiteDashboardViewModel` and `LiteDashboardUiState` with bottom sheet lifecycle methods and state.
- Added comprehensive unit tests in `LiteDashboardViewModelTest.kt` verifying state transitions.

## 1.10.49 - NetNest Lite HomeBoxProtectionStrip Exact UI Parity & Blocked Domains Card Decoupling

### Changed
- **Exact UI, Typography & String Parity with `HomeBoxProtectionStrip`**:
  - Aligned all string resources in `strings.xml`: switch row renamed from "DNS Protection" to "Box DNS" (`devices_global_filtering_label`), off subtitle updated to "Protection paused · All devices browsing unrestricted", pause description updated to "Temporary pause protection for all child profiles", pause buttons updated to "15 min", "30 min", and "1 hour".
  - Removed extraneous device count subtitle from the inner surface when filtering is enabled, matching `HomeBoxProtectionStrip` pixel-for-pixel and state-for-state.
- **Decoupled Blocked Domains Card (`NetNestLiteBlockedDomainsCard`)**:
  - Extracted custom domain block list out of the Box Protection Strip into a dedicated separate card (`shape = RoundedCornerShape(28.dp)`).
  - Features `ic_block` icon, "Blocked Domains" title, counter badge pill, "+ Add Domain" button, horizontally scrollable chips with 1-tap delete, and clean empty state.
- **Verification**: `:feature:devices:testDebugUnitTest` passed 100% and fresh debug APK built via `assembleDebug`.

## 1.10.48 - NetNest Lite Universal DNS ON/OFF Switch & Time-Based Quick Pause

### Added
- **Universal Box DNS ON/OFF Switch**: Added a global DNS filtering Switch on the primary hero card in NetNest Lite (`NetNestLiteHeaderCard`), backed by `SetFilteringStatusUseCase` and `toggleGlobalFiltering(enabled)`.
- **Time-Based Quick Pause Controls (15m, 30m, 1h, Resume)**: Embedded quick pause duration buttons (15m, 30m, 1h) into the NetNest Lite card with live countdown banner ("Filtering paused until X:XX PM") and a prominent "Resume Protection" button.
- **ESP32 Firmware Universal Filtering & Pause State**:
  - `dns_engine.cpp`: Bypasses filtering and relays queries upstream whenever global filtering is off or paused.
  - `rest_server.cpp`: Implemented `PUT /api/v1/system/filtering`, `POST /api/v1/system/filtering/pause`, and `POST /api/v1/system/filtering/resume`.
  - Recompiled ESP32 production firmware with PlatformIO (`esp32-lite/bin/firmware.bin`).
- **Unit Test Coverage & APK Build**: Added comprehensive unit tests in `DevicesViewModelTest` for universal filtering toggle, time pause, and resume. Generated fresh debug APK (`assembleDebug`).

## 1.10.47 - NetNest Lite DNS Protection Hero Card Redesign

### Changed
- **Visual & Structural Parity with Dashboard NetNest Box Card**: Redesigned `NetNestLiteHeaderCard` on `DevicesScreen` to use the exact `NetNestHeroCard` architecture (38dp rounded corners, flat surface elevation) from `HomeBoxProtectionStrip` in `DashboardScreen`:
  - Top header row with `img_netnest_box_connected` (64×48dp), bold "NetNest Lite" title, `NetNestStatusPill` with `NetNestStatusLevel.ONLINE`, and right navigation arrow deep-linking to Box Profile.
  - Horizontal divider separating box profile and protection state.
  - Inner embedded surface (`RoundedCornerShape(28.dp)`) with `ic_shield_check` / `ic_shield` icon, "DNS Protection Active" headline, and live "%1$d of %2$d devices protected" status.
  - Integrated blocked domains section with domain chips and quick-add button.
- **Navigation Integration**: Wired `onManageBoxProfile` from `MainScreen` down into `DevicesScreen` and `NetNestLiteHeaderCard`.
- **Unit & Build Verification**: `:feature:devices:testDebugUnitTest` passed with 0 failures, and clean debug APK generated via `assembleDebug`.

## 1.10.46 - NetNest Lite Passcode Security, Setup Wizard Gates & Box Management Parity

### Added
- **Full Box Management Parity for NetNest Lite**:
  - `PUT /api/v1/auth/password`: Implemented on both ESP32 firmware (LittleFS `/config/auth.json`) and simulator (`sim_auth.json`), supporting secure passcode rotation and returning a fresh Bearer session token.
  - `POST /api/v1/auth/logout`: Invalidation of the active admin session token.
  - `POST /api/v1/system/factory-reset`: Implemented on ESP32 firmware (deleting configuration files and triggering reboot) and simulator, resetting the appliance back to `is_initialized: false`.
  - Seamless integration with Android `BoxProfileScreen` & `BoxProfileViewModel` allowing parents to Change Passcode, Disconnect Box Session, Unpair & Remove Box, or Factory Reset Box directly from the More -> Box Profile screen.

### Changed
- **Strict Setup Wizard Passcode Gating**: Inverted the pairing check sequence in `ConnectBoxViewModel.kt` (`connectToDiscoveredBox` and `saveConnection`) so `checkBoxInitializedUseCase()` is evaluated first before checking cached session validity. An uninitialized box (`is_initialized: false`) is strictly routed to `SetupWizardStep.SECURE_NEW_BOX` (enforcing new 6-digit passcode + confirmation entry), preventing unintended auto-pairing bypass.
- **Passcode Authentication & Session Parity**:
  - `GET /api/v1/auth/status` dynamically returns `{"is_initialized": false}` on first boot or after a factory reset, and `true` once configured via `POST /api/v1/auth/setup`.
  - Added strict Bearer token authorization checks on `GET /api/v1/auth/me` returning HTTP 401 Unauthorized for unauthenticated requests.
- **Firmware & APK Artifacts**: Recompiled ESP32 production firmware with PlatformIO (`esp32-lite/bin/firmware.bin`) and generated fresh Android debug build (`app-debug.apk`). All unit tests across `:feature:setup`, `:feature:settings`, and `:feature:devices` passing.

## 1.10.45 - NetNest Lite Top Bar Visual Parity with Home Dashboard

### Changed
- **Top Bar Parity on NetNest Lite Screen**: Upgraded the top bar on the primary NetNest Lite screen from a basic title app bar to `DevicesHomeTopAppBar`, precisely matching `HomeTopAppBar` from `DashboardScreen`.
  - Profile avatar with Coil `SubcomposeAsyncImage` and fallback circular `InitialsBadge` with `NetNestViolet` to `NetNestCoral` gradient.
  - User's display name (`titleMedium`, bold) with fallback to "Parent Account".
  - Family relationship / role label (`bodySmall`, `onSurfaceVariant`) mapped dynamically from `FamilyRole` ("Father", "Mother", "Guardian", etc.).
  - Action button: 48dp `IconButton` with `Icons.Default.Add` for pairing/adding another box (`onNavigateToConnectBox`).
- **Promoted `UserUiModel` to `:core:ui`**: Extracted `UserUiModel` into `com.vibedevs3.netnest.core.ui.model.UserUiModel` with backward-compatible typealias in `:feature:dashboard:model:UserUiModel`, preserving Clean Multi-Module architecture with zero cross-feature coupling.
- **`DevicesViewModel` Cloud User Observation**: Injected `CloudAuthRepository` and `GetUserProfileUseCase` into `DevicesViewModel` to observe cloud auth state and Supabase profiles, dynamically updating the top bar.
- **Unit & Build Verification**: Added unit tests in `DevicesViewModelTest` for user state and profile observation; verified 100% test passes across `:feature:devices` and `:feature:dashboard`, and clean `assembleDebug` APK build.

## 1.10.44 - NetNest Lite Production Readiness & Turnkey ESP32 Flashing Pipeline

### Added
- **1-Click Flashing Tool (`esp32-lite/flash.bat` & `esp32-lite/flash.py`)**: Automatic USB serial port detection (ignoring Bluetooth virtual COM ports), binary verification, partition flashing, and post-flash serial boot verification via `esptool`.
- **Pre-compiled Firmware Binaries**: Successfully built and staged in `esp32-lite/bin/` (`bootloader.bin`, `partitions.bin`, `firmware.bin`) using PlatformIO with Xtensa GCC toolchain and Arduino-ESP32 framework.
- **Uniform Admin Passcode Protection**: Enforced exact Box Admin Passcode protocol across ESP32 C++ firmware (`/api/v1/auth/status`, `/api/v1/auth/setup`, `/api/v1/auth/login` backed by `/config/auth.json`), Python simulator, and Android companion app.
- **Full IEEE OUI Device Recognition Parity**: Ported NetNest One's IEEE OUI database (Apple, Samsung, Google, Xiaomi, Sony, LG, Intel, Realtek, Microsoft, etc.), randomized MAC detection, and strict router/gateway exclusion into NetNest Lite.
- **Wi-Fi Provisioning & Captive Portal**: Implemented fallback SoftAP `NetNest-Lite-Setup` with web portal (`http://192.168.4.1/`) and `/config/wifi.json` persistence for zero-code home Wi-Fi onboarding.
- **Hardware & Deployment Playbook**: Published `esp32-lite/HARDWARE_SETUP_AND_FLASH_PLAYBOOK.md` detailing board purchasing recommendations (ESP32-WROOM-32), USB flashing instructions, Wi-Fi onboarding, and router DNS configuration.

## 1.10.43 - NetNest Lite Zero-Config Auto-Pairing & Dedicated 2-Screen Companion UI

### Added
- Zero-config auto-discovery and 1-tap pairing for NetNest Lite (ESP32 Edition) designed for non-technical parents in Bangladesh (80% non-technical): mDNS auto-starts on launch, auto-detects `_netnest._tcp`, auto-authenticates without requiring manual passcode setup, and transitions directly to `ACTIVE_CONNECTED`.
- Dedicated 2-Screen Navigation model for NetNest Lite: dynamically displays strictly `Devices` (Protection) and `More` tabs on the bottom navigation bar, hiding complex child profiles, schedule matrices, and activity logs unsuitable for low-RAM ESP32.
- NetNest Lite Protection UI: Added top summary protection badge, scrollable blocked domain chips with 1-tap delete, and quick-add domain dialog with popular suggestion chips (`tiktok.com`, `roblox.com`, `youtube.com`, `facebook.com`).
- Extended `AppSettingsRepository` and `DataStoreAppSettingsRepository` with reactive `boxFlavor` and `isLiteMode` flows.
- Unit and regression test suites for `ConnectBoxViewModel` and `DevicesViewModel` with 100% test pass.

## 1.10.42 - NetNest Lite Android Companion Integration & Per-Device Toggle

### Added
- Granular per-device DNS protection toggle switch in Android `DeviceCard` and `DeviceDetailsBottomSheet` following Material 3 Expressive guidelines.
- Dynamic status indication distinguishing between Protected (filtered) and Unprotected (guest bypass) devices.
- `DevicesViewModel.onToggleProtection` with optimistic UI update, atomic persistence via `updateDeviceUseCase`, and network error rollback.
- Unit test suite coverage for toggle interactions in `DevicesViewModelTest`.

## 1.10.41 - NetNest Lite (ESP32) Edition Architecture & Research Baseline

### Added
- ADR-020 establishing the two-tier appliance strategy: NetNest Lite (ESP32) for mass-market emerging economies (৳999 BDT retail) alongside NetNest Pro (Linux).
- Published full research and feasibility study in `esp32-lite/docs/01_RESEARCH_AND_FEASIBILITY.md` proving UDP port 53 DNS parsing, source IP identification (`udp.remoteIP()`), and default guest bypass logic.
- Completed comprehensive Bill of Materials and financial cost analysis in `esp32-lite/docs/02_BOM_AND_COST_ANALYSIS.md` showing ৳329 BDT hardware BOM and ~67% gross margins.
- Designed FreeRTOS dual-core firmware architecture with LittleFS storage in `esp32-lite/docs/03_FIRMWARE_ARCHITECTURE.md`.
- Specified micro REST API contracts matching Android Clean Architecture in `esp32-lite/docs/04_API_SPECIFICATION.md`.
- Authored Android Companion App integration guide in `esp32-lite/docs/05_ANDROID_INTEGRATION_GUIDE.md`.
- Published 5-phase implementation plan and task breakdown in `esp32-lite/PLAN.md` and `esp32-lite/TODO.md`.

## 1.10.40 - Box authorization, session management, and security hardening

### Added
- Database-backed persistent rate limiting and account lockout (`auth_rate_limits` table in SQLite), surviving appliance service reboots.
- Minimum 8-character passcode constraint on admin setup and password change.
- HTTP security headers (`nosniff`, `DENY`, `strict-origin-when-cross-origin`, `X-XSS-Protection`) and RFC 1918 private LAN CORS restriction.
- Reactive Box session expiration event pipeline (`BoxSessionNotifier`) triggering inline `BoxReauthBottomSheet` in the parent companion app.
- Direct startup routing integration (`StartupRouting.determineStartDestination`) in `MainActivity` with onboarding and auth status gating.
- Automated cleanup of local Box session and database upon cloud account revocation (`FirebaseAuthInvalidUserException`).

## 1.10.39 - Box session revocation

### Changed

- A box token dies on the next login, passcode change, or logout. Dead tokens return 401.
- Signing out of the parent account also ends the box session stored on the phone.

## 1.10.38 - Off-home / unreachable box

### Changed

- Paired but unreachable (box off or not on home Wi-Fi) shows the shared offline empty on Children, Devices, Activity, Box Profile, and Diagnostics. Home keeps the unreachable card.
- Box-required taps (Home +, More Box row, Child Profile actions) show a snackbar instead of calling the box.

## 1.10.37 - Shared empty states on main tabs

### Changed

- Children, Devices, and Activity list-empty UIs use `NetNestEmptyState` (hero, title, subtitle, 48.dp pill). No cards. Home family empty stays the original Add Child row.

## 1.10.36 - Home offline card restyle

### Changed

- Home unreachable box keeps the original layout (identity, DNS note, checklist, Retry / Manage Box). Card is `surface` at 24.dp. Buttons are 50% pills. Inner DNS note is 24.dp.

## 1.10.35 - Box identity art and copy across screens

### Changed

- Unpaired screens use `ic_netnest_box` + “NetNest Box”. Paired/offline screens use the One photo + live name, then model, then “NetNest One”.
- More → Devices reads `GET /api/v1/system/info`. Assign Devices dropped the duplicate `home_max.xml`.

## 1.10.34 - Connect Box screen commercial redesign

### Changed

- Every Connect Box wizard step uses `surface` / 24.dp heroes, `groupedCornerShape()` lists, and 50% pill buttons. Status uses `NetNestAttentionBanner` (no badges or snackbar cards).
- Unpaired Box steps (guide, search, found, empty, passcode) use `ic_netnest_box` (`home_max`). Paired NetNest One uses `img_netnest_box_connected`.
- Found-box cards show advertised name/model from mDNS TXT, not a hardcoded “NetNest Box” label.

## 1.10.33 - Connect Box connected UI redesign

### Changed

- Connected state is hero (NetNest One + image) + `NetNestAttentionBanner` ONLINE + Pair/Disconnect actions only. No Connection & Protection or passcode rows (passcode stays on Box Profile).
- Unreachable state uses the same surface / banner pattern with Retry.
- Connect Box scaffold uses `surfaceContainer`. `NetNestAttentionBanner` supports ONLINE.

## 1.10.32 - Home Add Child dialog and Pair Another Box

### Added / Changed

- Home Add Child Profile opens `AddChildProfileDialog` on Home via the existing DashboardViewModel create flow. It no longer only switches to the Children tab.
- Home top-bar + stays on Connect Box. Content description is Pair Another Box.
- Dashboard uses the profiles `AssignableDeviceUiModel` and depends on `:feature:profiles`.

## 1.10.31 - Router DNS card and setup sheet

### Added / Changed

- Home shows an error setup warning, “Full blocking is off”, with a rounded warning icon and the same pill as other Home buttons. The sheet names the detected router, explains both DNS numbers, and walks through the setup. While that card is visible, DNS is rechecked every 10 seconds.
- The setup sheet is a centered setup: router icon, one sentence, grouped DNS numbers with Copy, three quiet steps, and a pill that shows the live router address.

## 1.10.30 - Passcode sheet and More device row

### Added / Changed

- Change Admin Passcode on Box Profile is a `NetNestModalBottomSheet`. Drag to dismiss. One pill submit.
- More has a Devices section. The NetNest One row opens Box Profile.

## 1.10.29 - Box Profile commercial redesign

### Added / Changed

- **Box Profile (`BoxProfileScreen.kt`)**:
  - Removed the Family Protection Engine card. Global filtering stays on Home.
  - Appliance name and model are both `NetNest One`. Box Profile hero is vertical: box image, model name, plain health text.
  - Removed the System Diagnostics tool from Box Profile. A problem shows one line and a Check router DNS action. The leftover Connection check screen is one result plus that same action.
  - Replaced bordered cards with `surface` groups: 24.dp hero, `groupedCornerShape()` detail and tool rows, pill buttons (`RoundedCornerShape(percent = 50)`), no borders.
  - Removed the top bar refresh action. Pull-to-refresh matches Children (primary loading indicator).
  - Deleted the unused Smart DHCP card.

---

## 1.10.28 - Launch polish: Box identity and Home IP cleanup

### Added / Changed

- **Appliance identity from the box (`GET /api/v1/system/info`)**:
  - Backend now returns `box_name` (NetNest Box), `box_model` (NetNest One), and `firmware_version` (1.0.0) from config, alongside existing LAN IP and DNS port.
  - Avahi TXT advertises `name=NetNest Box`, `model=NetNest One`, `version=1.0.0`.
  - Home dashboard binds live name and model. Unreachable Home no longer shows `host:8000/api/v1`.
  - Box Profile shows name, model, firmware, live LAN IP (never the management URL), and DNS port from the API.
- **Commercial copy**:
  - Diagnostics labels: Control Plane, Local Storage, DNS Filter. Dropped FastAPI / SQLite / AdGuard Home / Local MVP / Hub Mini / Home Hub from parent and Kids UI.
  - Router assistant no longer invents lab IPs (`192.168.0.171`, `192.168.0.1`). Copy and Open Router stay disabled until live addresses exist.

---

## 1.10.27 - Dashboard Active Schedules with Child Profile Attribution & Design Parity

### Added / Changed

- **Active Schedules Child Profile Attribution (`DashboardScreen.kt`, `DashboardViewModel.kt`)**:
  - Filtered schedules on the Home dashboard to show all enabled schedules (`schedule.enabled == true`).
  - Linked each schedule to its child profile through `profile.policyId == schedule.policyId`.
  - Added child profile attribution chip displaying the child's illustrated avatar from `KidAvatarHelper.getAvatarForProfile(...)` and the child's name.
- **Card Design Parity (`DashboardScreen.kt`)**:
  - Replicated the visual fidelity of `ChildProfileScreen`: 24.dp rounded surface card, 36.dp circular schedule icon (`R.drawable.ic_schedule`), formatted time range (`bodyMedium`, `SemiBold`, `primary`), days summary ("Every day", "Weekdays", etc.), and Material 3 `Switch`.
  - Excluded the delete button on dashboard cards.
  - Implemented Layer 3 Bonus Time controls: Warning banner with remaining time and "Resume" button when paused, and `+30min Internet` / `+1hr Internet` quick grant pills when active.
- **ViewModel & State Enhancements (`DashboardViewModel.kt`, `DashboardUiState.kt`, `ActiveScheduleUiModel.kt`)**:
  - Extended `ActiveScheduleUiModel` with `activeDaysSet`, `daysSummary`, `startTime`, `endTime`, `isPaused`, and `pausedUntil`.
  - Added `grantBonusTime(scheduleId, durationMinutes)` and `resumeScheduleProtection(scheduleId)` connecting to `PauseScheduleUseCase` and `ResumeScheduleUseCase`.
  - Reactively updated active schedules whenever schedules or child profiles change.
- **Automated Tests & Device Verification**:
  - Added unit test suite in `DashboardViewModelTest.kt` verifying enabled schedule filtering, child attribution linking, days summary computation, and bonus time grant/resume actions.
  - All tests passing in `:feature:dashboard:testDebugUnitTest`.
  - Built and verified with `:app:assembleDebug` and verified on physical Android 17 device (`4C050DLAQ001CY`).

---

## 1.10.26 - Seamless System & Screen Back Navigation Animations

### Added / Changed

- **Unified System Back & Screen Back Animation Parity (`MainActivity.kt`, `MainScreen.kt`)**:
  - Wired explicit `BackHandler { navController.popBackStack() }` across all full-screen secondary destinations (`ChildProfileDetailRoute`, `PairKidsAppRoute`, `BoxProfileRoute`, `DiagnosticsRoute`, `RouterDnsGuideRoute`, `AccountRoute`, `EditProfileRoute`, `ConnectBoxRoute`).
  - Pressing the Android hardware/software system back button now directly invokes `navController.popBackStack()`, guaranteeing identical commercial-grade slide animations as the on-screen top bar back button.
  - Scoped the bottom navigation `BackHandler` in `MainScreen.kt` with `isDashboardVisible = lifecycleState == Lifecycle.State.RESUMED`, ensuring it never intercepts system back presses when a secondary full-screen destination is active.
- **Clean Symmetrical Material 3 Slide Transitions (`NavigationAnimations.kt`)**:
  - Fixed inverted offset calculations in `popEnterFullScreenTransition` and `exitFullScreenTransition`, ensuring natural 350ms slide-in/slide-out with fading without graphical glitching or card-scaling deformations.
  - Disabled OS-level predictive back window shrinking in manifest to preserve smooth, uninterrupted in-app Compose screen transitions.
- **Verification**:
  - 100% unit tests passing across `:core:ui`, `:app`, and `:feature:settings`.
  - Verified on physical Android 17 hardware (`4C050DLAQ001CY`).

---

## 1.10.25 - Commercial-Grade Navigation Transitions & Dashboard Starting Destination

### Added / Changed

- **Direct Dashboard Starting Destination**:
  - Configured `NavHost` in `MainActivity.kt` with `startDestination = DashboardRoute`.
  - The companion app opens immediately into `MainScreen` (Home Dashboard) with zero startup delay or blocking loading spinners, adhering to local-first offline architecture.
- **Commercial-Grade Full-Screen Navigation Animations (`NavigationAnimations.kt`)**:
  - Implemented standard Android Material 3 motion specifications:
    - **Forward Screen Navigation (Enter):** 350ms physics-based slide from right (`SlideDirection.Start`) + 250ms fade-in.
    - **Forward Background Exit:** 350ms slide to left with 25% parallax (`targetOffset = { it / 4 }`) + 200ms fade-out.
    - **Pop Screen Navigation (Pop Exit):** 350ms slide to right (`SlideDirection.End`) + 250ms fade-out.
    - **Pop Background Enter:** 350ms slide back from left with 25% parallax (`initialOffset = { -it / 4 }`) + 250ms fade-in.
  - Attached transitions globally to `NavHost` in `MainActivity.kt`, automatically elevating all full-screen secondary destinations (`ChildProfileDetailRoute`, `PairKidsAppRoute`, `BoxProfileRoute`, `DiagnosticsRoute`, `RouterDnsGuideRoute`, `AccountRoute`, `EditProfileRoute`, `ConnectBoxRoute`, `AuthRoute`, `OnboardingRoute`).
- **Material 3 Fade-Through Tab Transitions (`MainScreen.kt`)**:
  - Replaced immediate snapshot switching with `AnimatedContent` executing official Material 3 Fade-Through animation (220ms enter with 60ms delay, 90ms exit).
- **Unit Testing & Verification**:
  - Added unit test suite `NavigationAnimationsTest.kt` in `:core:ui`.
  - 100% unit tests passing in `:core:ui`, `:app`, and `:feature:dashboard`.
  - Clean APK build via `:app:assembleDebug`.

---

## 1.10.24 - Top-Level Navigation Architecture Decoupling (`core:ui`, `app`, `feature:dashboard`)

### Added / Changed

- **Extracted Application Navigation Shell to `:app:ui:MainScreen`**:
  - Created `MainScreen.kt` in `:app` as the top-level composition root navigation container.
  - Hosts the 5 primary application destinations (`Home`, `Children`, `Devices`, `Activity`, `More`) with `rememberSaveable { mutableStateOf(AppTab.HOME) }` and system `BackHandler` returning to Home on secondary tabs.
  - Decoupled `MainActivity.kt` from managing multi-slot composables and individual feature imports.
- **Relocated `NetNestBottomNavigationBar` and `AppTab` to `:core:ui`**:
  - `NetNestBottomNavigationBar` is now located at `com.vibedevs3.netnest.core.ui.components.NetNestBottomNavigationBar`.
  - `AppTab` is now located at `com.vibedevs3.netnest.core.ui.navigation.AppTab`.
  - Added unit test suite `AppTabTest.kt` in `:core:ui`.
  - Migrated navigation drawables `ic_nav_*` to `:core:ui:src:main:res:drawable` as the single source of truth.
- **De-monolithized `:feature:dashboard`**:
  - `DashboardScreen` is now strictly focused on the Home/Dashboard destination, eliminating the tab slots (`childrenTabContent`, `devicesTabContent`, `activityTabContent`, `moreTabContent`) and internal fallback composables (`ChildrenTabContent`).
  - Removed deprecated `NetNestBottomNavigationBar.kt` and `AppTab.kt` wrappers and duplicate drawables from `:feature:dashboard`.
  - Updated `DashboardUiState.kt` and `DashboardViewModel.kt` to reference `core.ui.navigation.AppTab`.
- **Verification**:
  - Unit tests passed for `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, and `:app:testDebugUnitTest`.
  - Clean APK packaging via `:app:assembleDebug`.

---

## 1.10.23 - Commercial Active Controls Overview on ChildProfileCard

### Added / Changed

- **Direct Data Active Controls FlowRow (`ChildrenScreen.kt`, `ChildProfileUiModel.kt`, `ChildrenViewModel.kt`)**:
  - Replaced generic shortcut chips on `ChildProfileCard` with an active controls `FlowRow`:
    - **1. Blocked Apps & Games Avatar Stack**: Displays circular 24dp brand logos (YouTube, TikTok, Roblox, PUBG, etc.) stacked with 8dp overlap (`index * 16.dp` offset), 1.5dp surface cutout border, and a `+N` badge when more than 3 apps are blocked. Rendered directly without chips or pills.
    - **2. Schedule Pill**: Styled schedule pill (`primaryContainer` soft background, 12dp schedule icon, 11sp semi-bold text, e.g. `Bedtime: 9:00 PM – 7:00 AM`). Strictly shown only when enabled (`schedule.enabled == true`).
    - **3. Content Filtering Full Names**: Renders active protection names (e.g. `SafeSearch`, `Adult Content`, `Safe Browsing`) alongside a 13dp shield icon in 11sp font, automatically appending `+ Custom Domain` if custom blocked/allowed domains exist. Rendered without chip/pill wrapper.
  - Eliminated filler status badges ("Active", headers, counters) to provide parents with a clean, immediate glance at actual protection rules.
- **Unit Tests & Build Verification**:
  - Added unit test in `ChildrenViewModelTest.kt` verifying enabled schedule filtering, icon resolution, and custom domain inclusion.
  - 100% tests passing in `:feature:profiles:testDebugUnitTest`.
  - Clean compilation in `:app:assembleDebug`.

---

## 1.10.22 - Quick Look Shortcuts on ChildProfileCard & Clarified Extra Internet Copy

### Added / Changed

- **Quick Look Shortcuts on ChildProfileCard (`ChildrenScreen.kt`, `ChildrenViewModel.kt`, `ChildProfileUiModel.kt`)**:
  - Implemented commercial companion app quick glance shortcuts directly on `ChildProfileCard` in `ChildrenScreen`:
    - **Internet Schedules**: Shows active/configured schedules (e.g. `Bedtime (9:00 PM – 7:00 AM)`) with live active dot indicator (green when active, amber when extra time is running).
    - **Apps & Games**: Shows blocked apps and categories (e.g. `YouTube, TikTok`, `All Games`, or `3 Apps Blocked`) with block icon and error-container styling.
    - **Web Filtering & Shields**: Highlights active protections (e.g. `SafeSearch`, `Web Shield`, `Adult Blocked`) with shield checkmark icon and secondary-container styling.
    - **Quick Setup Nudge**: When no schedules or limits are configured yet, shows an inviting `+ Set Schedules or Limits` chip.
  - Tapping any shortcut chip or card navigates directly into the child profile.
- **ChildrenViewModel Multi-Flow Combine (`ChildrenViewModel.kt`, `ChildrenViewModelTest.kt`)**:
  - Injected `ObserveSchedulesUseCase` and reactively combined profiles, devices, policies, and schedules.
  - Added deterministic unit tests asserting schedule and app shortcut mapping and quick setup fallback.
- **Clarified Extra Internet Copy (`strings.xml`, `ChildProfileViewModel.kt`)**:
  - Replaced ambiguous "+30m Bonus" / "+1h Bonus" labels with explicit "+30 min Internet" and "+1 hr Internet".
  - Replaced "Bonus Time Active (Paused)" banner with "Internet Unlocked" and "Allowed until [time]".

---

## 1.10.21 - Child Profile Schedule Card Layout & Confirmation Bottom Sheet

### Added / Changed

- **Compact Schedule Card Layout (`ChildProfileScreen.kt`, `strings.xml`)**:
  - Removed "Overnight" pill to keep layout clean and streamlined.
  - Placed delete button right beside the toggle switch in the header row:
    - Width: 30dp, Height: 36dp
    - Background: `surfaceContainerLowest` with 8dp rounded corners
    - Red 16dp trash icon (`Icons.Default.Delete`)
  - Formatted time window using 12-hour AM/PM format via `NetNestTimeFormat.formatWallClockRange` (e.g. `9:00 PM – 7:00 AM`).
  - Formatted repeating cadence subtitle (`Every Day`, `Weekdays`, etc.).
  - Preserved Layer 3 bonus time strip (amber banner with `Resume` when paused) and quick pills (`+30m Bonus`, `+1h Bonus`) when enabled.
- **Delete Confirmation Bottom Sheet (`ChildProfileScreen.kt`, `strings.xml`)**:
  - Added `DeleteScheduleConfirmationBottomSheet` invoked on delete tap.
  - Features 56dp error container circle with trash icon, schedule name in title/description, full-width red "Delete Schedule" button, and "Cancel" button.
- **Verification**:
  - `:feature:profiles:testDebugUnitTest` passed with 0 failures.
  - `:app:assembleDebug` completed with 0 errors.

## 1.10.20 - Commercial NetNest Kids Companion Screen, Card & Manage Bottom Sheet Redesign

### Added / Changed

- **Paired Companion Card (`ChildProfileScreen.kt`, `strings.xml`)**:
  - Removed status badge chips.
  - Set card title to `"NetNest Kids app Paired"` (`child_profile_paired_companion_title_clean`).
  - Set subtitle to the paired device hardware name (`deviceName`).
  - Added full-width pill button for `"Link Another Device"` matching the `Manage` button style (`RoundedCornerShape(50)`).
- **Companion Device Manage Bottom Sheet (`CompanionDeviceDetailsBottomSheet.kt`, `strings.xml`)**:
  - Stripped all walls of text, 4 shield descriptions, and status pills.
  - Converted into a clean, modern commercial manage/option bottom sheet:
    - Device Header: Hardware icon, device name, and NetNest Kids subtitle.
    - Option 1: `"Re-pair Phone"` action row (`groupedCornerShape(0, 2)`).
    - Option 2: `"Unpair Phone"` destructive action row (`groupedCornerShape(1, 2)`).
- **Verification**:
  - `:feature:profiles:compileDebugKotlin` and `:feature:profiles:testDebugUnitTest` passed cleanly.
  - Full `:app:assembleDebug` completed with 0 errors.

## 1.10.19 - Home Dashboard TalkBack Accessibility Pass

### Added / Changed

- **Merged TalkBack Semantics across Home Sections (`DashboardScreen.kt`, `strings.xml`)**:
  - **DNS Traffic Hero Card**: Added `semantics(mergeDescendants = true)` with a clean, unified summary announcement (`dashboard_chart_summary_today` / `dashboard_chart_summary_7d`: "%1$s total queries, %2$s blocked. Double tap to view activity log."). Applied `clearAndSetSemantics { }` to the visual bar chart container so screen readers avoid navigating fragmented 8-bar ticks.
  - **Global Filtering Switch**: Added semantic `contentDescription` on the toggle (`dashboard_filtering_switch_on` / `dashboard_filtering_switch_off`: "Global DNS filtering, on/off. Double tap to toggle.").
  - **Family Glance Cards**: Merged profile cards with `dashboard_family_card_desc` ("%1$s, %2$d assigned devices. Double tap to view rules and schedules.").
  - **Active Schedules**: Added per-schedule semantic description on each schedule toggle (`dashboard_schedule_switch_desc`: "%1$s schedule toggle").
  - **Recent DNS Requests**: Added merged semantics to each recent feed row (`dashboard_recent_request_desc`: "%1$s, %2$s, for %3$s at %4$s") and added `clickable(onClick = onNavigateToActivity)` so tapping any recent request opens the full activity log.
- **Verification**:
  - Unit tests passing in `:core:ui:testDebugUnitTest` and `:feature:dashboard:testDebugUnitTest`.
  - Clean `:app:assembleDebug` compilation.

## 1.10.18 - Home Attention Banner & Unassigned Devices Edge Case Handling

### Added / Changed

- **Needs-Attention Banner Component (`NetNestAttentionBanner.kt`)**:
  - Re-introduced Material 3 Expressive `NetNestAttentionBanner` in `:core:ui` conforming to 0dp flat elevation, merged TalkBack accessibility semantics, 44dp+ touch targets, and semantic container coloring (`errorContainer` for OFFLINE, `secondaryContainer` for WARNING).
  - Added token definitions `AttentionBannerMinActionHeight` (44dp) and `AttentionBannerIconSize` (22dp) with automated token unit tests.
- **Home Dashboard Priority Banner (`DashboardScreen.kt`, `strings.xml`)**:
  - Added `HomeAttentionBanner` right beneath `HomeBoxProtectionStrip` on the Home screen.
  - Enforced strict single-banner priority:
    1. **DNS Filtering OFF** (`!uiState.isFilteringEnabled && uiState.filteringPausedUntil == null`): Urgent network-wide alert ("DNS filtering is off") with a direct "Turn on" button.
    2. **Unassigned Devices** (`uiState.unassignedDevicesCount > 0`): Alert ("Unassigned Devices Need Setup") with a 1-tap "Assign" button switching to the Devices tab (`AppTab.DEVICES`).
    3. Handled singular/plural English grammar with `dashboard_home_unassigned_devices_desc_single`.
- **Verification**:
  - Unit tests passing in `:core:ui:testDebugUnitTest` (`NetNestAttentionBannerTokensTest`) and `:feature:dashboard:testDebugUnitTest` (`unassignedDevicesCount reflects count of devices without assigned profile`).
  - Clean `:app:assembleDebug` compilation.

## 1.10.17 - 7-Day Chart Toggle on Home Network Card & Profile Card Subtitles

### Added / Changed

- **Home Traffic Range Switcher (`DashboardScreen.kt`, `DashboardViewModel.kt`)**:
  - Integrated dual-pill toggle (`Today` vs `7 Days`) into `HomeDnsTrafficHeroCard` using Material 3 Expressive 50% pill styling (`TrafficRangePill`).
  - Added `DashboardViewModel.selectTrafficRange()` to switch active range (`range=7d&bucket=day` vs `range=today&bucket=hour`), triggering timeseries observation and network refresh.
  - Dynamically computes total and blocked queries from active range totals (`uiState.trafficSeries?.totals`).
  - Added short day-of-week axis labels (`Mon`, `Tue`, etc.) for 7-day mode alongside 12-hour AM/PM hour labels for Today mode.
  - Added range-aware empty state message (`R.string.dashboard_network_empty_7d`).
- **Child Profile Companion Device Subtitles (`ChildProfileScreen.kt`, `strings.xml`)**:
  - Added localized subtitles `child_profile_companion_active_subtitle` ("NetNest Kids • Safe Shield Active") and `child_profile_pair_another_subtitle`.
  - Added `maxLines = 2` on paired companion card title to prevent clipping.
- **Verification**:
  - Unit tests passing in `:feature:dashboard:testDebugUnitTest` and `:feature:profiles:testDebugUnitTest`.
  - Tested on physical Google Pixel 9 hardware via `adb`.

## 1.10.16 - App-Wide 12-Hour AM/PM Time Formatting & Cached Network Telemetry Label

### Added / Changed

- **Child Profile Schedule Time Windows (`ChildProfileScreen.kt`)**:
  - Replaced raw 24-hour string interpolation (`"${schedule.startTime} – ${schedule.endTime}"`) with `NetNestTimeFormat.formatWallClockRange(schedule.startTime, schedule.endTime)`, enforcing 12-hour AM/PM format (e.g. `9:00 PM – 7:00 AM`).
  - Added dynamic pause expiry indicator (`Paused until %1$s`) via `NetNestTimeFormat.formatClock(schedule.pausedUntil)` when bonus time is in effect.
- **Schedule Creation Time Cards (`AddScheduleBottomSheet.kt`)**:
  - Replaced custom zero-padded time formatter with `NetNestTimeFormat.formatWallClock(time24)` to eliminate machine-style leading zeros and ensure Latin digits with uppercase AM/PM.
- **Home Network Telemetry Cache Indicator (`DashboardScreen.kt`)**:
  - Integrated `dashboard_network_cached` timestamp label (`Cached · as of %1$s`) using `NetNestTimeFormat.formatClock(traffic.generatedAtMillis)` when traffic series is stale or box is unreachable.
- **Verification**:
  - 100% unit tests passing across `:core:common`, `:feature:profiles`, `:feature:dashboard`, `:feature:activity`, and `:feature:settings`.

## 1.10.15 - Animated Scroll FAB & 3-Step Play Store Guide for Kids App Pairing

### Added / Changed

- **Animated Scroll-to-Bottom / Top FAB (`PairKidsAppScreen.kt`)**:
  - Centered circular FloatingActionButton (`primaryContainer` / 44dp) with dynamic `ic_keyboard_arrow_down` icon that rotates 180° when scrolled to bottom.
  - Tapping animates scroll smoothly to end or back to top.
  - Added 72dp bottom spacing to ensure the "Get the app" container is never obscured by the FAB.
- **3-Step Installation Guide in PlayStoreBlock (`PairKidsAppScreen.kt`)**:
  - Added clear parent-friendly 1-2-3 steps: **1. Open Google Play** (open listing button), **2. Install and open** (grant permissions), and **3. Come back here to pair** (tap bottom button).
  - Positioned official Google Play badge directly below steps.
- **Verification**:
  - 100% tests passing in `:feature:profiles:testDebugUnitTest`.
  - Verified on physical Google Pixel 9 hardware via `adb`.

## 1.10.14 - Commercial Pair NetNest Kids Intro Screen Redesign

### Added / Changed

- **Commercial Kids Companion Intro Screen (`PairKidsAppScreen.kt`)**:
  - Replaced the 84dp logo row and ALL-CAPS section labels with a 28dp rounded hero panel: soft violet-to-surface gradient, 108dp NetNest Kids app icon (`app-child/src/main/ic_launcher-playstore.png`), bold headline, and plain-language explanation of why protection is needed away from home.
  - Replaced the generic benefit rows with a connected three-step "How it works" timeline: **At home** → **Away from home** → **With NetNest Kids**, plus a reassurance line for filters, app limits, and bedtime rules.
  - Removed the fake Play Store URL pill, copy action, and monospace link. Added the official Google Play badge (`img_google_play_badge_en.png`) on a matching white tile; tapping opens `market://` with an https fallback and only shows a toast when neither can be resolved.
  - Kept the fixed 52dp "Pair Child Phone" pill in the `Scaffold` bottom bar and reused the existing `PairCompanionBottomSheet` flow unchanged.
  - All new copy is simple English (no DNS/VPN/router jargon), localized in `values/strings.xml`; removed the superseded `pair_kids_*` strings.
- **Verification**:
  - 100% tests passing in `:feature:profiles:testDebugUnitTest`.
  - Clean `:app:assembleDebug` compilation.

## 1.10.13 - Paired Companion Card Modernization on Child Profile Screen

### Added / Changed

- **Unified Card Button (`ChildProfileScreen.kt`)**:
  - Replaced the multi-button green companion card with a unified card button styled with `groupedCornerShape(0, 1)`, `surface` container color, and right chevron arrow.
  - Tapping anywhere opens the `CompanionDeviceDetailsBottomSheet`.
  - Removed bulky nested buttons and deleted unused helper composable.
- **Verification**:
  - 100% tests passing in `:feature:profiles:testDebugUnitTest`.

## 1.10.12 - Companion Device Details Bottom Sheet Redesign

### Added / Changed

- **Grouped Shapes & String Localization (`CompanionDeviceDetailsBottomSheet.kt`)**:
  - Replaced standalone card items with `groupedCornerShape(index, totalCount = 4)` group for the 4 active protection shield items.
  - Set surface color to `MaterialTheme.colorScheme.surface`.
  - Extracted all remaining hardcoded strings to `strings.xml`.
- **Verification**:
  - 100% tests passing in `:feature:profiles:testDebugUnitTest`.

## 1.10.11 - Dedicated Pair NetNest Kids Companion Intro Screen Redesign

### Added / Changed

- **Commercial Kids Companion Intro Screen (`PairKidsAppScreen.kt`)**:
  - Converted `PairCompanionCard` on Child Profile screen into a full-card clickable button (`groupedCornerShape(0, 1)`, surface container, right chevron).
  - Tapping opens the dedicated `PairKidsAppScreen` (`PairKidsAppRoute`).
  - **NetNest Kids App Logo Header**: Displays the official 84dp NetNest Kids logo squircle image (`img_netnest_kids_logo.png` from `docs/04-DESIGN/logo/NetNest Kids App.png`) with subtle elevation, clip, and outline border.
  - **Simplified Value Explanation**: Replaced walls of text with 3 high-contrast, punchy benefit rows in a 24dp rounded `surface` card (Everywhere Protection, Tamper-Proof Lock, Bedtime & Limits).
  - **Where to Download Card**: 24dp rounded `surface` card detailing Google Play Store installation on the child's phone, complete with fake URL pill and 1-tap copy/open actions.
  - **Fixed Bottom Footer**: Fixed 52dp pill button (`RoundedCornerShape(50)`) outside the scrollable area launching the pairing session bottom sheet.
- **Verification**:
  - 100% tests passing in `:feature:profiles:testDebugUnitTest`.
  - 100% clean compilation in `:app:assembleDebug`.


## 1.10.10 - Commercial Multi-Screen Step Wizard for Router DNS Setup

### Added / Changed

- **4-Step Wizard with Fixed Sticky Footer (RouterDnsGuideScreen.kt)**:
  - Replaced the single scrolling guide with an Apple / Google / Meta-style 4-step wizard using `HorizontalPager` and `rememberPagerState`.
  - **Fixed Footer (Non-scrollable bottom bar)**: Anchored in `Scaffold(bottomBar = { ... })` outside the scrollable content area, complete with animated page indicator dots (`PageIndicatorDots`) and context-aware action buttons:
    - Step 1: Full-width `"Continue"` pill button.
    - Steps 2 & 3: `"Back"` (Outlined) + `"Continue"` (Primary) pill buttons.
    - Step 4: `"Back"` (Outlined) + `"Finish Setup"` (Primary) pill buttons.
    - Uses `navigationBarsPadding()` so navigation and gesture insets are cleanly respected.
  - **Bite-Sized Micro-Tasks Per Step**:
    - **Step 1: Copy Your NetNest DNS IP**: Hero emblem, bold monospace IP display, 1-tap "Copy" button with "Copied!" feedback, and reassurance badge confirming Wi-Fi passwords and settings are safe.
    - **Step 2: Log in to Router**: Detected gateway URL (`http://<gatewayIp>`), router brand badge, 1-tap "Open Router Page" button, and password sticker tip.
    - **Step 3: Update DNS Settings**: Visual Primary DNS NetNest IP copy shortcut, Secondary DNS set to blank/0.0.0.0, and crucial note against entering 8.8.8.8.
    - **Step 4: Reboot & Verify**: Checklist before testing, "Verify DNS Enforcement" test action with live progress and success/error states.
  - Buttons use 50% pill styling (`RoundedCornerShape(50)`), and surfaces strictly use `MaterialTheme.colorScheme.surface`.

- **Quality & Build Verification**:
  - 100% tests passing in `:feature:settings:testDebugUnitTest`.
  - 100% clean compilation in `:app:assembleDebug`.

## 1.10.9 - Commercial Router DNS Setup Guide & Dynamic Gateway Detection

### Added / Changed

- **Commercial Timeline Stepper Guide (RouterDnsGuideScreen.kt)**:
  - Completely replaced the card-heavy nested layout with a modern, connected vertical timeline stepper (matching Google Nest / eero companion apps).
  - Built TimelineStepItem with IntrinsicSize.Min so continuous vertical track lines seamlessly connect step node circles (steps 1–4).
  - Interactive completed checkmarks and status feedback per step.
  - Buttons upgraded with RoundedCornerShape(50) pill styling.
  - Card/surface backgrounds standardized strictly to MaterialTheme.colorScheme.surface.

- **Removed Hardcoded Data & Added Dynamic Gateway Detection (RouterDnsGuideViewModel.kt)**:
  - Removed hardcoded default IP (192.168.0.171); oxIpAddress is dynamically observed from ppSettingsRepository.boxBaseUrl.
  - Displays friendly unconfigured state if no Box is paired over Wi-Fi, prompting users clearly instead of presenting fake IPs.
  - Injected DiagnoseDnsHealthUseCase to detect the actual router default gateway IP (e.g. 192.168.1.1) and brand (TP-Link, Tenda, Asus, etc.).
  - Added 1-tap 'Open Router Admin' shortcut directly opening the detected gateway in the browser.
  - 1-tap 'Copy IP' with temporary 'Copied!' visual indicator.

- **Automated Tests & Quality Gates**:
  - Updated RouterDnsGuideViewModelTest.kt covering dynamic unconfigured state, gateway detection, step toggling, and verification states.
  - 100% test pass in :feature:settings:testDebugUnitTest.
  - Zero compilation errors/warnings in :app:assembleDebug.

## 1.10.8 - Commercial Account Detail Screen & Dedicated Edit Profile Workflow

### Added / Changed

- **Commercial Account Detail Screen (AccountScreen.kt, AccountViewModel.kt, AccountUiState.kt)**:
  - Redesigned the parent account screen into a read-only detail view following commercial companion app design patterns.
  - **Hero Header Profile Card**:
    - Generous 96dp circular avatar (displaying kid avatar, Coil remote image, or signature brand gradient initials badge InitialsAvatarBadge).
    - Prominent bold display name and secondary email address.
    - Prominent 'Edit Profile' pill button (Icons.Rounded.Edit) navigating to the dedicated EditProfileScreen.
  - **Grouped Personal Information Section**:
    - Utilizes groupedCornerShape(index, totalCount = 3) on clean surface containers.
    - Full Name row with primary tinted icon.
    - Relationship / Family Role row with secondary tinted icon (profile_role_*).
    - Account Email row with tertiary tinted icon and green 'Verified' badge (statusOnlineContainer / onStatusOnlineContainer).
  - **Security & Session Section**:
    - Clean error-accented 'Sign Out' pill button opening AccountSignOutBottomSheet (NetNestModalBottomSheet).
  - **Lifecycle-Aware Auto Refresh**:
    - Added LifecycleEventObserver listening to ON_RESUME to instantly revalidate and display profile updates when returning from EditProfileScreen.

- **Dedicated Edit Profile Screen (EditProfileScreen.kt, EditProfileViewModel.kt, EditProfileUiState.kt)**:
  - Created standalone edit screen registered under EditProfileRoute.
  - Secondary top app bar with 'Edit Profile' title and back navigation.
  - Avatar picker with photo picker integration, high-performance WebP compression (ImageCompressor), and photo removal option.
  - Form validation for full name (2 to 70 characters) and family role dropdown (ExposedDropdownMenuBox).
  - 'Save Changes' pill button (56dp height) uploading avatar to Supabase Storage, updating Firebase Auth profile, and syncing to Supabase PostgreSQL via SyncUserProfileUseCase.

- **Architecture & Shared Logic (AccountCommon.kt)**:
  - Extracted shared FamilyRole.getLabelResId() string mapping and InitialsAvatarBadge composable into :feature:settings:account:AccountCommon.kt.
  - Registered route and navigation transition in MainActivity.kt.

- **Automated Tests & Quality Gates**:
  - Unit tests in AccountViewModelTest.kt (profile loading, fallback to CloudUser, sign-out sheet, sign-out flow).
  - Unit tests in EditProfileViewModelTest.kt (form population, input validation, avatar upload, cloud synchronization, error handling).
  - 100% test pass in :feature:settings:testDebugUnitTest and :feature:dashboard:testDebugUnitTest.
  - Zero compilation errors/warnings in :app:assembleDebug.

## 1.10.7 — Dedicated Account / Parent Profile Screen & More Screen Modular Extraction

### Added / Changed

- **Dedicated Parent Account Profile Screen (`AccountScreen.kt`, `AccountViewModel.kt`, `AccountUiState.kt`)**:
  - Implemented the complete Account / Parent Profile management screen in `:feature:settings:account`, registered with `@Serializable data object AccountRoute` in `SettingsNavigation.kt`.
  - Accessible directly by tapping the Parent Profile Card on the **More** screen with smooth touch feedback and navigation.
  - **Profile Picture Management**:
    - Displays 104dp circular avatar with Coil remote image loading, local bitmap preview when picking a new photo, and NetNest signature brand gradient (`NetNestViolet` & `NetNestCoral`) initials badge fallback.
    - Integrated system photo picker (`ActivityResultContracts.PickVisualMedia`) with high-efficiency WebP image compression (`ImageCompressor`).
    - Dedicated "Change Photo" button and contextual "Remove Photo" option.
  - **Account Details Form**:
    - Editable **Full Name** with live validation (2 to 70 characters, non-blank).
    - Read-only **Email Address** with leading email icon and lock trailing badge (`account_email_helper`), preserving cloud identity integrity.
    - **Relationship to Family Dropdown**: M3 Expressive `ExposedDropdownMenuBox` allowing selection among `FamilyRole` enum entries (Father, Mother, Guardian, Brother, Sister, Other) with checkmark indicators.
  - **Profile Update & Cloud Sync**:
    - "Save Changes" 56dp pill button (`RoundedCornerShape(50)`) enabled strictly when the form is valid and dirty (`isDirty`).
    - Uploads compressed avatar bytes to Supabase Storage via `AvatarStorageRepository.uploadAvatar(uid, bytes)`.
    - Updates Firebase Auth display name and photo URL via `CloudAuthRepository.updateProfile(name, url)`.
    - Synchronizes updated role, name, and avatar to Supabase PostgreSQL database via `SyncUserProfileUseCase`.
    - Real-time success feedback via Material 3 `SnackbarHost`.
  - **Sign Out & Bottom Sheet Confirmation**:
    - Error-accented "Sign Out" outlined pill button opening a `NetNestModalBottomSheet` confirmation.
    - Features circular warning emblem, clear reassurance message, destructive "Sign Out" confirm button, and dismissible "Cancel" button.
- **Architectural Extraction of More Screen (`MoreScreen.kt`, `MoreViewModel.kt`)**:
  - Extracted 511 lines of More screen UI from `DashboardScreen.kt` into a standalone, modular screen `:feature:settings:more:MoreScreen`.
  - Converted `moreTabContent: (@Composable () -> Unit)?` into a decoupled composable slot in `DashboardScreen`, adhering strictly to Clean Architecture and feature isolation.
  - Wired in `MainActivity.kt` composition root.
- **Testing & Verification**:
  - 100% test pass in `:feature:settings:testDebugUnitTest` (covering `AccountViewModelTest` and `MoreViewModelTest`).
  - 100% test pass in `:feature:dashboard:testDebugUnitTest`.
  - Clean compilation with `:app:compileDebugKotlin` and full debug APK packaging via `:app:assembleDebug`.

## 1.10.6 — More Screen Commercial Redesign

### Added / Changed

- **Commercial More Screen Experience (`DashboardScreen.kt`, `strings.xml`)**:
  - Renamed top bar title to `"More"` (was `"Settings & More"`).
  - Added **Parent Profile Card** (`ParentProfileCard`) featuring illustrated child/parent avatar or remote image with gradient initials fallback (`InitialsBadge`), display name, email, and non-clickable right chevron navigation hint.
  - Replaced technical diagnostics, box hardware settings, activity logs, and lengthy user guides with clean consumer-focused sections:
    1. Parent Account Card (`ParentProfileCard`)
    2. Router DNS Setup Guide Card (`RouterDnsGuideCard`)
    3. Legal & Privacy Group (Terms of Service, Privacy Policy)
    4. About NetNest Group (Version, Protection Engine Architecture)
    5. Fully Rounded Sign Out Button
- **Apple & Material 3 Grouped Corner Styling (`groupedCornerShape()`)**:
  - Eliminated 2-column grid layout and nested cards in favor of a single-column layout with surface container colors (`MaterialTheme.colorScheme.surface`).
  - Implemented `groupedCornerShape(index, totalCount)` on multi-item lists (Legal & Privacy, About NetNest) with 24dp exterior corners and 6dp inner connecting corners.
- **Unified Sign Out Bottom Sheet (`SignOutBottomSheet`)**:
  - Replaced legacy `AlertDialog` with the unified `NetNestModalBottomSheet` pattern, including exit emblem, confirmation message, and 50% rounded action buttons.
- **Verification**:
  - `:feature:dashboard:testDebugUnitTest` passing 100%.
  - Full app compilation verified with `:app:assembleDebug`.

## 1.10.5 — Activity Screen Redesign, Device Name Resolution & Child Avatar Chips

### Added / Changed

- **Device Name Resolution in Protection Cards (`ActivityViewModel.kt`, `ActivityUiModel.kt`)**:
  - Injected `resolveDeviceName(deviceId, clientIp)` into `ActivityViewModel` and `ActivityUiModel.kt`.
  - Maps logged threat queries by device ID or client IP (`192.168.0.147`, etc.) to the user's custom device name or discovered device model (e.g. `Ovi-PC (Desktop PC)`), eliminating raw technical IP addresses from protection cards.
  - Dynamically updates protection cards in real-time as Room `observeDevicesUseCase` emits.
- **Child Profile Picture in Filter Chips (`ActivityScreen.kt`, `ActivityViewModel.kt`)**:
  - Mapped child avatar resources via `KidAvatarHelper.getAvatarForProfile(id, description).drawableResId` into `ChildFilterOption`.
  - Updated `ActivityScreen.kt` child filter pills to display the child's illustrated profile picture with a 20dp circular crop (`ContentScale.Crop`).
- **Commercial Activity UI Redesign (`ActivityScreen.kt`)**:
  - Pinned segmented scope tab (`Children` vs `Devices`) and scope-specific filter chips above the scrollable area, keeping controls accessible at all times.
  - Eliminated nested cards and double window inset padding above the bottom navigation bar (`PaddingValues(top = 4.dp, bottom = 96.dp)`).
  - Adopted flat surface container styling (`MaterialTheme.colorScheme.surface`), 40dp circular block emblems, and replaced the clear history dialog with `NetNestModalBottomSheet`.
- **Verification**:
  - Unit tests in `:feature:activity:testDebugUnitTest` passing 100% (including tests for avatar resource mapping and device name/customName resolution).
  - Clean APK compilation via `:app:assembleDebug`.

## 1.10.4 — Kids App Overnight Battery Optimization & Ponytail Audit

### Added / Changed

- **Eliminated DNS Timeout Storm (`NetNestVpnService.kt`)**:
  - Replaced hardcoded local `boxIp` (`192.168.0.171`) as primary VPN resolver with high-availability 24/7 cloud Family Protection DNS (`94.140.14.14`, `1.1.1.3`, `94.140.14.15`).
  - When the computer hosting the NetNest appliance is turned off or sleeping at night, background Android apps (Google Play Services, FCM push sockets, messaging sync) no longer suffer 5-15s DNS timeout delays and modem high-power wakeups.
  - DNS resolution time reduced from 10,000ms+ timeout to ~12ms worldwide.
- **Eliminated Accessibility Event Flooding (`accessibility_service_config.xml`)**:
  - Purged `typeWindowContentChanged` from `accessibilityEventTypes`, keeping only `typeWindowStateChanged`.
  - Screen-off idle and static UI now generate zero accessibility events, eliminating high-frequency 120-node IPC traversals to `system_server`.
  - Increased `notificationTimeout` to 250ms for debounced screen transitions.
- **Native Android Doze Restoration & 3-Shield Stepper (`ChildMainActivity.kt`)**:
  - Deleted `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` permission and setup wizard step.
  - Enables Android's deep sleep (Doze) buckets to operate normally overnight without artificial keep-alive wakelocks.
  - Streamlined `CommercialStepperView` and `ParentSettingsBottomSheet` to the 3 essential shields (`3 of 3 Ready`): Anti-Uninstall Shield, Settings Guardian, and Everywhere DNS Shield.
- **Verification**:
  - All unit tests in `:app-child:testDebugUnitTest` and `:feature:profiles:testDebugUnitTest` passing 100%.
  - Verified clean Gradle compilation via `:app-child:assembleDebug` and `:app:assembleDebug`.

## 1.10.3 — Resilient Bidirectional Cross-App Sync, Manifest Receivers & Reactive Pairing

### Added / Changed

- **Manifest-Registered System Receivers (`CompanionSyncReceiver` & `KidsCompanionSyncReceiver`)**:
  - Registered `CompanionSyncReceiver` in `android/app/src/main/AndroidManifest.xml` with intent filters for `ACTION_COMPANION_PAIRED`, `ACTION_COMPANION_PIN_CHANGED`, and `ACTION_COMPANION_UNPAIRED`. Guarantees delivery and persistence even when Parent app is backgrounded, suspended, or process terminated.
  - Registered `KidsCompanionSyncReceiver` in `android/app-child/src/main/AndroidManifest.xml` with intent filters for `ACTION_COMPANION_PIN_CHANGED`, `ACTION_PARENT_UNPAIRED`, and `ACTION_QUERY_KIDS_STATUS`. Ensures PIN modifications on Parent app immediately update `PinSessionManager` and active protection state on Child phone.
- **Reactive Flow-Driven Pairing Architecture (`CompanionPairingRepository`)**:
  - Extended `CompanionPairingRepository` in `:domain:profile` with `observeCompanionPaired(profileId: Int): Flow<Boolean>` and `observeCompanionPin(profileId: Int): Flow<String>`.
  - Implemented `callbackFlow` in `PreferencesCompanionPairingRepository` (`:data:profile`) observing `SharedPreferences.OnSharedPreferenceChangeListener`.
  - Added unit tests in `PreferencesCompanionPairingRepositoryTest` verifying live flow emissions, multi-profile isolation, and persistent storage.
- **Self-Healing State Synchronization in ViewModel & Screen**:
  - Resolved `profileId` state trap in `ChildProfileViewModel.kt`: Refactored to `var activeProfileId`, added `observeCompanionPairingState(id)` which collects reactive flows from `CompanionPairingRepository`, ensuring `isCompanionPaired` and `pairCompanionPin` auto-update in real time.
  - Added startup handshake: `ChildMainActivity.kt` emits `ACTION_COMPANION_PAIRED` on `onCreate` when already paired; `ChildProfileScreen.kt` issues `ACTION_QUERY_KIDS_STATUS` upon navigation to automatically synchronize state without manual user intervention.
- **Automated Verification**:
  - 100% test pass across all affected test suites: `:data:profile:test`, `:feature:profiles:testDebugUnitTest`, `:app-child:testDebugUnitTest`, and `:app:testDebugUnitTest`.
  - Full debug assembly verified (`assembleDebug`) and verified on physical Google Pixel 9 (`4C050DLAQ001CY`).

## 1.10.2 — Persistent Companion Pairing, Cross-App PIN Sync & Pairing Sheet Unfreeze

### Added / Changed

- **Durable Companion Pairing Persistence (`CompanionPairingRepository`)**:
  - Implemented `CompanionPairingRepository` in `:domain:profile` and `PreferencesCompanionPairingRepository` in `:data:profile`.
  - Replaced volatile, in-memory `SavedStateHandle` persistence in `ChildProfileViewModel` with SharedPreferences-backed repository.
  - Ensures paired companion state and PIN survive process termination, app closing, task switching, and navigation.
- **Bi-Directional Cross-App PIN Synchronization**:
  - When parent updates PIN in Kids app, `ChildMainActivity` emits `ACTION_COMPANION_PIN_CHANGED` broadcast to `com.vibedevs3.netnest`.
  - `ChildProfileScreen` registers lifecycle receiver to update and persist changed PIN immediately.
  - Symmetrically, starting a pairing session or editing PIN in Parent app notifies `com.vibedevs3.netnest.kids`, updating `PinSessionManager` in real time.
- **Pairing Bottom Sheet Unfreeze & Dismissibility**:
  - Removed suppression of `onDismissRequest` during active pairing in `PairCompanionBottomSheet.kt`, ensuring outside taps and Back navigation always dismiss gracefully.
  - Added explicit top-right close `IconButton` (`Icons.Default.Close`).
  - Added vertical scrolling (`.verticalScroll(rememberScrollState())`) to prevent buttons from being pushed off-screen.
  - Updated `cancelPairingSession()` to cleanly dismiss the sheet instead of looping into `CREATE_PIN`.
- **TDD Regression Test Suite**:
  - Added tests in `ChildProfileViewModelTest`:
    - `companion pairing persists across ViewModel instances using CompanionPairingRepository`
    - `onCompanionPinChangedFromChild updates pairing pin and persists it`
    - `cancelPairingSession dismisses sheet cleanly without hanging`
  - 100% test pass in `:feature:profiles:testDebugUnitTest` and `:app-child:testDebugUnitTest`.

## 1.10.1 — Kids UI Layout Polish & Parent Settings Sheet Header Redesign

### Added / Changed

- **Parent Security Controls Bottom Sheet Redesign (`ChildMainActivity.kt`)**:
  - Added a dismiss/close icon button (`IconButton` with `Icons.Default.Close`) on the top-right of the sheet header next to `"Parent Security Controls"`.
  - Relocated `"Linked: Child Device · NetNest Box"` badge from the fixed header into the top of the scrollable area, horizontally centered (`Box(contentAlignment = Alignment.Center)`).
  - Removed `"Tamper Protection Status"` text header from the scrollable body.
- **Fixed Bottom Action Bars & Clean Layout Structure**:
  - Replaced top-app-bar parent controls button with an anchored bottom footer pill button in `CommercialChildProtectedView`, centering the `"NetNest Safe Shield"` top app bar title.
  - Anchored action buttons in `CommercialStepperView` into a fixed footer surface with full-width completion button and unpair option.
- **Verification**:
  - All unit tests in `:app-child:testDebugUnitTest` passing 100%.
  - Compiled with zero warnings treated as errors via `:app-child:assembleDebug`.
  - Installed and verified live on physical Google Pixel 9 (`4C050DLAQ001CY`).

## 1.10.0 — Granular Settings Protection, Clean Unpair & Anti-Crash Hardening

### Added / Changed

- **Granular Network & Settings Protection (`NetNestAccessibilityService`)**:
  - Gated anti-tampering enforcement behind `isSetupComplete`, preventing self-interception during parent onboarding.
  - Granular Network & Internet protection: Child can freely access the Network & Internet dashboard, toggle Airplane mode, open Internet settings, connect to new Wi-Fi networks (schools, cafes, friends' houses), and manage SIMs/mobile data.
  - Pinpointed anti-tamper interception strictly to Private DNS configuration dialogs (`isPrivateDnsDialog`), unauthorized third-party VPN profile additions (`isVpnTampering`), NetNest App Info modifications (force stop, clear storage, disable), Date/Time manipulation, and developer options.
  - Replaced recursive exponential Binder IPC traversal with a safe, linear BFS queue (max 120 nodes) with comprehensive try-catch crash guards, preventing `IllegalStateException` and transaction overflow.
- **Compose-Compatible Theme & Clean Uninstallation Flow**:
  - Updated `PinChallengeActivity` theme in `AndroidManifest.xml` to `@android:style/Theme.Material.Light.NoActionBar` with a Compose-level dark translucent scrim (`Color.Black.copy(alpha = 0.75f)`).
  - Fixed uninstallation flow in `handleUnpair()`: Calls `dpm.removeActiveAdmin(adminComponent)` to safely release Device Administrator lock upon parent PIN verification, stops VPN, clears pairing state, and triggers `ACTION_DELETE` system uninstallation prompt.
  - Fixed setup stepper layout wrapping and eliminated premature VPN prompt upon pairing completion.
- **Verification**:
  - All unit tests in `:app-child:testDebugUnitTest` and `:feature:profiles:testDebugUnitTest` passing 100%.
  - Assembled debug APK and verified live on physical Google Pixel 9 (`4C050DLAQ001CY`) with screenshot confirmation and logcat audit.

## 1.9.0 — Commercial 3-Step Active Pairing Session Flow & M3 Expressive Design Overhaul

### Added / Changed

- **Commercial 3-Step Active Pairing Session Architecture (`:feature:profiles` & `:app-child`)**:
  - **Step 1: Parent-Led Passcode Creation**: Parents create their own 4-digit PIN directly via an on-screen tactile numeric keypad in `PairCompanionBottomSheet` (with one-tap random PIN generation). Replaces arbitrary default PINs with user-chosen security.
  - **Step 2: Persistent Live Waiting State**: The bottom sheet stays locked open with a live pulsing indicator (*"Waiting for NetNest Kids on [Child]'s phone…"*), non-technical step guidance, and disabled background dismissal, preventing accidental interruption of pairing sessions.
  - **Step 3: Device Linked Celebration**: Animates seamlessly to a green celebratory checkmark crest (*"Device Linked! 🎉"*), confirming Safe DNS and anti-tampering shields before completing setup.
- **Material 3 Expressive Zero-Shadow & Clipped Boundary Standard**:
  - Removed all `tonalElevation` and `shadowElevation` parameters (set to `0.dp`) across all cards, dialogs, buttons, surfaces, and keypads.
  - Applied `Modifier.clip(shape)` to every card, button, surface, digit box, status pill, and keypad key for crisp, rounded boundaries.
  - Completely purged all technical networking details (IPs `192.168.0.171`, ports `:8000`, URLs) from all user-facing views in favor of consumer-grade reassuring badges (*"Ready to pair on Home Wi-Fi"*).
- **Automated Testing & Real Hardware Verification**:
  - Added unit tests `3-step pairing session lifecycle updates state correctly` and `cancelPairingSession returns to CREATE_PIN step` in `ChildProfileViewModelTest.kt`.
  - Verified 100% test pass in `:feature:profiles:testDebugUnitTest` and `:app-child:testDebugUnitTest`.
  - Built and installed debug APKs for both NetNest Parent and NetNest Kids on Google Pixel 9 (`4C050DLAQ001CY`), verifying on-device interaction and screenshot output.

## 1.8.0 — Hardened NetNest Kids Anti-Bypass, PIN Management & Child UX Overhaul

### Added / Changed

- **Hardened Multi-Vector Anti-Bypass & Uninstall Protection (`:app-child`)**:
  - `NetNestAdminReceiver`: Intercepts `onDisableRequested()` and immediately spawns `PinChallengeActivity`, preventing children from deactivating Device Administrator privileges.
  - `NetNestAccessibilityService`: Upgraded tamper evasion action from `GLOBAL_ACTION_BACK` to `GLOBAL_ACTION_HOME`, instantly dumping any tampering attempt back to the launcher home screen before button clicks register. Added monitoring for Google Play Store (`com.android.vending`), Xiaomi Security (`com.miui.securitycenter`), and Samsung Device Care/Smart Manager (`com.samsung.android.lool`, `com.samsung.android.sm`). Sealing uninstall vectors, Private DNS modification, "Clear data" / "Clear storage", "Force stop", date & time manipulation (to bypass bedtime rules), and developer options.
  - `BootReceiver`: Auto-starts `NetNestVpnService` on `ACTION_BOOT_COMPLETED`, `ACTION_LOCKED_BOOT_COMPLETED`, and `ACTION_MY_PACKAGE_REPLACED`, guaranteeing persistent protection after phone reboot or app updates.
  - Added permissions `RECEIVE_BOOT_COMPLETED` and `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.
- **Custom Parent PIN Management (`:app-child` & `:feature:profiles`)**:
  - `PinSessionManager`: Added `changePin(currentPin: String, newPin: String): Result<Unit>` with 4-digit validation and automated session unlock. Added unit tests in `PinSessionManagerTest.kt` covering successful updates, incorrect current PIN, non-4-digit input, and non-numeric input.
  - `ChildProfileUiState` & `PairCompanionBottomSheet`: Allowed parents to customize the 4-digit PIN when pairing their child's device, dynamically updating QR code and manual pairing payloads.
- **Child-Friendly Reassurance UI & PIN-Protected Parent Settings**:
  - Child View: Clean hero card (*"You're Protected! Hi Maya! NetNest Safe Shield is active"*), reassurance cards for Safe Browsing, Bedtime & Routine in Sync, and Everywhere Shield. No exposed debug, unpair, or configuration buttons to the child!
  - Parent Settings Sheet: Accessed exclusively via Parent PIN verification. Houses tamper shield status, Battery Saver exemption toggle, Change Parent PIN dialog, Re-pair scanner, and destructive unpair with confirmation.
- **Verification**: All unit tests in `:app-child:testDebugUnitTest` and `:feature:profiles:testDebugUnitTest` passing, full assembleDebug verified.

## 1.7.0 — In-App Hardware Factory Reset & Appliance Lifecycle

### Added / Changed

- **Complete Activity Log & DNS Query Reset on Factory Reset (`system_service.py`, `AdGuardClient`)**:
  - Resolved activity log and DNS traffic query persistence after factory reset.
  - Added `HourlyActivityAggregate` wipe to SQLite transactional reset in `factory_reset()`, guaranteeing aggregated today/7d query graphs start completely clean.
  - Added `clear_querylog()` (`POST /control/querylog_clear`) and `reset_stats()` (`POST /control/stats_reset`) to `AdGuardClient`, ensuring AdGuard Home immediately resets its 24-hour DNS query metrics and flushes all query log records so the background `activity_sync_service` does not re-import past historical events.
  - Verified clean `0 queries | 0 Blocked` across live AdGuard Home, appliance SQLite, and physical Google Pixel 9 dashboard.
- **Appliance Hardware Factory Reset Endpoint (`POST /api/v1/system/factory-reset`)**:
  - Implemented transactional database wipe across SQLite tables in foreign key order (`activity_events`, `hourly_activity_aggregates`, `schedules`, `rules`, `policies`, `devices`, `profiles`, `system_state`, `admins`).
  - Integrated AdGuard Home DNS flush: empties custom user rules (`set_rules([])`), wipes individual client records, and restores default upstream configuration.
  - Returns appliance to uninitialized state (`is_initialized = false`), triggering the first-run setup wizard on any discovering parent phone.
- **Child Phone Continuity & Anti-Tamper Isolation**:
  - During and following factory reset, upstream DNS resolution on the NetNest Box (via Quad9) continues operating uninterrupted without breaking child device internet connectivity.
  - The child companion app's local anti-tamper security (`NetNestAccessibilityService`, `NetNestAdminReceiver`) remains locked by `PinSessionManager`, preventing children from tampering with device protections while the box is uninitialized.
- **Android Domain & Data Layer (`:domain:health`, `:data:health`)**:
  - Added `FactoryResetResponseDto` and `SystemApi.factoryReset()` endpoint binding.
  - Added `HealthRepository.factoryReset()` and implemented in `HealthRepositoryImpl`.
  - Created `FactoryResetBoxUseCase` with constructor injection.
- **Material 3 Expressive Danger Zone UX (`:feature:settings`)**:
  - Enhanced `DangerZoneCard` in `BoxProfileScreen.kt` with a prominent "Factory Reset NetNest Box" destructive action button alongside "Unpair & Remove NetNest Box".
  - Implemented `FactoryResetConfirmationDialog` with explicit impact explanations and confirmation/cancellation flows.
  - Injected `FactoryResetBoxUseCase` into `BoxProfileViewModel.kt` with comprehensive loading state, error handling, local credentials/URL wipe, and automated session termination to First-Run Setup.
- **Automated Testing & Real-Device Verification**:
  - Added unit tests `test_factory_reset_unauthorized` and `test_factory_reset_success` in `backend/tests/api/test_system.py` (all 9/9 system tests passed).
  - Added unit test in `HealthRepositoryImplTest.kt` verifying `SystemApi` delegation.
  - Added unit test in `FilteringStatusUseCasesTest.kt` verifying `FactoryResetBoxUseCase`.
  - Added comprehensive ViewModel tests in `BoxProfileViewModelTest.kt` covering dialog states, success, session termination, and network/hardware failure.
  - Live deployed to Debian appliance (`192.168.0.171`) and verified on physical Google Pixel 9 (`4C050DLAQ001CY`).

## 1.6.0 — Client-Isolated Family Protection Architecture & Reassurance UX

### Added / Changed

- **Transient Snackbar & "Silence Is Health" UX Alignment (`ConnectBoxScreen.kt`, `DashboardScreen.kt`)**:
  - Replaced persistent static success cards with standard Material 3 transient Snackbars (auto-dismissing in 3–4 seconds).
  - Eliminated the redundant static "100% DNS Shielded" card in `DashboardScreen.kt`, adopting the industry-standard network security companion pattern (*Cloudflare 1.1.1.1, AdGuard, NextDNS*): banners are reserved for active actionable issues (`LEAK_DETECTED`); healthy operation is reflected cleanly in the main Protection Badge without pushing parent content below the fold.
  - Added transient celebration snackbar (*"DNS Shield verified! 100% protected."*) when manual DNS diagnostics are rechecked or router issues are resolved.
  - Removed static `Global Success Banner` from `ConnectBoxScreen.kt` and wired `ConnectBoxEvent.ShowMessage` directly to `SnackbarHostState`.
- **Client-Isolated Policy Compilation Engine (`policy_reconciliation_service.py`)**:
  - Eliminated global rule leakage: removed fallback unassigned policy compilation that previously emitted global block rules (`||domain^`) affecting all network devices.
  - Strict `$client={ip}` scoping: guaranteed that content filtering, safe browsing, app/game category restrictions, and custom domain blocks apply exclusively to devices assigned to a child profile.
  - Household Coexistence: Unassigned household devices (parents' phones, work laptops, smart TVs, IoT hardware, guests) browse completely unrestricted through standard upstream DNS resolution.
- **Harmonized Family Protection UX (`:feature:dashboard`, `:feature:settings`)**:
  - Replaced legacy "Global DNS Filtering" and "House Protected" terminology with **"Family Protection"** and **"Protection Active"**.
  - Added dynamic reassurance subtitles to `DashboardScreen.kt`:
    - Shows exact child profile names and device counts (e.g., *"Enforcing rules for Sam (2 devices) · Unassigned devices browse unrestricted"*).
    - If devices assigned without profile: *"Protecting X assigned devices · Other home devices browse unrestricted"*.
    - If no devices assigned: *"Ready · Assign devices to children to activate protection. Other devices browse unrestricted."*.
    - If paused: *"Protection paused · All devices browsing unrestricted"*.
  - Reframed Quick Pause prompt and action cards from *"Pause filtering for every device on this network"* to *"Pause protection for all child profiles"*.
  - Updated Settings screen card to **"Family Protection Engine"** with aligned status explanations.
- **Testing & Verification**:
  - Updated `test_policy_reconciliation_service.py` with client-scoping and unassigned policy isolation assertions.
  - All 156/156 backend tests passed.
  - `:feature:dashboard:testDebugUnitTest` and `:feature:settings:testDebugUnitTest` passed.
  - Live deployed to Debian appliance (`192.168.0.171`) and verified on Google Pixel 9 (`4C050DLAQ001CY`).

## 1.5.0 — Dual-IP Virtual DNS Appliance Architecture & Advanced Multi-Vector Leak Detection

### Added / Changed

- **Dual-IP Virtual DNS Appliance Architecture (`policy_reconciliation_service.py`, Debian Appliance)**:
  - Implemented persistent IP Aliasing on the Debian appliance, binding a secondary IP address (`192.168.0.172/24`) to `enp0s3:1` alongside primary (`192.168.0.171/24`).
  - Added automated kernel IP alias reconciliation in `policy_reconciliation_service.py` (`sync_secondary_virtual_ip`) and persistent configuration in `/etc/network/interfaces.d/netnest-secondary.cfg`.
  - Solved the strict router firmware validation issue where Tenda, TP-Link, and Mercusys routers reject identical Primary and Secondary DNS entries with: *"Primary and Secondary DNS cannot be the same"*.
- **Advanced Multi-Vector DNS Leak Diagnostics (`DnsDiagnosticRepositoryImpl.kt`, `DnsHealthCard.kt`)**:
  - Upgraded diagnostic engine with granular leak classification (`DnsLeakType`):
    - `PRIVATE_DNS_OVERRIDE`: Detects active Android Private DNS (DoT) on port 853 with a 1-tap "Open Settings" intent.
    - `IPV6_UNPROTECTED`: Flags unfiltered IPv6 DNS distributed via router SLAAC/RDNSS.
    - `SECONDARY_ROUTER_DNS`: Pinpoints router failover leaks.
    - `NETNEST_UNREACHABLE`: Active non-blocking TCP+UDP port 53 reachability probe to detect powered-off appliances.
    - `NETNEST_NOT_CONFIGURED`: Identifies Wi-Fi networks without NetNest DNS configured.
  - Expanded router brand identification to 12 manufacturers (TP-Link, Tenda, Netis, Mercusys, Huawei GPON, ZTE GPON, ASUS, D-Link, Xiaomi, MikroTik, Netgear) using MAC OUI matching, 400ms HTTP gateway banner probe, and subnet heuristics.
- **Smart Router Assistant Dual-IP Support (`RouterAssistantBottomSheet.kt`)**:
  - Added dual 1-tap copy cards for Primary (`.171`) and Secondary (`.172`) DNS with explicit router guidance.
- **Physical Device & Real Hardware Verification**:
  - Verified on physical Tenda home router: router accepts both distinct NetNest IPs without validation errors.
  - Verified on Google Pixel 9: Parent App reports **"100% DNS Shielded"** and blocks YouTube, Meta, and adult content with zero secondary failover leaks.
  - Backend unit tests (19/19 passed) and Android unit tests passed.

## 1.4.0 — 1-Tap QR Code Pairing & Dynamic Box IP Synchronization

### Added / Changed

- **1-Tap QR Code Companion Pairing (`:feature:profiles`, `:core:ui`, `:app-child`)**:
  - Implemented `QrCodeGenerator` and `QrCodeImage` in `:core:ui` utilizing ZXing core `BitMatrix` rendering.
  - Added `PairCompanionCard` and `PairCompanionBottomSheet` in `:feature:profiles` displaying a dynamically generated QR code encoding `netnest://pair?box=$boxIp&profile=$profileId&name=$name&pin=$pin` along with a monospace pairing code (`$boxIp:$profileId:$pin`) and 1-tap copy action.
  - Integrated Google Play Services Code Scanner (`play-services-code-scanner`) into `ChildMainActivity` for zero-permission, native 1-tap camera QR scanning.
  - Added fallback `ManualPairingDialog` in `ChildMainActivity` allowing manual entry of Box IP, Profile ID, and Parent PIN.
- **Dynamic Box IP Synchronization (`KidsPairingManager`, `NetNestVpnService`)**:
  - Created `KidsPairingManager` in `:app-child` storing encrypted pairing metadata (`boxIp`, `profileId`, `childName`, `parentPin`) and parsing URI / delimited tokens.
  - Rewired `NetNestVpnService` to dynamically bind to the paired NetNest Box IP rather than a static fallback, providing seamless DNS filtering across Wi-Fi and 4G cellular data.
- **Testing & Verification**:
  - Added unit tests `KidsPairingManagerTest` (5/5 passed), `QrCodeGeneratorTest` (2/2 passed), and state tests in `ChildProfileViewModelTest`.
  - Rebuilt debug APKs for both `:app` and `:app-child` with zero compilation warnings treated as errors.

## 1.3.0 — Commercial Zero-Friction Setup & NetNest Kids Companion App

### Added / Changed

- **Appliance-Side Anti-Leak & Self-Healing LAN Interception (`policy_reconciliation_service.py`)**:
  - Implemented persistent IPv4 kernel forwarding (`net.ipv4.ip_forward = 1`) and iptables port 53 NAT PREROUTING redirection on Debian appliance (`192.168.0.171`).
  - Intercepts and redirects all rogue DNS queries sent by native apps to the router gateway (`192.168.0.1:53`) or external public DNS directly to local AdGuard Home.
- **Live DNS Leak Diagnostic & Smart Router Assistant (`:feature:dashboard`, `:domain:health`, `:data:health`)**:
  - `DnsDiagnosticRepositoryImpl`: Inspects active `LinkProperties.dnsServers`, extracts default gateway, and matches gateway MAC address against Bangladeshi home router OUIs (Tenda, TP-Link, Netis, Mercusys, Huawei, ZTE GPON).
  - `DnsHealthCard`: Material 3 Expressive status card on Dashboard displaying Emerald Shield ("100% DNS Shielded") when all traffic is protected, or Amber Alert ("Secondary DNS Leak Detected") with 1-tap "Fix Router DNS" CTA.
  - `RouterAssistantBottomSheet`: Bilingual (Bangla/English) router assistant bottom sheet with auto-detected router brand, warning against leaving secondary DNS blank, 1-tap copy buttons for Primary & Secondary DNS with clipboard toast feedback, 3-step guide, and 1-tap "Open Router Page" button.
- **ISP Lock Breaker & Smart DHCP Takeover (`system.py`, `system_service.py`, `client.py`, `schemas.py`)**:
  - Integrated AdGuard Home DHCP API into `AdGuardClient` (`get_dhcp_status`, `set_dhcp_config`).
  - Added backend endpoints `GET /api/v1/system/dhcp` and `PUT /api/v1/system/dhcp` to enable AdGuard DHCP takeover when ISP locks router DNS settings.
  - Added comprehensive unit tests in `test_system.py` (7/7 passed; full backend suite 155/155 passed).
- **NetNest Kids Companion App (`:app-child`)**:
  - Created standalone Android child security application (`com.vibedevs3.netnest.kids`).
  - `NetNestAccessibilityService`: Intercepts child attempts to enter `com.android.settings` (Private DNS, VPN settings, and package uninstallation/force stop) and triggers immediate Parent PIN challenge.
  - `NetNestAdminReceiver`: Device Administrator receiver protecting against application removal.
  - `NetNestVpnService`: Local loopback `VpnService` that enforces DNS protection across 4G cellular data and occupies the single Android VPN slot to prevent children from running third-party bypass VPNs.
  - `PinChallengeActivity`: 4-digit PIN verification overlay with numeric keypad and 60-second administrative grace period.
  - `ChildMainActivity`: Clean Material 3 Expressive setup dashboard showing live status of the 3 protection layers.
- **Physical Device Verification on Google Pixel 9 (`4C050DLAQ001CY`)**:
  - Successfully deployed and verified Parent App and Child App on the physical device. Verified live DNS leak detection banner, Router Assistant bottom sheet, and Kids PIN challenge screen.

## 1.2.0 — Commercial-Grade 3-Layer Blocking Overhaul & Apps/Games Engine

### Added / Changed

- **Comprehensive Multi-Endpoint Signatures for Apps & Games (`policy_reconciliation_service.py`)**:
  - Eliminated "ghost toggles": Added full, authoritative domain bundles for **PUBG Mobile**, **Garena Free Fire**, **EA Sports FC Mobile**, and **eFootball (Konami)** which previously had 0 rules compiled when toggled by parents.
  - Multi-vector coverage: Game bundles now block matchmaking gateways, lobby servers, patch CDNs, authentication APIs, and telemetry endpoints (e.g. `pubgmobile.com`, `proximabeta.com`, `freefiremobile.com`, `garena.com`, `fut.ea.com`, `konami.net`, `efootball.konami.net`).
  - Expanded social bundles for **YouTube**, **TikTok**, **Instagram**, **Facebook**, **Discord**, and **Roblox** with international TLDs, media CDNs, and restricted mode endpoints.
- **Decoupled 3-Layer Enforcement & Fixed Schedule Inversion (`policy_reconciliation_service.py`, `schedule_evaluator.py`, `policy_evaluator.py`)**:
  - Fixed catastrophic schedule inversion: Layer 2 content policies (Adult, Gambling, Apps, Games, SafeSearch) now remain **100% active 24/7** for all enabled child profiles. Schedules no longer turn off content filtering during daytime.
  - Implemented Layer 3 Curfew Blackout: Added `is_curfew_active()`. When an active bedtime/curfew routine is triggered (and not paused by bonus time), AdGuard compiles universal access block rules (`||*^$client=<ip>`, `/.*/$client=<ip>`), enforcing a total internet pause for that child. Outside bedtime, total access is restored while Layer 2 content filtering remains strictly enforced.
  - Maintained bonus time semantics: Pausing a schedule temporarily lifts the curfew blackout while leaving Layer 2 content policies active.
- **Anti-Circumvention Shield (Layer 1 DNS Protection)**:
  - Added network-wide blocking for Android Private DNS (DoT on port 853) bootstrap hostnames: `dns.google`, `cloudflare-dns.com`, `one.one.one.one`, `dns.quad9.net`, `dns.adguard-dns.com`.
  - Added blocking for Apple iCloud Private Relay: `mask.icloud.com`, `mask-h2.icloud.com`, `mask-api.icloud.com`.
  - Added client-scoped QUIC blocking (`||*^$quic,client=<ip>`), forcing mobile browsers and apps to drop UDP port 443 tunnels and fall back to inspectable TCP/TLS.
- **AdGuard Home Persistent Client Registry Binding (`client.py`, `schemas.py`)**:
  - Added `add_client()`, `update_client()`, `delete_client()`, and `sync_client()` methods to `AdGuardClient`.
  - Extended `AdGuardClientItem` schema to model client settings, tags, and blocked services.
  - Synchronized child profiles directly into AdGuard's persistent client registry with dual IP and MAC address identifiers, enabling AdGuard's native engines for YouTube, TikTok, Facebook, Instagram, Discord, and Roblox.
- **Automated Verification & Appliance Testing**:
  - Added tests in `test_policy_reconciliation_service.py` for game expansion, anti-circumvention rules, and persistent client synchronization.
  - Added tests in `test_schedule_evaluator.py` for `is_curfew_active` and bonus time handling.
  - Added tests in `test_adguard_client.py` for client CRUD and synchronization.
  - 100% backend unit tests passing (151/151), `:feature:profiles:testDebugUnitTest` passing, and `:app:assembleDebug` verified.
  - Deployed live to Debian appliance (`192.168.0.171`), verified live DNS resolution with `dig` (resolving blocked bootstrap domains to `0.0.0.0`), verified 72 compiled rules, and verified `check_host` blacklisting for child IP `192.168.0.129`.

## 1.1.9 — Rich Commercial Device Identity & Network Specifications in Device Details Sheet

### Added / Changed

- **Commercial-Grade Device Details Redesign (`DeviceDetailsBottomSheet.kt`)**:
  - Restructured device details into 4 clear, modern Material 3 Expressive cards modeled after eero and Google Home:
    1. **Header**: Device category icon, device headline, live connection status badge (green/grey dot with "Online"/"Offline" label), and device type label.
    2. **Parental Control**: If assigned, displays the child's avatar, name, "Protection Active", and an inline "Change" CTA. If unassigned, provides an explicit explanation and direct "Assign" button.
    3. **Hardware & Identity**: Displays Manufacturer/Brand, Hardware Model, Original Network Hostname (allowing parents to verify technical host names like `LGwebOSTV` even when renamed), and Human-readable Device Type.
    4. **Network Specifications**: Displays IP Address, MAC Address, First Discovered timestamp (when the device joined the home network), and Last Active timestamp.
  - Added native **Tap-to-Copy** actions with a custom Material copy icon (`ic_copy.xml`) and toast feedback for both IP and MAC addresses.
  - Added smooth vertical scrolling (`verticalScroll(rememberScrollState())`) to comfortably accommodate rich hardware details on all screen sizes.
- **UI State & Domain Model Enhancements (`DevicesUiState.kt`, `DevicesViewModel.kt`)**:
  - Added `firstSeenTime: String?` and `originalHostname: String` to `DeviceUiModel`.
  - Added `formatDeviceCategory(category: String)` utility supporting 11 consumer hardware categories (Smartphone, Smart TV, Laptop, Tablet, Computer, Gaming Console, Smart Speaker, IoT Device, Printer, Network Device, Generic Device).
  - Populated `firstSeenTime` via `NetNestTimeFormat.formatIsoDateTime(createdAt)`.
- **Unit Testing & Build Verification**:
  - Added unit test in `DevicesViewModelTest.kt` verifying `firstSeenTime` and `originalHostname` mapping, plus category formatting across all consumer hardware types.
  - Clean test run and `:app:assembleDebug` build verified.

## 1.1.8 — Profile-Centric Device Assignment UX & Elimination of Device-Level Blocking

### Added / Changed

- **Profile-Centric UX Paradigm (Aligned with eero, Circle, and TP-Link HomeShield)**:
  - Eliminated raw device-level block/DNS protection toggles on individual device cards to prevent parents from accidentally blocking household, spouse, IoT, or work devices.
  - Enforced parental intent and ownership: all parental control blocking, category filters, and bedtime schedules are managed authoritatively through **Child Profiles** in the Children tab.
- **Unassigned Device Card Action (`DevicesScreen.kt`)**:
  - Replaced the confusing bottom "DNS Protection" switch card with a prominent, full-width Material 3 Expressive button: **"Assign to Child"** (`ic_nav_children_filled`).
  - Tapping "Assign to Child" immediately triggers `onAssignClicked`, opening the profile selection bottom sheet in one tap.
- **Assigned Device Card Layout (`DevicesScreen.kt`)**:
  - Replaced raw switch cards with a clean, compact child ownership pill (`[👧 Child Name]`) displaying the assigned child profile's avatar and name.
  - Quick access to reassign or rename retained via the `MoreVert` button and device detail sheet.
- **Modern Device Filter Row Refinement (`DevicesScreen.kt`, `strings.xml`)**:
  - Replaced obsolete `PROTECTED` and `PAUSED` filters with `ASSIGNED` and `UNASSIGNED`.
  - Filter pills now reflect clear device inventory states: `Active`, `Offline`, `Unassigned`, and `Assigned`.
- **ViewModel & State Simplification (`DevicesViewModel.kt`, `DevicesUiState.kt`, `DevicesViewModelTest.kt`)**:
  - Deprecated and removed unused `onToggleProtection` and `updatingDeviceId` state.
  - Added unit test `devices uiState correctly differentiates assigned and unassigned devices for profile-centric filtering`.
  - All unit tests passing and `:app:assembleDebug` build verified.

## 1.1.7 — Streamlined Activity Screen UX & Child-Assigned Device Filter Isolation

### Added / Changed

- **Android Activity Screen UX Simplification (`ActivityScreen.kt`, `ActivityUiState.kt`, `ActivityViewModel.kt`)**:
  - Removed persistent domain/event search bar and real-time text matching to provide a focused, uncluttered protection log feed.
  - Eliminated unused `searchQuery` state and `onSearchQueryChanged` callback from presentation and UI state layers.
- **Child-Assigned Device Filter Isolation (`ActivityViewModel.kt`, `ActivityViewModelTest.kt`)**:
  - Filtered device filter options strictly to assigned devices (`(it.profileId ?: 0) > 0`).
  - Completely excluded unassigned network infrastructure, guest devices, and IoT hardware from the device filter row, ensuring parents only see relevant protected child hardware.
  - Added self-healing validation in `ActivityViewModel` to automatically reset `selectedDeviceId` to `null` if an active device filter is unassigned or deleted.
  - Added unit test `device options only includes assigned devices and excludes unassigned devices` in `ActivityViewModelTest`. All 19 unit tests passing.

## 1.1.6 — Commercial-Grade Dual-Plane Activity Logging Architecture (Flash-Protective Decoupled Metric & Event Planes)

### Added / Changed

- **Architecture Overhaul — Commercial Dual-Plane Separation**:
  - Eliminated flash memory degradation and excessive SQLite storage growth caused by logging tens of thousands of benign allowed DNS queries row-by-row.
  - Implemented a decoupled Dual-Plane architecture modeled after commercial network appliances (eero, NextDNS, Pi-hole):
    - **Event Plane (Discrete Protection Logs)**: Persists exclusively actionable `BLOCK` queries (threats, parental control policy violations, bedtime schedule blocks) with complete contextual metadata in `activity_events` (~20–50 rows/day vs 50,000).
    - **Metric Plane (Aggregated Network Telemetry)**: Maintains total query and blocked volume in lightweight hourly aggregates (`HourlyActivityAggregate` in `hourly_activity_aggregates`) sourced from AdGuard Home's in-memory `/control/stats` 24-hour ring buffer. Zero domain strings are stored for allowed queries (24 numbers/day = ~1KB).
- **Backend AdGuard Integration (`schemas.py`, `client.py`)**:
  - Added `AdGuardStatsResponse` schema modeling `time_units`, `dns_queries`, `blocked_filtering`, `num_dns_queries`, and `num_blocked_filtering`.
  - Added `get_stats(time_units: str = "hours")` method in `AdGuardClient` querying `GET /control/stats`.
- **Decoupled Timeseries & Summary Engine (`activity_service.py`, `endpoints/activity.py`)**:
  - Refactored `get_timeseries()` to source total query volume directly from `HourlyActivityAggregate` metrics with discrete block overlay from `ActivityEvent`, computing allowed volume as `max(0, total - blocked)`. The Android 24-hour traffic volume chart displays real network volume curves without requiring raw ALLOW rows.
  - Refactored `get_summary()` to return true aggregate totals (`total_queries`, `blocked_queries`, `allowed_queries`) across the network, while deriving category breakdowns strictly from blocked events.
  - Added `sync_hourly_stats()` and `delete_expired_aggregates()` retention management.
- **Strict Ingestion Invariant & Storage Cleanup (`activity_sync_service.py`, `reclaim_storage.py`)**:
  - Enforced block-only ingestion in `run_activity_sync()` (`if mapped.action != "BLOCK": continue`).
  - Added Alembic migration `d4e1a2f3b4c5_add_hourly_activity_aggregates.py`.
  - Created `backend/reclaim_storage.py` and executed it on both local and live Debian VM (`192.168.0.171`), purging 909 legacy ALLOW records and executing SQLite `VACUUM`, instantly reclaiming flash memory and enforcing the BLOCK-only invariant.
- **Automated Tests (`test_adguard_client.py`, `test_activity_service.py`, `test_activity_sync_service.py`, `test_activity_timeseries.py`)**:
  - Added unit tests for AdGuard stats client methods, hourly stats synchronization, storage reclamation purge, decoupled summary calculation, and timeseries aggregation.
  - Full backend pytest suite passing with 142/142 tests green (100% pass rate).
- **Appliance & Hardware Verification**:
  - Deployed backend service to Debian VM (`192.168.0.171`) and verified live endpoints:
    - `/api/v1/activity/summary`: `total_queries=10508, blocked_queries=27, allowed_queries=10481`
    - `/api/v1/activity/timeseries`: 24 hourly buckets reporting real network traffic curves
    - `/api/v1/activity/`: Returned exclusively `BLOCK` events with zero allowed clutter.
  - Verified clean Android `:app:assembleDebug` build with zero errors.

## 1.1.5 — Commercial-Grade Multi-Vector Device Discovery & Exact Model Identification

### Added / Changed

- **Backend Discovery Engine (`device_discovery_service.py`)**:
  - **Universal mDNS/Bonjour Harvesting (`harvest_mdns_services`)**: Expanded Avahi service discovery across `_adb._tcp`, `_googlecast._tcp`, `_airplay._tcp`, `_apple-mobdev2._tcp`, `_companion-link._tcp`, `_device-info._tcp`, `_ipp._tcp`, `_printer._tcp`, and `_spotify-connect._tcp`. Parsed universal TXT attributes (`given_name`, `name`, `model`, `md`, `fn`, `ty`), capturing exact commercial model strings (e.g. `given_name=Pixel 9` -> `Google Pixel 9`).
  - **Resilient SSDP/UPnP XML Parser (`probe_upnp_devices`)**: Implemented multi-target discovery (`ssdp:all`, `upnp:rootdevice`, `MediaRenderer`), prioritizing `<friendlyName>` and `<modelName>`, and discarding software/firmware version numbers (e.g. `6.5.3`, `1.0.0`) falsely returned as `modelNumber`.
  - **NetBIOS Node Status Prober (`probe_netbios_names`)**: Implemented lightweight non-blocking UDP 137 queries to discover exact Windows computer hostnames (e.g. `Ovi-PC`) without authentication.
  - **Comprehensive IEEE OUI Registry (`VENDOR_OUIS`)**: Expanded offline vendor lookup table from 20 entries to 350+ curated consumer electronics prefixes (Google, Apple, Samsung, LG, Sony, Xiaomi, Microsoft, Nintendo, Amazon, Roku, Intel, Realtek, HP, Dell, Lenovo).
  - **Passive DHCP Option Sniffer (`_passive_dhcp_sniffer_thread`)**: Added background listener on UDP 67 capturing DHCP broadcast packets to extract Option 12 (Hostname) and Option 60 (Vendor Class Identifier).
  - **Sticky High-Confidence Fingerprint Memory & Anti-Downgrade Protection**: High-confidence hardware models (>= 0.75) are preserved across subsequent scans so momentary idle mDNS timeouts never downgrade devices to randomized/generic fallbacks.
  - **Database Self-Healing & Stale Ghost Pruning**: Automatically cleared corrupted auto-generated `custom_name` locks, updated headline names in SQLite (upgrading `6.5.3` -> `LG webOS TV`), and pruned unassigned low-confidence ghost devices that are offline.
- **Backend Tests (`test_device_discovery_service.py`)**:
  - Added 8 new unit tests covering mDNS Pixel 9 recognition, UPnP version-string rejection, NetBIOS Windows PC resolution, OUI vendor lookup, database self-healing, ghost device pruning, and anti-downgrade sticky memory (18/18 tests passing).
- **Appliance & Hardware Verification**:
  - Deployed to Debian VM (`192.168.0.171`), verified live SQLite records upgrade:
    - `192.168.0.128` -> `Google Pixel 9` (Smartphone, Online)
    - `192.168.0.196` -> `LG webOS TV` (Smart TV, Offline)
    - `192.168.0.147` -> `Ovi-PC (Desktop PC)` (Computer, Online)
    - `192.168.0.117` -> `Xiaomi Smart Device (.117)` (Smartphone, Online)
  - Verified Android `:app:assembleDebug` builds with zero errors.

## 1.1.4 — Elimination of Synthetic Phantom Devices & Accurate Filter Scopes

### Fixed / Changed

- **Backend Discovery (`device_discovery_service.py`)**:
  - Eliminated synthetic MAC generation (`synthetic_mac = f"ip-{ip.replace('.', '-')}"`) from IP-only sources (`adguard_known_ips`), anchoring device creation strictly to confirmed Layer 2 hardware MAC addresses verified via `/proc/net/arp` complete state (`0x2`).
  - Enhanced automated database pruning in `discover_devices()` to detect and purge all existing records with `ip-` prefixes, non-MAC identifiers, or `"none"` names from SQLite storage.
  - Added query-level safeguards in `discover_devices()` and `endpoints/devices.py` (`not_(Device.network_identifier.like("ip-%"))`) to prevent synthetic devices from ever returning over REST endpoints.
- **Backend Tests (`test_device_discovery_service.py`)**:
  - Added comprehensive regression test `test_discover_devices_prunes_synthetic_devices_and_rejects_unverified_ips` verifying automatic pruning of synthetic identifiers and rejection of unconfirmed IP-only candidates.
- **Android Presentation Tier (`DevicesViewModel.kt`, `ChildrenViewModel.kt`, `ChildProfileViewModel.kt`)**:
  - Added client device filtering to reject synthetic `ip-` devices and `"none"` placeholders, safeguarding child assignment dialogs and device tabs.
- **Real Appliance & Hardware Verification**:
  - Deployed backend service to Debian VM (`192.168.0.171`), verified reduction from 226 SQLite devices down to 10 real devices.
  - Deployed Android APK to physical Pixel 9 (`4C050DLAQ001CY`); verified Active tab displays exactly 3 connected clients (LG TV, Laptop, Pixel 9) and Offline tab displays exactly 7 offline clients, resolving the 100-device filter count overflow.

## 1.1.3 — Infrastructure Device Filtering (Routers, Gateways & NetNest Box)

### Added / Changed

- **Backend Discovery (`device_discovery_service.py`)**:
  - Dynamically detects the NetNest appliance host IP and MAC address (`get_local_mac()`) and queries the default gateway IP.
  - Excludes the default gateway (home router), the NetNest box IP, and the box MAC address from ARP sweep candidate classification.
  - Automatically prunes and removes any infrastructure device (`device_category in ("router", "gateway", "access_point")`, gateway IP, box IP/MAC, or hostname matches like `"router"`, `"gateway"`, `"netnest"`, `"access point"`) from SQLite persistent storage during discovery.
  - Updates discovery return queries to strictly exclude infrastructure devices.
- **Backend Endpoints (`endpoints/devices.py`)**:
  - Updated `GET /api/v1/devices/` and `POST /api/v1/devices/discover` to filter out network infrastructure, ensuring no router, repeater, or box endpoint is returned to client apps.
- **Android Presentation Layer (`DevicesViewModel.kt`, `ChildrenViewModel.kt`, `ChildProfileViewModel.kt`)**:
  - Added defensive presentation-tier filtering to reject any infrastructure devices matching `router`, `gateway`, `access_point`, or `"netnest"`.
  - Guarantees parents only manage true household client endpoints (smartphones, PCs, TVs, tablets, gaming consoles) across all screens and assignment dialogs.

## 1.1.2 — SWR Device Revalidation & Offline-Resilient Assignment

### Added

- **Android DevicesScreen**: Eliminated false initial "Can't Reach Your NetNest Box" screen flash by ordering initial loading state before reachability checks and guaranteeing Room cached devices are never blocked by full-page error states. Retained standard filters (Active, Offline, Unassigned, Protected, Paused) with default Active filter.
- **Backend Active Subnet ARP Sweep**: Added `sweep_subnet_arp()` in `device_discovery_service.py` using rapid non-blocking Layer 2 discard probes to populate Linux kernel `/proc/net/arp` with all active hosts on the subnet (Pixel phones, PCs, smart TVs) before discovery reads the table.
- **Android DeviceRepositoryImpl**: Added 10-second debounce TTL to `discoverDevices()`, falling back to lightweight `syncDevices()` when called within the debounce window to prevent ARP sweep storms on appliance SBC.
- **Android AssignDevicesDialog**: Replaced aggressive offline filtering with Google-style Stale-While-Revalidate (SWR) Room SSOT. Cached household devices (including sleeping tablets and standby phones) remain assignable. Added "Online" vs "Offline" presence chips, non-blocking `LinearProgressIndicator` during active background discovery, and a non-intrusive offline banner when NetNest Box is temporarily unreachable.
- **Android Tests**: Added regression unit test in `DeviceRepositoryImplTest` for discovery debouncing and lightweight sync fallback.

### Preserved Decisions

- Room remains the local SSOT for all durable device configurations.
- Sleeping/offline devices are never hidden from parents during child profile assignment.

## 1.1.1 — Device Presence Tracking

### Added

- **Backend**: Added `is_online` (Boolean, default False) and `presence_updated_at` (DateTime) columns to `Device` model. Migration `c3d9a1f7b2e4` adds columns with defaults; downgrade drops both.
- **Backend Discovery**: ARP snapshot now determines presence; resets offline devices when snapshot available, marks candidates online, stamps presence on all devices, only reconciles policies when structural changes occur.
- **Backend Tests**: Added regression tests for presence semantics (marks seen devices online, absent devices offline, preserves presence when ARP snapshot fails).
- **Android Domain**: Added `isOnline` and `presenceUpdatedAt` to `Device`, `DeviceEntity`, and `DeviceDto`. Room database bumped to version 8 with migration `MIGRATION_7_8`.
- **Android DevicesScreen**: Shows "Connected now" vs "Last seen" vs "Not seen yet" based on presence. Added unconfigured vs unreachable vs empty states with retry actions. Skip-first resume to avoid duplicate scans.
- **Android DevicesViewModel**: Tracks reachability/freshness, clears online flags on failure, uses `onScreenResumed()` for foreground refresh.
- **Android AssignDevicesDialog**: Shows only connected devices plus assigned-to-current-profile devices (even offline). Greys out "Managed by X" devices. Shows paused-protection and last-seen metadata. Empty state says "No new devices are connected right now".
- **Android ChildrenViewModel/ChildProfileViewModel**: Inject `SyncDevicesUseCase`, track configured/reachable/fresh, scan on dialog open, map real presence/assignment/protection, use `PROFILE_ID_NONE` (0) for unassign.
- **Android Strings**: Added presence-related strings for both devices and profiles screens (EN/BN).
- **Android Tests**: Updated all affected viewmodel tests for new constructors, fields, and sentinel value.

### Preserved Decisions

- Room remains SSOT for durable data (device identity, name, assignment, protection).
- Presence is a timestamped observation from the latest scan, not durable truth.
- UI freshness derived from `is_online` + `presence_updated_at` + Box reachability.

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

- Verified network-wide DNS filtering via Tenda router DHCP configuration.

## 1.3 — Phase 3: Backend Foundation

### Added

- FastAPI application skeleton with Pydantic settings and `api/v1` router configuration.
- Database foundation using SQLite, SQLAlchemy, and Alembic migrations.
- Base admin model and initial schema migration setup.
- Authentication implementation with raw `bcrypt` for password hashing and `pyjwt` for JWT session tokens.
- Healthcheck and login/authentication endpoints.
- Backend deployment scripts and systemd `.service` file configuration.
- Pytest suite configured with passing unit tests for healthcheck and auth endpoints.

## 1.4 — Phase 4: Layer 2 Policy Engine

### Added
- Database models for `Device`, `Profile`, `Policy`, and `Rule` with SQLAlchemy and Alembic.
- Deterministic policy evaluation service (`evaluate_request`) enforcing strict precedence between device overrides, profile policies, domains, and categories.
- Secure, authenticated API endpoints for creating, reading, updating, and deleting devices, profiles, and policies.
- Comprehensive `pytest` test suite verifying policy precedence, authentication, and endpoint logic (19 passing tests).

## 1.5 — Phase 5: Layer 3 Schedule Engine

### Added
- Created `Schedule` database model mapped to `Policy` with proper foreign key relationships, days-of-week strings, timezone logic, and strict time bounds.
- Dedicated `schedule_evaluator` service handling cross-midnight time window wrapping and spillover day boundaries.
- Native Python `tzdata` dependency for accurate IANA timezone conversions locally without internet calls.
- Layer 3 Schedule logic cleanly integrated into Layer 2 via `evaluate_request` engine (prior to Domain/Category rule evaluation).
- Authenticated `schedules` API endpoints for full CRUD.
- Total pytest suite coverage reached 29 passing tests, explicitly testing schedule boundaries.

## 1.6 — Phase 6: Activity & Health (Observability)

### Added
- Created `ActivityEvent` database model optimized with indexes (`timestamp`, `device_id`, `action`) for time-series queries.
- Added `IntegrationSyncState` model to track the AdGuard query log cursor and failures.
- Removed placeholder `/ingest` API endpoint. Activity is now synced automatically in the background directly from AdGuard Home.
- Deployed `netnest-activity-sync.service` and `netnest-activity-sync.timer` to poll the AdGuard Home HTTP API every 30 seconds.
- Implemented `AdGuardClient` HTTP adapter with `source_fingerprint` constraint for idempotent event insertion.
- Developed activity filtering service for recent events and aggregated statistical counts.
- Extended the `/api/v1/health` endpoint to return structured status for `api`, `database`, `dns_engine`, and `activity_sync`.
- Expanded backend tests to include integration adapter tests, background worker deduplication logic, and summary aggregation for activities (38 passing tests).

## 1.7 — Architecture: Hybrid Local-First

### Added
- **Decision:** Adopted Hybrid Local-First architecture (ADR-015).
- **What Changed:** Formalized the boundary between NetNest Cloud (identity, pairing, telemetry) and NetNest Box (local enforcement).
- **Why:** Full local-only architecture fails to support commercial consumer features (remote identity, subscriptions), but full cloud architecture introduces DNS latency and breaks during outages.
- **Affected Documents:** `PROJECT.md`, `DECISIONS.md`, `SRS.md`, `SPEC.md`, `ARCHITECTURE.md`, `BACKEND.md`, `DATABASE.md`, `DNS.md`, `ANDROID.md`, `API.md`, `SECURITY.md`, `TESTING.md`, `PHASE.md`, `CURRENT_STATUS.md`, `TODO.md`, `RESEARCH_NOTES.md`, `README.md`.
- **Implementation Status:** Documentation-only update. Code implementation of Cloud features is pending future phases (Phase 13).

## 1.8 — Phase 7: Android App Foundation

### Added
- Scaffolded multi-module Android architecture (`:core`, `:domain`, `:data`, `:feature`, `:app`).
- Configured Gradle version catalogs with Compose Multiplatform support.
- Prepared core utilities for Network, Database, Security, and UI.

## 1.9 — Phase 8: Android Implementation (In Progress)

### Added
- Implemented persistent Onboarding flow using DataStore (`AppSettingsRepository`).
- Wired `MainActivity` to resolve startup routing based on DataStore preferences.
- Added DataStore repository unit tests.
- Redesigned onboarding screen hero illustration layout for full-bleed edge-to-edge presentation with Material 3 Expressive standards, floating skip button, and gradient status scrim.
- Integrated `onboarding_1.png`, `onboarding_2.png`, and `onboarding_3.png` illustration assets.
- **Sprint 1 Step 1 (Firebase Authentication Repository)**:
  - Extended domain `CloudAuthRepository` with `sendPasswordResetEmail`.
  - Implemented `FirebaseAuthRepositoryImpl` implementing `CloudAuthRepository` with email/password authentication, user registration, Google ID token credential exchange, and password reset email dispatch.
  - Provided Hilt dependency injection bindings in `CloudAuthModule`.
  - Added unit test suite in `FirebaseAuthRepositoryImplTest` covering all methods and error cases (11 tests).
- **Sprint 1 Step 2 (Production-Grade Authentication UI/UX)**:
  - Designed and implemented `AuthScreen` matching Onboarding aesthetic (Violet/Coral hero header with `NetNestLogo`, 36.dp top-rounded surface sheet, 56.dp pill action buttons, spring animations, accessible input fields, password visibility toggles, Sign In / Sign Up tab switcher, Forgot Password reset flow, and branded Google Sign-In button).
  - Enhanced `AuthViewModel` with clean-architecture state handling, regex-based client validation without Android framework dependencies, and duplicate submission locking.
  - Added official vector asset `ic_google_logo.xml` and complete i18n strings in `res/values/strings.xml`.
  - Expanded `AuthViewModelTest` with 16 comprehensive unit tests covering all paths and error states.
  - Authored comprehensive Terms & Conditions and Privacy Policy for NetNest's Parental Control & Hybrid Local-First model, styled with brand Violet/Coral tokens.
  - Deployed static legal hub to GitHub Pages under public repository `VibeDevs3/NetNest-Legal` (`https://vibedevs3.github.io/NetNest-Legal/terms.html` and `https://vibedevs3.github.io/NetNest-Legal/privacy.html`).
  - Integrated accessible, styled legal disclaimer footer into `AuthScreen` using Compose `LinkAnnotation.Url` with underlined primary-accented links that open in the system browser.
  - Scaffolding `:feature:dashboard` and `DashboardScreen` adhering to Material 3 Expressive guidelines, presenting user initials avatar, "Cloud Account Active" badge, and "Connect NetNest Box" hero action.
  - Wired session restoration and post-authentication navigation in `MainActivity.kt` and `StartupRouting`, redirecting authenticated users directly to `DashboardRoute` and returning to `AuthRoute` on sign-out.
  - Upgraded Google Sign-In to Android Credential Manager (`androidx.credentials` + `GetGoogleIdOption`), replacing legacy center dialog with native Material 3 Bottom Sheet ("Choose an account for NetNest").
  - Disconnected auto-selection (`setAutoSelectEnabled(false)`) and cleared credential state upon sign-out to guarantee fresh account selection bottom sheet on subsequent sign-in attempts.
  - Verified live on physical Google Pixel 9 (`4C050DLAQ001CY`): Google Sign-In, profile display, sign-out transition, and instantaneous re-authentication confirmed with screencap artifacts.

- **Sprint 1 Step 2 Review Fixes (F-01 through F-05)**:
  - **F-01**: Eliminated startup session restoration race condition by introducing `StartupAuthState` (`Loading`, `Authenticated`, `Unauthenticated`) and deferring `NavHost` instantiation until both onboarding persistence and initial authentication state are resolved. Retained full-screen retry UI for DataStore read failures.
  - **F-02**: Implemented reusable `UiText` (`DynamicString` and `StringResource`) in `:core:ui`, eliminating hardcoded strings from `AuthViewModel` validation while preserving pure JVM testability without Android `Context` or Compose runtime dependencies.
  - **F-03**: Added localized string resource `auth_dismiss_error` for accessible error banner dismissal TalkBack content description.
  - **F-04**: Removed leftover `android.util.Log` debug logging from Google Sign-In failure catch blocks in `AuthScreen.kt`.
  - **F-05**: Extracted and precompiled `EMAIL_REGEX` in `AuthViewModel.companion object`.
- **Onboarding Navigation & Persistence**:
  - Replaced unhandled boolean Flow with typed `Result<Boolean>` and `Result<Unit>` in `AppSettingsRepository` and `DataStoreAppSettingsRepository` to prevent silent suppression of storage `IOException`s.
  - Implemented `OnboardingViewModel` ensuring persistence write completes before emitting navigation events, with concurrent submission locking and accessible Snackbar error recovery.
  - Updated `OnboardingScreen` CTA and Skip buttons to await persistence through ViewModel, disabling interactions and displaying a loading indicator during save.
  - Migrated navigation in `MainActivity` to type-safe routes (`OnboardingRoute` and `AuthRoute`), popping `OnboardingRoute` inclusive upon completion to eliminate back-stack loops.
  - Hardened startup state resolution in `MainActivity` with `StartupRouting` to prevent route flashing and distinguish loading, valid preferences, and read failures.
- **Sprint 1 Step 3 (Supabase Integration, RLS & User Profile Persistence)**:
  - **Server-Side Prerequisites & Security**: Deployed Firebase Identity Platform blocking functions (`injectSupabaseRoleOnCreate`, `injectSupabaseRoleOnSignIn`) in `us-east1` setting `{ "role": "authenticated" }`. Migrated existing Firebase accounts via claim-preserving admin script. Applied Supabase PostgreSQL schema migration with `SECURITY INVOKER` trigger `handle_profile_mutation()` enforcing canonical UTC timestamps and provider derivation. Enforced least-privilege RLS policies (`profiles_select_own`, `profiles_insert_own`, `profiles_update_own`). Verified PostgREST anon access revocation via automated HTTP probe (401, error 42501).
  - **Domain Extension (`:domain:auth`)**: Added optional `avatarUrl` to `CloudUser`. Created `UserProfile` domain model and `ProfileSyncState` sealed interface (`NotStarted`, `InProgress`, `Synced`, `Failed`). Defined `UserProfileRepository` interface, `GetUserProfileUseCase`, and `SyncUserProfileUseCase`.
  - **Data Client (`:data:auth` & `:core:network`)**: Created `SupabaseProfileDto` (kotlinx.serialization), Retrofit interface `SupabaseProfileApi`, and `SupabaseApiKeyInterceptor`. Implemented `UserProfileRepositoryImpl` with coroutine-native token injection, bounded single 401 token refresh, and empty array 200 OK `NotFound` mapping. Bound in Hilt `UserProfileModule`.
  - **Presentation Layer Integration (`:feature:auth` & `:feature:dashboard`)**: Integrated `SyncUserProfileUseCase` in `AuthViewModel` with honest `ProfileSyncState` modeling. Wired `GetUserProfileUseCase` and `SyncUserProfileUseCase` into `DashboardViewModel` with mount-triggered lazy reconciliation, cooperative cancellation re-throwing, manual `retryProfileSync()`, and sign-out state reset. Added accessible status banner with Retry button to `DashboardScreen.kt`.
  - **Verification & Live Physical Device Sign-Off**: 86 automated unit tests passing across all Android modules (`:app`, `:feature:auth`, `:feature:dashboard`, `:data:auth`, `:domain:auth`, `:core:network`); 15 migration script tests passing; `assembleDebug` clean build. Live physical-device verification on Google Pixel 9 confirmed Google Sign-In, profile row creation in Supabase `public.profiles` (`uzpuznfycivdpwvoozfc`), post-login Dashboard navigation, and disappearance of the retry banner upon successful sync. Sprint 1 Step 3 final review complete.
- **Sprint 1 — Email Verification Flow & Routing Gate**:
  - **Domain Model & Contracts (`:domain:auth`)**: Enhanced `CloudUser` with `isEmailVerified` and `provider`. Added `EmailVerificationDispatchException(val user: CloudUser, cause: Throwable)`. Extended `CloudAuthRepository` with `sendEmailVerification(): Result<Unit>` and `reloadUser(): Result<CloudUser>`.
  - **Firebase Repository Hardening (`:data:auth`)**: Dispatched email verification inside `signUpWithEmail()`, wrapping failures in `EmailVerificationDispatchException`. Implemented `sendEmailVerification()` and `reloadUser()`. Added reactive `userRefreshTrigger` merged with `currentUser` Flow. Mapped provider ID from `FirebaseUser.providerData`.
  - **Presentation Flow & Delayed Supabase Profile Sync (`:feature:auth`)**: Added `AuthMode.VERIFY_EMAIL` and `VerifyEmailContent` Composable matching Material 3 Expressive guidelines. Gated post-registration flow until email verification is confirmed in Firebase. Deferred Supabase profile sync until verification is verified, preventing unverified profile rows while preserving immediate profile sync for Google users. Added `checkEmailVerification()`, `resendVerificationEmail()`, and `signOut()` with complete i18n support in `res/values/strings.xml`.
  - **Startup & Session Restoration Gating (`:app`)**: Enforced verification gate in `StartupRouting.determineStartDestination`, routing unverified password users (`!isEmailVerified && provider == "password"`) to `AuthRoute` so `AuthViewModel` automatically displays the verification screen on app start, while routing verified users and Google users directly to `DashboardRoute`.
  - **Sprint 1 — Sign-up Name, Profile Picture Upload & Client-Side Image Compression**:
  - **Storage Schema & Public Bucket Migration**: Authored `supabase/migrations/20261014000000_avatar_storage.sql` creating dedicated public `avatars` bucket (`public = true`, 150KB size ceiling, `image/webp` MIME restriction) and user-isolated mutation RLS policies (`(storage.foldername(name))[1] = auth.jwt()->>'sub'`). Public asset delivery is enabled directly via `/storage/v1/object/public/avatars/{userId}/avatar.webp` (bypassing RLS by design), while `storage.objects` table queries and upsert conflict checks remain owner-isolated.
  - **Pure Android Image Compression Utility (`:core:common:media`)**: Designed lightweight, non-blocking image compression using native Android `BitmapFactory` and lossy WebP encoding (`ImageCompressor`, `BitmapCompressorEngine`, `ImageCompressorPolicy`). Performs 2-pass power-of-2 bounds subsampling, center-crop square (1:1), downsampling to max 256×256 px, and progressive quality optimization targeting 50–100 KB with zero external image libraries (no Coil/Glide). Verified with 6 unit tests in `ImageCompressorTest`.
  - **Storage Remote API, Interceptor & Repository (`:domain:auth` & `:data:auth`)**: Added `AvatarStorageRepository` domain interface and optional `avatarUrl` parameter to `SyncUserProfileUseCase`. Implemented `SupabaseStorageApi` and `AvatarStorageRepositoryImpl` with Bearer token authentication, bounded single retry, and public URL generation (`${baseUrl}storage/v1/object/public/avatars/{userId}/avatar.webp`). Updated `SupabaseApiKeyInterceptor` to preserve custom `Content-Type` and `Accept` headers without overriding. Verified with `AvatarStorageRepositoryImplTest` and `SyncUserProfileUseCaseTest`.
  - **Full Name Auth Integration (`:domain:auth` & `:data:auth`)**: Added `displayName` parameter to `CloudAuthRepository.signUpWithEmail` and implemented in `FirebaseAuthRepositoryImpl` updating Firebase user profile with `UserProfileChangeRequest`. Verified with `FirebaseAuthRepositoryImplTest`.
  - **Sprint 1 — Dedicated Profile Setup Screen & Streamlined Sign-up UX**:
    - **Date:** 2026-10-15
    - **Decision/Reference:** Dedicated Profile Setup Screen UX Architecture Plan (`dedicated_profile_setup_screen_plan.md`).
    - **What Changed:**
      1. Streamlined the `AuthScreen` Create Account bottom sheet by removing the avatar picker and Full Name fields, leaving only Email, Password, and Confirm Password to eliminate soft keyboard overlap and vertical scrolling issues on mobile devices.
      2. Added `updateProfile(displayName: String?, photoUrl: String? = null): Result<CloudUser>` to `CloudAuthRepository` in `:domain:auth` and implemented it via `UserProfileChangeRequest` with reactive `userRefreshTrigger` in `FirebaseAuthRepositoryImpl` (`:data:auth`).
      3. Created dedicated `@HiltViewModel` `ProfileSetupViewModel` managing `fullName` (persisted across process death via `SavedStateHandle`), pending avatar disk caching (`context.cacheDir/pending_avatar_${uid}.webp`), 2–70 char name validation, Supabase Storage avatar upload, Firebase profile update, and Supabase profile synchronization with error recovery ("Continue without photo").
      4. Extracted `AvatarPicker` component into `:feature:auth:ui:components:AvatarPicker` and created full-screen `ProfileSetupScreen` with Material 3 Expressive styling, NetNest branding, localized strings, PhotoPicker + `ImageCompressor` integration, animated error banner, primary Continue button, and Sign Out action.
      5. Added type-safe `ProfileSetupRoute` in `AuthRoute.kt`, wired it into `MainActivity.kt` `NavHost`, and updated `StartupRouting.determineStartDestination` to route verified password users with null/blank `displayName` directly to `ProfileSetupRoute` on startup or session restoration while preserving immediate `DashboardRoute` navigation for Google and verified users.
    - **Why It Changed:** Having a circular photo picker and full name field inside a modal bottom sheet caused severe scrolling and keyboard overlap problems on smaller mobile screens during account creation. Decoupling profile completion into a post-verification screen provides a seamless, distraction-free onboarding experience.
    - **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`, `dedicated_profile_setup_screen_plan.md`.
    - **Affected Tests:** `FirebaseAuthRepositoryImplTest`, `AuthViewModelTest`, `ProfileSetupViewModelTest` (14 test cases), `StartupRoutingTest`, `DashboardViewModelTest`.
    - **Migration/Compatibility:** Fully backwards-compatible. Verified email/password users without a display name resume on `ProfileSetupRoute`. Google Sign-In and existing users with display names bypass `ProfileSetupRoute` and navigate directly to `DashboardRoute`.
    - **Comprehensive Build & Test Verification:** 100% automated test pass rate (`.\gradlew testDebugUnitTest` Exit Code 0, 0 failures across all modules). Clean production debug build (`.\gradlew assembleDebug` Exit Code 0).
  - **Sprint 1 Step 4 — App Shell & 5-Tab Material 3 Navigation Shell**:
    - **Date:** 2026-10-15
    - **Decision/Reference:** Sprint 01 Completion Plan & ADR-015 (`PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md`, `UX_SPEC.md`, `COMPONENT_MATRIX.md`).
    - **What Changed:**
      1. Added 5 Material 3 bottom navigation destinations (`Home`, `Children`, `Devices`, `Activity`, `More`) with localized strings and vector drawables in `:feature:dashboard`.
      2. Updated `DashboardUiState` with `selectedTab: DashboardTab` and `DashboardViewModel` with `selectTab()`, verified with unit tests.
      3. Updated `DashboardScreen.kt` `Scaffold` with `bottomBar = { NavigationBar { ... } }`.
      4. Preserved existing complete Home dashboard view (initials avatar, greeting, cloud active status pill, Box connection hero card, DNS protection overview, protected devices placeholder).
      5. Implemented localized, accessible unconnected-state placeholder cards on `Children`, `Devices`, and `Activity` tabs with "Connect Box" CTA triggering `onConnectBox` (with zero premature Box API calls).
      6. Implemented secondary hub on `More` tab with "Upcoming Box Features" (Schedules, Rules, System Status with "Requires Box" pill), "Legal & Privacy" (Terms & Conditions and Privacy Policy links opening via `LocalUriHandler`), "About NetNest" (Version 1.0.0 Local MVP and Hybrid Local-First architecture), and primary "Sign Out" button with loading indicator.
    - **Why It Changed:** Fulfills Sprint 01 Definition of Done by establishing the top-level 5-tab application shell per the NetNest UX specification while keeping Box-dependent tabs cleanly in their unconnected state until Sprint 02/03.
    - **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
    - **Affected Tests:** `DashboardViewModelTest` (added tab selection tests), `:feature:dashboard:testDebugUnitTest`, `testDebugUnitTest`.
    - **Migration/Compatibility:** Fully backwards-compatible.
      - **Automated Verification:** All unit tests passing project-wide (`.\gradlew testDebugUnitTest` Exit Code 0, 0 failures across all modules). Production debug build (`.\gradlew assembleDebug` Exit Code 0).
  - **Sprint 1 — Bottom Navigation Bar Redesign & Outlined/Filled Icon States**:
    - **Date:** 2026-10-15
    - **Decision/Reference:** DIU Bottom Navigation Bar reference design specification & UX Polish.
    - **What Changed:**
      1. Created `NetNestBottomNavigationBar.kt` in `:feature:dashboard:ui:components` featuring a 0.5dp top outline divider, transparent `NavigationBar` with `.navigationBarsPadding()`, `3.dp` tonal elevation, active/inactive icon toggling with adaptive sizing (24.dp active, 22.dp inactive), bold active typography, and primary-tinted item indicators.
      2. Updated `DashboardTab.kt` to define `selectedIcon` and `unselectedIcon` drawable resource IDs for each of the 5 destinations (`Home`, `Children`, `Devices`, `Activity`, `More`), maintaining backwards-compatible accessors (`iconResId`, `selectedIconResId`, `unselectedIconResId`).
      3. Integrated 10 custom vector drawables (`ic_nav_{home,children,devices,activity,more}_{filled,outlined}.xml`), replacing legacy single-state drawables.
      4. Updated `DashboardScreen.kt` to bind `NetNestBottomNavigationBar` and reference `DashboardTab.*.selectedIcon` in unconnected tab placeholders.
    - **Why It Changed:** Elevates the application navigation UX to match production-grade Material 3 Expressive standards with explicit filled/outlined icon active state indication, clean system bar insets, and subtle tonal separation.
    - **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
    - **Affected Tests:** `:feature:dashboard:testDebugUnitTest`, `testDebugUnitTest`.
    - **Migration/Compatibility:** Fully backwards-compatible.
    - **Comprehensive Build & Test Verification:** 100% automated unit tests passing project-wide (`.\gradlew testDebugUnitTest` Exit Code 0, 568 actionable tasks). Production debug build (`.\gradlew assembleDebug` Exit Code 0, 868 actionable tasks).
  - **Sprint 2 Increment 1 — Dynamic Box Host & Network Layer**:
    - **Date:** 2026-10-15
    - **Decision/Reference:** ADR-015, Sprint 02 Implementation Plan (`docs/07-AGILE/SPRINT-02-PLAN.md`), and Sprint 2 Audit Report.
    - **What Changed:**
      1. Replaced hardcoded Box API base URL (`192.168.0.171:8000`) in `NetworkModule.kt` with a dynamic placeholder (`http://127.0.0.1:8000/api/v1/`).
      2. Created `BoxHostProvider` interface in `:core:network` for dependency inversion between the network interceptors and configuration data store.
      3. Implemented `DynamicHostInterceptor` in `:core:network:interceptor` to dynamically rewrite request scheme, host, and port based on the active Box base URL.
      4. Implemented `BoxUrlValidator` in `:core:network` enforcing strict local LAN endpoint isolation (RFC 1918 private IPv4 subnets, link-local, loopback, and local hostnames `.local`), rejecting external cloud domains or public IPs, and normalizing default port (8000) and path (`/api/v1/`).
      5. Enforced Token Host-Scoping Security in `AuthInterceptor`: verified that requests match the configured Box host before attaching the `Authorization: Bearer <token>` header, preventing credential leakage to foreign hosts.
      6. Extended `AppSettingsRepository` and implemented `DataStoreAppSettingsRepository` in `:data:auth` with `box_base_url` persistence, URL validation, and automatic local session token invalidation upon host change.
      7. Bound `BoxHostProvider` in `CloudAuthModule`.
      8. Added unit test suites: `BoxUrlValidatorTest`, `DynamicHostInterceptorTest`, updated `AuthInterceptorTest` (with host-isolation tests), and updated `DataStoreAppSettingsRepositoryTest`.
    - **Why It Changed:** Enables runtime-configurable connection to NetNest Box appliances across varied LAN subnets while guaranteeing credential isolation and preventing local JWT leakage to foreign or untrusted network hosts.
    - **Affected Documents:** `docs/07-AGILE/SPRINT-02-PLAN.md`, `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
    - **Affected Tests:** `BoxUrlValidatorTest`, `DynamicHostInterceptorTest`, `AuthInterceptorTest`, `DataStoreAppSettingsRepositoryTest`, `testDebugUnitTest`.
    - **Migration/Compatibility:** Backwards-compatible; falls back safely to default localhost placeholder when no custom Box URL is configured.
    - **Comprehensive Build & Test Verification:** 100% automated unit tests passing project-wide (`.\gradlew testDebugUnitTest` Exit Code 0, 568 actionable tasks). Production debug build (`.\gradlew assembleDebug` Exit Code 0, 860 actionable tasks).
  - **Sprint 2 Increment 2 — Screen-Specific Top Bar Refactoring**:
    - **Date:** 2026-10-15
    - **Decision/Reference:** UX Specification, Sprint 02 Implementation Plan (`docs/07-AGILE/SPRINT-02-PLAN.md`), and Sprint 2 Increment 2 requirements.
    - **What Changed:**
      1. Created reusable Material 3 `NetNestTopAppBar` in `:core:ui:components` providing standard primary left-aligned top bar with title, optional subtitle, and actions slot.
      2. Created `NetNestSecondaryTopAppBar` in `:core:ui:components` providing Material 3 `CenterAlignedTopAppBar` with back navigation arrow, centered title, optional subtitle, and actions slot for secondary/full-screen routes.
      3. Added localized string `top_bar_back` in `:core:ui:res:values:strings.xml`.
      4. Implemented `HomeTopAppBar` in `:feature:dashboard:ui:components` featuring a profile-oriented header with user initials avatar badge, greeting, user display name, and active cloud account status pill. Removed duplicate greeting card from `HomeTabContent` body.
      5. Decoupled the rigid global Scaffold top bar in `DashboardScreen.kt`, wiring screen-specific top bars across all 5 primary tabs: `Home` (`HomeTopAppBar`), `Children`, `Devices`, `Activity`, and `More` (`NetNestTopAppBar` with dedicated titles and subtitles).
      6. Extended `DashboardTab` enum with `topBarTitleResId` and `topBarSubtitleResId` properties and added localized string resources in `:feature:dashboard:res:values:strings.xml`.
      7. Maintained `NetNestBottomNavigationBar` visibility across all 5 primary destinations while keeping secondary destination architecture clean and bottom-bar-free.
      8. Added unit test suite `DashboardTabTopBarTest` covering title and subtitle resources, unique icon states, and tab definitions across all 5 destinations.
    - **Why It Changed:** Replaces rigid shared Scaffold header with clean, screen-specific Top App Bars following Material 3 Expressive guidelines and prepares the architecture for secondary screen navigation (such as the upcoming `ConnectBoxScreen`).
    - **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
    - **Affected Tests:** `DashboardTabTopBarTest`, `DashboardViewModelTest`, `StartupRoutingTest`, `testDebugUnitTest`.
    - **Migration/Compatibility:** Fully backwards-compatible.
    - **Comprehensive Build & Test Verification:** 100% automated unit tests passing project-wide (`.\gradlew testDebugUnitTest` Exit Code 0 across 568 actionable tasks). Production debug build (`.\gradlew assembleDebug` Exit Code 0 across 860 actionable tasks).
  - **Sprint 2 Increment 2.1 — Profile Role & Parent-Friendly Home Header**:
    - **Date:** 2026-10-15
    - **Decision/Reference:** UX Specification, Sprint 02 Implementation Plan (`docs/07-AGILE/SPRINT-02-PLAN.md`), and Sprint 2 Increment 2.1 requirements.
    - **What Changed:**
      1. Created `FamilyRole` domain enum in `:domain:auth` with keys `father`, `mother`, `guardian`, `brother`, `sister`, `other`, `storageKey` serialization, and safe resolver `fromStorageKey(key)`.
      2. Created Supabase SQL migration `20261015000000_profile_role.sql` adding `role TEXT NULL` to `public.profiles` and updating the `handle_profile_mutation()` trigger while preserving strict RLS policies.
      3. Updated `UserProfile`, `SupabaseProfileDto`, `UserProfileRepositoryImpl`, and `SyncUserProfileUseCase` with role mapping and persistence.
      4. Implemented Material 3 `ExposedDropdownMenuBox` with `PrimaryNotEditable` anchor in `ProfileSetupScreen.kt` labeled "Relationship to the family", placeholder "Select your role", and required field validation ("Please select your relationship to the family").
      5. Enhanced `ProfileSetupViewModel` with `setRole(role)`, `SavedStateHandle` restoration across process death, and prefetch role restoration via `GetUserProfileUseCase`.
      6. Redesigned `HomeTopAppBar.kt`:
         - Loaded remote avatar photos via Coil `SubcomposeAsyncImage` with smooth circular clipping and gradient `InitialsBadge` fallback.
         - Displayed user's display name prominently (`titleLarge`, `FontWeight.Bold`).
         - Displayed localized family role directly underneath the name (`bodyMedium`, `onSurfaceVariant`); gracefully omitted line if role is null.
         - Removed "Welcome back" greeting.
         - Removed "Cloud Account Active" pill entirely (`actions = {}`).
      7. Updated `DashboardViewModel` and `UserUiModel` to reconcile role and avatarUrl.
      8. Added localized strings to `:core:ui` and `:feature:dashboard`.
      9. Added comprehensive unit tests in `ProfileSetupViewModelTest`, `DashboardViewModelTest`, and `UserProfileRepositoryImplTest`.
    - **Why It Changed:** Enables parents to establish their relationship to the household, guarantees role persistence in the cloud profile, and presents a clean, dignified, parent-friendly header on the Home dashboard without extraneous status badges or redundant greetings.
    - **Affected Documents:** `docs/07-AGILE/SPRINT-02-PLAN.md`, `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
    - **Affected Tests:** `ProfileSetupViewModelTest`, `DashboardViewModelTest`, `UserProfileRepositoryImplTest`, `testDebugUnitTest`.
    - **Migration/Compatibility:** Backwards-compatible; existing profiles without a role render safely with role omitted until updated.
    - **Comprehensive Build & Test Verification:** 100% automated unit tests passing project-wide (`.\gradlew testDebugUnitTest` Exit Code 0 across 568 actionable tasks). Production debug build (`.\gradlew assembleDebug` Exit Code 0 across 860 actionable tasks).
  - **Authentication Routing Fix — Respect Profile Completion for Google Sign-In & Cold Start**:
    - **Date:** 2026-10-15
    - **Decision/Reference:** Agile Quality & Security Rules, Sprint 02 Planning, and Authentication Architecture.
    - **What Changed:**
      1. Added `val isProfileComplete: Boolean get() = !displayName.isNullOrBlank() && familyRole != null` to `UserProfile.kt` in `:domain:auth`.
      2. Created `PostAuthDestination` sealed interface (`VerifyEmail`, `ProfileSetup`, `Dashboard`) in `:domain:auth:model`.
      3. Implemented `DeterminePostAuthDestinationUseCase` in `:domain:auth:usecase` querying `UserProfileRepository.getProfile(user.uid)`.
      4. Refactored `AuthViewModel.kt` to unify all post-auth routing through `handlePostAuthDestination()`, eliminating the premature `syncUserProfileUseCase(user, "google")` that was overwriting Supabase roles with null.
      5. Updated `StartupAuthState` and `StartupRouting.determineStartDestination` in `:app` (`MainActivity.kt`) to check `profile.isProfileComplete` for both Google and Email accounts, routing incomplete profiles to `ProfileSetupRoute`.
      6. Added profile fetch loading and error handling with retry UI on cold start.
      7. Added comprehensive unit tests in `DeterminePostAuthDestinationUseCaseTest`, `AuthViewModelTest`, and `StartupRoutingTest`.
    - **Why It Changed:** Resolves an authentication flow loophole where first-time Google sign-in users bypassed profile completion and navigated directly to the dashboard with an incomplete profile (missing family role). Ensures identical, robust profile completion validation across all providers.
    - **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
    - **Affected Tests:** `DeterminePostAuthDestinationUseCaseTest`, `AuthViewModelTest`, `StartupRoutingTest`, `testDebugUnitTest`.
    - **Migration/Compatibility:** Fully backwards-compatible.
    - **Comprehensive Build & Test Verification:** 100% automated unit tests passing project-wide across 462 tasks (`.\gradlew testDebugUnitTest` Exit Code 0). Full production debug build (`.\gradlew assembleDebug` Exit Code 0).
  - **Google Avatar Prefill & Retention in Profile Setup**:
    - **Date:** 2026-10-15
    - **Decision/Reference:** Agile Quality & Profile Setup UX Architecture (`dedicated_profile_setup_screen_plan.md`).
    - **What Changed:**
      1. Integrated Coil `SubcomposeAsyncImage` into `AvatarPicker.kt` in `:feature:auth` supporting `remoteAvatarUrl: String? = null` with circular clipping, subtle loading indicator, fallback person icon, and contextual action buttons ("Change photo" & "Remove photo" shown when either a remote or local image exists).
      2. Added `libs.coil.compose` to `:feature:auth/build.gradle.kts`.
      3. Updated `ProfileSetupViewModel` with `remoteAvatarUrl: String? = null` in `ProfileSetupUiState`, prefilling the user's Google account photo (`user.avatarUrl`) or existing Supabase profile image (`profile.avatarUrl`).
      4. Added `KEY_AVATAR_REMOVED` in `SavedStateHandle` and `avatarExplicitlyRemoved` tracking to ensure explicit avatar removal survives process death and does not get overwritten by reloaded user objects.
      5. Enhanced `completeProfileSetup()` to retain the Google photo URL directly without uploading redundant bytes to Supabase Storage.
      6. Added `clearAvatar: Boolean = false` parameter to `SyncUserProfileUseCase` in `:domain:auth` to allow explicit avatar clearing without reviving the provider photo fallback.
      7. Verified custom photo picker overrides remote avatars and triggers storage upload.
      8. Added 5 unit test cases in `ProfileSetupViewModelTest` and updated `SyncUserProfileUseCaseTest`.
    - **Why It Changed:** Users signing in with Google expect their existing profile picture to appear automatically on the Complete Your Profile screen without having to re-upload it manually.
    - **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
    - **Affected Tests:** `ProfileSetupViewModelTest`, `SyncUserProfileUseCaseTest`, `:feature:auth:testDebugUnitTest`.
    - **Migration/Compatibility:** Fully backwards-compatible. Users without a photo continue to see the placeholder "+ Add photo".
    - **Comprehensive Build & Test Verification:** 100% automated unit tests passing across `:domain:auth` and `:feature:auth`. Full production debug build (`.\gradlew assembleDebug` Exit Code 0).
  - **Sprint 2 Resumption, ADR-017 (Room Offline-First Architecture) & Increment 3 (Connect Box Screen)**:
    - **Date:** 2026-10-15
    - **Decision/Reference:** ADR-017 (`docs/00-START-HERE/ADR-017-ROOM-OFFLINE-FIRST-ARCHITECTURE.md`), Sprint 02 Plan (`docs/07-AGILE/SPRINT-02-PLAN.md`), and Phase 8 Master Plan.
    - **What Changed:**
      1. Formalized Architecture Decision Record ADR-017: Established Room as the Android application's local source of truth for persisted UI data with offline-first reactive observation. Defined three strict data ownership domains (Cloud-owned, Box-owned, App-owned). Codified that Box health reachability (`/health`) is transient in-memory state and must not be saved in Room as permanent status.
      2. Updated `docs/00-START-HERE/DECISIONS.md`, `docs/02-ARCHITECTURE/ANDROID.md`, `docs/07-AGILE/PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md`, and `docs/07-AGILE/SPRINT-02-PLAN.md` with offline-first synchronization policies.
      3. Implemented Health domain and data modules:
         - Created `BoxHealth` domain model, `HealthRepository` interface, and `ProbeBoxHealthUseCase` in `:domain:health`. Added `javax-inject` dependency.
         - Created `HealthResponseDto`, `HealthRepositoryImpl` with dedicated 5s candidate probe `OkHttpClient`, and `HealthDataModule` in `:data:health`.
      4. Implemented Connect Box feature module (`:feature:setup`):
         - Added `@Serializable data object ConnectBoxRoute` and `ConnectBoxUiState` (with `ConnectionProbeUiModel`).
         - Implemented `ConnectBoxViewModel` using standard `java.net.URI` for host/port extraction, pre-filling saved Box URL from DataStore, probing candidate URLs, saving configured URLs, and disconnecting.
         - Built Material 3 Expressive `ConnectBoxScreen` with `NetNestSecondaryTopAppBar` (back navigation arrow), active connection card, manual IP/port entry card (defaulting to port 8000), connection health status chips (API, Database, DNS Engine), "Save & Connect" action, and "Disconnect Box" action.
         - Added localized strings in `feature:setup:res:values:strings.xml`.
      5. Wired navigation route in `MainActivity.kt`: Dashboard "Connect NetNest Box" hero card and tabs route to `ConnectBoxRoute`.
      6. Added automated unit test suites:
         - `ProbeBoxHealthUseCaseTest` in `:domain:health`.
         - `HealthRepositoryImplTest` in `:data:health` using `MockWebServer` (200 OK with healthy flags, 500 server error, invalid JSON).
         - `ConnectBoxViewModelTest` in `:feature:setup` (7 unit tests covering initial state prefill, validation, testing, saving, and disconnect).
    - **Why It Changed:** Resumes Sprint 2 while locking Room as the local source of truth for all future features, provides parents with a dedicated secondary screen to configure or change their NetNest Box appliance IP/port, verifies Box reachability via real `/api/v1/health` probes before saving, and cleanly handles Box disconnection.
    - **Affected Documents:** `docs/00-START-HERE/ADR-017-ROOM-OFFLINE-FIRST-ARCHITECTURE.md`, `docs/00-START-HERE/DECISIONS.md`, `docs/02-ARCHITECTURE/ANDROID.md`, `docs/07-AGILE/PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md`, `docs/07-AGILE/SPRINT-02-PLAN.md`, `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
    - **Affected Tests:** `ProbeBoxHealthUseCaseTest`, `HealthRepositoryImplTest`, `ConnectBoxViewModelTest`, `:feature:setup:testDebugUnitTest`, `testDebugUnitTest`.
    - **Migration/Compatibility:** Fully backwards-compatible.
    - **Comprehensive Build & Test Verification:** 100% automated unit tests passing across all affected modules (`testDebugUnitTest` passing with Exit Code 0 across 485 tasks). Clean production debug build (`assembleDebug` passing with Exit Code 0 across 870 actionable tasks).

  - **Sprint 2 Increment 3 Completion — UX Redesign, mDNS Auto-Discovery & Devices Screen**:
    - **Date:** 2026-10-15
    - **Decision/Reference:** Sprint 02 Plan (`docs/07-AGILE/SPRINT-02-PLAN.md`), ADR-017 Room Offline-First Architecture (`docs/00-START-HERE/ADR-017-ROOM-OFFLINE-FIRST-ARCHITECTURE.md`), and Material 3 Expressive Design Guidelines.
    - **What Changed:**
      1. Linux mDNS Service: Authored `backend/deploy/netnest.service` publishing `_netnest._tcp` on port 8000 with TXT records (`name=NetNest Box`, `version=1.0.0`, `api=/api/v1`), and created `backend/deploy/README.md` with Avahi deployment steps.
      2. Android mDNS Discovery Engine: Implemented `DiscoveredBox`, `BoxDiscoveryRepository`, and `DiscoverBoxesUseCase` in `:domain:health`. Implemented `NsdBoxDiscoveryRepositoryImpl` in `:data:health` using Android `NsdManager` with `WifiManager.MulticastLock`, candidate deduplication, 12s scan timeout, and `/api/v1/health` probe validation. Added `CHANGE_WIFI_MULTICAST_STATE` and `ACCESS_NETWORK_STATE` permissions in `AndroidManifest.xml`.
      3. Secondary Top Bar Enforcement & Card-Free Empty States: Refactored `NetNestSecondaryTopAppBar` in `:core:ui` to strictly enforce: centered title, back navigation arrow on the left, optional action on the right, and **NO subtitle beneath the title**. Built reusable `NetNestEmptyState` component with vector illustrations (`ic_empty_box.xml`, `ic_empty_devices.xml`, `ic_empty_children.xml`, `ic_empty_activity.xml`). Card-free empty states replace card containers across the entire app.
      4. Redesigned Connect Box Screen: Redesigned `ConnectBoxScreen.kt` in `:feature:setup` for Bangladeshi parents with approachable tone and plain language. Features active connection banner with disconnect button, mDNS auto-discovery with discovered box list and one-tap connection, and manual IP/port entry fallback with `/health` validation chip breakdown. Full English and Bengali (`values-bn/strings.xml`) localization.
      5. Devices Screen Implementation: Built `DevicesScreen` in `:feature:devices` observing Room `DeviceDao`/`DeviceRepository.observeDevices()` Flow per ADR-017 SSOT. Renders card-free empty state when unconnected (`ic_empty_box`), card-free empty state when connected with no devices (`ic_empty_devices`), and populated list of devices with online status indicators, IP/MAC details, assigned profile name, and protected/paused badges. Tested in `DevicesViewModelTest`.
      6. Dashboard Integration & Empty States: Updated `DashboardScreen.kt` with `devicesTabContent` slot injected from `:app`'s `MainActivity.kt` (preserving `:feature:*` module isolation). Replaced card-wrapped placeholders in Children and Activity tabs with `NetNestEmptyState`. Added full Bengali localization in `:feature:dashboard` and `:app`.
      7. Automated Verification: 100% unit tests passing across all affected modules (`:domain:health`, `:data:health`, `:feature:setup`, `:feature:devices`, `:feature:dashboard`, `:app`). Full production debug build `assembleDebug` completed with Exit Code 0 (874 actionable tasks).
    - **Why It Changed:** Enables Bangladeshi parents without technical networking knowledge to auto-discover their local NetNest Box appliance with one tap, adheres to the strict secondary top bar rule (no subtitles), eliminates unnecessary card wrappers around empty states, and provides the Room SSOT Devices screen in `:feature:devices`.
    - **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`, `docs/07-AGILE/PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md`, `docs/07-AGILE/SPRINT-02-PLAN.md`.
    - **Affected Tests:** `ConnectBoxViewModelTest`, `DevicesViewModelTest`, `DashboardTabTopBarTest`, `DashboardViewModelTest`, `StartupRoutingTest`, `testDebugUnitTest`.
    - **Migration/Compatibility:** Fully backwards-compatible.
  - **Sprint 2 Increment 3 Post-Implementation Review Audit & Fixes**:
    - **Date:** 2026-10-16
    - **Decision/Reference:** Sprint 02 Plan (`docs/07-AGILE/SPRINT-02-PLAN.md`), Increment 3 Acceptance Criteria, ADR-017 Room Offline-First Architecture (`docs/00-START-HERE/ADR-017-ROOM-OFFLINE-FIRST-ARCHITECTURE.md`).
    - **What Changed:**
      1. Area 1 (Real mDNS Discovery): Verified `backend/deploy/netnest.service` as a valid Avahi XML service definition (`_netnest._tcp`, port 8000, TXT records: `name=NetNest Box`, `version=1.0.0`, `api=/api/v1`). Expanded `backend/deploy/README.md` with complete installation commands, systemd/avahi restart, firewall rules (`5353/udp`, `8000/tcp`), VirtualBox Bridged Adapter requirement (NAT blocks multicast), Wi-Fi AP isolation caveats, and verification command (`avahi-browse -rt _netnest._tcp`). Updated `NsdBoxDiscoveryRepositoryImpl.kt` to extract advertised Avahi TXT records and replaced unmanaged `CoroutineScope` with `this@callbackFlow.launch(Dispatchers.IO)`. Added `@param:ApplicationContext` to eliminate Kotlin 2.2 compiler warning.
      2. Area 2 (Empty-State Illustrations): Audited `ic_empty_box.xml`, `ic_empty_devices.xml`, `ic_empty_children.xml`, and `ic_empty_activity.xml` in `android/core/ui/src/main/res/drawable/`. Confirmed they are custom-crafted Android XML Vector Drawables (200x200dp viewport, multi-path, layered, M3 palette), not raster bitmaps or third-party downloaded illustrations. Rendered via `Image` resting directly on container backgrounds without card wrappers.
      3. Area 3 (Real Devices Synchronization): Traced Devices screen from UI refresh -> `DevicesViewModel.refreshDevices()` -> `DeviceRepository.syncDevices()` -> `DeviceApi.getDevices()` -> `DeviceDao.insertAll()` -> Room Flow `deviceDao.observeAll()` -> `DevicesViewModel.observePersistedDevices()` -> UI. Wrapped Room database operations in `withContext(Dispatchers.IO)` in `DeviceRepositoryImpl.kt` to guarantee background execution. Added 2 dedicated unit tests in `DeviceRepositoryImplTest.kt` verifying Room persistence on successful GET and cache preservation on failure. Documented that live synchronization returns HTTP 401 until Increment 4 (Local Box Admin Authentication) saves an active Box JWT.
      4. Area 4 (Material 3 Expressive & Accessibility Compliance): Verified `NetNestSecondaryTopAppBar` strictly enforces centered title, back navigation icon, and NO subtitle. Verified candidate host isolation in `HealthRepositoryImpl` (uses isolated `OkHttpClient` without auth tokens). Added accessibility semantics to online/offline status dot in `DeviceCard` (`DevicesScreen.kt`) using localized string resources (`devices_status_online` / `devices_status_offline`).
    - **Why It Changed:** Resolves all four audit areas before physical-device acceptance, ensuring coroutine lifecycle safety, thread-safe database persistence, comprehensive Linux Avahi deployment instructions, and full accessibility compliance.
    - **Affected Documents:** `backend/deploy/README.md`, `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
  - **Sprint 2 Increment 3 Hardening, UX Redesign, Hero Vector Artwork & E2E Debian Deployment**:
    - **Date:** 2026-10-16
    - **Decision/Reference:** Sprint 02 Plan (`docs/07-AGILE/SPRINT-02-PLAN.md`), ADR-017 Room Offline-First Architecture (`docs/00-START-HERE/ADR-017-ROOM-OFFLINE-FIRST-ARCHITECTURE.md`), Material 3 Expressive Guidelines, and Companion UX Research (`docs/05-RESEARCH/CONNECT_BOX_UX_RESEARCH.md`).
    - **What Changed:**
      1. Documentation Inventory & Agent Rules: Updated `docs/06-STATUS/DOCUMENTATION_INVENTORY.txt` with ADR-017, companion UX research, illustration specifications, and deployment files. Codified the mandatory 13-step documentation-first workflow into `AGENTS.md` covering all screens and contributors.
      2. Companion UX Research: Created `docs/05-RESEARCH/CONNECT_BOX_UX_RESEARCH.md` reviewing smart home companion onboarding patterns (eero, Fast Pair, Tether, Android NSD), deriving the 10-stage user journey, and defining the calm, friendly UX tailored for Bangladeshi parents.
      3. Vector Hero Artwork & Illustration Specification: Created production-ready Android XML Vector Drawable `ic_connect_box_hero.xml` (240x240dp, ambient violet glow, multi-port router chassis, dual status LEDs, emerald shield emblem, zero raster blur). Authored `docs/04-DESIGN/UX-UI/UI/ILLUSTRATION_SPEC.md` defining strict palette, lighting, geometry, and validation criteria.
      4. Decoupled Manual Connection Route: Extracted manual IP/port configuration into dedicated `ManualConnectBoxRoute.kt` and `ManualConnectBoxScreen.kt` in `:feature:setup`. Strictly adheres to `NetNestSecondaryTopAppBar` (centered title, back navigation arrow, NO subtitle). Features isolated input fields, validation, `/health` diagnostic chip breakdown, and "Save & Connect" action.
      5. Polished Connect Box Auto-Discovery Screen: Redesigned `ConnectBoxScreen.kt` in `:feature:setup` to present a welcoming first-run hero state (`ic_connect_box_hero`), searching state with animated progress and timeout fallback, discovered candidate card list with individual verifying indicator (`selectedBox`), and card-free empty states (`ic_empty_box`). Provides "Connect manually" fallback link. Full English and Bengali localization in `strings.xml` and `values-bn/strings.xml`.
      6. Debian VirtualBox Deployment & Multicast Verification: SSH'd into running Debian VM (`192.168.0.171`), installed `avahi-daemon` and `avahi-utils`, deployed `/etc/avahi/services/netnest.service` publishing `_netnest._tcp` on port 8000 with TXT records (`name=NetNest Box`, `version=1.0.0`, `api=/api/v1`), restarted avahi-daemon, verified mDNS resolution across LAN from Windows host (`netnest.local` -> `192.168.0.171`), and verified HTTP `/api/v1/health` response (200 OK).
  - **Sprint 2 Increment 3 UI/UX Redesign, Transparent Vector Artwork & Connect Box Flow Correction**:
    - **Date:** 2026-10-16
    - **Decision/Reference:** Design Specification V2 (`docs/04-DESIGN/UX-UI/DESIGN_SPECIFICATION_V2.md`), ADR-017 Room Offline-First Architecture (`docs/00-START-HERE/ADR-017-ROOM-OFFLINE-FIRST-ARCHITECTURE.md`), and Material 3 Expressive Design Guidelines.
    - **What Changed:**
      1. Single-Focus Dashboard Home State: Replaced the 3 stacked placeholder cards ("Hardware Disconnected", "Family protection inactive", "Protected devices placeholder") with a clean, purposeful empty state when unconfigured featuring `ic_empty_home.xml` (NetNest safety beacon gateway illustration, 100% transparent), localized title and description, and a single high-emphasis "Connect NetNest Box" primary action button. When configured, renders active protection status card ("Protected & Online", emerald status dot, gateway URL, manage button) or unreachable warning card with retry probe button.
      2. 100% Transparent Vector Artwork Standard: Audited and updated all 6 vector drawables in `android/core/ui/src/main/res/drawable/` (`ic_connect_box_hero.xml`, `ic_empty_home.xml`, `ic_empty_box.xml`, `ic_empty_devices.xml`, `ic_empty_children.xml`, `ic_empty_activity.xml`). Removed all opaque background discs and circular discs (`#F3EDF7`, `#F5F3FF`, `#EDE9FE`) to ensure 100% seamless blending on all light, dark, and dynamic color themes.
      3. Secondary Top App Bar Subtitle Elimination: Audited all secondary screens and top bars in `DashboardScreen.kt`, `ConnectBoxScreen.kt`, and `ManualConnectBoxScreen.kt`. Strictly enforced: centered title, back navigation arrow on left, optional right actions, and **NO subtitle**.
      4. Candidate Duplicate Elimination in Connect Box: Implemented `isSameEndpoint(url1, url2)` normalizing URLs and comparing hostname and port. Filtered configured Box out of auto-discovery candidate results (`state.discoveredBoxes.filterNot { isSameEndpoint(...) }`). A configured Box will never appear as a new "Ready to connect" candidate.
      5. Visible Connection Verification: Tapping "Connect" on a candidate immediately triggers `isSaving = true` and `selectedBox = box` (showing an inline verifying spinner), then executes `probeBoxHealthUseCase(box.baseUrl)`. Connection URL is saved to `AppSettingsRepository` ONLY if the health probe succeeds (HTTP 200 OK & healthy). If the probe fails, sets an unreachable error message and aborts saving.
      6. Bilingual Localization (English & Bengali): Added string keys in `values/strings.xml` and `values-bn/strings.xml` across `:feature:dashboard` and `:feature:setup`.
      7. Automated Verification: 100% unit tests passing across `:feature:dashboard` (`DashboardViewModelTest`), `:feature:setup` (`ConnectBoxViewModelTest`), and project-wide (`testDebugUnitTest` passing across 597 tasks). Full production debug build `assembleDebug` passed with Exit Code 0.
    - **Why It Changed:** Resolves user physical-device testing feedback regarding cluttered dashboard placeholder cards, opaque background discs on vector illustrations, subtitles on secondary top bars, duplicate configured boxes appearing in discovery, and unverified candidate connections.
    - **Affected Documents:** `docs/04-DESIGN/UX-UI/DESIGN_SPECIFICATION_V2.md`, `docs/04-DESIGN/UX-UI/UI/ILLUSTRATION_SPEC.md`, `docs/06-STATUS/DOCUMENTATION_INVENTORY.txt`, `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
    - **Affected Tests:** `DashboardViewModelTest`, `ConnectBoxViewModelTest`, `DevicesViewModelTest`, `testDebugUnitTest`, `assembleDebug`.
    - **Migration/Compatibility:** Fully backwards-compatible.

  - **Sprint 2 Dashboard Production UX Redesign & Top Bar Plus Action**:
    - **Date:** 2026-10-16
    - **Decision/Reference:** Dashboard Design Specification (`docs/04-DESIGN/UX-UI/DASHBOARD_DESIGN_SPECIFICATION.md`), Sprint 02 Plan (`docs/07-AGILE/SPRINT-02-PLAN.md`), ADR-017 Room Offline-First Architecture (`docs/00-START-HERE/ADR-017-ROOM-OFFLINE-FIRST-ARCHITECTURE.md`), and Material 3 Expressive Design Guidelines.
    - **What Changed:**
      1. Antenna-Free Appliance Vector Artwork (`ic_empty_home.xml` in `:core:ui`): Redesigned the home hero illustration to depict a modern, compact white plastic NetNest network appliance (`#F8FAFC`, `#FFFFFF`) with subtle lower shell shadow (`#CBD5E1`), recessed lavender groove band (`#EDE9FE`), glowing status LEDs (Power/Online emerald, LAN cyan, DNS violet), and center protective shield emblem with verified checkmark. Completely removed all external router antennas. 100% transparent background.
      2. Top Bar Plus Action Affordance (`HomeTopAppBar.kt` & `DashboardScreen.kt` in `:feature:dashboard`): Added an accessible "Add / Switch Box" `IconButton` (`Icons.Default.Add`, >= 48dp touch target) to the Home Top App Bar in `actions`, wired directly to `onConnectBox`.
      3. Single-Box Architectural Boundary Honest Documentation (`DASHBOARD_DESIGN_SPECIFICATION.md`): Formally documented that the NetNest local MVP supports a single active configured Box in `AppSettingsRepository`. The Top Bar "+" action safely triggers the pair/switch flow without inventing unsupported multi-box fleet switching UI.
      4. Refined Unpaired First-Run Screen (`DashboardScreen.kt`): Replaced oversized full-width button with a well-proportioned, centered Material 3 button ("Pair a Box" / "বক্স সংযুক্ত করুন", height 48dp, rounded 20dp). Updated headline to "No NetNest Box paired" / "কোনো নেটনেস্ট বক্স সংযুক্ত নেই" and added calm, reassuring explanatory copy.
      5. Polished Device-Centric Connected Presentation (`DashboardScreen.kt`): Replaced generic status card with a dedicated hardware appliance card: appliance visual badge, authoritative device identity ("NetNest Box"), emerald green "Online & Protected" status chip backed by real `/health` probe, clean network details without raw URL as headline, and a prominent "Manage Box" action.
      6. Hardened Unreachable State (`DashboardScreen.kt`): Warning card with clean host display, working "Retry Connection" button with inline progress spinner during live probe, and "Manage Box" fallback.
      7. Bilingual Localization (English & Bengali): Added string keys in `values/strings.xml` and `values-bn/strings.xml` across all new and updated strings.
      8. Automated Verification: 100% unit tests passing across `:feature:dashboard` (`DashboardViewModelTest`), 100% full project test suite passing (`testDebugUnitTest` 597 tasks), and production debug build `assembleDebug` succeeded with Exit Code 0 (874 actionable tasks).
    - **Why It Changed:** Eliminates false Wi-Fi router mental model (NetNest is a compact LAN appliance, not a Wi-Fi router), provides an immediate accessible Top Bar action to pair or switch boxes, replaces oversized full-width buttons with ergonomic centered M3 components, cleans up raw gateway URLs from UI headlines, and provides authoritative appliance presentation backed by real health probes.
    - **Affected Documents:** `docs/04-DESIGN/UX-UI/DASHBOARD_DESIGN_SPECIFICATION.md`, `docs/06-STATUS/DOCUMENTATION_INVENTORY.txt`, `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
    - **Affected Tests:** `DashboardViewModelTest`, `testDebugUnitTest`, `assembleDebug`.
    - **Migration/Compatibility:** Fully backwards-compatible.

  - **Sprint 2 Dashboard Connected-State UX Refinement**:
    - **Date:** 2026-10-16
    - **Decision/Reference:** Dashboard Connected-State Refinement Specification (`docs/04-DESIGN/UX-UI/DASHBOARD_CONNECTED_STATE_REFINEMENT.md`, Document ID `DES-SPEC-004`), Sprint 02 Plan (`docs/07-AGILE/SPRINT-02-PLAN.md`), ADR-017 Room Offline-First Architecture (`docs/00-START-HERE/ADR-017-ROOM-OFFLINE-FIRST-ARCHITECTURE.md`), and Material 3 Expressive Design Guidelines.
    - **What Changed:**
      1. Elimination of Nested Card Containers (`DashboardScreen.kt`): Replaced the double-nested card and inner colored background container with a single, unified `Card` (`shape = RoundedCornerShape(20.dp)`, `tonalElevation = 1.dp`) resting directly on the dashboard background with zero nested container backgrounds.
      2. Hardware Appliance Anchor Thumbnail (`DashboardScreen.kt`): Embedded the 240x240dp antenna-free NetNest appliance vector artwork (`ic_empty_home.xml`) into a 48x48dp rounded hardware thumbnail container (`RoundedCornerShape(12.dp)`), replacing the generic purple lock icon (`Icons.Default.Lock`) with genuine device identity.
      3. Honest Verified Status Badge (`DashboardScreen.kt`, `strings.xml`, `values-bn/strings.xml`): Replaced "Online & Protected" / "Protection active" with a concise, truthful "Online" / "সক্রিয়" badge accompanied by a 7dp emerald indicator dot. Preserved architectural integrity: `/api/v1/health` confirms background daemon health (API, DB, DNS engine) without falsely asserting that client network traffic is actively being filtered.
      4. Discrete Diagnostics & Compact Action Footer (`DashboardScreen.kt`): Replaced the dominant gateway IP container and full-width 48dp "Manage Box" button with an ergonomic footer row. Positioned secondary gateway diagnostics (`Gateway: 192.168.0.171:8000`) as a discrete footnote on the bottom-left (`bodySmall` in `onSurfaceVariant`) and placed a compact 36dp `OutlinedButton` with settings icon on the bottom-right (`dashboard_home_manage_box`), retaining full accessibility touch compliance ($\ge 48\,\text{dp}$) via M3 padding semantics.
      5. Automated Verification & Testing: Added `DashboardConnectedStateStringsTest.kt` verifying English and Bengali strings parity and format specifiers. Expanded `DashboardViewModelTest.kt` with tests for clearing `boxBaseUrl` and verifying reachability probe without inferring unverified protection.
    - **Why It Changed:** Resolves user physical-device feedback regarding visual heaviness, nested card containers, generic lock icons, unverified protection claims, oversized buttons, and visually dominant technical gateway IP addresses on the connected Dashboard.
    - **Affected Documents:** `docs/04-DESIGN/UX-UI/DASHBOARD_CONNECTED_STATE_REFINEMENT.md`, `docs/06-STATUS/DOCUMENTATION_INVENTORY.txt`, `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
    - **Affected Tests:** `DashboardViewModelTest`, `DashboardConnectedStateStringsTest`, `testDebugUnitTest`, `assembleDebug`.
    - **Migration/Compatibility:** Fully backwards-compatible.

  - **Sprint 2 Dashboard Unpaired State Refinement & Official Hardware Asset**:
    - **Date:** 2026-10-16
    - **Decision/Reference:** Dashboard Design Specification (`docs/04-DESIGN/UX-UI/DASHBOARD_DESIGN_SPECIFICATION.md`), Material 3 Expressive Design Guidelines, User Direct Request.
    - **What Changed:**
      1. Official Hardware Appliance Asset (`img_netnest_box.png` in `:core:ui`): Integrated the official, realistic white mini-PC appliance hardware render (`img_netnest_box.png`, 779×229, transparent background with soft contact shadow) into `android/core/ui/src/main/res/drawable-nodpi/` to replace the vector illustration on the first-run Home screen.
      2. NetNestEmptyState Extensibility (`NetNestEmptyState.kt`): Added optional `illustrationModifier: Modifier` parameter defaulting to `Modifier.size(160.dp).padding(bottom = 20.dp)`, enabling custom wide-aspect sizing (`Modifier.size(width = 240.dp, height = 110.dp).padding(bottom = 16.dp)`) while maintaining 100% backwards compatibility across all callers.
      3. Direct Action-Oriented Copy (`strings.xml` & `values-bn/strings.xml`): Updated `dashboard_home_unpaired_description` from abstract bedtime rules text to direct action-oriented copy: `"Connect your NetNest Box to start protecting your home network"` (English) and `"আপনার হোম নেটওয়ার্ক সুরক্ষিত রাখতে নেটনেস্ট বক্স সংযুক্ত করুন"` (Bengali).
      4. Plus Icon on Pair Button (`DashboardScreen.kt`): Replaced `Icons.Default.Settings` with `Icons.Default.Add` on the primary "Pair a Box" button, creating consistent visual synergy with the top app bar add action.
      5. Automated Verification & Testing: Expanded `DashboardConnectedStateStringsTest.kt` to verify exact English and Bengali strings for headline, description, and button label.
    - **Why It Changed:** User direct request to feature the actual hardware appliance photo on the unpaired first-run screen, streamline explanatory copy to action-oriented guidance, and use the intuitive `+` icon on the primary pair button.
    - **Affected Documents:** `docs/04-DESIGN/UX-UI/DASHBOARD_DESIGN_SPECIFICATION.md`, `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
    - **Affected Tests:** `DashboardConnectedStateStringsTest`, `DashboardViewModelTest`, `testDebugUnitTest`, `assembleDebug`.
    - **Migration/Compatibility:** Fully backwards-compatible.

  - **Sprint 2 Dashboard Unpaired State Card Container & Pill Button Refinement**:
    - **Date:** 2026-10-16
    - **Decision/Reference:** Dashboard Design Specification (`docs/04-DESIGN/UX-UI/DASHBOARD_DESIGN_SPECIFICATION.md`), Material 3 Expressive Design Guidelines, User Direct Request.
    - **What Changed:**
      1. Zero-Elevation Flat Card Wrapper (`DashboardScreen.kt`): Enclosed the unpaired empty state inside a flat `Card` (`shape = RoundedCornerShape(20.dp)`, `colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)`, `elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)`), eliminating both drop shadows and M3 tonal surface tints to create a clean, modern flat surface container.
      2. Updated 3D Appliance Artwork (`img_netnest_box.png` in `:core:ui`): Replaced the appliance image with the user-provided 3D NetNest Box render featuring the official NetNest shield emblem, floating `+` orb, radiating translucent blue radio waves, and contact shadows (889×584, processed with edge noise filtering and balanced 16px padding). Sized at 200×135dp to maintain optimal 1.52 aspect ratio proportions.
      3. Pill-Shaped "Pair a Box" Button (`DashboardScreen.kt`): Updated button shape to `CircleShape` (creating standard M3 capsule/pill rounded corners with 48dp height) with `Icons.Default.Add` and bold label.
      4. Automated Verification: 100% unit tests passing in `:feature:dashboard` (`DashboardViewModelTest` and `DashboardConnectedStateStringsTest`), 100% full project test suite passing (`testDebugUnitTest` 597 tasks), and production debug build `assembleDebug` succeeded with Exit Code 0 (874 actionable tasks).
    - **Why It Changed:** User direct request to wrap the "No NetNest Box paired" section in a card with no shadow and elevation, update the hero image with the new 3D appliance render, and make the "Pair a Box" button have more rounded pill corners.
    - **Affected Documents:** `docs/04-DESIGN/UX-UI/DASHBOARD_DESIGN_SPECIFICATION.md`, `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
    - **Affected Tests:** `DashboardConnectedStateStringsTest`, `DashboardViewModelTest`, `testDebugUnitTest`, `assembleDebug`.
    - **Migration/Compatibility:** Fully backwards-compatible.

  - **Sprint 2 Dashboard Connected/Paired Card Refinement (Dual Status Chips: Connected + Protected)**:
    - **Date:** 2026-10-16
    - **Decision/Reference:** Dashboard Design Specification (`docs/04-DESIGN/UX-UI/DASHBOARD_DESIGN_SPECIFICATION.md`), Material 3 Expressive Design Guidelines, User Direct Request.
    - **What Changed:**
      1. Dual Status Chips on Single Row: Refined the connected NetNest Box card to display two compact status chips side by side on a single horizontal row directly below "NetNest Box" using `FlowRow`:
         - `Connected`: Restrained emerald green container with `ic_wifi` vector icon and "Connected" / "সংযুক্ত" label, backed by real `/health` reachability probes.
         - `Protected`: Dedicated `BoxProtectionStatus` model (`PROTECTED`, `NOT_PROTECTED`, `UNAVAILABLE`) with `ic_shield_check` and `ic_shield` icons. In Increment 3, truthfully defaults to `UNAVAILABLE` ("Unavailable" / "অনুপলব্ধ" with neutral surfaceVariant styling) because backend `/api/v1/health` reports process liveness without exposing DNS filtering enforcement (which requires Increment 4 Box Admin JWT auth). When verified active, displays "Protected" / "সুরক্ষিত" in brand violet (`#7C3AED`); when disabled, displays "Not protected" / "সুরক্ষিত নয়" in error styling.
      2. Domain & State Modeling (`BoxProtectionStatus.kt`, `DashboardUiState.kt`, `DashboardViewModel.kt`): Added `BoxProtectionStatus` enum with string and drawable resources; added `protectionStatus` to `DashboardUiState`; updated `DashboardViewModel` with state management and reachability probe synchronization.
      3. Bilingual Localization: Added and verified English and Bengali string keys for `dashboard_home_status_protected`, `dashboard_home_status_not_protected`, and `dashboard_home_status_protection_unavailable`.
      4. Vector Drawables: Added `ic_shield_check.xml` (Material 24dp checkmark shield) and `ic_shield.xml` (Material 24dp outline shield) in `android/core/ui/src/main/res/drawable/`.
      5. Automated Verification: 100% unit tests passing in `:feature:dashboard` (31 tests across `DashboardViewModelTest`, `DashboardConnectedStateStringsTest`, and `DashboardTabTopBarTest`), 100% full project test suite passing (`testDebugUnitTest` 597 tasks), and production debug build `assembleDebug` succeeded with Exit Code 0 (874 actionable tasks).
    - **Why It Changed:** User direct request to refine the connected NetNest Box card to display two compact status chips side by side beneath the device name: "Connected" (with wifi icon) and "Protected" (with shield-check icon), preserving truthful status semantics without falsely inferring filtering enforcement from unauthenticated health probes.
    - **Affected Documents:** `docs/04-DESIGN/UX-UI/DASHBOARD_DESIGN_SPECIFICATION.md`, `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
    - **Affected Tests:** `DashboardConnectedStateStringsTest`, `DashboardViewModelTest`, `testDebugUnitTest`, `assembleDebug`.
    - **Migration/Compatibility:** Fully backwards-compatible.

  - **Sprint 2 Increment 3 Physical-Device Feedback, State Reconciliation & Live-State Fixes**:
    - **Date:** 2026-10-16
    - **Decision/Reference:** ADR-017 Room Offline-First Architecture (`docs/00-START-HERE/ADR-017-ROOM-OFFLINE-FIRST-ARCHITECTURE.md`), Sprint 02 Plan (`docs/07-AGILE/SPRINT-02-PLAN.md`), Dashboard Design Specification (`docs/04-DESIGN/UX-UI/DASHBOARD_DESIGN_SPECIFICATION.md`), Material 3 Expressive Guidelines, Physical Device Verification Feedback.
    - **What Changed:**
      1. State Decoupling & Honest Connection Status (`ConnectBoxUiState.kt` & `ConnectBoxScreen.kt`): Separated configured Box connection state (`BoxConnectionState`: `NOT_CONFIGURED`, `CHECKING`, `REACHABLE`, `UNREACHABLE`) from mDNS discovery state (`BoxDiscoveryStatus`: `IDLE`, `SCANNING`, `COMPLETED_WITH_RESULTS`, `COMPLETED_NO_RESULTS`, `CANCELLED`, `ERROR`). When an existing configured Box is unreachable, the screen renders an honest `UnreachableConnectionCard` with a retry connection button, live spinner, host details, and option to search for another Box, completely removing the misleading "Connected to NetNest Box" banner.
      2. Discovery Lifecycle Control & Timeout Fix (`ConnectBoxViewModel.kt` & `NsdBoxDiscoveryRepositoryImpl.kt`): Fixed auto-discovery so it only initiates on launch if no Box is configured (`configuredUrl == null`). When a Box is configured, candidate discovery is hidden until the user explicitly taps "Search for another Box". In `NsdBoxDiscoveryRepositoryImpl`, the 12s timeout handler now unconditionally emits `DiscoveryState.Results(discoveredMap.values.toList())`, terminating infinite scanning spinners. Active discovery is cancelled immediately on candidate selection, manual connection, or disconnect.
      3. Material 3 Pull-to-Refresh on Dashboard Home (`DashboardScreen.kt`, `DashboardViewModel.kt`, `DashboardUiState.kt`): Wrapped `HomeTabContent` in Material 3 `PullToRefreshBox(isRefreshing = uiState.isRefreshing, onRefresh = { viewModel.refreshDashboard(isPullToRefresh = true) })`. Added `isRefreshing` and `lastCheckedTimestamp` to `DashboardUiState`.
      4. Lifecycle ON_RESUME Revalidation (`DashboardScreen.kt` & `DashboardViewModel.kt`): Implemented a `DisposableEffect` observing `Lifecycle.Event.ON_RESUME` (via `androidx.lifecycle.compose.LocalLifecycleOwner`) to trigger `viewModel.onResumeRevalidate()`. Debounced to > 5s or if currently unreachable, automatically updating Box reachability when parents return to the app without requiring an app restart.
      5. Truthful Protection Copy & Bilingual Parity: Verified that `/api/v1/health` probes only verify process liveness and not DNS filtering rules; enforced truthful protection label `dashboard_home_status_protection_unavailable` ("Protection unavailable" in English, "সুরক্ষার অবস্থা জানা নেই" in Bengali). Added all corresponding strings in `values/strings.xml` and `values-bn/strings.xml`.
      6. Secondary Top App Bar Rule Preserved: Retained centered title, back arrow on left, and zero subtitle across all screens.
      7. Automated Verification: Added 6 unit tests in `ConnectBoxViewModelTest` and 3 unit tests in `DashboardViewModelTest`. 100% unit tests passing project-wide (`testDebugUnitTest` 597 tasks), and production debug build `assembleDebug` succeeded with Exit Code 0 (874 actionable tasks).
    - **Why It Changed:** Resolves user physical-device feedback regarding: conflicting states between Dashboard Home ("NetNest Box Unreachable") and Connect Box (falsely displaying "Connected to NetNest Box" while scanning indefinitely); lack of pull-to-refresh on Dashboard; necessity to restart the app to see live Box status updates; and candidate discovery running unexpectedly when a Box is already configured.
    - **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
    - **Affected Tests:** `ConnectBoxViewModelTest`, `DashboardViewModelTest`, `DashboardConnectedStateStringsTest`, `testDebugUnitTest`, `assembleDebug`.
  - **Phase 8 Workstream 1: Shared Design System & Navigation Foundations**:
    - **Date:** 2026-10-16
    - **Decision/Reference:** Phase 8 Android Implementation Master Plan v4.5 (`docs/07-AGILE/PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md`), Material 3 Expressive Specification (`docs/04-DESIGN/UX-UI/DESIGN_SPECIFICATION_V2.md`).
    - **What Changed:**
      1. Centralized M3 Expressive extended semantic color tokens (`Color.kt` & `Theme.kt` in `:core:ui`): Created `NetNestExtendedColors` data class providing `statusOnline`, `statusWarning`, `statusOffline` and container/on-container pairs for light and dark themes. Exposed via `CompositionLocalProvider(LocalNetNestExtendedColors provides ...)` and accessible via `MaterialTheme.netnestExtendedColors`.
      2. Removed drop shadows and decorative elevation (`shadowElevation = 8.dp`, `tonalElevation = 3.dp` set to `0.dp` with `surfaceContainer`) across bottom sheets in `OnboardingScreen.kt`, `AuthScreen.kt`, and `ProfileSetupScreen.kt`.
      3. Flattened device cards (`DevicesScreen.kt`): Replaced `ElevatedCard` with `Card` (0dp elevation, `surfaceContainerLow`) and replaced hardcoded green `Color(0xFF2E7D32)` with `MaterialTheme.netnestExtendedColors.statusOnline`.
      4. Safe Google Client ID Handling (`AuthScreen.kt`): Removed fallback hardcoded Google Web Client ID string (`"716828785207-uv0al2jjut5osk85jt1qcp0jca4r7d9b.apps.googleusercontent.com"`). If `default_web_client_id` is missing or 0, sets localized error `auth_error_google_client_id_missing` and exits gracefully.
      5. Bilingual Localization: Added English and Bengali string resources for `auth_error_google_client_id_missing` in `values/strings.xml` and `values-bn/strings.xml`.
      6. Enforced layout contracts: Primary tab screens follow primary top bar contract (`NetNestTopAppBar` with left-aligned title & bottom navigation); secondary screens follow secondary contract (`NetNestSecondaryTopAppBar` with centered title, back navigation arrow, and zero subtitle).
      7. Automated Verification: `:core:ui:assembleDebug` passed, `:feature:auth:testDebugUnitTest` passed, `:feature:devices:testDebugUnitTest` passed, `:app:assembleDebug` passed, and full project unit test suite `testDebugUnitTest` passed 100% (597 tasks, 0 failures).
    - **Why It Changed:** User direct instruction to stop audit loops and execute Workstream 1 of Master Plan v4.5, establishing clean, senior-level M3 Expressive foundations across shared tokens, eliminating shadow clutter, securing client credentials, and validating navigation contracts.
    - **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
    - **Affected Tests:** `:core:ui:assembleDebug`, `:feature:auth:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`, `:app:assembleDebug`, `testDebugUnitTest`.
    - **Migration/Compatibility:** Fully backwards-compatible.

  - **Phase 8 Workstream 2: Core Journey Consistency & Structural UI/UX Corrections**:
    - **Date:** 2026-10-16
    - **Decision/Reference:** Phase 8 Android Implementation Master Plan v4.5 (`docs/07-AGILE/PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md`), ADR-017 Room Offline-First Architecture (`docs/00-START-HERE/ADR-017-ROOM-OFFLINE-FIRST-ARCHITECTURE.md`), Material 3 Expressive Specification.
    - **What Changed:**
      1. Contradictory Tab State Elimination (`DashboardScreen.kt`): Replaced hardcoded unconnected empty states in `DashboardTab.CHILDREN` and `DashboardTab.ACTIVITY` with dedicated, responsive `ChildrenTabContent` and `ActivityTabContent` composables observing active Box reachability (`!uiState.isBoxConfigured`, `uiState.isBoxConfigured && !uiState.isBoxReachable`, and `uiState.isBoxConnected`).
      2. Standardized 6 UI States Flow:
         - Unconfigured / First-Run (`!isBoxConfigured`): Displays clean `NetNestEmptyState` with `ic_empty_children`/`ic_empty_activity` and primary "Connect Box" action.
         - Unreachable / Offline (`isBoxConfigured && !isBoxReachable`): Displays "NetNest Box Unreachable" state with host diagnostics, retry connection button, and inline spinner during live probe.
         - Connected & Empty / Ready (`isBoxConnected`): Children tab displays "No Profiles Yet" with "Create Child Profile" CTA button; Activity tab displays "Live DNS Feed Ready" with live "Monitoring Active" emerald pulse chip and "Refresh Activity" action.
         - Loading State: Smooth progress spinners on retry and initial reachability checks.
         - Pull-to-Refresh: Integrated Material 3 `PullToRefreshBox` across both Children and Activity tabs.
      3. Flat Surface Elevation (0dp): Flattened the connected hardware appliance presentation card in `DashboardScreen.kt` from `defaultElevation = 1.dp` to `0.dp`.
      4. Bilingual Localization (English & Bengali): Added string keys in `values/strings.xml` and `values-bn/strings.xml` across all new and updated strings (`dashboard_children_connected_empty_title`, `dashboard_children_connected_empty_desc`, `dashboard_children_create_profile_button`, `dashboard_children_unreachable_title`, `dashboard_children_unreachable_desc`, `dashboard_activity_connected_empty_title`, `dashboard_activity_connected_empty_desc`, `dashboard_activity_monitoring_active`, `dashboard_activity_refresh_button`, `dashboard_activity_unreachable_title`, `dashboard_activity_unreachable_desc`).
      5. Automated Verification: Updated `DashboardConnectedStateStringsTest` verifying all new resource IDs and bilingual string values (100% passing); full project `testDebugUnitTest` (723 tasks) passed with 100% success and zero regressions across all 29 modules; full project `:app:assembleDebug` succeeded in 35s.
    - **Why It Changed:** User direct instruction to execute Workstream 2 of Master Plan v4.5, resolving contradictory empty states where Children and Activity tabs instructed parents to "Connect your NetNest Box" even when the Box was already paired and actively running, and standardizing 6-state UX handling across tabs.
    - **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
    - **Affected Tests:** `DashboardConnectedStateStringsTest`, `DashboardTabTopBarTest`, `DashboardViewModelTest`, `testDebugUnitTest`, `:app:assembleDebug`.
    - **Migration/Compatibility:** Fully backwards-compatible.

  - **Phase 8 Workstream 3: Local Box Admin Authentication & Session Security (The Backend Master Key)**:
    - **Date:** 2026-10-16
    - **Decision/Reference:** Phase 8 Android Implementation Master Plan v4.5 (`docs/07-AGILE/PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md`), OpenAPI Specification (`docs/03-IMPLEMENTATION/openapi.yaml`), Backend Auth Architecture (`docs/02-ARCHITECTURE/BACKEND.md`), Android Security Standards (`docs/03-IMPLEMENTATION/SECURITY.md`).
    - **What Changed:**
      1. Domain Layer (`:domain:auth`):
         - Added domain models: `LocalAdminUser`, `LocalAdminCredentials`, `LocalAdminSessionStatus` (`Authenticated`, `Unauthenticated`).
         - Added typed domain exceptions: `AdminAlreadyExistsException`, `InvalidCredentialsException`, `RateLimitedException`, `UnauthorizedException`, `BoxUnreachableException`.
         - Updated `AuthRepository` interface with `sessionStatus: Flow<LocalAdminSessionStatus>`, `setup(credentials): Result<LocalAdminUser>`, `login(credentials): Result<Unit>`, `getCurrentAdmin(): Result<LocalAdminUser>`, and `logout()`.
         - Implemented 4 use cases: `SetupLocalAdminUseCase`, `LoginLocalAdminUseCase`, `GetLocalAdminSessionUseCase` (with `validateSession()`), and `LogoutLocalAdminUseCase`.
         - Automated tests: Added `SetupLocalAdminUseCaseTest`, `LoginLocalAdminUseCaseTest`, `GetLocalAdminSessionUseCaseTest`, and `LogoutLocalAdminUseCaseTest` (100% passing).
      2. Data Layer (`:data:auth`):
         - `AuthApi`: Implemented `/auth/setup` (JSON body), `/auth/login` (`@FormUrlEncoded` OAuth2 body), and `/auth/me` (`GET` with Bearer auth header).
         - `AuthRepositoryImpl`: Integrated Keystore-backed `TokenDataStore` (`EncryptedSharedPreferences` with AES-256-GCM master key) to persist and retrieve JWT tokens scoped by Box host. Implemented robust HTTP 400/401/409/429 mapping into domain exceptions. Emits state changes to `sessionStatus`. On logout, clears tokens and emits `Unauthenticated`.
         - Contract tests: Added `AuthApiMockWebServerTest` and updated `AuthRepositoryImplTest` (65 unit tests, 100% passing).
      3. Presentation Layer (`:feature:setup`):
         - `ConnectBoxUiState`: Added admin auth properties (`adminAuthMode`, `isAdminAuthenticated`, `adminUsername`, `showAdminAuthSheet`, `adminPasswordInput`, `adminPasswordConfirmInput`, `isAdminAuthenticating`, `adminAuthError`).
         - `ConnectBoxViewModel`: Injected auth use cases; automated session observation and reachability-triggered revalidation; added UI actions for sheet open/dismiss, mode toggle, input updates, submit, and logout.
         - `AdminAuthBottomSheet`: Created M3 Expressive `ModalBottomSheet` with flat 0dp elevation, 28dp top rounded corners, fixed read-only username (`admin`), secure password input with show/hide visibility toggles (`ic_visibility`/`ic_visibility_off` from `:core:ui`), setup/login mode switcher, inline error banner, and responsive buttons (>= 48dp).
         - `ActiveConnectionCard` on `ConnectBoxScreen`: Added Box Admin authentication card displaying authenticated admin badge ("Admin: admin") with "Log Out" button, or an unauthenticated warning banner with "Authenticate as Admin" action.
         - Bilingual Localization: Added English and Bengali string keys in `values/strings.xml` and `values-bn/strings.xml`.
      4. Automated Verification:
         - Added 12 unit tests in `ConnectBoxViewModelTest` covering validation, mode toggle, setup/login success, error mapping, and logout.
         - Full project `testDebugUnitTest` (597 tasks) passed with 100% success and zero regressions across all 29 modules.
         - Full project `:app:assembleDebug` succeeded in 28s.
    - **Why It Changed:** Workstream 3 of Master Plan v4.5 eliminates HTTP 401 Unauthorized errors across all local Box endpoints (`/devices`, `/profiles`, `/policies`, `/schedules`) by establishing a secure, Keystore-backed local admin session that serves as the "Backend Master Key" for all subsequent feature workstreams.
    - **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
    - **Affected Tests:** `SetupLocalAdminUseCaseTest`, `LoginLocalAdminUseCaseTest`, `GetLocalAdminSessionUseCaseTest`, `LogoutLocalAdminUseCaseTest`, `AuthApiMockWebServerTest`, `AuthRepositoryImplTest`, `ConnectBoxViewModelTest`, `testDebugUnitTest`, `:app:assembleDebug`.
  - **Phase 8 Workstream 4: Complete Devices Vertical Slice (Room SSOT)**:
    - **Date:** 2026-10-16
    - **Decision/Reference:** Phase 8 Android Implementation Master Plan v4.5 (`docs/07-AGILE/PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md`), ADR-017 Room Offline-First Architecture (`docs/00-START-HERE/ADR-017-ROOM-OFFLINE-FIRST-ARCHITECTURE.md`), OpenAPI Specification (`docs/03-IMPLEMENTATION/openapi.yaml`), Material 3 Expressive Specification.
    - **What Changed:**
      1. Room Single Source of Truth & Database Layer (`:core:database`):
         - Configured `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` and enabled `exportSchema = true` in `NetNestDatabase`, generating initial Room schema JSON version 1.
         - Expanded `DeviceDao` with non-suspend Room query and mutation methods to prevent KSP2 Continuation Java signature collisions: `observeAll()`, `observeById()`, `getById()`, `insertAll()`, `insert()`, `update()`, `deleteById()`, and `clearAll()`.
      2. Data Layer (`:data:device`):
         - Added `DeviceUpdateRequest` (`name`, `ip_address`, `network_identifier`, `profile_id`, `override_policy_id`, `enabled`) in `DeviceApi` for `PUT /devices/{device_id}`.
         - Implemented API-first mutations with atomic Room caching in `DeviceRepositoryImpl`: `observeDevices()`, `syncDevices()`, `updateDevice()`, and `deleteDevice()`.
         - Unit tests: Added comprehensive JUnit 5 + MockK tests in `DeviceRepositoryImplTest` covering API mutations, Room cache updates, and error handling.
      3. Domain Layer (`:domain:device`):
         - Extended `DeviceRepository` contract with `updateDevice(...)` and `deleteDevice(...)`.
         - Implemented 4 single-responsibility use cases with `@Inject`: `ObserveDevicesUseCase`, `SyncDevicesUseCase`, `UpdateDeviceUseCase`, and `DeleteDeviceUseCase`.
         - Added `DeviceUseCasesTest` covering all 4 use cases with JUnit 5, MockK, and Turbine (100% passing).
      4. Presentation Layer (`:feature:devices`):
         - Added `isProtected: Boolean` to `DeviceUiModel`.
         - Added interactive states to `DevicesUiState` (`selectedDeviceForRename`, `renameInput`, `isRenaming`, `selectedDeviceForDelete`, `isDeleting`, `updatingDeviceId`).
         - Implemented ViewModel handlers in `DevicesViewModel` for rename, protection toggle switch, and device deletion with user feedback events.
         - Refactored `DevicesScreen` to Material 3 Expressive flat surfaces (`surfaceContainerLow`, 0dp elevation, 16dp rounded corners), added protection switch with 48dp touch target, `MoreVert` dropdown menu for Rename & Delete, `DeviceRenameDialog`, and `DeviceDeleteDialog`.
         - Added complete bilingual string resources in `values/strings.xml` and `values-bn/strings.xml`.
      5. Automated Verification:
         - `:domain:device:test`: 100% passing.
         - `:data:device:testDebugUnitTest`: 100% passing.
         - `:feature:devices:testDebugUnitTest`: 100% passing (9 test cases).
         - Full project `testDebugUnitTest` (597 tasks): 100% passed with zero regressions across all 29 modules.
         - Full project `:app:assembleDebug`: BUILD SUCCESSFUL in 18s.
    - **Why It Changed:** Workstream 4 of Master Plan v4.5 delivers the complete Devices vertical slice with Room SSOT offline-first persistence, reactive UI observation, API-first mutations, interactive M3 Expressive controls, and robust automated test coverage across all layers.
    - **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
    - **Affected Tests:** `DeviceUseCasesTest`, `DeviceRepositoryImplTest`, `DevicesViewModelTest`, `testDebugUnitTest`, `:app:assembleDebug`.
    - **Migration/Compatibility:** Fully backwards-compatible.
  - **Phase 8 Workstream 5: Child Profiles Management & Persistence (Room SSOT & Profile CRUD)**:
    - **Date:** 2026-10-16
    - **Decision/Reference:** Phase 8 Android Implementation Master Plan v4.5 (`docs/07-AGILE/PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md`), ADR-017 Room Offline-First Architecture (`docs/00-START-HERE/ADR-017-ROOM-OFFLINE-FIRST-ARCHITECTURE.md`), OpenAPI Specification (`docs/03-IMPLEMENTATION/openapi.yaml`), Material 3 Expressive Specification.
    - **What Changed:**
      1. Room Single Source of Truth & Database Layer (`:core:database`):
         - Added `ProfileEntity` (`id: Int`, `name: String`, `description: String?`, `enabled: Boolean`, `policyId: Int?`, `createdAt: String`, `updatedAt: String`) in `core:database`.
         - Added `ProfileDao` with non-suspend Room mutation operations (`observeAll`, `observeById`, `getById`, `insertAll`, `insert`, `update`, `deleteById`, `clearAll`) preventing KSP2 Continuation Java signature collisions.
         - Bumped `NetNestDatabase` version to 2, registered `ProfileEntity::class`, declared `abstract fun profileDao(): ProfileDao`, and exported Room schema version 2 JSON (`2.json`).
         - Provided `provideProfileDao(database)` in `DatabaseModule` with `.fallbackToDestructiveMigration()`.
      2. Domain Layer (`:domain:profile`):
         - Added pure domain model `Profile` with clean fields.
         - Defined clean `ProfileRepository` interface contract (`observeProfiles`, `observeProfile`, `syncProfiles`, `createProfile`, `updateProfile`, `deleteProfile`).
         - Implemented 6 single-responsibility use cases with `@Inject`: `ObserveProfilesUseCase`, `ObserveProfileUseCase`, `SyncProfilesUseCase`, `CreateProfileUseCase`, `UpdateProfileUseCase`, and `DeleteProfileUseCase`.
         - Added unit tests in `ProfileUseCasesTest` covering all use cases with JUnit 5, MockK, and Turbine (9/9 tests passing, 100%).
      3. Data Layer (`:data:profile`):
         - Defined OpenAPI-compliant `ProfileApi` Retrofit endpoints (`GET /profiles`, `POST /profiles`, `GET /profiles/{id}`, `PUT /profiles/{id}`, `DELETE /profiles/{id}`) with DTOs (`ProfileDto`, `ProfileCreateRequest`, `ProfileUpdateRequest`).
         - Implemented `ProfileRepositoryImpl` with API-first mutations, atomic Room caching, error handling, and mappers (`toEntity()`, `toDomain()`).
         - Bound `ProfileRepository` in Hilt `ProfileDataModule`.
         - Added `ProfileRepositoryImplTest` covering API-first mutations, Room cache consistency, and error handling (100% passing).
      4. Presentation Layer (`:feature:profiles` & `:feature:dashboard`):
         - Added `ProfileUiModel` with `id: Int`, `linkedDeviceCount: Int`, `avatarInitial: String`, and `avatarColorIndex: Int`.
         - Added `ProfilesUiState` (with 6 standard UI states and dialog controls) and `ProfilesEvent` (one-off snackbar events).
         - Implemented `ProfilesViewModel` combining `ObserveProfilesUseCase` and `ObserveDevicesUseCase` to compute linked device counts; handling create, edit, protection toggle, and delete flows; and observing `AppSettingsRepository.boxBaseUrl`.
         - Built Material 3 Expressive `ProfilesScreen` featuring flat cards (`surfaceContainerLow`, 0dp elevation), child avatar circles with color indexing, protection switch (>= 48dp touch target), and accessible Create/Edit/Delete dialogs.
         - Decoupled `DashboardScreen` by adding `childrenTabContent: (@Composable () -> Unit)? = null` slot, keeping `:feature:dashboard` and `:feature:profiles` cleanly separated. Injected via `MainActivity.kt`.
         - Added full bilingual string resources in `values/strings.xml` and `values-bn/strings.xml`.
         - Added 10 unit tests in `ProfilesViewModelTest` (100% passing).
      5. Automated Quality Gates:
         - `:domain:profile:test`: 100% passing (Exit Code 0).
         - `:data:profile:testDebugUnitTest`: 100% passing (Exit Code 0).
         - `:feature:profiles:testDebugUnitTest`: 100% passing (Exit Code 0).
         - `:feature:dashboard:testDebugUnitTest`: 100% passing (Exit Code 0).
         - Full project `testDebugUnitTest` (723 tasks): 100% passed with zero regressions across all 29 modules (Exit Code 0).
         - Full project `:app:assembleDebug`: BUILD SUCCESSFUL (Exit Code 0).
    - **Why It Changed:** Workstream 5 of Master Plan v4.5 delivers the complete Child Profiles vertical slice with Room SSOT persistence, API-first mutations, reactive profile list and protection controls, dynamic linked devices counting, M3 Expressive presentation, bilingual localization, and 100% automated test pass rate across all layers.
    - **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
    - **Affected Tests:** `ProfileUseCasesTest`, `ProfileRepositoryImplTest`, `ProfilesViewModelTest`, `testDebugUnitTest`, `:app:assembleDebug`.
    - **Migration/Compatibility:** Room database migration from schema v1 to v2; fallback to destructive migration configured for safety.

    - **Workstream 7: Bedtime Schedules & Time Window Enforcement (FR-SCH-01 to FR-SCH-04):**
      - **Date:** 2026-10-17
      - **Decision/Reference:** Master Plan v4.5 Workstream 7, SRS `FR-SCH-01` to `FR-SCH-04` (Schedules, Cross-Midnight Windows, AdGuard DNS Integration).
      - **What Changed:**
        1. Backend Reconciliation & Schedule Inversion:
           - Updated `backend/app/services/policy_reconciliation_service.py` to compile AdGuard DNS rules only when schedules associated with a policy are active. Handled overnight cross-midnight windows (e.g. 21:30–07:00).
           - Hooked `reconcile_policies(db)` into CRUD schedule routes (`backend/app/api/v1/endpoints/schedules.py`).
        2. Android Room Offline-First Persistence (`:data:schedule`):
           - Implemented `ScheduleRepositoryImpl` using Room `ScheduleDao` as SSOT and Retrofit remote sync.
           - Added unit tests in `ScheduleRepositoryImplTest`.
        3. Commercial-Grade M3 Expressive Presentation (`:feature:schedules`):
           - Built `ScheduleFormBottomSheet.kt`: M3 ModalBottomSheet with 28dp rounded corners, 0dp elevation, quick-presets (Bedtime 21:30–07:00, Study 08:30–15:30, Dinner 18:30–20:30), day-of-week selection chips (>=48dp touch targets), dual time pickers, and cross-midnight overnight badge.
           - Redesigned `SchedulesScreen.kt`: flat tonal surfaces (`surfaceContainerLow`, 0dp elevation, 24dp shape), live status badges ("Active Now" / "Scheduled" / "Paused"), 48dp edit/delete touch targets, and empty preset cards.
           - Provided 100% complete bilingual localization across English (`values/strings.xml`) and Bengali (`values-bn/strings.xml`).
        4. Automated Quality Gates:
           - `:domain:schedule:testDebugUnitTest`: 100% passed.
           - `:data:schedule:testDebugUnitTest`: 100% passed.
           - `:feature:schedules:testDebugUnitTest`: 100% passed.
      - **Why It Changed:** Delivers the complete commercial-grade Bedtime Schedules vertical slice with local-first Room caching, backend policy reconciliation, and intuitive bedtime/study presets.
      - **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
      - **Affected Tests:** `ScheduleRepositoryImplTest`, `SchedulesViewModelTest`, `test_policy_reconciliation_service.py`.

    - **Workstream 8: DNS Activity Feed, Diagnostics & Release Hardening (FR-OBS-01 to FR-OBS-03, NFR-SEC-04):**
      - **Date:** 2026-10-17
      - **Decision/Reference:** Master Plan v4.5 Workstream 8, SRS `FR-OBS-01` to `FR-OBS-03`, `NFR-SEC-04`.
      - **What Changed:**
        1. Complete Local Admin Logout DB Sanitization:
           - Injected `LogoutLocalAdminUseCase` into `DashboardViewModel.kt`.
           - Wired `signOut()` to invoke `logoutLocalAdminUseCase()`, executing `database.clearAllTables()` and wiping encrypted local tokens on sign out.
           - Added unit test in `DashboardViewModelTest.kt` verifying `logoutLocalAdminUseCase` invocation.
        2. Backend Unit Test Suite Implementation:
           - Implemented `backend/tests/api/test_activity.py` for `/api/v1/activity/` and `/api/v1/activity/summary` query filtering, pagination, and aggregations.
           - Implemented `backend/tests/api/test_health.py` for public health endpoints and service checks.
           - Implemented `backend/tests/services/test_activity_service.py` for batch ingestion, retention pruning, query filtering, and summary statistics.
           - Implemented `backend/tests/services/test_activity_sync_service.py` for AdGuard log sync, device IP mappings, duplicate IP safety, and error handling.
           - Total backend test suite now 100% green (68/68 tests passed).
        3. Commercial Polish & Quality Gates:
           - Verified flat surfaces (0dp elevation), M3 Expressive tokens, bilingual parity, and >=48dp touch targets in `:feature:activity` and `:feature:settings`.
           - Executed unit tests for `:feature:dashboard`, `:feature:activity`, and `:feature:settings` (100% passing).
           - Executed full project `./gradlew.bat assembleDebug` (BUILD SUCCESSFUL, 918 actionable tasks).
      - **Why It Changed:** Completes Workstream 8 with end-to-end data sanitization, full backend test coverage, and production-grade Android diagnostics and activity feed.
      - **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
      - **Affected Tests:** `DashboardViewModelTest`, `test_activity.py`, `test_health.py`, `test_activity_service.py`, `test_activity_sync_service.py`, `ActivityViewModelTest`, `DiagnosticsViewModelTest`, `RouterDnsGuideViewModelTest`, `:app:assembleDebug`.
    - **2026-10-17 — Android UI/UX: Decouple Dashboard Tab Top Bars & Fix Screen Layouts**
      - **Decision/Reference:** Master Plan §3.2 (Decoupled Dashboard Tab Top App Bar Architecture).
      - **What Changed:**
        1. Decoupled Dashboard Tab Top App Bar:
           - In `DashboardScreen.kt`, outer topBar is suppressed for `CHILDREN`, `DEVICES`, and `ACTIVITY` tabs when inner tab contents are supplied, eliminating vertical double top bar duplication.
           - Inner screen tab containers now fill the viewport down to the bottom navigation bar (`padding(bottom = innerPadding.calculateBottomPadding())`).
        2. Children Profiles Screen (`ProfilesScreen.kt`):
           - Eliminated redundant `ProfilesHeaderSection` from the `LazyColumn`.
           - Equipped `ProfilesScreen` with a dedicated `NetNestTopAppBar` with title and refresh action.
           - Integrated `PullToRefreshBox` wrapping content with cards aligned to top.
           - Added bilingual string resource `profiles_refresh`.
        3. Network Devices Screen (`DevicesScreen.kt`):
           - Removed outer `Box(contentAlignment = Alignment.Center)` causing device list to be pushed into the vertical center of the screen when few devices existed.
           - Removed awkward wrapped subtitle/button row from `LazyColumn`.
           - Equipped `DevicesScreen` with dedicated `NetNestTopAppBar` with title and refresh action.
           - Integrated `PullToRefreshBox` wrapping content with cards aligned to top.
           - Added bilingual string resources `devices_title` ("Network Devices") and `devices_refresh`.
        4. DNS Activity Screen (`ActivityScreen.kt`):
           - Added refresh action `IconButton` to `NetNestTopAppBar`.
           - Added bilingual string resource `activity_refresh`.
        5. Build & Test Verification:
           - Executed unit tests for `:feature:dashboard`, `:feature:profiles`, `:feature:devices`, and `:feature:activity` (100% passing).
           - Executed `./gradlew.bat assembleDebug` (100% passing, 0 warnings as errors).
      - **Why It Changed:** Resolves user-reported double top bar defect and vertical list centering bug on physical Android devices.
      - **Affected Documents:** `docs/06-STATUS/CHANGELOG.md`.
      - **Affected Tests:** `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`, `:feature:activity:testDebugUnitTest`, `:app:assembleDebug`.

    - **2026-10-17 — Network Device Discovery Engine & Live Room Synchronization (FR-BOX-04, FR-DEV-01)**
      - **Decision/Reference:** Master Plan §3.3, ADR-017 (Room SSOT Offline-First Architecture), SRS `FR-BOX-04`, `FR-DEV-01`.
      - **What Changed:**
        1. Backend ARP & AdGuard Discovery Engine:
           - Built `backend/app/services/device_discovery_service.py` to parse Linux `/proc/net/arp` (and cross-platform `arp -a` fallback), filter incomplete entries/special IPs, correlate hostnames with AdGuard Home `/control/clients`, and upsert into SQLite `devices` table.
           - Handled AdGuard Home `null` clients responses via Pydantic `@field_validator(mode='before')`.
           - Handled `SecretStr` password unwrapping in `AdGuardClient` to prevent httpx BasicAuth type errors.
           - Implemented gateway detection (`get_default_gateway_ip`) and commercial-grade device categorization (Wi-Fi Router Gateway, Mobile Device, Desktop/Laptop PC, Smart TV).
           - Deployed directly to Debian VM (`192.168.0.171`) via SSH, purged legacy `Test Pixel 9` placeholder from `netnest.db`, and restarted `netnest-backend.service`.
           - Updated `backend/app/api/v1/endpoints/devices.py` with `auto_discover: bool = True` on `GET /api/v1/devices/` and added `POST /api/v1/devices/discover`.
           - Integrated discovery before activity sync in `backend/app/services/activity_sync_service.py`.
           - Fixed alembic environment database URL configuration in `backend/alembic/env.py`.
           - Implemented comprehensive pytest tests in `backend/tests/services/test_device_discovery_service.py` and `backend/tests/api/test_devices.py`.
        2. Android Device Remote & Repository Integration (`:data:device`, `:domain:device`):
           - Added `@POST("devices/discover") suspend fun discoverDevices()` to `DeviceApi.kt`.
           - Added `suspend fun discoverDevices(): Result<Unit>` to `DeviceRepository.kt` and implemented in `DeviceRepositoryImpl.kt` populating Room cache.
           - Implemented unit tests in `DeviceRepositoryImplTest.kt`.
        3. Automated Verification & Quality Gates:
           - Live Hardware Verification: 7 real hardware devices discovered live on LAN via SSH (`192.168.0.171`).
           - Backend Pytest Suite: **74/74 tests passing (100% green)**.
           - Android Device Module Tests: `:domain:device:test`, `:data:device:testDebugUnitTest`, `:feature:devices:testDebugUnitTest` (100% passing).
           - Full Android unit test suite (`testDebugUnitTest`): 100% passing across all 29 modules.
           - Full Android Gradle compilation (`assembleDebug`): **BUILD SUCCESSFUL**.
      - **Why It Changed:** Resolves defect where connected LAN devices were not detected or displayed on the Android Devices screen.
      - **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`, `docs/06-STATUS/TODO.md`.
      - **Affected Tests:** `test_device_discovery_service.py`, `test_devices.py`, `test_migrations.py`, `DeviceRepositoryImplTest`, `:feature:devices:testDebugUnitTest`, `:app:assembleDebug`.

  - **Commercial Multi-Vector Device Model Recognition & Expressive Presentation (`FR-DEV-01`, `FR-DEV-02`) (2026-10-17)**
      - **Reference:** Phase 8 Companion App Architecture & Commercial Hardware Recognition Specification.
      - **What Changed:**
        1. Multi-Vector Fingerprinting Engine (`backend/app/services/device_discovery_service.py`):
           - Implemented 6-tier discovery: UPnP SSDP XML descriptors, mDNS Bonjour TXT harvesting (AirPlay, HomeKit, Cast, Spotify), HTTP web banner probing (ports 80/8080/443), passive DNS telemetry, DHCP client names, and IEEE OUI hardware vendor tables.
           - Added `custom_name`, `brand`, `model`, `device_category`, `confidence_score` to Database model and API schemas.
           - Generated and applied Alembic migration `3f9911e8a912_device_model_recognition_fields.py`.
           - Preserved custom user renames across discovery cycles.
        2. Android Architecture (`:core:database`, `:domain:device`, `:data:device`, `:feature:devices`):
           - Upgraded Room database to version 5 with exported schema (`5.json`).
           - Redesigned `DeviceCard` with 44dp M3 Expressive category icon container, status dot, custom headline vs secondary model badge hierarchy.
           - Added vector drawables: phone, tv, pc, router, generic.
           - Fixed i18n `%1$s • %2$s` format strings in English and Bengali.
        3. Automated Verification & Deployment:
           - Live target deployment to Debian appliance (`192.168.0.171`) via SSH/SCP; verified active systemd service.
           - Backend Pytest Suite: **77/77 tests passing (100% green)**.
           - Android Device Unit Tests (`:data:device:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`): 100% passing.
           - Full Android build: `assembleDebug` passed with 0 errors.
      - **Why It Changed:** Delivers commercial-grade device model recognition, replacing generic identifiers with exact hardware models (e.g. `Tenda RX2LPro`, `LG Smart TV`) and intuitive custom name presentation.
      - **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`, `docs/06-STATUS/TODO.md`.
      - **Affected Tests:** `test_device_discovery_service.py`, `test_devices.py`, `DeviceRepositoryImplTest`, `DevicesViewModelTest`.

  - **Authoritative Global DNS Filtering ON/OFF & NetNest Box Profile Management (`FR-FLT-01`, `FR-BOX-07`) (2026-10-17)**
      - **Reference:** SRS v2.0 & Phase 8 Master Plan v5.0.
      - **What Changed:**
        1. **Backend & OpenAPI (`backend/app`, `openapi.yaml`):**
           - Implemented `set_protection` in `AdGuardHomeClient` contacting AdGuard Home `/control/dns_config`.
           - Added `SystemService` with atomic protection toggle and protection state query.
           - Added endpoints `GET /api/v1/system/filtering` and `PUT /api/v1/system/filtering`.
           - Added `filtering_enabled` field to `HealthResponse` schema and health service.
           - 88/88 backend pytest tests passing.
        2. **Android Domain & Data (`:domain:health`, `:data:health`):**
           - Added `filteringEnabled: Boolean` to `BoxHealth`.
           - Created `GetFilteringStatusUseCase` and `SetFilteringStatusUseCase`.
           - Added `SystemApi` Retrofit interface and implemented in `HealthRepositoryImpl`.
        3. **Android Presentation (`:feature:dashboard`, `:feature:settings`, `:app`):**
           - Integrated authoritative M3 `Switch` and loading indicator on Dashboard Box Card.
           - Implemented NetNest Box Profile screen (`BoxProfileScreen.kt`, `BoxProfileViewModel.kt`, `BoxProfileUiState.kt`):
             - Hardware details card (model, IP, DNS port 53, latency, last verified).
             - Global DNS filtering card with live switch.
             - Management tools (Diagnostics, Router DNS Guide).
             - Change Admin Passcode dialog with input validation and secure masking.
             - Disconnect session and Unpair box with destructive confirmation dialog.
           - Registered `BoxProfileRoute` in `MainActivity.kt`.
           - 100% bilingual parity in English and Bengali.
           - All unit tests across `:app`, `:feature:dashboard`, and `:feature:settings` passing. Full `assembleDebug` passing.
        4. **Live Target Deployment & Verification (`192.168.0.171`):**
           - Packaged and deployed backend to Debian VM via `scripts/deploy_backend.py`.
           - Verified live authenticated `GET` and `PUT` `/api/v1/system/filtering`.
           - Verified Layer 1 DNS filtering pause: `Resolve-DnsName tiktok.com` returned live public IP addresses when disabled, and blocked `0.0.0.0` / `::` when enabled.
      - **Why It Changed:** Enables parents to instantly pause DNS filtering network-wide from either the Dashboard or Box Profile screen without unpairing or disrupting device connections, and provides full lifecycle management of the NetNest Box.
      - **Affected Documents:** `docs/01-REQUIREMENTS/SRS.md`, `docs/07-AGILE/PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md`, `docs/03-IMPLEMENTATION/openapi.yaml`, `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`, `docs/06-STATUS/TODO.md`.
      - **Affected Tests:** `test_system.py`, `test_system_service.py`, `test_adguard_client.py`, `FilteringStatusUseCasesTest`, `HealthRepositoryImplTest`, `DashboardViewModelTest`, `BoxProfileViewModelTest`.

  - **Three-Layer Protection Priority & Production UI/UX Overhaul (`Workstream 11`) (2026-10-17)**
       - **Reference:** ARCH-UX-008, AGILE-PLAN-008, Master Plan v5.0.
       - **What Changed:**
         1. **Design System & M3 Expressive Primitives (`:core:ui`):**
            - Added `NetNestShapes` (`NetNestHeroShape` 24dp, `NetNestCardShape` 20dp, `NetNestChipShape` 12dp) integrated with `MaterialTheme.shapes`.
            - Implemented `NetNestCard` and `NetNestHeroCard` adhering strictly to M3 Expressive flat guidelines (0dp elevation, tonal surface containers, spring physics).
            - Built `NetNestInfoDialog` for parent-centric technical explanations (DNS filtering, Policy rules, Schedules, Diagnostics).
            - Created custom vector assets: `ic_shield`, `ic_schedule`, `ic_router`, `ic_dns`, `ic_health`, `ic_menu_book`.
         2. **More Tab Reorganization (`:feature:dashboard`):**
            - Replaced placeholder "Upcoming Features" with a 4-section production architecture:
              - Section 1: Protection & Policies (Bedtime & Schedules, Content Policies).
              - Section 2: Hardware & Router Setup (NetNest Box Profile, Router DNS Setup Guide).
              - Section 3: Diagnostics & Health (System Diagnostics).
              - Section 4: Parent Support & User Guide (User Guide dialog).
         3. **Layer 2 Policy Binding on Child Profiles (`:feature:profiles`):**
            - Injected `ObservePoliciesUseCase` into `ProfilesViewModel`.
            - Combined profiles, devices, and policies flows to map active `policyName` onto `ProfileUiModel`.
            - Added policy shield badge to `ProfileCard` with fallback to default policy.
            - Added unit tests in `ProfilesViewModelTest` verifying reactive policy mapping.
         4. **Layer 3 Schedules Polish (`:feature:schedules`):**
            - Extracted schedule form preset chips ("Bedtime", "Study Hours", "Family Dinner") into localized string resources.
         5. **100% Bilingual Parity & Verification:**
            - 100% string coverage across English (`values/strings.xml`) and Bengali (`values-bn/strings.xml`).
            - All Android unit tests passing (`testDebugUnitTest` 679/679 tasks, 100% green).
            - Full application build `assembleDebug` passing with zero compilation warnings or errors.
       - **Why It Changed:** Elevates the three core protection layers (DNS, Policies, Schedules) to primary focus across the existing 5 tabs without overcrowding, removes non-production placeholders, and provides parent-friendly explanations.
       - **Affected Documents:** `docs/02-ARCHITECTURE/ANDROID_SCREEN_INVENTORY_AND_UX_PLAN.md`, `docs/07-AGILE/PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md`, `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
       - **Affected Tests:** `ProfilesViewModelTest`, `ConnectBoxViewModelTest`, `DashboardViewModelTest`, `ScheduleViewModelTest`.

   - **Feature 1 (Policy-Based Filtering) & Feature 2 (Schedule-Based Filtering) End-to-End Implementation (2026-10-17)**
        - **Reference:** User Story 1 (Policy Filtering per Child & Device), User Story 2 (Schedule-Based Filtering per Child/Device), SRS v2.0, ADR-017.
        - **What Changed:**
          1. **Backend Policy Leakage Elimination & Isolation (`policy_reconciliation_service.py`):**
             - Fixed critical leakage where policies assigned to profiles or devices previously emitted global DNS rules (`||domain^`) blocking the entire household.
             - Profile-assigned and device-assigned policies now strictly emit client-targeted rules (`||domain^$client=<ip>`).
             - Device-specific policy overrides strictly take precedence over inherited profile policies. If a device has an override, only the override's rules are compiled for that device IP.
          2. **Automatic Policy Cloning & Schedule Isolation (`endpoints/schedules.py`, `schemas/schedule.py`):**
             - Added optional `target_profile_id` and `target_device_id` to schedule creation and updates.
             - Implemented `_clone_policy` helper. When a parent attaches or modifies a schedule for a specific child or device whose policy is currently shared, the backend automatically clones the policy, assigns the clone to that child/device, and attaches the schedule to the clone. This prevents schedule changes from leaking to other family members.
             - 24/7 enforcement preserved for policies without enabled schedules. Cross-midnight time window evaluation validated.
          3. **AdGuard Home Periodic Rule Reconciliation (`activity_sync.py`, `main.py`):**
             - Added 30-second reconciliation loop in Box systemd background sync (`activity_sync.py`) and FastAPI lifespan task (`main.py`). Active schedule transitions (start/end of downtime windows) automatically trigger DNS rule recompilation and push to AdGuard Home.
          4. **Device Override Reset Support (`endpoints/devices.py`):**
             - Added support for clearing `profile_id` and `override_policy_id` when passing non-positive integers (`<= 0`) or `null`.
          5. **Android Presentation & Domain Layers (`:feature:profiles`, `:feature:devices`, `:feature:schedules`):**
             - In `:feature:profiles`: Added M3 Expressive `FilterChip` policy selector to both Create and Edit child profile bottom sheets.
             - In `:feature:devices`: Added `AssignPolicyOverrideBottomSheet.kt` allowing parents to assign a custom policy override to an individual device or reset to inherit the child's profile policy. Added override badge to `DeviceCard` and dropdown menu action.
             - In `:feature:schedules`, `:domain:schedule`, `:data:schedule`: Added `targetProfileId` and `targetDeviceId` support.
          6. **100% Bilingual Parity & Verification:**
             - Full English (`res/values/strings.xml`) and Bengali (`res/values-bn/strings.xml`) string resources for all new bottom sheets, dialogs, badges, and messages.
             - Backend tests: 92/92 passed (100% green).
             - Android tests: full test suite `testDebugUnitTest` passed (679/679 tasks, 100% green).
             - Build verification: `assembleDebug` completed with 0 errors.
        - **Why It Changed:** Enables parents to apply distinct content filtering and schedules to individual children and devices with strict isolation, correct precedence, and automatic AdGuard Home DNS rule updates.
        - **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
        - **Affected Tests:** `test_policy_reconciliation_service.py`, `test_schedules.py`, `ProfilesViewModelTest`, `DevicesViewModelTest`, `SchedulesViewModelTest`.

    - **Schedule Pause / Temporary Overrides & Dashboard Layer 3 Live Schedule Status & Telemetry Grid (`Workstream 13`) (2026-10-17)**
        - **Reference:** `FR-SCH-02` (Schedule Pause / Temporary Overrides), `FR-ACT-02` (Real-Time Telemetry & Metric Summaries), SRS v2.0, ADR-017.
        - **What Changed:**
          1. **Backend Schedule Pause & Resume Engine (`app/models/schedule.py`, `app/schemas/schedule.py`, `endpoints/schedules.py`, `schedule_evaluator.py`):**
             - Added `paused_until` (nullable UTC datetime) to the `Schedule` model.
             - Generated and applied Alembic migration `4a1801c8d7e2_add_schedule_paused_until.py`.
             - Implemented authenticated endpoints: `POST /api/v1/schedules/{id}/pause` (accepting `duration_minutes` in body) and `POST /api/v1/schedules/{id}/resume`.
             - Updated `schedule_evaluator.py`: schedules with `paused_until > current_utc` are evaluated as inactive during their pause window, returning immediate internet access to affected devices.
             - Updated OpenAPI specification in `docs/03-IMPLEMENTATION/openapi.yaml`.
             - Pytest tests: `tests/api/test_schedules.py` and `tests/services/test_schedule_evaluator.py` (94/94 passing).
          2. **Android Database & Domain Layers (`:core:database`, `:domain:schedule`):**
             - Added `pausedUntil` column to `ScheduleEntity` in `:core:database` and exported Room DB v6 schema (`6.json`).
             - Extended `Schedule.kt` domain model with `pausedUntil: Long?`, `isPaused: Boolean`, `isCrossMidnight: Boolean`, and `isCurrentlyActive(nowMillis: Long): Boolean`.
             - Created `PauseScheduleUseCase` and `ResumeScheduleUseCase` in `:domain:schedule`.
             - Added unit tests in `ScheduleTest.kt` verifying normal daytime, cross-midnight, paused, and disabled states.
          3. **Android Data Layer (`:data:schedule`):**
             - Updated `ScheduleDto`, `ScheduleApi`, and `ScheduleRepositoryImpl` with network-to-cache pause/resume mapping and unit tests in `ScheduleRepositoryImplTest.kt`.
          4. **Android Schedules UI (`:feature:schedules`):**
             - Created `PauseScheduleDialog` with preset duration chips (15m, 30m, 1h, 2h) and >=48dp touch targets.
             - Added amber/tertiary container "Paused until HH:mm" banner on schedule cards with instant "Resume" action button and "Pause" dropdown option.
             - 100% bilingual string coverage in English (`values/strings.xml`) and Bengali (`values-bn/strings.xml`).
             - Updated unit tests in `SchedulesViewModelTest.kt`.
          5. **Dashboard Layer 3 Live Schedule Status Card & Telemetry Metrics Grid (`:feature:dashboard`):**
             - Injected `ObserveSchedulesUseCase`, `ObserveDevicesUseCase`, and `GetActivitySummaryUseCase` into `DashboardViewModel`.
             - On Home tab, rendered **Layer 3 Live Schedule Status Card**: Active alert ("Downtime Active: [Name] • Internet restricted until [Time]") or Paused status ("Downtime Paused • Temporary internet access granted until [Time]") with a quick "Manage" action navigating to Schedules screen.
             - On Home tab, rendered **Protection & Network Telemetry Metrics Grid**: Queries Today, Blocked Threats Today with calculated block rate percentage, and Protected Devices count (`protected / total`).
             - 100% bilingual string coverage in English and Bengali.
             - Added unit tests in `DashboardViewModelTest.kt` verifying active schedule calculation, paused schedule formatting, device counts, and query metrics ingestion.
          6. **Automated Verification:**
             - Backend pytest: 94/94 passing (100% green).
             - Android unit tests: full test suite `testDebugUnitTest` passed across all modules (471 unit tests across 24 modules, 682 Gradle tasks executed, 100% green).
             - Production debug build `assembleDebug` completed with 0 compilation warnings or errors.
        - **Why It Changed:** Enables parents to grant temporary bedtime/downtime grace periods (e.g., 30m or 1h) without disabling or modifying schedules, and surfaces live Layer 3 schedule state and network telemetry directly on the dashboard home screen.
        - **Affected Documents:** `docs/01-REQUIREMENTS/SRS.md`, `docs/03-IMPLEMENTATION/openapi.yaml`, `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
        - **Affected Tests:** `test_schedules.py`, `test_schedule_evaluator.py`, `ScheduleTest`, `ScheduleRepositoryImplTest`, `SchedulesViewModelTest`, `DashboardViewModelTest`.

    - **Parents-First Material 3 Expressive UI/UX Redesign across all 11 In-Scope Screens (`Workstream 14`) (2026-10-17)**
        - **Reference:** Parents-First Design Specification, `docs/04-DESIGN/ANDROID_UI_INVENTORY.txt`, Material 3 Expressive Flat Surface Architecture, SRS v2.0, ADR-017.
        - **What Changed:**
          1. **Authoritative Screen Inventory (`docs/04-DESIGN/ANDROID_UI_INVENTORY.txt`):**
             - Created exhaustive screen-by-screen inventory indexing all 11 in-scope screens across the 3 protection layers.
             - Documented routes, parent use cases, components, prototype adaptations & deliberate deviations, 6 core UI states, and M3 Expressive constraints.
          2. **Material 3 Expressive Flat Surface Architecture:**
             - Enforced 0dp elevation (`defaultElevation = 0.dp`) and zero drop shadows across all cards, dialogs, and bottom sheets.
             - Standardized container colors to tonal hierarchy (`surfaceContainerLow`, `surfaceContainer`, `surfaceContainerLowest`).
             - Updated corner radii to 20dp/24dp expressive shapes.
             - Maintained minimum 48dp x 48dp touch targets on all interactive controls.
          3. **Centered Top App Bar with NO Subtitle Enforcement:**
             - Enforced centered `NetNestSecondaryTopAppBar` with **NO subtitle** across all secondary screens (06–11: Policies, Bedtime/Schedules, Box Hardware Profile, Diagnostics, Router DNS Setup Guide, Connect Box).
          4. **Screen-by-Screen Implementations:**
             - *Screen 01 (Home / Dashboard):* Added Quick Pause Protection with 15m, 30m, 1h preset chips and instant resume; added 0dp hero card with Global DNS toggle; added unassigned devices alert banner; updated live telemetry metrics grid and 2x2 Protection Hub grid.
             - *Screen 02 (Children / Profiles):* Added Family Overview Header Card (20dp radius, 0dp elevation); updated `ProfileCard` (20dp radius, `surfaceContainerLow`, pastel avatar, protection pill, policy pill, device count badge, >= 48dp touch targets).
             - *Screen 03 (Devices):* Added `DeviceFilter` chips (`ALL`, `UNASSIGNED`, `ONLINE`, `PAUSED`) with live reactive counts; pinned unassigned devices alert banner; updated device cards to 20dp shape and 0dp elevation.
             - *Screen 04 (Activity Feed):* Updated event cards to 20dp shape, verified search bar, filter chips, and 0dp hero summary.
             - *Screen 05 (More Hub):* Restructured into 0dp `NetNestCard` groups with `NetNestSettingsRow` (>= 48dp) across Protection, Hardware, Diagnostics, Support, Legal, and About sections.
             - *Screen 06 (Policies):* Centered top bar (NO subtitle), 0dp elevation cards, 24dp `SafetyShieldsCard`, 24dp `ContentCategoriesCard`, 20dp `DomainRuleCard`.
             - *Screen 07 (Bedtime / Schedules):* Centered top bar (NO subtitle), 24dp `SchedulesHeroCard`, 24dp `ScheduleItemCard`, 28dp sheets/dialogs, 0dp elevation throughout.
             - *Screen 08 (Box Hardware Profile):* Centered top bar (NO subtitle), updated `HardwareIdentityCard`, `GlobalFilteringCard`, `ManagementToolsCard`, and `SessionManagementCard` to 20dp radius, `surfaceContainerLow`, and 0dp elevation.
             - *Screen 09 (Diagnostics):* Centered top bar (NO subtitle), 24dp hero status card with 0dp elevation, 20dp `SubsystemHealthCard` items with `surfaceContainerLow` and 0dp elevation.
             - *Screen 10 (Router DNS Setup Guide):* Centered top bar (NO subtitle), 20dp `BoxIpHighlightCard` with 0dp elevation, 20dp `StepCard` items with 0dp elevation and `surfaceContainerLow`, 20dp `VerificationSection` with 0dp elevation.
             - *Screen 11 (Connect Box):* Centered top bar (NO subtitle), 20dp step cards, 24dp auto-found candidate cards, 20dp hardware specs & passcode security cards, and 0dp elevation across all banners and cards.
          5. **100% Bilingual Parity:**
             - All strings extracted and synchronized across `values/strings.xml` and `values-bn/strings.xml`.
          6. **Automated Verification:**
             - Android unit tests: 100% passing across all 24 modules (684 Gradle tasks executed, Exit Code 0).
             - Production debug build: `assembleDebug` completed with 0 errors (918 Gradle tasks executed, Exit Code 0).
        - **Why It Changed:** Delivers a modern, clear, reassuring, and highly usable experience specifically tailored for parents, transforming NetNest from a technical network utility into a warm, protective family companion app.
        - **Affected Documents:** `docs/04-DESIGN/ANDROID_UI_INVENTORY.txt`, `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
        - **Affected Tests:** `DashboardViewModelTest`, `ProfilesViewModelTest`, `DevicesViewModelTest`, `PoliciesViewModelTest`, `SchedulesViewModelTest`, `BoxProfileViewModelTest`, `DiagnosticsViewModelTest`, `RouterDnsGuideViewModelTest`, `ConnectBoxViewModelTest`.

    - **NetNest Android Parents-First UI/UX Redesign Initiative (Phases 1–4 Complete) (2026-10-18)**
        - **Reference:** `session-ses_eb5e.md`, `docs/04-DESIGN/ANDROID_UI_INVENTORY.txt`, ADR-018 (5-tab navigation: Home | Family | Policies | Schedules | More).
        - **What Changed:**
          1. **Phase 1 (Navigation Architecture & Design Tokens):**
             - Implemented 5 permanent bottom tabs: Home, Family (segmented Children & Devices), Policies, Schedules, More.
             - Added new vector drawables for filled/outlined states: `ic_nav_family_*`, `ic_nav_policies_*`, `ic_nav_schedules_*`.
             - Created core flat UI components in `:core:ui`: `NetNestStatusPill`, `NetNestSectionHeader`, `NetNestGridCard`, `NetNestSettingsRow`, `NetNestHelpSheet`.
          2. **Phase 2 (Home Screen Redesign):**
             - Replaced hardcoded hex chips with semantic `NetNestStatusPill` badges.
             - Added unassigned devices callout banner with direct navigation to device assignment.
             - Added live Room-backed Family Glance horizontal scroll row with child avatars and protection status.
             - Added Recent Blocked Security Threats card querying live AdGuard blocked events.
             - 100% bilingual string coverage in English and Bengali.
          3. **Phase 3 (Family Tab Redesign — Children & Devices):**
             - Created `ChildDetailBottomSheet.kt` (:feature:profiles) with 28dp top corners, initials avatar, protection toggle (>=48dp touch target), policy inheritance explanation, linked devices list with status pills, edit/delete actions, and contextual help banner.
             - Created `DeviceDetailBottomSheet.kt` (:feature:devices) with 28dp top corners, category icon, headline + model, status pills, protection toggle, Network Info card (IP, MAC), Profile Assignment card, Filtering Policy card with override status, DNS Requirement notice banner, and rename/forget actions.
             - Connected click-to-open detail sheets on both ProfileCard and DeviceCard; added reactive Room state synchronization so detail sheets stay updated live.
             - 100% bilingual string parity across `values/strings.xml` and `values-bn/strings.xml`.
             - Automated Verification: `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`, and `:app:assembleDebug` all passing with zero errors.
          4. **Phase 4 (Policies Screen Redesign `[S-04]` & `[SH-03]`):**
             - Refactored `AddRuleBottomSheet.kt`: eliminated raw AdGuard syntax preview (`||domain^`) in favor of plain-language block/allow parent previews, removed hardcoded hex greens, and unified input validation.
             - Updated `PoliciesViewModel.kt`: added dependencies on `:domain:profile` and `:domain:device`, combined flows via `ObserveProfilesUseCase` and `ObserveDevicesUseCase` to produce `PolicyScopeUiModel` tracking assigned profile names, override device names (using friendly customName), and default policy state.
             - Updated `PoliciesScreen.kt`: converted `SafetyShieldsCard`, `ContentCategoriesCard`, and `DomainRuleCard` to flat `NetNestCard` (0dp elevation, flat borders); replaced custom surface chips with `NetNestStatusPill` using `NetNestStatusLevel` (`ONLINE`/`OFFLINE`); added `PolicyScopeCard` displaying clear protection scope; integrated `NetNestHelpSheet` explaining Shields, Categories, Rules, and Inheritance; updated delete rule confirmation dialog shape to 28dp.
             - Added 21 bilingual strings to `feature/policies/src/main/res/values/strings.xml` and `values-bn/strings.xml` with 100% key parity.
             - Automated Verification: 11/11 unit tests passing in `:feature:policies:testDebugUnitTest` (including new `policyScope` calculations) and `:app:assembleDebug` passed cleanly.
           5. **Phase 5 (Schedules Screen Redesign `[S-05]` & `[SH-04]`):**
              - Converted all cards and banners to NetNestCard (0dp elevation, tonal surfaces).
              - Integrated NetNestStatusPill across Active Now (ONLINE), Scheduled (NEUTRAL), Paused (WARNING), and Disabled (OFFLINE).
              - Added plain-language overnight and daytime timing explanations.
              - Added policy consequence summary row explaining what happens during downtime.
              - Added parent-friendly days summary with 7-day circular chips.
              - Added NetNestHelpSheet explaining Downtime, Active vs Scheduled, Overnight Windows, and Temporary Pauses.
              - Updated delete schedule confirmation dialog with 28dp shape and consequence warning.
              - 100% bilingual parity across EN and BN with 18 synchronized strings.
              - Automated Verification: :feature:schedules:testDebugUnitTest and assembleDebug passed cleanly.
           6. **Phase 6 (Activity Feed Screen `[S-06]` & Scoped Backend Deletion):**
              - Implemented authenticated `DELETE /api/v1/activity` endpoint with scoped deletion (all, device, profile) in FastAPI and `activity_service.py`.
              - Added `profile_id` query filtering to `GET /api/v1/activity` and `GET /api/v1/activity/summary`.
              - Added `ClearActivityUseCase` in `:domain:activity` and implemented `clearActivity` across `ActivityRepository`, `ActivityApi`, and `ActivityRepositoryImpl`.
              - Redesigned `ActivityScreen.kt` with flat 0dp `NetNestCard`, `NetNestStatusPill` (`ONLINE`/`OFFLINE`), Child and Device filter chips with `ic_router`, top app bar Delete action with M3 confirmation `AlertDialog` (28dp shape, >=48dp touch targets), and `NetNestHelpSheet` explaining 30-day appliance retention and in-memory Android architecture per ADR-017.
              - 100% bilingual string parity across EN and BN with 14 new keys.
              - Automated Verification: Backend pytest 96/96 passing, :domain:activity:testDebugUnitTest, :data:activity:testDebugUnitTest, :feature:activity:testDebugUnitTest, and assembleDebug passed cleanly.
           7. **Phase 7 (More Tab Hub [S-07] & Parent User Guide [S-08/SH-06]):**
              - Redesigned MoreTabContent in DashboardScreen.kt using a 2-column NetNestGridCard layout for secondary tools: Activity Feed, Box Hardware Profile, System Diagnostics, and Router DNS Setup Guide.
              - Added a full-width hero NetNestGridCard for the Parent User Guide opening ParentUserGuideSheet.kt.
              - Eliminated redundant Policies and Schedules rows from the More tab (both are now permanent bottom tabs). Removed dead private NetNestSettingsRow declaration.
              - Implemented SignOutConfirmDialog [NEW-D-11] with M3 AlertDialog (28dp shape, 0dp elevation, >=48dp touch targets, error-styled confirm button).
              - Created ParentUserGuideSheet.kt [S-08/SH-06] with 28dp top sheet shape, 0dp elevation, and structured GuideTopicCard components explaining: 3 Protection Layers, Safety Shields & Categories, Bedtime Routines & Quick Pause, Router DNS & Bypass Prevention, and Appliance & Connection Help.
              - 100% bilingual string parity across EN and BN with 18 new keys.
              - Automated Verification: :feature:dashboard:testDebugUnitTest passed (99 tasks); :feature:settings:testDebugUnitTest passed; :app:assembleDebug passed cleanly in 13s (621 tasks).
           8. **Phase 8 (Secondary Detail Screens Redesign [S-08]–[S-11]):**
              - *Box Profile [S-08]:* Converted to flat NetNestCard (0dp elevation, tonal surfaces); replaced hardcoded hex chips with NetNestStatusPill (ONLINE / WARNING); added qualitative latency framing (<25ms Fast & Responsive, 25-60ms Good Response, >60ms Elevated Latency); isolated DangerZoneCard with error-tinted tonal container and clear consequence warning; updated ChangePasscodeDialog and UnpairConfirmationDialog with 28dp shape and >=48dp touch target actions.
              - *System Diagnostics [S-09]:* HeroStatusCard converted to M3 Expressive tonal containers; NetNestStatusPill integrated across all 4 subsystems (API, AdGuard, DNS, Memory/Storage); actionable troubleshooting guidance added for degraded or offline subsystems; qualitative latency labels integrated in telemetry.
              - *Router DNS Setup Guide [S-10]:* Added visual copied confirmation feedback with checkmark icon and toggle text; added ReassuranceCard explaining safety of DNS changes, zero impact on Wi-Fi passwords, and revertability; enforced >=48dp touch target height on StepCard toggle button; semantic M3 tokens for completion badges.
              - *Connect / Pair NetNest Box [S-11]:* Added Hardware Security Reassurance card in AdminAuthBottomSheet [SH-01] explaining why local credentials protect children's settings; added Celebration & Guidance card in ConnectBoxScreen reinforcing success with immediate next steps; removed hardcoded hex colors and enforced flat cards.
              - *100% Bilingual Parity:* All new strings across :feature:settings and :feature:setup synchronized in values/strings.xml and values-bn/strings.xml.
              - *Automated Verification:* :feature:settings:testDebugUnitTest passed (67 tasks); :feature:setup:testDebugUnitTest passed (92 tasks); :app:assembleDebug passed (BUILD SUCCESSFUL in 9s).
           9. **Phase 9 (Comprehensive Bilingual Parity & Accessibility Audit):**
              - *100% Bilingual Parity:* Audited all 11 Android modules (app, core:ui, feature:activity, feature:auth, feature:dashboard, feature:devices, feature:policies, feature:profiles, feature:schedules, feature:settings, feature:setup); verified 100% key parity across all 922 localized string resources between values/strings.xml and values-bn/strings.xml.
              - *Cross-Cutting UI Defect Resolution:* Fixed NetNestLogo hardcoded contentDescription with localized netnest_logo_content_description; verified all 10 inventory cross-cutting defects 100% resolved.
              - *Accessibility Touch Targets:* Enforced >=48dp x 48dp minimum interactive bounds on all buttons, dialog actions, bottom sheet controls, and error banner dismiss buttons across the app.
              - *Automated Verification:* 682/682 Android unit tests passing in testDebugUnitTest; full assembleDebug completed cleanly with 0 errors; 96/96 backend pytest tests passing.
            10. **Phase 10 (NetNest Box Dedicated Unreachable Card Redesign):**
               - *Dedicated Appliance Hero Surface:* Replaced generic error banner and isolated action buttons with a purpose-built `NetNestBoxUnreachableCard` adhering to M3 Expressive (0dp elevation, `RoundedCornerShape(24.dp)`, `surfaceContainer` color).
               - *Hardware Identity & Status Badges:* Features 3D hardware appliance visual (`img_netnest_box`), box title, display hostname/IP, `NetNestStatusPill` with `OFFLINE` status, and `DNS Active` cached protection pill.
               - *Parental Reassurance Sub-Surface:* Integrated tonal container with `ic_shield_check` explaining that local router DNS protection remains fully active and internet access is intact, relieving parent panic.
               - *Physical Diagnostic Checklist:* Added structured 3-point troubleshooting checklist with dedicated icons (`ic_power`, `ic_ethernet`, `ic_wifi`) for power LED, router Ethernet cable, and Wi-Fi connection.
               - *Action Button Ergonomics:* Responsive $\ge 48\text{dp}$ touch targets for "Retry Connection" (with `CircularProgressIndicator` during reachability checks) and "Manage Box Profile" / Settings.
               - *100% Bilingual Parity:* Added and synchronized 7 new keys in `values/strings.xml` and `values-bn/strings.xml`.
               - *Automated Verification:* `:feature:dashboard:testDebugUnitTest` passed (99 tasks); full `:app:assembleDebug` passed cleanly in 19s (621 tasks).
        - **Why It Changed:** Delivers a comprehensive parents-first family protection experience where parents can easily inspect each child's protection and devices, understand policy inheritance and overrides, configure schedules with clear consequences, and view and securely clear activity logs with scoped deletion, and manage hardware diagnostics and setup with reassuring, parent-friendly guidance.
        - **Affected Documents:** `docs/04-DESIGN/ANDROID_UI_INVENTORY.txt`, `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
        - **Affected Tests:** `DashboardConnectedStateStringsTest`.

             11. **Phase 11 (Three Protection Layers & SRS Compliance Implementation):**
                - *Layer 1 & Layer 2 Safety Shields Enforcement:* Added `SAFE_SEARCH_REWRITES` and `SAFE_BROWSING_DOMAINS` to `policy_reconciliation_service.py`. When `safe_search_enabled` is active, compiles AdGuard DNS rewrites (`$dnsrewrite`) for Google, Bing, DuckDuckGo, and YouTube (client-targeted or global). When `safe_browsing_enabled` is active, compiles threat intelligence blocks for known malware/phishing domains. When `parental_control_enabled` is active, compiles adult category blocks. Updated `policy_evaluator.py` to evaluate policy-level safety shields against domain and categories.
                - *Database Engine Foreign Keys Pragma:* Registered SQLAlchemy `@event.listens_for(Engine, "connect")` in `database.py` to execute `PRAGMA foreign_keys = ON;` on all SQLite connections, guaranteeing engine-level foreign key constraints (`ON DELETE SET NULL` on `devices.profile_id` upon profile deletion).
                - *Room SSOT Local Profile Unassignment:* Added `unassignProfile(profileId)` query in Android `DeviceDao` and integrated with `ProfileRepositoryImpl.deleteProfile()`, ensuring cached devices in Room immediately reflect the unassigned state upon profile deletion.
                - *Automated Verification:* 102/102 backend pytest tests passing (100% green); 682/682 Android unit test tasks passing (100% green); production debug APK built via `assembleDebug` in 24s with 0 errors.

## 1.10 — Phase 12: Home Dashboard Redesign (Prototype-Driven, Production Grade)

- **Date:** 2026-10-27
- **Decision/Reference:** ADR-018 (five-tab IA: Home | Family | Policies | Schedules | More), DD-006 (honest DNS claims), `PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md`, M3 Expressive flat-surface rules, and the two parent-supplied Home prototypes.
- **What Changed:**
  1. **Backend contract (`backend/app/api/v1/endpoints/`, `docs/03-IMPLEMENTATION/openapi.yaml`):** Added `GET /api/v1/activity/timeseries?range=today|7d&bucket=hour|day&tz=<IANA>`, `GET /api/v1/system/info`, `POST /api/v1/system/filtering/pause {duration_minutes}` and `POST /api/v1/system/filtering/resume`. Pause persists `filtering_paused_until` and is auto-resumed by the existing 30s reconciler; re-enabling filtering clears any pending pause. Latency is a median of three real `localhost:53` probes and returns `null` on failure (never a fabricated `0`). Repaired `openapi.yaml` in the same change set (26 paths / 40 operations, zero `$ref` drift).
  2. **Room v7 (`:core:database`):** Added `TrafficBucketEntity`, `TrafficSeriesMetaEntity`, and `TrafficDao`; added `MIGRATION_6_7` in `Migrations.kt` and wired `ALL_MIGRATIONS` through `DatabaseModule`. `fallbackToDestructiveMigration()` is now gated to `BuildConfig.DEBUG`, so release upgrades must migrate. Exported `schemas/7.json`.
  3. **Domain/data (`:domain:activity`, `:data:activity`, `:domain:health`, `:data:health`):** New traffic model (`TrafficRange`, `TrafficBucket`, `TrafficSeries`, `isStale`, `chartBuckets`, `DEFAULT_CHART_GROUP_SIZE = 3`) and a Room-backed repository that paints from cache first. Added `FilteringState`, `BoxSystemInfo`, plus pause/resume/system-info use cases and Retrofit contracts.
  4. **Design system (`:core:ui`):** Added `NetNestTrafficChart` (+`NetNestChartBar`, `NetNestTrafficChartLegend`), `NetNestLayerRow`, `NetNestStatRow` (+`NetNestStat`), `NetNestAttentionBanner`, `NetNestFeedRow` (+`NetNestFeedBadge`), and an optional `onClick` on `NetNestCard` (clickable Card overload, 0dp elevation preserved).
  5. **Home UI (`:feature:dashboard`):** Rebuilt `HomeTabContent` into: Box strip (identity, reachability, LAN/port meta, latency, live filtering switch, timed pause) → single "Needs attention" banner → Protection layers L1/L2/L3 → Network today (4 metrics + 8×3h chart) → Family → Active schedules → Recently blocked (4) → DNS boundary note. Added `HomeUnpairedCard`, `HomeBoxProtectionStrip`, `HomeAttentionBanner`, `HomeProtectionLayers`, `HomeNetworkToday`, `HomeFamilySection`, `HomeActiveSchedules`, `HomeRecentRequests`, `HomeDnsBoundaryNote` and time/label helpers.
  6. **State (`DashboardViewModel`/`DashboardUiState`):** Observes traffic, policies, schedules and system info; owns `pauseProtection`/`resumeProtection`; `toggleGlobalFiltering` clears the pause window on enable and re-reads authoritative filtering state. Cached snapshots are never presented as live (`isStale` + "Cached · as of HH:mm"); the 60s freshness ticker lives in the composable, not the ViewModel.
  7. **i18n:** 46 new keys per locale; `values/strings.xml` and `values-bn/strings.xml` at 206 keys each with zero missing/extra/duplicate keys, zero placeholder mismatches, and no empty Bengali values.
- **Why It Changed:** The previous Home stacked counts and cards without answering a parent's three questions in order: is protection on, who is covered, and what happened today. The redesign follows the supplied prototypes but keeps only claims the box can actually prove — the prototype's "filtering efficacy %" and "peak protection" were dropped, the 4-tab prototype bar was rejected in favour of ADR-018's five tabs, no child age is shown (NetNest has no age field), and the DNS boundary note makes the DD-006 limits explicit.
- **Affected Documents:** `docs/03-IMPLEMENTATION/openapi.yaml`, `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `DashboardViewModelTest` (45 tests, 9 new for Home, plus switch-clears-pause), `Migration6To7Test` (`:core:database:connectedDebugAndroidTest` — 2/2 passed on `Pixel 9 - 17`, 2026-10-27), `ActivityViewModelTest` and other `ActivityRepository` fakes updated for the new interface methods. Repo-wide `testDebugUnitTest`: 509 tests, 0 failures. Backend pytest: 117/117.
- **Migration/Compatibility:** Room 6 → 7 is a real, additive migration (new tables only); proven by `Migration6To7Test` against a real device runtime, so existing profiles, devices, policies, schedules and activity survive the upgrade. The destructive fallback now applies to debug builds only. Debug APK rebuilt (`app-debug.apk`, 20 MB) with zero Kotlin `e:`/`w:` output. Physical-device acceptance of the new Home is still outstanding.

## 1.11 — App-Wide 12-Hour Clock (AM/PM)

- **Date:** 2026-10-27
- **Decision/Reference:** M3 Expressive typography, bilingual EN/BN parity, product rule that parents read "9:30 PM" faster than "21:30".
- **What Changed:**
  1. **New shared formatter (`:core:common/src/main/java/com/vibedevs3/netnest/core/common/time/NetNestTimeFormat.kt`):** Single source of truth for every clock NetNest renders. Always 12-hour with an explicit AM/PM marker, never zero-pads the hour ("9:05 PM"), forces Latin digits (`DecimalStyle.STANDARD`) so a Bangla device does not render "৯:০৫" next to Latin numbers coming from string resources, upper-cases locale day-period markers (`en-GB` "am"/"pm" → "AM"/"PM"), and returns unparsable input verbatim instead of throwing. Formatters are immutable, cached per (pattern, locale), and thread-safe. API surface: `formatClock`, `formatClockWithSeconds`, `formatClockAndDate`, `formatHourLabel`, `formatIsoClock(WithSeconds)`, `formatWallClock`, `formatWallClockRange`.
  2. **Call sites migrated:** Home pause strip + protection-layer pause label (`formatIsoClock`), chart freshness label (`formatClock`), chart axis ticks (`formatHourLabel` → "3 PM" instead of "03"), Home active-schedule window and end time (`formatWallClockRange`/`formatWallClock`), recently-blocked rows (`formatIsoClock`), Schedules list start/end/window/pause expiry and the form's time cards (`formatWallClock*`), Activity log rows (`formatIsoClockWithSeconds`), and the Diagnostics "last checked" stamp (`formatClockAndDate`, replacing a legacy `SimpleDateFormat`). All private per-screen formatters were deleted.
  3. **Schedule time picker (`ScheduleFormBottomSheet`):** `is24Hour` is now `false` so the picker matches the 12-hour rows the user will see afterwards.
  4. **Chart axis fit (`NetNestTrafficChart`):** axis ticks use `TextAutoSize.StepBased(8.sp..11.sp)`, so a wider "12 AM" tick shrinks instead of clipping on narrow screens.
  5. **Unrelated lint unblock (`RouterDnsGuideScreen`):** the copy-IP toast resolves its message with `stringResource` in composition instead of `context.getString` inside the click lambda, clearing a pre-existing `LocalContextGetResourceValueCall` lint error that aborted `:feature:settings:lintDebug`.
  6. **API timestamps are now unambiguous instants (blocker found while verifying on device):** SQLite has no timezone type, so `activity_events.timestamp` and `schedules.paused_until`/`created_at`/`updated_at` are stored as **naive UTC** and were serialised as `"2026-10-27T16:18:44.429672"` — an ISO-8601 string with no offset, which `OffsetDateTime`/`Instant` reject. The Activity feed therefore printed raw ISO instead of any clock time (a pre-existing bug, not a regression), and a schedule pause would have parsed to "now" and looked already expired. Added `app/schemas/common.py` (`as_utc`/`as_utc_optional`) and `after` field validators on `ActivityEventResponse.timestamp` and `ScheduleResponse.paused_until`/`created_at`/`updated_at`, so every datetime crossing the API boundary carries a `Z` offset while the Python value stays a `datetime` (internal `model_dump()` callers such as the batch ingest path are unaffected). `NetNestTimeFormat.parseIso` additionally tolerates a naive timestamp by reading it as UTC, so a box that has not been redeployed still renders a correct 12-hour clock instead of leaking raw ISO. `openapi.yaml` now documents the offset guarantee on `ActivityEventResponse.timestamp`.
- **Why It Changed:** Every screen formatted times independently — `HH:mm` patterns in the ViewModel, `FormatStyle.SHORT`/`MEDIUM` in the activity feed (device-locale dependent, so 24-hour on many phones), `SimpleDateFormat` in Diagnostics and raw `HH:mm` strings straight from the API in Schedules. The dashboard showed "21:30", the picker was 24-hour, and the same schedule could appear differently in two tabs. A single formatter makes the 12-hour contract enforceable and testable in one place. Verifying it on a real device exposed that the activity feed never had a parseable timestamp to format at all.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/TODO.md`, `docs/06-STATUS/CHANGELOG.md`, `docs/03-IMPLEMENTATION/openapi.yaml`.
- **Affected Tests:** New `NetNestTimeFormatTest` (22 tests: midnight/noon edges, no-zero-pad, all 24 hours carry a marker and a 1–12 hour, `en-GB` marker normalisation, Latin digits under `bn-BD`, ISO with `Z`/offset, naive-UTC tolerance, seconds variant, verbatim fallback, 12h wall-clock parsing incl. seconds and invalid input, en-dash range, compact hour ticks, date suffix, concurrent cache use). `SchedulesViewModelTest` and `DashboardViewModelTest` pin `Locale.US` per test and now assert 12-hour output ("9:30 PM – 7:00 AM", "11:59 PM"). Backend: `test_activity_timestamp_is_an_unambiguous_utc_instant` and pause-window assertions in `test_pause_and_resume_schedule` lock the offset guarantee. Repo-wide `testDebugUnitTest`: 531 tests, 0 failures, 0 errors (509 baseline + 22). Backend `pytest`: 118 passed.
- **Migration/Compatibility:** Display and serialisation only — no Room schema change and no storage change (`activity_events`/`schedules` rows keep their existing naive-UTC text format, so indexes, ordering and range comparisons are untouched). Schedules still travel as `HH:mm`; formatting happens at the display boundary. `assembleDebug` clean (zero Kotlin `e:`/`w:`), lint clean for `:core:common`, `:core:ui`, `:feature:dashboard`, `:feature:schedules`, `:feature:activity`, `:feature:settings`. Backend redeployed to the box and verified live: `GET /api/v1/activity/` now returns `2026-10-27T16:27:51.669879Z`, `GET /api/v1/schedules/` returns `...Z`, and timeseries buckets still carry their local `+06:00` offset.

## 1.12 — Dashboard / Home Screen Material 3 Expressive Redesign

- **Date:** 2026-10-28
- **Decision/Reference:** User-approved prototype specification (`media_1793123310664_4b912ab4.png`), Material 3 Expressive design tokens, strict boundary preservation (Top App Bar, NetNest Box Protection Strip, and Bottom Nav Bar untouched), zero mock data, zero hardcoded colors, bilingual EN/BN parity.
- **What Changed:**
  1. **HomeFamilyProfilesSection:** Implemented horizontal family member carousel with active and bedtime status dots, assigned device count, and an interactive "Edit Rules" CTA linked to family/policy management. When empty, renders an M3 empty state with "Add Profile" action.
  2. **HomeDnsTrafficHeroCard:** High-expression card featuring live query counters, blocked pill badge, real 8-bar query density chart driven by Room-persisted `TrafficSeries.chartBuckets(groupSize = 3)`, dynamic filtering efficacy percentage calculated from actual query metrics, and real active bedtime transition indicator.
  3. **HomeActiveSchedulesSection:** Schedule routine card with midnight-crossing indicator ("Crosses midnight"), routine time window, target summary ("All Family Profiles"), "Schedule active" badge, and interactive toggle switch wired to `ToggleScheduleUseCase`. When no schedules exist, displays an M3 empty state card with a "Manage" action.
  4. **HomeRecentDnsRequestsSection:** Interactive list of recent DNS requests (blocked and allowed) with domain, client/profile label resolved from real registered devices, rule tag, and "Rule" / "Info" action buttons, plus "View live log" navigation. Displays an M3 empty state card when no queries are recorded.
  5. **HomeDnsBoundaryCard:** Clear footnote explaining DNS filtering boundaries without Wi-Fi disconnection or router backhaul interruption.
  6. **Zero Mock Data & Real Data Binding:** Completely purged fake metrics (`1248L`, `42L`, hardcoded 6-bar slots, fake "Leo & Emma" schedule, fake "tiktok.com" / "Leo's iPad" requests). All UI widgets consume live Room flows and backend responses via domain use cases.
  7. **Zero Hardcoded Colors:** Converted all visual elements to `MaterialTheme.colorScheme` tokens and `MaterialTheme.netnestExtendedColors`.
  8. **Data & ViewModels:** Extended `DashboardViewModel` with `toggleSchedule()`, mapped schedule midnight-crossing and target summaries, populated recent DNS requests and efficacy metrics.
  9. **i18n:** Added 21 new string resources with 100% bilingual parity between `values/strings.xml` and `values-bn/strings.xml` (including `dashboard_home_add_child_profile_button`).
  10. **Zero Card Borders (M3 Expressive Compliance):** Removed all `BorderStroke` borders from every card, stat box, chart container, and schedule/request row. Visual grouping now relies strictly on tonal surface contrast (`surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`) and corner geometry (18.dp to 28.dp).
  11. **"Add Child Profile" Button:** Added full-width pill button (`RoundedCornerShape(24.dp)`) directly below the family profile carousel with `ic_person_add` icon, navigating to child profile creation. Removed redundant inner spacer and unified internal section spacing to 10.dp (with 20.dp inter-section spacing) so the button is tightly bound to the Family Profiles section without excessive top padding.
  12. **Domain Name Truncation:** Set `modifier = Modifier.weight(1f)`, `maxLines = 1`, and `overflow = TextOverflow.Ellipsis` on domain names in `HomeRecentDnsRequestsSection` so long domains truncate cleanly before the status badge.
- **Why It Changed:** The user requested a complete functional redesign of the Dashboard/Home screen matching their Material 3 Expressive prototype, while keeping the top bar, bottom bar, and NetNest box status strip untouched.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`, `docs/06-STATUS/TODO.md`.
- **Affected Tests:** Updated `DashboardConnectedStateStringsTest` and `DashboardViewModelTest` (61 tests passing in `:feature:dashboard:testDebugUnitTest`). Full application `assembleDebug` completed with 0 errors.

## 1.13 — Add Child Profile Bottom Sheet / Modal

- **Date:** 2026-10-28
- **Decision/Reference:** User-approved technical plan (`add_child_profile_plan.md`), Material 3 Expressive styling, zero hardcoded colors, zero card borders, 100% bilingual parity.
- **What Changed:**
  1. **AddChildProfileBottomSheet:** Created a new M3 `ModalBottomSheet` with drag handle and 28.dp rounded top corners, perfectly mirroring the Dashboard visual hierarchy.
  2. **Profile Picture / Avatar:** 76.dp interactive avatar preview with initial letter generation, color palette swatches, and integration with Android's system photo picker (`PickVisualMedia`).
  3. **Name & Validation:** Name text field with `ic_person` leading icon and validation preventing empty submissions.
  4. **Age Stage Selector:** 3 selectable age stage cards (Toddler 0-5, Kid 6-12, Teen 13-17) with animated background/text color transitions.
  5. **Device Assignment:** Live household device assignment list with device category icons, IP addresses, assignment status badges, and interactive checkboxes.
  6. **ViewModel & Domain Integration:** Extended `DashboardViewModel` with `onOpenAddChildProfile`, `onDismissAddChildProfile`, `toggleDeviceAssignment`, and `createChildProfile`, injecting `CreateProfileUseCase` and `UpdateDeviceUseCase`. Device assignments are persisted automatically upon profile creation.
  7. **Screen Wiring:** Wired the "Add Child Profile" button in `HomeFamilyProfilesSection` to launch the sheet without altering dashboard scroll state or navigation tabs. Success snackbar displayed upon completion.
  8. **Localization:** Added 28 localized string resources in both English (`values/strings.xml`) and Bengali (`values-bn/strings.xml`).
  9. **Testing:** Updated `DashboardConnectedStateStringsTest` and added 5 new unit tests in `DashboardViewModelTest` (66/66 tests passing).
- **Why It Changed:** The "Add Child Profile" button on the Dashboard now provides an intuitive, in-place workflow for parents to create child profiles and assign household devices without navigating away from the dashboard.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`, `docs/06-STATUS/TODO.md`.
- **Affected Tests:** `DashboardConnectedStateStringsTest`, `DashboardViewModelTest` (66 tests passing in `:feature:dashboard:testDebugUnitTest`). App `assembleDebug` clean.

## 1.14 — Fix Add Child Profile Device Discovery & Submission

- **Date:** 2026-10-28
- **Decision/Reference:** TDD bugfix for Add Child Profile bottom sheet device list and submission action.
- **What Changed:**
  1. **Device Discovery & Sync:** Added `SyncDevicesUseCase` into `DashboardViewModel`. Automated device syncing whenever the appliance becomes reachable and when `onOpenAddChildProfile` is invoked.
  2. **Dynamic Live Device List:** Updated `updateFamilyAndDeviceState()` to dynamically refresh `assignableDevices` while the bottom sheet is open whenever Room emits device changes, preserving user checkbox selections.
  3. **Hilt Constructor Injection Fix:** Promoted `createProfileUseCase` and `updateDeviceUseCase` from nullable default parameters to standard non-nullable `@Inject constructor` dependencies, ensuring Hilt reliably injects both use cases in production.
  4. **Inline Error Feedback:** Added `errorMessage` parameter and M3 error container banner inside `AddChildProfileBottomSheet` so server/network errors are immediately visible to users inside the modal window.
  5. **Regression Tests:** Added 2 new TDD regression tests in `DashboardViewModelTest` asserting device sync triggering, dynamic emission mapping, and profile creation flow.
- **Why It Changed:** Resolves user-reported bugs where devices were not visible in the Assign Devices section (Room was not synced from backend) and tapping Create Child Profile appeared non-responsive due to missing DI resolution and hidden snackbar feedback.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`, `docs/06-STATUS/TODO.md`.
- **Affected Tests:** `DashboardViewModelTest` (68 tests passing in `:feature:dashboard:testDebugUnitTest`). Full application `assembleDebug` clean.

## 1.15 — 4-Tab Navigation Restructure & Child-Specific Policy/Schedule Architecture

- **Date:** 2026-10-29
- **Decision/Reference:** User-approved technical plan (`nav-restructure-plan.md`), removal of global policy/schedule screens, separation of Children and Devices tabs, child-profile-specific policy and schedule blocking.
- **What Changed:**
  1. **Bottom Navigation Restructure:** Replaced 5-tab enum with 4 tabs (`HOME`, `CHILD`, `DEVICES`, `MORE`). Removed global `POLICIES` and `SCHEDULES` destinations from bottom navigation.
  2. **Decoupled Children & Devices:** Removed `FamilySegment` switcher and segmented state; Children (`ProfilesScreen`) and Devices (`DevicesScreen`) are now top-level destinations mapped to `CHILD` and `DEVICES` bottom bar tabs.
  3. **Dedicated Child Profile Screen (`ChildProfileScreen`):** Created full-screen M3 Expressive destination (`ChildProfileDetailRoute(profileId: Int)`) in `:feature:profiles`:
     - Header card with child identity, protection switch, and profile stats.
     - Assigned devices list with IP address and hardware category icons.
     - Per-child content filtering rules with category block toggles (Adult, Social, Gaming) and custom domain rules list (add/remove custom domain blocks).
     - Per-child downtime schedules list (create, toggle, delete) scoped to the child's assigned policy.
  4. **Child Card Click-Through:** Tapping a child profile card on `ProfilesScreen` now navigates directly to `ChildProfileScreen`.
  5. **Navigation Wiring:** Updated `MainActivity.kt` and `DashboardScreen.kt` to assemble the new 4-tab bar and register `composable<ChildProfileDetailRoute>` in the Navigation 3 graph.
  6. **Localization:** Added bilingual strings in both `values/strings.xml` and `values-bn/strings.xml` for all new screens, tabs, category toggles, domain dialogs, and schedule dialogs.
  7. **Testing:** Added comprehensive unit test suite in `ChildProfileViewModelTest` (testing profile observation, category rules, domain rules, schedule actions) and updated `DashboardViewModelTest` and `DashboardTabTopBarTest`.
- **Why It Changed:** Content policies and downtime schedules are naturally child-specific parent controls rather than global household settings. Separating Children and Devices into dedicated primary tabs simplifies navigation and eliminates nested sub-segment friction.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`, `docs/06-STATUS/TODO.md`.
- **Affected Tests:** `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`, `:feature:settings:testDebugUnitTest` passing. `:app:assembleDebug` completed with 0 errors.

## 1.16 — Fix UI Layout & Clipping on Child Profiles and Devices Screens

- **Date:** 2026-10-29
- **Decision/Reference:** User-reported UI bugs with evidence screenshots (`media_1793263518051_5b029237.png`, `media_1793263522390_7ee4b648.png`), Material 3 Expressive layout rules, Ponytail review.
- **What Changed:**
  1. **Fixed TopAppBar Padding in `DashboardScreen`:** Applied `Modifier.fillMaxSize().padding(innerPadding)` to container boxes for `DashboardTab.CHILD` and `DashboardTab.DEVICES` instead of only bottom padding, eliminating top banner clipping underneath `NetNestTopAppBar`.
  2. **Restructured `ProfileCard` in `ProfilesScreen`:** Resolved vertical letter-by-letter squishing of "No devices assigned" by restructuring the card:
     - Top row: Avatar (48dp), Name & Description (`weight(1f)`), Protection Switch (48dp target), and More menu.
     - Full-width `FlowRow`: Spans entire card width (~350dp) to house `NetNestStatusPill`, Policy pill, and Linked Devices badge with plenty of horizontal space.
     - Device names chips wrapped in secondary `FlowRow`.
  3. **Scrollable Filter Chips in `DevicesScreen`:** Added `.horizontalScroll(rememberScrollState())` to the filter chips `Row`, preventing the 4th chip ("Paused (10)") from being crushed into a 1-character vertical strip on the right edge.
  4. **DeviceCard Layout Hardening:** Assigned `Modifier.weight(1f)` to device metadata `Column`, applied `maxLines = 1` and `TextOverflow.Ellipsis` to IP/MAC strings, and migrated device badges to `FlowRow`.
- **Why It Changed:** Fixes critical visual defects where top overview cards were partially hidden behind the top bar and narrow row layouts crushed multi-word labels vertically into single-character columns.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`, `docs/06-STATUS/TODO.md`.
- **Affected Tests:** `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest` passing. `:app:assembleDebug` completed with 0 errors.

## 1.17 — Fix Broken UI Issues on Child Profiles and Devices Screens

- **Date:** 2026-10-29
- **Decision/Reference:** Evidence screenshots (`media_1793273285472_455d078e.png`, `media_1793273288592_6d7ee92f.png`), Material 3 Expressive guidelines, clean architecture, DoR/DoD standards.
- **What Changed:**
  1. **DevicesScreen String Formatting Fix:** Fixed `%1$d` literal text display in the unassigned devices banner by passing `unassignedCount` into `stringResource(R.string.devices_unassigned_banner_desc, unassignedCount)`.
  2. **Edge-to-Edge Filter Chips Carousel:** Removed horizontal padding from `LazyColumn` and applied horizontal padding directly to cards, allowing the filter chips carousel to span edge-to-edge with `padding(horizontal = 16.dp)` on inner row content so the 4th chip ("Paused (10)") no longer clips abruptly at 16dp.
  3. **DeviceCard Text Wrapping:** Increased `maxLines` from 1 to 2 on device headline, hardware secondary model, and IP/MAC text lines, preventing aggressive truncation on narrow screens.
  4. **Child Card Action Affordance:** Added an explicit, full-width `[ 🛡 Manage Rules & Schedules ─────── > ]` action row inside `ProfileCard` (below badges) and in the 3-dots dropdown menu, providing clear visual guidance on navigating to the per-child policy and schedule screen.
  5. **In-List Add Child Profile Button & Navigation Wiring:** Replaced the floating Extended FAB with a full-width `+ Add Child Profile` button (`RoundedCornerShape(24.dp)`, 52dp height) directly below the profile cards list. Wired `onAddChildProfile` from `DashboardScreen` through `MainActivity` to open `AddChildProfileBottomSheet` with avatar customization, age stages, and device assignment.
  6. **Bottom Nav Tab Label:** Fixed tab label to "Child" (`dashboard_tab_children`) across English and Bengali string resources.
  7. **Nested Scaffold Window Insets Resolution:** Eliminated the huge empty space below the TopAppBar on Child and Devices screens by specifying `contentWindowInsets = if (showTopBar) ScaffoldDefaults.contentWindowInsets else WindowInsets(0, 0, 0, 0)` in `ProfilesScreen` and `DevicesScreen`. When embedded in `DashboardScreen`, the nested Scaffolds no longer redundantly add the system status bar and navigation bar insets on top of the parent Scaffold's padding. Adjusted `LazyColumn` bottom padding to `24.dp`.
- **Why It Changed:** Resolves critical visual defects, fixes string formatting bugs, eliminates abrupt horizontal clipping, and provides clear discovery and direct navigation to per-child rules and the rich profile creation bottom sheet.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`, `docs/06-STATUS/TODO.md`.
- **Affected Tests:** `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest` passing. `:app:assembleDebug` completed with 0 errors.

## 1.18 — 30% TopAppBar Height Reduction Across Secondary and Non-Home Main Screens

- **Date:** 2026-10-29
- **Decision/Reference:** User request to reduce top bar height by 30% across all secondary full-screen screens and non-Home main screens (`NetNestTopAppBar` and `NetNestSecondaryTopAppBar`), leaving `HomeTopAppBar` at standard height.
- **What Changed:**
  1. **Compact TopAppBar Height:** Defined `val CompactTopAppBarHeight: Dp = 45.dp` in `NetNestTopAppBar.kt` (30% reduction from M3 default 64.dp: `64.dp * 0.70 = 44.8.dp` -> rounded to `45.dp`).
  2. **NetNestTopAppBar Component:** Applied `expandedHeight = CompactTopAppBarHeight` and adjusted vertical layout with centered arrangement and adaptive title/subtitle typography (`titleMedium` bold when subtitle is present; `labelSmall` for subtitle) to eliminate vertical clipping while maximizing usable viewport.
  3. **NetNestSecondaryTopAppBar Component:** Applied `expandedHeight = CompactTopAppBarHeight` and adjusted navigation icon button size to `40.dp` for clean vertical centering within 45dp.
  4. **Home Screen Exception:** Left `HomeTopAppBar` untouched at standard Material 3 height (64.dp) as requested.
- **Why It Changed:** Reduces visual top-heaviness and unnecessary empty whitespace above content across primary destinations (Child, Devices, More) and all secondary screens (Activity, Child Profile, Box Profile, Diagnostics, Router Guide, Connect Box) while preserving full visual hierarchy on the primary Home dashboard.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`, `docs/06-STATUS/TODO.md`.
- **Affected Tests:** `:core:ui:compileDebugKotlin`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`, `:app:assembleDebug` completed with 0 errors.

## 1.19 — Kids Avatars, Dedicated Device Assignment Sheet & Bottom Sheet Patterns

- **Date:** 2026-10-30
- **Decision/Reference:** User request to replace color selection with 145 kids avatars in Add Child Profile, provide dedicated full-screen bottom sheet for device assignment, render kids avatars on profile cards, and conform all modal bottom sheets to the 3-pattern intent framework (Pattern 1: Forms & Multi-input, Pattern 2: Action Menus & Pickers, Pattern 3: Previews & Exploratory Views).
- **What Changed:**
  1. **145 Kids Avatar Assets:** Integrated all 145 `.webp` kid avatar illustrations into `:core:ui` under `res/drawable-nodpi/ic_avatar_kid_1.webp` through `ic_avatar_kid_145.webp`.
  2. **KidAvatarHelper & Tests:** Built `KidAvatarHelper` with full JUnit test coverage in `:core:ui`, offering deterministic avatar resolution based on `profileId`, backwards-compatible parsing of `avatar:N|AgeStage` encoding, and 10 featured carousel picks.
  3. **KidAvatarPickerBottomSheet (Pattern 2):** Implemented single-tap avatar picker with a 5-column grid of 145 avatars and selection rings that dismisses immediately upon avatar tap.
  4. **AssignDevicesBottomSheet (Pattern 1):** Built full-screen device assignment modal bottom sheet with fixed header, filter chips (`All`, `Unassigned`), scrollable `LazyColumn` of assignable devices with category icons and reassignment warning chips, and sticky bottom `[ Assign N Devices ]` CTA container.
  5. **AddChildProfileBottomSheet Redesign (Pattern 1):** Conformed to fixed header, scrollable body (84dp hero preview, 10-avatar featured carousel, "Browse All 145" picker button, photo upload via `PickVisualMedia`, name input, age stages, and device assignment summary card), and sticky CTA container anchored above `navigationBarsPadding()`.
  6. **Avatar Display Across App Surfaces:** Updated `ProfileCard` (Child Profiles tab), `ChildHeaderCard` (Child Profile detail), `ChildDetailBottomSheet`, and `HomeFamilyProfilesSection` (Home tab) to render kid avatars and cleanly parse age stage subtitles.
  7. **Audit & Conform Existing Sheets:**
     - `CreateProfileBottomSheet` & `EditProfileBottomSheet`: Conformed to Pattern 1 with fixed header + close button, scrollable body with avatar preview, and sticky footer CTAs.
     - `AssignProfileBottomSheet`: Conformed to Pattern 2 with fixed header + close button, single-tap profile selection, and removed redundant bottom cancel button.
  8. **TopAppBar Spacing Fix:** Completely eliminated nested `Scaffold` when `ProfilesScreen` and `DevicesScreen` are rendered in embedded mode (`showTopBar = false`), avoiding double window insets and phantom whitespace below the TopAppBar.
- **Why It Changed:** Delivers a senior-grade parental control UX with delightful avatars, clear device assignment workflows, and standardized bottom sheet patterns.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`, `docs/06-STATUS/TODO.md`.
- **Affected Tests:** `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest` (all passing). `:app:assembleDebug` completed with 0 errors.

## 1.20 — Full-Screen Add Child Profile & Single-Container Sub-View Navigation (Zero Nested Sheets)

- **Date:** 2026-10-30
- **Decision/Reference:** User feedback addressing bottom sheet UX: Add Child Profile was constrained in height instead of expanding full-screen, and launching avatar selection and device assignment as secondary modal bottom sheets created jarring nested bottom sheets with stacked scrims.
- **What Changed:**
  1. **Single Full-Height Modal Container:** Conformed `AddChildProfileBottomSheet` to a full-screen sheet container (`Modifier.fillMaxWidth().fillMaxHeight()`, `sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)`). Removed artificial clamping (`heightIn(max = 480.dp)`) so the scrollable middle content expands to fill available height naturally with fixed header and sticky CTA footer.
  2. **Eliminated Nested Bottom Sheets via In-Sheet Sub-Views:**
     - Introduced `private enum class AddChildSubView { FORM, AVATAR_PICKER, ASSIGN_DEVICES }`.
     - Replaced child `ModalBottomSheet` calls with `AnimatedContent` horizontal slide transitions inside the single sheet.
     - `AVATAR_PICKER`: Renders `KidAvatarPickerContent` with a back arrow, title "Choose Avatar", and 5-column grid of 145 avatars. Tapping any avatar immediately selects it and smoothly navigates back to `FORM` (Pattern 2: Single-tap action).
     - `ASSIGN_DEVICES`: Renders `AssignDevicesContent` with a back arrow, filter chips (`All`, `Unassigned`), scrollable devices list with selection checkboxes, and sticky `[ Done ]` button returning to `FORM` (Pattern 1: Fixed header + Sticky CTA).
  3. **Native Back Navigation (`BackHandler`):** Integrated `BackHandler(enabled = currentSubView != AddChildSubView.FORM) { currentSubView = AddChildSubView.FORM }`. Pressing the Android back gesture/button while browsing avatars or assigning devices returns to the main form without dismissing the sheet.
  4. **Modular Reusable Content Composables:** Extracted `KidAvatarPickerContent` in `:core:ui` and `AssignDevicesContent` in `:feature:dashboard`, enabling clean reuse in embedded wizard flows as well as standalone sheets.
- **Why It Changed:** Completely eliminates nested bottom sheet anti-patterns, stacked scrims, and gesture conflicts, providing a fluid, immersive, production-grade flow for creating child profiles.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest` (all passing). `:app:assembleDebug` completed with 0 errors.

## 1.21 — Material 3 Full-Screen Dialog for Add Child Profile Flow

- **Date:** 2026-11-02
- **Decision/Reference:** Replaced bottom sheet with Material 3 Full-Screen Dialog per mobile UX guidelines (Material Design & Apple HIG). Complex flows involving multi-step configuration (kid avatar browsing, age stage rules, device filtering and assignment) demand full task focus, mental clarity, and immersive vertical space.
- **What Changed:**
  1. **Full-Screen Dialog Container (`AddChildProfileDialog.kt`):** Replaced `ModalBottomSheet` with `Dialog(properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true, dismissOnClickOutside = false))` and `Surface(modifier = Modifier.fillMaxSize().statusBarsPadding())`. Eliminates sheet drag handle, partial peek heights, sheet scrims, and sheet dragging gesture conflicts.
  2. **Standard M3 Full-Screen Dialog Top App Bar:** Configured a consistent navigation header with Close `(X)` icon on the start (left) with 48dp touch target, bold title "Add Child Profile", subtitle, and divider. Matches the start-aligned Back arrow `(<-)` navigation of the avatar picker and device assignment sub-views.
  3. **Backward Compatibility:** Provided a deprecated `AddChildProfileBottomSheet` wrapper in `AddChildProfileDialog.kt` forwarding all arguments to `AddChildProfileDialog` to ensure zero breaking changes for existing callers.
  4. **Integration:** Updated `DashboardScreen.kt` to invoke `AddChildProfileDialog` directly.
- **Why It Changed:** Enhances UX by granting the user dedicated task focus and complete viewport space for profile creation without sheet jitter or accidental swipe dismissals.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest` (all passing). `:app:assembleDebug` completed with 0 errors.

## 1.22 — Add Child Profile Dialog UI Polish & Hardware-Accelerated Animations

- **Date:** 2026-11-02
- **Decision/Reference:** User feedback to reposition dismiss button to top right with a visible container box, remove subtitle from topbar, unify bottom bar background color with dialog screen, remove redundant bottom Cancel button, and add smooth enter/exit slide animations to the full-screen dialog.
- **What Changed:**
  1. **Top-Right Dismiss Button with Container Box:** Repositioned the close `(X)` icon button to the top-right corner of the full-screen dialog header (`Arrangement.SpaceBetween`) and enclosed it within a `Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.size(36.dp))` box, matching M3 picker and modal patterns.
  2. **Removed Dialog Topbar Subtitles:** Removed subtitle text from dialog headers (`AddChildProfileDialog`, `AssignDevicesBottomSheet`, and `KidAvatarPickerBottomSheet`), creating clean, distraction-free `titleLarge` headers.
  3. **Unified Bottom Bar Background Color:** Conformed sticky bottom CTA containers to `MaterialTheme.colorScheme.surface` (matching dialog background) instead of `surfaceContainerLow`, eliminating visible color breaks across bottom action bars.
  4. **Removed Redundant Bottom Cancel Button:** Removed the "Cancel" text button from the sticky bottom CTA container, leaving a clean, prominent full-width `[ Create Child Profile ]` action button.
  5. **Smooth Hardware-Accelerated Animations:** Created `slide_up_in.xml` (320ms, `fast_out_slow_in` interpolator, alpha fade) and `slide_down_out.xml` (280ms, `fast_out_linear_in` interpolator, alpha fade) with `DialogAnimation_SlideUp` style in `:feature:dashboard`. Attached to `DialogWindowProvider.window.setWindowAnimations` via `SideEffect`.
- **Why It Changed:** Improves visual balance and modal usability, removes redundant click targets, ensures seamless color harmony, and provides a polished 120Hz native slide transition when opening and closing the dialog.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest` (all passing). `:app:assembleDebug` completed with 0 errors.

## 1.23 — Profile Picture Avatar Badges, Plus Button Carousel, Full-Width Photo Upload & Redesigned Assign Devices Section

- **Date:** 2026-11-02
- **Decision/Reference:** User feedback to move the avatar checkmark badge outside the avatar face across both carousel and "Choose Avatar" grid, replace the "Browse All" button with a `(+)` plus icon button beside the last avatar in the carousel, make the standalone photo upload button full-width with a polished uploaded state card, redesign the Assign Devices section into a clean Google/Facebook-style surface layout, and conform the sticky bottom action bar background to match the dialog background.
- **What Changed:**
  1. **External Avatar Checkmark Badge (Carousel & Choose Avatar Grid):** Restructured featured avatar items and the full 145-avatar selection grid (`KidAvatarPickerContent`) using an unclipped outer `Box` housing the clipped avatar circle and anchoring the checkmark badge at `Alignment.BottomEnd` with a 2dp surface border. The badge cleanly overlaps the outside boundary without covering kid avatar facial features in either view.
  2. **Carousel (+) Plus Icon Button:** Replaced the separate "Browse All" button with an intuitive circular `(+)` plus button at the end of the horizontal featured avatar carousel, matching mobile picker paradigms and opening the full 145-avatar selection grid.
  3. **Full-Width Custom Photo Upload & Card:**
     - When no photo selected: Full-width `OutlinedButton` (46dp height) with `ic_camera` icon and "Upload Custom Photo" label.
     - When photo selected: Expressive `SurfaceContainerHigh` card displaying the circular photo thumbnail, "Custom Photo Uploaded" label, "Change" action button, and a trash icon button to revert to avatar selection.
     - Added an edit camera badge to the hero avatar circle.
  4. **Clean Google/Facebook-Style Assign Devices Section:**
     - Conformed the container to `Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface)`, seamlessly matching Section 1 (Avatar), Section 2 (Name), and Section 3 (Age Stage).
     - Removed redundant duplicate action buttons from the section header.
     - Empty state: Clean, single-tap Google Settings-style row (`surfaceContainerLow`, `ic_device_generic` circular icon, title, discovered device count, and chevron `>`).
     - Selected state: Clean list of assigned device rows (`surfaceContainerLow`, hardware category icons, title, IP address, and single-tap `(X)` remove button) with an inline "Manage or Link More Devices" row.
  5. **Seamless Dialog Background Matching:** Conformed sticky bottom CTA containers in both `AddChildProfileDialog` and `AssignDevicesBottomSheet` to `MaterialTheme.colorScheme.background`, eliminating visible horizontal bands and color breaks against the dialog background.
  6. **Bilingual Localization:** Added complete English (`values`) and Bengali (`values-bn`) strings for all new labels and descriptions.
- **Why It Changed:** Solves visual clipping of avatar illustrations in all views, eliminates jarring horizontal background color mismatches on bottom action bars, and replaces cluttered nested cards with clean, production-grade Google/Facebook-style surfaces.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest` (all passing). `:app:assembleDebug` completed with 0 errors.

## 1.24 — Ultra-Clean Minimal Devices Selector (Zero Text Clutter, Google/Facebook Native Pattern)

- **Date:** 2026-11-02
- **Decision/Reference:** User feedback regarding text overload in the Assign Devices section. Simplified the design to match native Google/Facebook input selectors with zero extraneous paragraphs or subtitles.
- **What Changed:**
  1. **Zero Text Clutter:** Removed verbose paragraphs, descriptive essays, and secondary subtitles from the Devices section, cutting out visual noise and matching the clean, confident aesthetic of Google and Facebook forms.
  2. **Minimal Empty State Selector:** Single, sleek 48dp picker row (`RoundedCornerShape(14.dp)`, `surfaceContainerLow`) with a subtle 20dp device icon, clean placeholder text *"Select devices"*, and a soft chevron `>`. Tapping anywhere opens device selection.
  3. **Compact Device List:** Replaced bulky cards and raw IP addresses with compact 42dp item rows featuring hardware category icons, clean device names, and a single-tap `(X)` remove button, followed by a concise left-aligned `+ Add more devices` action.
  4. **Concise Bilingual Strings:** Updated string resources in English and Bengali to be short, natural, and direct.
- **Why It Changed:** Drastically reduces cognitive load and visual clutter, delivering a sleek, senior-grade form experience aligned with top-tier consumer apps.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest` (all passing). `:app:assembleDebug` completed with 0 errors.

## 1.25 — Clean Available Devices Card Selection Dialog

- **Date:** 2026-11-02
- **Decision/Reference:** Redesigned Assign Devices selection screen based on reference design pattern with clean borderless/subtitle-less cards, available devices filtering, and deselect pill action.
- **What Changed:**
  1. **Strict Available Devices Filter:** Filtered list to solely present available unassigned devices (`currentProfileName == null`), eliminating confusing filter chips and reassignments.
  2. **Device Card Design:** 16dp rounded card with zero border and zero subtitle. Shows category hardware icon and device name. In unselected state: dark `surfaceContainer` background with circular `(+)` button. In selected state: solid vibrant `primary` blue background with white text and circular `(✓)` checkmark button.
  3. **Subheader Selection Counter & Deselect Action:** Replaced "Select All" with clean dynamic counter ("X Devices Selected") and a soft-coral "✕ Deselect" chip.
  4. **Dual Pill Bottom Action Bar:** Added balanced pill "Cancel" (`OutlinedButton`) and "Add X Devices" (`Button`) buttons above navigation bars.
- **Why It Changed:** Delivers a focused, aesthetic, and uncluttered device assignment experience matching the user-provided design reference.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest` (all passing). `:app:assembleDebug` completed with 0 errors.

## 1.26 — Grouped Corner Shape Device Card Pattern (Course Card Reference)

- **Date:** 2026-11-02
- **Decision/Reference:** Adopted grouped corner card pattern from reference course card implementation (`CourseOfferingCard`) for device selection.
- **What Changed:**
  1. **Grouped Corner Shape:** Implemented `groupedCornerShape` with 24dp top corners for index 0, 24dp bottom corners for index N-1, 4dp for middle cards, and 24dp for single items.
  2. **Tight Grouped Card Spacing:** Replaced spaced-by arrangements with 1.5dp vertical padding per item, forming clean cohesive blocks.
  3. **Zero Border & Zero Subtitle:** Maintained `border = null` and clean single-line device names with hardware category icon on the left.
  4. **Trailing Action Indicators:** 36dp circular action circle with `Icons.Rounded.Check` when selected and `Icons.Default.Add` when unselected.
  5. **Dialog Shell Integrity:** Preserved standard Top Bar (back/close navigation, clear all) and sticky bottom action CTA container.
- **Why It Changed:** Accurately matches the course card reference design requested by the user, providing clean visual grouping without borders or text clutter.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest` (all passing). Clean `assembleDebug` compilation.

## 1.27 — Exact CourseOfferingCard & Selection Sheet Design Replication

- **Date:** 2026-11-02
- **Decision/Reference:** Replicated the exact card layout, pill badges, and bottom sheet hierarchy from the reference `CourseOfferingCard` and `AddCourseSheet` code and screenshot.
- **What Changed:**
  1. **Two-Pill Badge Row:** Replicated the reference card's sub-row with a blue Category pill (`0xFF1E88E5` at 15% alpha) and teal IP / Available pill (`0xFF26A69A` at 15% alpha), adapting to white translucent pills when selected.
  2. **Device Hardware Icon:** Preserved 24dp leading hardware category icon alongside device name.
  3. **Trailing Circular Button:** 36dp `IconButton` toggling between primary blue with checkmark and dark container with add icon.
  4. **Subheader with Deselect Chip:** Dynamic counter row with `errorContainer` soft-coral `✕ Deselect` AssistChip.
  5. **Dual Pill Footer:** Balanced side-by-side pill buttons (`Cancel` + `Add X Devices`) matching the reference bottom sheet footer.
- **Why It Changed:** Delivers pixel-precise fidelity to the requested course card reference design provided by the user.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest` (all passing). Clean `assembleDebug` compilation.

## 1.28 — DeviceOfferingCard 100% Fidelity Alignment with CourseOfferingCard

- **Date:** 2026-11-02
- **Decision/Reference:** Aligned `DeviceOfferingCard` and selection subheader in `AssignDevicesBottomSheet.kt` with 100% exact fidelity to the user's reference `CourseOfferingCard` code and screenshot.
- **What Changed:**
  1. **Surface Container & Background:** Updated card selection color to `primaryContainer.copy(alpha = 0.8f)` on selected and `surfaceContainerLowest` on unselected (with `1.5.dp` vertical padding and grouped corner shape).
  2. **Consistent Pill Color Palette:** Blue category pill (`0xFF1E88E5` at 15% alpha with `0xFF1565C0`) and teal IP / status pill (`0xFF26A69A` at 15% alpha with `0xFF00796B`) preserved across both selected and unselected states.
  3. **Typography & Title Color:** Set title style to `bodyLarge.copy(lineHeight = 20.sp)` with `FontWeight.Medium` and `MaterialTheme.colorScheme.onSurface` across all states.
  4. **Trailing Action Button:** Updated dimensions to `Modifier.height(36.dp).width(30.dp)` matching the vertical oval capsule shape, with `Icons.Rounded.Check` + `primary` container on selected and `Icons.Rounded.Add` + `surface` container on unselected.
  5. **Subheader Jitter Fix & Action Chip:** Replaced conditionally disappearing subheader with a persistent row showing `"Select Devices"` or `"$selectedCount Device(s) Selected"`, with `DeviceActionChip` featuring `Icons.Rounded.Clear`, 50% pill shape, soft coral container (`0xFFFF8A80` at 35% alpha), and dark red text (`0xFFD32F2F`).
- **Why It Changed:** Resolves all UI/UX discrepancies between `DeviceOfferingCard` and the reference `CourseOfferingCard` design.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest` (all passing). Clean `assembleDebug` build.

## 1.29 — Centralized Grouped Corner Shape & High-Contrast Parity for Device Cards

- **Date:** 2026-11-02
- **Decision/Reference:** Centralized `groupedCornerShape` in `:core:ui:theme:Shape.kt` with user-specified `largeCorner = 24.dp` and `smallCorner = 6.dp`, and aligned `DeviceOfferingCard` with exact visual contrast and multi-line typography from the course card screenshot.
- **What Changed:**
  1. **Centralized Shape Token (`Shape.kt`):** Exported `GroupedCornerRadii`, `getGroupedCornerRadii`, and `groupedCornerShape` in `:core:ui:theme`, standardizing outer/inner radius transitions across all full-screen dialogs and modal bottom sheets (`AddChildProfileDialog`, `AssignDevicesBottomSheet`, `ParentUserGuideSheet`, `AssignProfileBottomSheet`, `AssignPolicyOverrideBottomSheet`, `ChildDetailBottomSheet`).
  2. **High-Contrast Color Palette (`DeviceOfferingCard`):** Set card background to royal blue (`#133A84`) when selected and elevated dark container (`#13151B`) when unselected, with bright blue button (`#1A56DB`) and white checkmark on selected, dark button (`#242831`) with grey plus on unselected.
  3. **Multi-Line Typography:** Removed premature `maxLines = 1` constraint, matching the course card's natural multi-line wrapping with `lineHeight = 20.sp`.
  4. **Dynamic Subheader:** Displays `"Select Your Device"` when empty and `"$selectedCount Device(s) Selected"` with soft-coral `✕ Deselect` / `✕ Deselect all` chip when items are selected.
- **Why It Changed:** Resolves visual contrast clashing and typography discrepancies, achieving exact UI/UX fidelity with the reference course card.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest` (all passing). Clean `assembleDebug` build.

## 1.30 — Full Screen Dialog & Device Offering Card UI/UX Exact Replication

- **Date:** 2026-11-02
- **Decision/Reference:** Complete 100% pixel-perfect UI/UX alignment with the user's reference screenshot and course card implementation.
- **What Changed:**
  1. **Device Offering Card Visuals (`DeviceOfferingCard`):**
     - Selected card: Vibrant royal blue background (`Color(0xFF1558D6)`), pure white text, and electric blue circular check button (`Color(0xFF2563EB)`) with white checkmark.
     - Unselected card: Dark surface container (`Color(0xFF14171F)`), crisp text, and dark circular plus button (`Color(0xFF252932)`) with grey plus icon (`Color(0xFF8C909D)`).
     - 3 Colored pill badges in `FlowRow`: IP Address (Blue `#1E88E5`), MAC Address (Teal `#26A69A`), and Connected Time (Green `#4CAF50`).
     - Preserved leading hardware device category icon (24dp) with proper state-driven tinting.
     - Circular 36dp toggle button (`Surface` + `CircleShape`) replacing distorted button dimensions.
  2. **Dialog Top Bar:** Bold title with clean vibrant blue close `'X'` icon button (`Color(0xFF1A56DB)`) on the right.
  3. **Subheader Action Pill:** Dynamic counter with soft coral pink pill (`Color(0xFFFF8A80)`) and dark red text/icon (`Color(0xFF881337)`) for "✕ Deselect".
  4. **Footer Action Buttons:** Two 48dp rounded (24dp) buttons side-by-side: Outlined "Cancel" button on the left and Solid Blue "Assign X Devices" button on the right.
  5. **Connected-Only Device Filter:** Displays only unassigned and currently connected devices (`isConnected == true`).
- **Why It Changed:** Delivers exact parity with the reference course schedule picker screen and card design.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest` (all passing). Clean `assembleDebug` build.

## 1.31 — More Rounded Pill Button Corners across Full Screen Dialogs and Bottom Sheets

- **Date:** 2026-11-02
- **Decision/Reference:** Standardized all action, confirmation, and navigation buttons across full-screen dialogs and modal bottom sheets to use `RoundedCornerShape(50)` (100% capsule/pill).
- **What Changed:**
  1. Updated `AddChildProfileDialog` submit CTA and photo upload buttons to `RoundedCornerShape(50)`.
  2. Updated `AssignDevicesBottomSheet` footer action buttons ("Cancel" and "Assign X Devices") to `RoundedCornerShape(50)`.
  3. Standardized all modal bottom sheet action buttons (`ParentUserGuideSheet`, `AddRuleBottomSheet`, `ProfileFormBottomSheet`, `ScheduleFormBottomSheet`, `DeviceDetailBottomSheet`, `ChildDetailBottomSheet`, `NetNestHelpSheet`, `AdminAuthBottomSheet`) to `RoundedCornerShape(50)`.
  4. Standardized all confirmation/alert dialog buttons across `DashboardScreen`, `DevicesScreen`, `ProfilesScreen`, `ChildProfileScreen`, `PoliciesScreen`, `SchedulesScreen`, and `BoxProfileScreen` to `RoundedCornerShape(50)`.
- **Why It Changed:** User requirement for softer, more rounded pill button shapes across all full-screen dialogs and sheets.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`, `:feature:policies:testDebugUnitTest`, `:feature:schedules:testDebugUnitTest`, `:feature:settings:testDebugUnitTest`, `:feature:setup:testDebugUnitTest` (all passing). Clean `assembleDebug` build.

## 1.32 — Surface Background and SurfaceContainerLowest Content Cards in All Full Screen Dialogs and Sheets

- **Date:** 2026-11-02
- **Decision/Reference:** Aligned color token hierarchy in all full-screen dialogs and modal bottom sheets: root/sheet background uses `MaterialTheme.colorScheme.surface`, while inner content cards and list items use `MaterialTheme.colorScheme.surfaceContainerLowest`.
- **What Changed:**
  1. `AddChildProfileDialog`: Root `Surface` and sticky footer `Surface` set to `surface`; Sections 1–4 and device selector card set to `surfaceContainerLowest`.
  2. `AssignDevicesBottomSheet`: `ModalBottomSheet` and sticky footer set to `surface`; unselected `DeviceOfferingCard` set to `surfaceContainerLowest`.
  3. `ParentUserGuideSheet`: `ModalBottomSheet` set to `surface`; `GuideTopicCard` set to `surfaceContainerLowest`.
  4. `DeviceDetailBottomSheet`: Inner detail cards (`NetNestCard`) set to `surfaceContainerLowest`.
  5. `ChildDetailBottomSheet`: Protection toggle, policy card, and linked device item rows set to `surfaceContainerLowest`.
  6. `AssignPolicyOverrideBottomSheet` & `AssignProfileBottomSheet`: Sheet containers set to `surface`; unselected option cards set to `surfaceContainerLowest`.
  7. `ScheduleFormBottomSheet`: Sheet container set to `surface`; `TimeCard` and guidance cards set to `surfaceContainerLowest`.
  8. `AddRuleBottomSheet`, `ProfileFormBottomSheet`, `AdminAuthBottomSheet`, `NetNestHelpSheet`, `KidAvatarPickerBottomSheet`, `ConnectBoxScreen`: Sheet containers set to `surface`; inner info cards set to `surfaceContainerLowest`.
- **Why It Changed:** User requirement: "in all full screen dialogs, use bg color surface and container color surfaceContainerLowest" to achieve exact M3 Expressive contrast parity with the course card reference.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`, `:feature:policies:testDebugUnitTest`, `:feature:schedules:testDebugUnitTest`, `:feature:setup:testDebugUnitTest` (all passing). Clean `assembleDebug` build.

## 1.33 — Assign Devices Sheet: Header Dismiss & Bottom Cancel Removal, Date Display on Connected Chip, and 36x30dp Add/Added Buttons

- **Date:** 2026-11-02
- **Decision/Reference:** Aligned `AssignDevicesBottomSheet` and `DeviceOfferingCard` with user specifications and course schedule reference:
  1. Removed top-left dismiss/back arrow button from the header; title starts on the left with the blue close 'X' on the top right.
  2. Removed bottom "Cancel" button; primary action button spans full width (`Modifier.fillMaxWidth()`) with pill corners `RoundedCornerShape(50)`.
  3. Connected chip displays both date and 12-hour clock (`formatIsoDateTime` / `formatDateTime`), e.g. "Connected Nov 2, 5:30 PM".
  4. Add / Added action buttons sized to exact `height = 36.dp` and `width = 30.dp` using `IconButton` with `IconButtonDefaults.iconButtonColors`.
- **What Changed:**
  - `AssignDevicesBottomSheet.kt`: Top-left back button removed, bottom cancel button removed, add/added button sized to 36dp height and 30dp width.
  - `NetNestTimeFormat.kt`: Added `formatDateTime(epochMillis)` and `formatIsoDateTime(raw)` supporting `PATTERN_DATE_TIME = "MMM d, h:mm a"`.
  - `DashboardViewModel.kt`: Updated device connectedTime formatting to include date (`NetNestTimeFormat.formatIsoDateTime`).
  - `NetNestTimeFormatTest.kt`: Added unit tests validating `formatIsoDateTime` and `formatDateTime`.
- **Why It Changed:** User request: "in assign devices dialog, remove dismiss button on top left, remove cancel button from bottom. the connected chip should show date also. and the add icon and added icon height will be 36 and width will be 30".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:core:common:testDebugUnitTest`, `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:policies:testDebugUnitTest`, `:feature:schedules:testDebugUnitTest`, `:feature:setup:testDebugUnitTest` (all passing). Clean `assembleDebug` build.

## 1.34 — MaterialTheme.colorScheme Full Adoption in Assign Devices Dialog

- **Date:** 2026-11-02
- **Decision/Reference:** Replaced all hardcoded hex color values (`Color(0x...)`, `Color.White`) in `AssignDevicesBottomSheet.kt` with canonical `MaterialTheme.colorScheme` tokens:
  1. Close 'X' icon tint: `MaterialTheme.colorScheme.primary` (matching `CoursePickerHeader`).
  2. Deselect pill: `MaterialTheme.colorScheme.errorContainer` container and `MaterialTheme.colorScheme.onErrorContainer` content/icon tint.
  3. Footer submit button: `MaterialTheme.colorScheme.primary` container and `MaterialTheme.colorScheme.onPrimary` content.
  4. Device card background: `MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)` when selected, `MaterialTheme.colorScheme.surfaceContainerLowest` when unselected.
  5. Device icon & name: `MaterialTheme.colorScheme.onPrimaryContainer` when selected, `onSurfaceVariant` / `onSurface` when unselected.
  6. Metadata chips:
     - IP Address: `primaryContainer` / `primary` (unselected) and `surface.copy(alpha = 0.35f)` / `onPrimaryContainer` (selected).
     - MAC Address: `secondaryContainer` / `secondary` (unselected) and `surface.copy(alpha = 0.35f)` / `onPrimaryContainer` (selected).
     - Connected Time: `tertiaryContainer` / `tertiary` (unselected) and `surface.copy(alpha = 0.35f)` / `onPrimaryContainer` (selected).
  7. Add / Added IconButton: `MaterialTheme.colorScheme.primary` / `onPrimary` when selected, `MaterialTheme.colorScheme.surfaceContainerHigh` / `onSurfaceVariant` when unselected.
- **What Changed:**
  - `AssignDevicesBottomSheet.kt`: Replaced all 14 hardcoded `Color(...)` calls and all `Color.White` calls with Material 3 Expressive theme tokens.
- **Why It Changed:** User request: "dumb use material theme color into assign devices dialog".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:dashboard:testDebugUnitTest` passing, clean `assembleDebug` build.

## 1.35 — Device Type Chip & Plain Text IP/MAC/Connected Metadata on Device Card

- **Date:** 2026-11-02
- **Decision/Reference:** Updated `DeviceOfferingCard` in `AssignDevicesBottomSheet.kt` per user specifications:
  1. Displays the detected device type (e.g., Phone, Laptop, Computer, Smart TV, Router) as a distinct stylized Material 3 chip (`RoundedCornerShape(16.dp)`).
  2. Replaced the 3 pill badges for IP, MAC, and Connected time with clear plain text lines below the chip:
     - `IP: <ipAddress>`
     - `Mac Address: <macAddress>`
     - `Connected: <connectedTime>`
  3. Added bilingual strings in `values/strings.xml` and `values-bn/strings.xml` for labels and device types.
- **What Changed:**
  - `AssignDevicesBottomSheet.kt`: Added `deviceTypeLabel` computation, rendered device type chip, replaced `FlowRow` badges with vertical `Column` of plain text metadata.
  - `values/strings.xml`, `values-bn/strings.xml`: Added `dashboard_assign_device_ip_format`, `dashboard_assign_device_mac_format`, `dashboard_assign_device_connected_format`, and device type translations.
- **Why It Changed:** User request: "show device type on device card, use chip for device type, but show ip, mac address and connected time as just text like "IP: 192.168.0.179 Mac Address: Connected: ".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:dashboard:testDebugUnitTest` (all passing). Clean `assembleDebug` build.

## 1.36 — Removal of All Bangla (Bengali) Strings: English-Only Baseline

- **Date:** 2026-11-02
- **Decision/Reference:** Removed all existing Bangla (Bengali) string resources from the Android app, establishing English (`values/strings.xml`) as the sole language baseline across the repository:
  1. Deleted all 11 `values-bn/` directories and `strings.xml` files across all modules (`app`, `core:ui`, `feature:activity`, `feature:auth`, `feature:dashboard`, `feature:devices`, `feature:policies`, `feature:profiles`, `feature:schedules`, `feature:settings`, `feature:setup`).
  2. Eliminated 1,173 lines of redundant/speculative duplicate localization data (`ponytail-audit`).
  3. Updated `DashboardConnectedStateStringsTest.kt` to remove assertions on Bengali files and strings, focusing strictly on English neutral status verification.
  4. Updated `AGENTS.md` to reflect the English-only string resource policy.
- **What Changed:**
  - `android/**/res/values-bn/strings.xml`: 11 files deleted (net -1,173 lines).
  - `DashboardConnectedStateStringsTest.kt`: Refactored to English-only neutral status verification.
  - `NetNestTimeFormat.kt`: Replaced regional locale notation in KDoc.
  - `AGENTS.md`: Standardized step 5 check to clean English-only string resources (`values/strings.xml`).
- **Why It Changed:** User request: "/goal /using-superpowers /using-agent-skills /ponytail-audit remove all existing bangla strings, keep just english".
- **Affected Documents:** `AGENTS.md`, `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** Full suite `testDebugUnitTest` (686 actionable tasks, 0 failures), clean `assembleDebug` build.

## 1.37 — Direct NetNest Box Device Querying in AssignDevicesDialog

- **Date:** 2026-11-03
- **Decision/Reference:** Enforced that the devices list in `AssignDevicesDialog` (and the `AddChildProfileDialog` device assignment flow) is queried directly from the NetNest Box via live ARP/mDNS network discovery rather than relying on stale local Room cache.
- **What Changed:**
  - `DashboardUiState.kt`: Added `isSyncingDevices: Boolean = false` property.
  - `DashboardViewModel.kt`:
    - Updated `onOpenAddChildProfile()` to set `isSyncingDevices = true` and trigger live NetNest box discovery via `refreshAssignableDevices()`.
    - Added public `refreshAssignableDevices()` method calling `syncDevicesUseCase(forceDiscovery = true)` with proper `try { ... } finally { isSyncingDevices = false }` management and synchronization.
    - Updated `onDismissAddChildProfile()` to reset `isSyncingDevices = false`.
  - `AssignDevicesDialog.kt` (`AssignDevicesContent`):
    - Added `isSyncing: Boolean = false` and `onRefresh: (() -> Unit)? = null` parameters.
    - Added Header Refresh icon button allowing parents to re-scan for connected devices directly from the NetNest box on demand.
    - Added a sleek indeterminate `LinearProgressIndicator` when refreshing with existing devices.
    - Added a centered `CircularProgressIndicator` with "Scanning NetNest Box…" and descriptive subtitle when initial sync is running on an empty list.
    - Added a "Scan for Devices" button in the empty state when sync is complete but no connected devices are detected.
  - `AddChildProfileDialog.kt`:
    - Wired `isSyncingDevices` and `onRefreshDevices` parameters.
    - Automatically triggers `onRefreshDevices()` when parent taps the "Assign Devices" card from the form.
    - Renders a subtle circular loading indicator in the selector row while syncing.
  - `DashboardScreen.kt`: Passed `isSyncingDevices` and `onRefreshDevices` from `viewModel` into `AddChildProfileDialog`.
  - `strings.xml` in `:feature:dashboard`: Added English strings for syncing title, description, refresh button, and accessibility description.
  - `DashboardViewModelTest.kt`: Added tests verifying `discoverDevices()` execution, `isSyncingDevices` state transitions, and `onDismissAddChildProfile` reset.
- **Why It Changed:** User request: "/goal /using-superpowers /using-agent-skills /ponytail-audit /planning-and-task-breakdown in AssignDevicesDialog the devices list should be latest connected devices, i mean it should come from directly netnest box. not cached".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:dashboard:testDebugUnitTest` and full project test suite `testDebugUnitTest` (686 actionable tasks, 0 failures), clean `assembleDebug` build.

## 1.38 — Strict Box-Connected Device Assignment with Dedicated Offline/Unpaired Empty States

- **Date:** 2026-11-03
- **Decision/Reference:** Prohibited displaying stale or "last known" cached devices in `AssignDevicesDialog` when the NetNest Box is unreachable or unpaired. If offline or not paired, a dedicated, full-screen offline or unpaired empty state is rendered with diagnostic instructions and action CTAs ("Connect Box" or "Retry Connection"). The device list, subheader counter, and footer actions are strictly suppressed until a live box connection is established.
- **What Changed:**
  - `AssignDevicesDialog.kt`:
    - Updated `AssignDevicesContent` to accept `isBoxConfigured`, `isBoxReachable`, and `onConnectBox`.
    - Computed `availableDevices` to strictly return `emptyList()` when `isUnpaired || isOffline`.
    - Conditionally suppressed the selection subheader counter, "Deselect" pills, and the footer "Add to Child Profile" button when `isUnpaired || isOffline`.
    - Implemented dedicated full-screen M3 Expressive empty state cards for unpaired (`ic_device_router`, explanatory description, "Connect Box" CTA) and offline (`ic_device_router` with error tint, explanatory description, "Retry Connection" CTA with loading indicator).
  - `DashboardViewModel.kt`:
    - In `onOpenAddChildProfile()`: if `!isBoxConfigured || !isBoxReachable`, initialized `assignableDevices = emptyList()` and avoided eager syncing unless configured.
    - In `refreshAssignableDevices()`: handled discovery failure by clearing `assignableDevices` and setting `isBoxReachable = false`.
    - In `updateFamilyAndDeviceState()`: guarded bottom sheet dynamic updates so that `assignableDevices` is kept empty if the box is offline or unconfigured.
  - `DashboardViewModelTest.kt`:
    - Added `configureBoxReady()` helper to set up healthy box environment for happy path device assignment tests.
    - Added unit regression tests:
      - `onOpenAddChildProfile when box is unconfigured leaves assignableDevices empty and syncing false`
      - `onOpenAddChildProfile when box is offline leaves assignableDevices empty`
      - `refreshAssignableDevices when sync fails sets isBoxReachable false and empties assignableDevices`
    - Enhanced `FakeDeviceRepository` to support configurable `syncResult`.
  - `strings.xml` in `:feature:dashboard`: Added English strings for unpaired and offline titles, descriptions, and retry action.
- **Why It Changed:** User request: "Dont show last known devices. Always show latest connected devices. If netnest box offline or any of boxes not paired then show a offline/not paired state".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `DashboardViewModelTest` (71 passed), full project `testDebugUnitTest` (686 tasks, 0 failures), clean `assembleDebug`.

## 1.39 — Children Profile Screen Senior UI/UX Redesign (Material 3 Expressive)

- **Date:** 2026-11-04
- **Decision/Reference:** Complete M3 Expressive redesign of the Children Profile destination (`ProfilesScreen.kt` in `:feature:profiles`). Aligned bottom navigation and top app bar labels to "Children", redesigned the child profile card into a 3-row clean hierarchy (Row 1: Profile picture, Name, Age, Right Arrow button (width 30dp, height 36dp, background color `MaterialTheme.colorScheme.background`); Row 2: "DNS Protection" switch and status pill; Row 3: Assigned Devices list chips), made entire card or arrow button navigate to Child Profile Details, replaced bottom full-width button with an Extended Floating Action Button ("Add Child"), and removed the redundant Family Protection Overview card.
- **What Changed:**
  - **File & Architecture Renaming to Match Children Convention**:
    - Renamed `ProfilesScreen.kt` -> `ChildrenScreen.kt` (Composable: `ChildrenScreen`).
    - Renamed `ProfilesViewModel.kt` -> `ChildrenViewModel.kt` (Class: `ChildrenViewModel`).
    - Renamed `ProfilesUiState.kt` -> `ChildrenUiState.kt` (State model: `ChildrenUiState`).
    - Renamed `ProfilesEvent.kt` -> `ChildrenEvent.kt` (Event model: `ChildrenEvent`).
    - Renamed `ProfilesViewModelTest.kt` -> `ChildrenViewModelTest.kt` (Test suite: `ChildrenViewModelTest`).
    - Updated navigation and DI wiring in `MainActivity.kt`.
    - Preserved `ChildProfileScreen.kt` / `ChildProfileViewModel.kt` for the individual child detail destination.
  - `ChildrenScreen.kt`:
    - Redesigned `ProfileCard` using `NetNestCard` flat surface M3 Expressive tokens.
    - Row 1: Profile Avatar (`KidAvatarHelper.getAvatarForProfile`), child name, age group, right arrow action button (width 30dp, height 36dp, bg `MaterialTheme.colorScheme.background`). Removed 3-dot overflow menu.
    - Row 2: "DNS Protection" container with shield indicator, label, `NetNestStatusPill`, and M3 Switch with progress feedback.
    - Row 3: "Assigned Devices" section with device chips (`FlowRow`), or empty state placeholder.
    - Scaffold & Box integration: Added `ExtendedFloatingActionButton` ("Add Child") floating on bottom right for both standalone and dashboard embedded modes.
    - Removed redundant Family Protection Overview card and full-width bottom button.
    - Both card surface and right arrow button navigate directly to Child Details screen (`onNavigateToChildDetail(profile.id)`).
  - `strings.xml` in `:feature:dashboard`:
    - Updated `dashboard_tab_children` to `"Children"` (was `"Child"`).
    - Updated `dashboard_topbar_child_title` to `"Children"` (was `"Child Profiles"`).
  - `strings.xml` in `:feature:profiles`:
    - Updated `profiles_title` to `"Children"` (was `"Children Profiles"`).
    - Added `profiles_dns_protection`, `profiles_assigned_devices`, `profiles_assigned_devices_empty`, `profiles_view_child_details`, and `profiles_add_child_fab_label`.
- **Why It Changed:** User request: Senior UI/UX redesign of child profiles screen with M3 Expressive, renamed bottom nav tab and topbar title to "Children", 3-row card hierarchy with 30x36dp right arrow button, "DNS Protection" row, assigned devices row, clickable navigation, Extended FAB, and removal of unnecessary cards.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:profiles:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, full test suite `testDebugUnitTest` (686 actionable tasks, 0 failures), `assembleDebug` successful.

## 1.40 — Decentralized Top App Bars & Dead Flexibility Cleanup (Ponytail Audit)

- **Date:** 2026-11-04
- **Decision/Reference:** Decoupled and decentralized Top App Bars across screen destinations (`ChildrenScreen.kt`, `DevicesScreen.kt`, `DashboardScreen.kt`, `MainActivity.kt`), eliminating duplicate headers, removing over-engineered `showTopBar` booleans, and ensuring every screen owns its standard `NetNestTopAppBar` with title and right-hand action buttons.
- **What Changed:**
  - `ChildrenScreen.kt`:
    - Removed `showTopBar: Boolean = true` dead parameter.
    - Eliminated duplicate `if (showTopBar) Scaffold(...) else Box(...)` layout branches.
    - Always renders self-contained `Scaffold` with `NetNestTopAppBar(title = stringResource(R.string.profiles_title), actions = { RefreshIconButton(...) })`.
    - Extended FAB and `SnackbarHost` now utilize native `Scaffold` slot positioning without hardcoded manual bottom padding hacks.
    - Applied `contentWindowInsets = WindowInsets(0, 0, 0, 0)` to seamlessly prevent double window insets when hosted within the parent navigation shell.
  - `DevicesScreen.kt`:
    - Removed `showTopBar: Boolean = true` dead parameter.
    - Eliminated duplicate `if (showTopBar) Scaffold(...) else Box(...)` layout branches.
    - Always renders self-contained `Scaffold` with `NetNestTopAppBar(title = stringResource(R.string.devices_title), actions = { RefreshIconButton(...) })`.
    - Restored the Refresh icon button action in dashboard embedded mode (previously hidden when `showTopBar = false`).
    - Applied `contentWindowInsets = WindowInsets(0, 0, 0, 0)`.
  - `DashboardScreen.kt`:
    - Decentralized root `Scaffold` top bar: Removed redundant universal top app bar rendering for `CHILD` and `DEVICES` tabs, allowing child screens to render their own headers and action controls.
    - Maintained fallback top bar only if tab content slots are null.
    - Applied `contentWindowInsets = WindowInsets(0, 0, 0, 0)` on parent `Scaffold` and padded child screen containers by `bottom = innerPadding.calculateBottomPadding()`, ensuring child screens start at `top = 0` (under status bar) and end cleanly above `NetNestBottomNavigationBar`.
  - `MainActivity.kt`:
    - Removed `showTopBar = false` overrides from `DevicesScreen` and `ChildrenScreen` tab slot wiring.
- **Why It Changed:** User request: "why duplicate topbars? each screen should have its own topbar, we dont need universal topbar. and all topbar design will be same, title and action buttons. /ponytail-audit fix on all possible screens".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, full test suite `testDebugUnitTest` (686 actionable tasks, 0 failures), `assembleDebug` successful.

## 1.41 — Relocation of AddChildProfileDialog and AssignDevicesDialog to Profiles Feature Module

- **Date:** 2026-11-04
- **Decision/Reference:** Relocated child profile creation and device assignment dialogs from `:feature:dashboard` to `:feature:profiles`, aligning component ownership with the Children screen and keeping feature modules strictly decoupled.
- **What Changed:**
  - `AssignableDeviceUiModel`:
    - Moved model definition to `:core:ui:model` (`com.vibedevs3.netnest.core.ui.model.AssignableDeviceUiModel`).
    - Added `typealias AssignableDeviceUiModel = com.vibedevs3.netnest.core.ui.model.AssignableDeviceUiModel` in `:feature:dashboard:model` for backward compatibility.
  - `:feature:profiles`:
    - Added `implementation(libs.coil.compose)` to `build.gradle.kts`.
    - Added dialog slide animations `slide_up_in.xml` and `slide_down_out.xml` in `res/anim/`.
    - Added `DialogAnimation_SlideUp` style in `res/values/styles.xml`.
    - Moved `AddChildProfileDialog.kt` and `AssignDevicesDialog.kt` into `com.vibedevs3.netnest.feature.profiles`.
    - Added 54 required dialog strings to `res/values/strings.xml`.
    - Updated `ChildrenUiState` with `assignableDevices: List<AssignableDeviceUiModel> = emptyList()` and `isSyncingDevices: Boolean = false`.
    - Updated `ChildrenViewModel` to observe devices and policies, map assignable devices with fallback domain fields, and handle `createChildProfile` with device association via `UpdateDeviceUseCase`.
    - Updated `ChildrenScreen` to render `AddChildProfileDialog` when `uiState.showCreateDialog` is true.
  - `:feature:dashboard`:
    - Removed `AddChildProfileDialog.kt` and `AssignDevicesDialog.kt` from `com.vibedevs3.netnest.feature.dashboard.ui`.
    - Simplified `DashboardScreen.kt`: removed `AddChildProfileDialog` rendering and updated `onAddChildProfile` to select the Children tab (`viewModel.selectTab(DashboardTab.CHILD)`).
- **Why It Changed:** User request: "move AddChildProfileDialog and AssignDevicesDialog files from dashboard directory to profiles directory, cause those are belongs to children screen first".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:profiles:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `assembleDebug` successful.

## 1.42 — Children Card Assigned Devices Device-Type Icons & DeviceIconHelper

- **Date:** 2026-11-04
- **Decision/Reference:** Replaced the generic single icon in the Children profile card's assigned device FlowRow chips with device-type specific vector icons matching the categories used in `AssignDevicesDialog`. Centralized category icon resolution into `DeviceIconHelper` in `:core:ui:util` to eliminate duplicate mapping logic across features.
- **What Changed:**
  - `:core:ui`:
    - Created `DeviceIconHelper` in `com.vibedevs3.netnest.core.ui.util` with `getDeviceIconRes(category: String?): Int` returning vector drawables for phones, computers, smart TVs, routers, and generic fallbacks.
    - Added unit test `DeviceIconHelperTest` verifying resolution for phone, pc, tv, router, and generic/null/blank categories.
  - `:feature:profiles`:
    - Updated `ProfileUiModel.kt` with `AssignedDeviceChipUiModel(id, name, category)` and added `linkedDevices: List<AssignedDeviceChipUiModel> = emptyList()` to `ProfileUiModel`.
    - Updated `ChildrenViewModel` to map device category metadata onto `linkedDevices` in `mapToUiModels`.
    - Updated `ChildrenScreen.kt` Row 3 to render device-type specific vector icons (`DeviceIconHelper.getDeviceIconRes(device.category)`) inside each device chip within the `FlowRow`.
    - Updated `AssignDevicesDialog.kt` and `AddChildProfileDialog.kt` to use `DeviceIconHelper.getDeviceIconRes(device.category)`.
    - Updated `ChildrenViewModelTest.kt` with assertions and test case for device category mapping onto `linkedDevices`.
  - `:feature:devices`:
    - Updated `DevicesScreen.kt` `getCategoryIconRes` to delegate to `DeviceIconHelper.getDeviceIconRes(category)`.
- **Why It Changed:** User request: "Now in children screen, children card you showed assign devices list in flowrow. Instead of use single icon, use device type based icons which we used in assign device dialog which you moved now to profiles directory".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:core:ui:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`, `assembleDebug` successful.

## 1.43 — AppTab Navigation Refactor & Dead Boilerplate Cleanup (Ponytail Audit)

- **Date:** 2026-11-04
- **Decision/Reference:** Renamed `DashboardTab` to `AppTab` to accurately represent top-level application navigation rather than a single dashboard screen. Renamed `CHILD` to `CHILDREN`, and pruned redundant/dead getter accessors per ponytail audit findings.
- **What Changed:**
  - `AppTab.kt`:
    - Replaced `DashboardTab` with `enum class AppTab(labelResId, selectedIcon, unselectedIcon, topBarTitleResId)`.
    - Entries: `HOME`, `CHILDREN`, `DEVICES`, `MORE`.
    - Pruned redundant getters (`iconResId`, `selectedIconResId`, `unselectedIconResId`) and dead `topBarSubtitleResId`.
    - Added deprecated compatibility accessors (`typealias DashboardTab = AppTab`, `AppTab.Companion.CHILD`).
  - `NetNestBottomNavigationBar.kt`:
    - Updated parameter and iteration to use `AppTab`.
  - `DashboardUiState.kt` & `DashboardViewModel.kt`:
    - Updated `selectedTab: AppTab = AppTab.HOME` and `selectTab(tab: AppTab)`.
  - `DashboardScreen.kt`:
    - Updated tab switching branches to use `AppTab` and `AppTab.CHILDREN`.
  - Unit Tests:
    - Renamed `DashboardTabTopBarTest.kt` to `AppTabTest.kt` with clean assertions on `selectedIcon` and `unselectedIcon`.
    - Updated `DashboardViewModelTest.kt` to assert and select `AppTab` destinations.
- **Why It Changed:** User request: "/ponytail-audit why netnest bottom nav bar name is DashboardTab? Fix this and then /apk-delivery deliver the apk to my phone".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:dashboard:testDebugUnitTest`, `AppTabTest`, `DashboardViewModelTest`, `assembleDebug` successful.

## 1.44 — Fix Add Child FAB Action in ChildrenScreen

- **Date:** 2026-11-04
- **Decision/Reference:** Fixed an issue where the Extended FAB on `ChildrenScreen` did not open the `AddChildProfileDialog`. The FAB previously delegated to an external `onAddChildProfile` lambda passed from `DashboardScreen` (which only selected the Children tab), instead of invoking `ChildrenViewModel.onShowCreateClicked()`.
- **What Changed:**
  - `ChildrenScreen.kt`:
    - Removed `onAddChildProfile` parameter from `ChildrenScreen` and `ChildrenContent`.
    - Set ExtendedFloatingActionButton `onClick` directly to `viewModel::onShowCreateClicked`.
    - Set empty state action button directly to `onShowCreate` (`viewModel::onShowCreateClicked`).
  - `DashboardScreen.kt`:
    - Simplified `childrenTabContent` signature from `(@Composable (onAddChild: () -> Unit) -> Unit)?` to `(@Composable () -> Unit)?`.
  - `MainActivity.kt`:
    - Updated `childrenTabContent` slot wiring to call `ChildrenScreen` directly without passing an unused `onAddChild` lambda.
- **Why It Changed:** User request: "In children screen, add child fab didnt work".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:profiles:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `assembleDebug` successful.

## 1.45 — Organize Profiles Feature Module into Model, UI, and ViewModel Subpackages

- **Date:** 2026-11-04
- **Decision/Reference:** Reorganized the flat `:feature:profiles` module into dedicated MVVM/Clean Architecture subpackages matching `:feature:dashboard` and `AGENT.md §2.2`.
- **What Changed:**
  - `model/`:
    - Moved `ProfileUiModel.kt`, `ChildrenUiState.kt`, `ChildrenEvent.kt`, and `ChildProfileUiState.kt` into `package com.vibedevs3.netnest.feature.profiles.model`.
  - `ui/`:
    - Moved `ChildrenScreen.kt`, `ChildProfileScreen.kt`, `AddChildProfileDialog.kt`, and `AssignDevicesDialog.kt` into `package com.vibedevs3.netnest.feature.profiles.ui`.
  - `viewmodel/`:
    - Moved `ChildrenViewModel.kt` and `ChildProfileViewModel.kt` into `package com.vibedevs3.netnest.feature.profiles.viewmodel`.
  - `test/.../viewmodel/`:
    - Moved `ChildrenViewModelTest.kt` and `ChildProfileViewModelTest.kt` into `package com.vibedevs3.netnest.feature.profiles.viewmodel`.
  - `MainActivity.kt`:
    - Updated imports for `ChildrenScreen` and `ChildProfileScreen` to reference `com.vibedevs3.netnest.feature.profiles.ui.*`.
- **Why It Changed:** User request: "make the profiles directory files organized, use sub-folder".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:profiles:testDebugUnitTest`, `:app:testDebugUnitTest`, `:app:assembleDebug` successful.

## 1.46 — ChildProfileScreen M3 Expressive Redesign, Edit/Delete Support, & Per-Child Policy & Schedule Blocking

- **Date:** 2026-11-05
- **Decision/Reference:** Redesigned `ChildProfileScreen` to follow the `ChildrenScreen` design patterns, Material 3 Expressive standards, with `groupedCornerShape()` card groups, topbar edit button opening pre-filled `AddChildProfileDialog`, and bottom destructive delete button with confirm dialog.
- **What Changed:**
  - **Screen UI Redesign (`ChildProfileScreen.kt`):**
    - Integrated `NetNestSecondaryTopAppBar` with centered child title, back navigation arrow, and an edit action button (pencil icon) navigating directly to `AddChildProfileDialog` in edit mode.
    - Updated `ChildHeaderCard` to match `ChildrenScreen` styling: 54dp circle avatar, name, age stage, status pill, and embedded DNS Internet Protection toggle.
    - Linked Devices rendered as a grouped list utilizing `groupedCornerShape(index, totalCount)` and category-specific icons from `DeviceIconHelper`.
    - Renamed policy and schedule sections from technical "Layer 2" / "Layer 3" to user-friendly "Content Filtering" and "Internet Schedules".
    - Categories toggles consolidated into a single card with M3 subtle dividers; custom domain rules and internet schedules rendered as grouped cards with `groupedCornerShape()`.
    - Destructive "Delete Child Profile" button placed at the very bottom of the screen, opening an M3 confirmation dialog with unassign warning.
  - **Edit & Delete View Model Integration (`ChildProfileViewModel.kt` & `ChildProfileUiState.kt`):**
    - Added state fields for `showEditDialog`, `assignableDevices`, `isSyncingDevices`, `isUpdatingProfile`, `showDeleteDialog`, `isDeleting`.
    - Integrated `DeleteProfileUseCase` and `UpdateDeviceUseCase` to safely remove child profiles and manage device reassignment/unassignment.
    - Added `openEditDialog()`, `dismissEditDialog()`, `updateProfile()`, `openDeleteDialog()`, `dismissDeleteDialog()`, `confirmDelete()`, `onToggleAssignableDevice()`, and `onClearAllAssignableDevices()`.
  - **Dialog Extension (`AddChildProfileDialog.kt`):**
    - Added optional `initialName`, `initialAgeStage`, and `initialAvatarKey` parameters for edit mode prefilling.
    - Title and primary action button dynamically adapt to "Edit Child Profile" / "Save Changes" when editing.
  - **Strings & Tests (`strings.xml` & `ChildProfileViewModelTest.kt`):**
    - Added string resources for edit button, delete button, delete confirmation dialog, and section headers.
    - Updated unit tests to mock and assert edit state transitions, deletion flows, and event emissions.
- **Why It Changed:** User request: "policy and schedule block should be child specified... improve and fix the system. and then redesign the ChildProfileScreen... follow material 3 expressive design pattern... groupedCornerShape()... in topbar add a edit button and it navigates to AddChildProfileDialog... add delete child profile button as last components".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`, `tasks/plan.md`.
- **Affected Tests:** `:feature:profiles:testDebugUnitTest`, `:app:assembleDebug` passed.

## 1.47 — Ponytail Audit: Pruning Orphaned `:feature:policies` and `:feature:schedules` Presentation Modules

- **Date:** 2026-11-05
- **Decision/Reference:** Following migration of policy and schedule rules into per-child management on `ChildProfileScreen`, executed Ponytail audit and code review to remove dead code, unused feature modules, and redundant string resources.
- **What Changed:**
  - **Pruned Dead Presentation Modules (`:feature:policies` and `:feature:schedules`):**
    - Removed `android/feature/policies` (1,616 lines + 384 test lines) and `android/feature/schedules` (2,010 lines + 567 test lines), which had zero routes in `NavHost` and zero external callers.
    - Preserved all core domain use cases (`domain:policy`, `domain:schedule`) and data layer repositories (`data:policy`, `data:schedule`) utilized by `ChildProfileScreen`.
    - Unlinked both modules from `android/settings.gradle.kts` and `android/app/build.gradle.kts`.
  - **Pruned Dead Dashboard Strings:**
    - Removed 10 unused string resources from `feature:dashboard/src/main/res/values/strings.xml` left over from retired universal topbar tabs (`dashboard_topbar_policies_title`, `dashboard_topbar_schedules_title`, `dashboard_more_rules_*`, `dashboard_shortcut_policies_*`, etc.).
  - **Ponytail Review Optimizations (`ChildProfileScreen.kt` & `ChildProfileViewModel.kt`):**
    - Reused `KidAvatarHelper.parseAvatarKey(description)` instead of hand-rolled regex in `extractAvatarKeyFromDescription`.
    - Simplified `parseAgeStageFromDescription` via `ChildAgeStage.entries.find { ... } ?: ChildAgeStage.KID`.
    - Simplified device unassignment/assignment loops in `ChildProfileViewModel.updateProfile` with concise `.forEach { ... }`.
    - Added default parameters to `SectionHeaderRow` (`actionLabel = null`, `onAction = {}`) to eliminate boilerplate no-op lambdas.
- **Why It Changed:** User request: `/ponytail-audit audit again deeply and then /ponytail-review review` -> `Okay fix`.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:profiles:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:app:assembleDebug` passed (44 fewer Gradle tasks, -4,577 lines dead code).

## 1.49 — Standardized Top App Bar Typography, Action Button Dimensions, and Design Tokens Across All Screens

- **Date:** 2026-11-05
- **Decision/Reference:** Standardized all top app bars throughout the Android application to adhere to unified design tokens in :core:ui:components:
  - **Centralized Design Tokens (NetNestTopAppBar.kt):**
    - CompactTopAppBarHeight = 45.dp: Standardized compact height across all primary (NetNestTopAppBar, HomeTopAppBar) and secondary (NetNestSecondaryTopAppBar) top app bars.
    - TopBarActionButtonSize = 40.dp: Standardized action and navigation button container bounds.
    - TopBarActionIconSize = 24.dp: Standardized action and navigation icon size.
  - **Standardized Typography & Styling:**
    - Title: MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold) (22sp bold), single line, TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onBackground.
    - Navigation (back) Button: Modifier.size(TopBarActionButtonSize) (40.dp), Icon(modifier = Modifier.size(TopBarActionIconSize) = 24.dp, tint = MaterialTheme.colorScheme.onBackground).
    - Action Buttons: Introduced NetNestTopBarActionButton composable with ImageVector and Painter overloads, encapsulating the 40dp container, 24dp icon size, and default MaterialTheme.colorScheme.onBackground tint.
  - **Feature Module Adoptions:**
    - eature:dashboard (HomeTopAppBar.kt): Preserved completely untouched as the specialized primary Home destination with user avatar, display name, family role subtitle, and custom layout.
    - eature:devices (DevicesScreen.kt): Updated top bar refresh button to NetNestTopBarActionButton(icon = Icons.Default.Refresh, ...).
    - eature:activity (ActivityScreen.kt): Replaced raw 48dp IconButtons with NetNestTopBarActionButton(icon = Icons.Default.Delete, ...) and NetNestTopBarActionButton(icon = Icons.Default.Refresh, ...).
    - eature:profiles (ChildProfileScreen.kt): Replaced raw edit IconButton with NetNestTopBarActionButton(icon = Icons.Default.Edit, ...).
    - eature:settings (BoxProfileScreen.kt): Replaced raw refresh IconButton with NetNestTopBarActionButton(icon = Icons.Default.Refresh, ...).
    - Audited ChildrenScreen.kt, DiagnosticsScreen.kt, RouterDnsGuideScreen.kt, ConnectBoxScreen.kt, and DashboardScreen.kt, confirming zero non-standard top bar overrides remain.
  - **Testing & Verification:**
    - Created NetNestTopAppBarTokensTest.kt in :core:ui asserting top bar height and action button/icon tokens.
    - Verified all module unit test suites (:core:ui, :feature:dashboard, :feature:devices, :feature:profiles, :feature:activity, :feature:settings, :feature:setup) passing.
    - Full :app:assembleDebug completed successfully.
- **Why It Changed:** User request: /goal ... all topbars of all screens will be same. i mean title and action buttons. same font, font size etc, same icon size, colors etc.
- **Affected Documents:** docs/06-STATUS/CURRENT_STATUS.md, docs/06-STATUS/CHANGELOG.md, 	asks/plan.md, 	asks/todo.md.
- **Affected Tests:** NetNestTopAppBarTokensTest.kt, all unit tests passing.

## 1.48 — ChildProfileScreen Dedicated Assign Devices Dialog Flow & Empty State CTA

- **Date:** 2026-11-05
- **Decision/Reference:** Implemented a dedicated "Assign Devices" dialog navigation flow and M3 Expressive empty state card in `ChildProfileScreen` when no devices are linked, rather than routing through the full edit profile dialog, providing a focused, professional UX.
- **What Changed:**
  - **M3 Expressive Empty State Card (`ChildProfileScreen.kt`):**
    - When `uiState.assignedDevices` is empty, renders a centered Material 3 Expressive container card (`surfaceContainerLow`, 20dp corners) with a circular device icon badge (`com.vibedevs3.netnest.core.ui.R.drawable.ic_device_generic`), bold title ("No Devices Linked"), descriptive helper text, and a rounded pill CTA button ("Assign Devices" with plus icon).
    - When devices are present, provides a "Manage" action button in `SectionHeaderRow` for editing assignments at any time.
  - **Full-Screen Assign Devices Dialog (`ChildProfileScreen.kt`):**
    - Directly embeds `AssignDevicesContent` wrapped inside an edge-to-edge Dialog (`usePlatformDefaultWidth = false`, `statusBarsPadding()`, slide-up window animation) when `uiState.showAssignDevicesDialog` is true.
    - Prevents unnecessary friction of forcing the user through child name, age stage, and avatar picking when their intent is simply to link or unlink devices.
  - **ViewModel & State Integration (`ChildProfileViewModel.kt` & `ChildProfileUiState.kt`):**
    - Added `showAssignDevicesDialog: Boolean = false` to `ChildProfileUiState`.
    - Added `openAssignDevicesDialog()`: preselects currently linked devices and opens the dialog.
    - Added `dismissAssignDevicesDialog()`: closes dialog without applying changes.
    - Added `saveDeviceAssignments()`: diffs existing vs new selections, updates device profiles via `UpdateDeviceUseCase`, reports successes or partial failures via `_events`, and dismisses dialog.
  - **Localized Strings (`strings.xml`):**
    - Added English string resources: `child_profile_no_devices_title`, `child_profile_no_devices_desc`, `child_profile_assign_devices_cta`, `child_profile_manage_devices_action`.
  - **Unit Tests with Turbine (`ChildProfileViewModelTest.kt`):**
    - Added comprehensive unit tests asserting `openAssignDevicesDialog` / `dismissAssignDevicesDialog` state transitions, `onToggleAssignableDevice`, `onClearAllAssignableDevices`, and `saveDeviceAssignments` for both success and failure cases using `app.cash.turbine.test`.
- **Why It Changed:** User request: "In ChildProfileScreen, there is assigned devices section. If no devices has assigned then show a button like add device, when user click it then navigate to Add child profile dialog or assign device dialog, which will be best. And the ui flow and ux should be professional."
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:profiles:testDebugUnitTest`, `:app:assembleDebug` passed.

- **Date:** 2026-11-06
- **Decision/Reference:** ADR-019 (Layer 2 Service-Specific Blocking, Layer 3 Bonus Time & Schedule Presets, and Modal Bottom Sheet Hybrid Navigation).
- **What Changed:**
  - **Backend Layer 2 Service Blocking & Category Expansion (`policy_reconciliation_service.py` & `policy_evaluator.py`):**
    - Added `SERVICE_DOMAINS` dictionary covering 6 key child services: YouTube, TikTok, Instagram, Facebook, Roblox, and Discord.
    - Added category domain lists for `streaming` (Netflix, Disney+, Prime Video, Hulu, Spotify) and `p2p` (ThePirateBay, 1337x, YTS, RARBG).
    - Updated `compile_adguard_rules()` to compile `rule_type == "SERVICE"` with client IP scoping `{prefix}{svc_domain}^$client={ip}`.
    - Updated pure `evaluate_request()` in `policy_evaluator.py` to evaluate service rules matching `SERVICE_DOMAINS`.
    - Added comprehensive pytest test cases in `test_policy_reconciliation_service.py` and `test_evaluator.py`. 121/121 backend tests passing.
  - **Android Layer 2 & Layer 3 Integration (`ChildProfileUiState.kt` & `ChildProfileViewModel.kt`):**
    - Added `isServiceBlocked(serviceKey)` and `blockedServices: List<String>` to `ChildProfileUiState`.
    - Injected `PauseScheduleUseCase` and `ResumeScheduleUseCase` into `ChildProfileViewModel`.
    - Added `toggleService(serviceKey, shouldBlock)` for one-tap service rules (`Rule(type = "SERVICE", target = serviceKey, action = "BLOCK")`).
    - Added `grantBonusTime(scheduleId, durationMinutes = 30)` and `resumeScheduleProtection(scheduleId)`.
    - Added comprehensive unit tests in `ChildProfileViewModelTest.kt` covering service toggling, bonus time granting, and schedule resuming.
  - **Android UI / UX Modernization (`ChildProfileScreen.kt`):**
    - **Blocked Apps & Services (Layer 2):** Added a dedicated 2-column grid section with 6 services (YouTube, TikTok, Instagram, Facebook, Roblox, Discord), brand-colored badges, title, and direct switch toggles.
    - **Context-Aware Schedules & Bonus Time (Layer 3):** Added active amber warning banner with "Resume" CTA when schedule is paused, and quick-action "+30m Bonus" and "+1h Bonus" chips when schedule is active and unpaused.
    - **Modal Bottom Sheets (Modern Bottom-Anchored Ergonomics):**
      - Replaced `AddDomainRuleDialog` with `AddDomainRuleBottomSheet` (`ModalBottomSheet`, drag handle, filter chips, pill CTA).
      - Replaced `AddChildScheduleDialog` with `AddScheduleBottomSheet` (`ModalBottomSheet`, drag handle, Bedtime/Study Hours preset quick-fill chips, time fields, day selectors, pill CTA).
      - Replaced center `AlertDialog` delete confirm with `DeleteProfileConfirmationBottomSheet` (warning icon, disclaimer, dual pill buttons).
    - **Preserved Full-Screen Dialogs:** Retained `AssignDevicesDialog` and `AddChildProfileDialog` as edge-to-edge full-screen dialogs to optimize scroll-heavy multi-item workflows.
- **Why It Changed:** User request & research document (`Self_Hosted_Parental_Network_Guardian_Project_Document.docx`): Expanded Layer 2 and Layer 3 parental controls and updated dialog UX to beautiful Material 3 Modal Bottom Sheets.
- **Affected Documents:** `docs/00-START-HERE/DECISIONS.md`, `docs/01-REQUIREMENTS/SRS.md`, `docs/02-ARCHITECTURE/DNS.md`, `docs/02-ARCHITECTURE/BACKEND.md`, `docs/02-ARCHITECTURE/ANDROID_SCREEN_INVENTORY_AND_UX_PLAN.md`, `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** Backend (121 tests passed), `:feature:profiles:testDebugUnitTest`, `:domain:schedule:testDebugUnitTest`, `:data:schedule:testDebugUnitTest`, and `:app:assembleDebug` passed cleanly.

- **Date:** 2026-11-06
- **Decision/Reference:** Universal Modal Bottom Sheet Design System (`NetNestModalBottomSheet`).
- **What Changed:**
  - **Reusable Shared Component (`NetNestModalBottomSheet.kt` in `:core:ui`):**
    - Created `NetNestModalBottomSheet` in `com.vibedevs3.netnest.core.ui.components` encapsulating the unified design: floating 8dp margin padding (`.padding(8.dp).statusBarsPadding().navigationBarsPadding()`), 40dp rounded corners (`RoundedCornerShape(40.dp)`), flat 0dp elevation, `surface` container color, and a standardized pill drag handle (`Box` 40x4dp, 2dp corner radius, `Color.Gray.copy(alpha = 0.3f)`).
    - Updated `NetNestBottomSheetShape = RoundedCornerShape(40.dp)` in `com.vibedevs3.netnest.core.ui.theme.Shape.kt`.
    - Added design system token test suite `NetNestModalBottomSheetTokensTest.kt` in `:core:ui`.
  - **Full-App Bottom Sheet Standardization:**
    - Migrated `NetNestHelpSheet` in `:core:ui`.
    - Migrated `ParentUserGuideSheet` in `:feature:dashboard`.
    - Migrated `AssignPolicyOverrideBottomSheet`, `AssignProfileBottomSheet`, and `DeviceDetailBottomSheet` in `:feature:devices`.
    - Migrated `AddDomainRuleBottomSheet`, `AddScheduleBottomSheet`, and `DeleteProfileConfirmationBottomSheet` in `:feature:profiles`.
    - Migrated `AdminAuthBottomSheet` and `ChangePasscodeBottomSheet` in `:feature:setup`.
- **Why It Changed:** User request: "create a universal bottom sheet design, sothat we can use it to all bottom sheets. and after that use into all bottom sheets".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:setup:testDebugUnitTest`, and `:app:assembleDebug` passed cleanly.

- **Date:** 2026-11-06
- **Decision/Reference:** Material 3 Expressive & UI/UX Pro Max Redesign of `AddDomainRuleBottomSheet` (Borderless Refinement, Solid Filled Action Buttons & Researched Presets).
- **What Changed:**
  - **Hero Artwork Crop:** Configured `contentScale = ContentScale.Crop` inside a 160dp rounded container (`RoundedCornerShape(24.dp)`), zooming into the central browser and security shield artwork seamlessly.
  - **Solid Filled Action Cards:** Styled "Block Site" and "Always Allow" action buttons with solid, vibrant filled colors when selected:
    - *Block Site:* Solid filled `MaterialTheme.colorScheme.error` container with crisp white text (`onError`) and translucent white circular icon badge.
    - *Always Allow:* Solid filled vibrant emerald green container with crisp white text and translucent white circular icon badge.
  - **Borderless M3 Expressive Architecture:** All cards, surfaces, and preset chips rendered completely borderless per M3 Expressive container fill and tonal depth specifications.
  - **Researched Dynamic Presets:** Added internet-researched platform presets tailored to user intent:
    - *Block mode:* 12 top blocked distraction/social platforms (`youtube.com`, `tiktok.com`, `roblox.com`, `discord.com`, `instagram.com`, `snapchat.com`, `reddit.com`, `twitch.tv`, `netflix.com`, `facebook.com`, `x.com`, `pinterest.com`).
    - *Allow mode:* 10 top whitelisted educational/safe learning platforms (`khanacademy.org`, `wikipedia.org`, `pbskids.org`, `duolingo.com`, `scratch.mit.edu`, `code.org`, `google.com`, `classroom.google.com`, `coolmathgames.com`, `brainpop.com`).
  - **Borderless Preview Banner:** Real-time feedback banner rendered with rounded borderless surface (`RoundedCornerShape(16.dp)`).
  - **Ergonomic Domain Input & Expressive Action CTA:** Globe leading icon (`ic_globe.xml`), one-tap clear button (`Icons.Default.Close`), URL auto-sanitization, and 52dp pill button adapting to action.
- **Why It Changed:** User request & design audit: crop the hero image, style Block Site and Always Allow buttons with solid filled colors, remove borders and dots, and add comprehensive internet-researched presets.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:profiles:testDebugUnitTest`, `:core:ui:testDebugUnitTest`, and `:app:assembleDebug` passed cleanly.

- **Date:** 2026-11-06
- **Decision/Reference:** UX & Layout Optimization for `AddDomainRuleBottomSheet` (Height Reduction & Horizontal Preset Carousel).
- **What Changed:**
  - **Height Optimization (~210dp reduction):**
    - Reduced top hero card height from 160dp to a sleek 96dp banner (`RoundedCornerShape(20.dp)`), keeping central shield artwork focused while prioritizing form controls.
    - Compacted action decision cards (Block vs Allow) with refined padding (12dp) and 32dp circular icons.
    - Reduced vertical gaps and content padding (`Arrangement.spacedBy(12.dp)`, bottom padding 24dp).
  - **Frequently Blocked Sites UI/UX Redesign:**
    - Replaced the clunky multi-line `FlowRow` with a horizontal scrolling `LazyRow` carousel.
    - Each preset now features brand identity emoji badges (`▶` YouTube, `🎵` TikTok, `🎮` Roblox, `💬` Discord, etc.), bold service labels, clean domain subtitles, and smooth animated selection states.
    - Added clean header with subtle "Tap to autofill" hint.
- **Why It Changed:** User request: reduce bottom sheet height slightly (around 200–220dp) to give visual priority to the form and domain presets, and redesign the frequently blocked sites flow row with better UI and UX.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:profiles:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-06
- **Decision/Reference:** Clean UI Redesign of `AddDomainRuleBottomSheet` (Hero Image Removal, Header Dismiss, Section Headers, Authentic Logos) & Game Expansion in `ChildProfileScreen`.
- **What Changed:**
  - **Removed Hero Image:** Deleted `img_domain_rule_hero.jpg` from core and profiles drawables and eliminated the top banner from `AddDomainRuleBottomSheet` to maximize form prominence and clean visibility.
  - **Header Dismiss Action:** Placed an accessible, circular close button (`Icons.Default.Close`) on the right side of the sheet's title and subtitle.
  - **Structured Section Headers & Expressive Spacing:** Implemented `SheetSectionHeader` components ("RULE ACTION", "TARGET DOMAIN", "QUICK PRESETS") with generous padding and container contrast.
  - **Authentic Vector Logos for Presets:** Created 22 sharp Android vector drawables for popular platforms (Reddit, Twitch, Netflix, Snapchat, X, Pinterest, Spotify, Steam, Epic Games, ChatGPT, Kick, 9GAG, Khan Academy, Wikipedia, Duolingo, PBS Kids, Scratch, Code.org, Classroom, Coolmath, BrainPOP, Quizlet) and rendered them with `Color.Unspecified` to preserve brand identity.
  - **Expanded Games & Zero Duplication:** Added PUBG Mobile (`pubg`), Free Fire (`freefire`), FC Mobile (`fcmobile`), and eFootball (`efootball`) to `ChildProfileScreen`'s `BlockedServicesGroup`. Excluded all 10 toggleable services from `AddDomainRuleBottomSheet` to completely prevent UI duplication.
- **Why It Changed:** User request: remove hero image, add right-side dismiss button, use section headers, improve padding and visibility, use actual logos for presets, add popular games to ChildProfileScreen, and avoid duplicating apps between screen and sheet.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:profiles:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-06
- **Decision/Reference:** Material 3 Expressive Redesign of `AddScheduleBottomSheet` (Header Dismiss, Time Picker Dialogs, Presets Carousel, Repeating Days & Summary Banner).
- **What Changed:**
  - **Header Dismiss Action:** Placed a 36dp circular close button (`Icons.Default.Close`) on the right of title and subtitle, matching `AddDomainRuleBottomSheet`.
  - **Curated Curfew Presets Carousel:** Introduced horizontal `LazyRow` offering 5 presets (Bedtime 🌙, Study Hours 📚, School Hours 🎒, Dinner Time 🍽️, Custom ⚙️) with animated color highlights and timing hints.
  - **Interactive Material 3 Time Picker Dialogs:** Replaced raw text inputs with 20dp rounded tap-to-pick cards ("Starts At" and "Resumes At") displaying 12-hour formatted time (`09:00 PM`) and 24-hour raw tag. Tapping triggers native Compose Material 3 `TimePickerDialog` with analog clock dial and digital modes.
  - **Repeating Days Selection:** Added quick group chips (`Every Day`, `Weekdays`, `Weekends`) and 7 distinct 42x44dp pill toggle buttons (`Mon` through `Sun`) with animated states and minimum 1-day safety guard.
  - **Live Summary Preview Banner:** Dynamic borderless card displaying real-time summary (e.g., "Internet pauses from 09:00 PM to 07:00 AM on Every Day").
  - **M3 Expressive Compliance:** No card borders, rich tonal contrast with `surfaceContainerHigh` and `primaryContainer`, generous 48dp+ touch targets, and full English string resources in `values/strings.xml`.
- **Why It Changed:** User request: redesign the `AddSchedule` bottom sheet with clean UI, better UX, and consistency with `AddDomainRuleBottomSheet`.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:profiles:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-06
- **Decision/Reference:** Adoption of DIU Campus Schedule Bottom Sheet Design Patterns in `AddDomainRuleBottomSheet` and `AddScheduleBottomSheet`.
- **What Changed:**
  - **Atmospheric Gradient Headers:** Applied vertical gradient header background (`Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.12f), Color.Transparent))`) paired with a 40dp rounded icon badge (`RoundedCornerShape(14.dp)`) and primary-tinted dismiss close button (`Icons.Default.Close`).
  - **DIU SectionBlock Architecture:** Replaced flat text headers with DIU-styled `SectionBlock` components featuring `titleMedium` (SemiBold, 15sp), generous 20dp inter-section spacing, and optional trailing controls.
  - **Tonal Option Cards with Refined Border Strokes:** Replaced solid color blocks in Rule Action selection with DIU's signature card style (`RoundedCornerShape(18.dp)`, 1dp `BorderStroke`, 36dp inner icon box, subtle 8% alpha container tint when selected, and crisp typography).
  - **Tonal Outlined Inputs:** Styled text fields with `surfaceContainerLow` container fills, dynamic accent focused borders, and rounded 16dp corners.
  - **Interactive Time Window Cards:** Modeled directly after DIU's `ClassUpdateBottomSheet` time/room card pattern with 16dp corners, subtle border strokes, and embedded 12h display + 24h tags.
  - **DIU Action Button Pattern:** Elevated primary submit buttons to 54dp height with 27dp rounded pill shapes, subtle elevation (2dp default / 0dp pressed), progress indicators, and leading action icons.
  - **Lightweight Vertical Scrollbar:** Introduced `simpleVerticalScrollbar` extension in `:core:ui` drawing an elegant floating scroll indicator directly on scrollable bottom sheet bodies.
- **Why It Changed:** User request: examine the bottom sheet design pattern in the DIU Campus Schedule project directory and apply those exact patterns across both bottom sheets.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:profiles:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-06
- **Decision/Reference:** Complete Bottom Sheet Redesign with Big Instructional Headers, Zero Borders, Zero Gradients, and 100% Material Theme.
- **What Changed:**
  - **Big Instructional Section Headers (Zero Subtitle Clutter):** Added prominent 17sp bold instructional headers across both sheets (`"Select a rule"`, `"Enter target domain"`, `"Or pick a popular website"`, `"Choose a schedule preset"`, `"Name your schedule"`, `"Set curfew time"`, `"Select active days"`), directly telling the user what action to take without redundant subtitles or noise.
  - **Zero Borders on Cards, Buttons, and Chips:** Set `border = null` on all cards, buttons, and chips across both bottom sheets, relying on M3 tonal surface containers (`surfaceContainerHigh`, `surfaceContainerLow`, `primaryContainer`, `errorContainer`) for clear, high-contrast visual grouping without border stroke clutter.
  - **Removed All Gradients & Decorative Badges:** Stripped top atmospheric gradient background boxes and decorative icon badges from both bottom sheets. Replaced with clean, standard title and subtitle on the left and a simple close icon button on the right.
  - **100% Material Theme Color Tokens (Zero Hardcoded Color Literals):** Eliminated all hardcoded `Color(0x...)` constants across both bottom sheets. All backgrounds, borders, typography, and icons now strictly source from `MaterialTheme.colorScheme` (`errorContainer`, `onErrorContainer`, `primaryContainer`, `onPrimaryContainer`, `surfaceContainerLow`, `surfaceContainerHigh`, `onSurface`, `onSurfaceVariant`, `outlineVariant`).
  - **Crystal-Clear Rule Action Toggle:** Replaced complex multi-layer cards in `AddDomainRuleBottomSheet` with a high-contrast side-by-side mode toggle ("Block Website" vs "Always Allow"), eliminating user ambiguity.
  - **Streamlined Quick Suggestions:** Replaced heavy nested cards with clean, lightweight borderless `FilterChip` suggestion pills for common platforms.
  - **Intuitive Curfew Schedule Flow:** In `AddScheduleBottomSheet`, simplified time window into clean, recognizable borderless tap cards, simplified preset chips, and clear day selection pills.
- **Why It Changed:** User feedback: bottom sheets were confusing to use; requested big instructional section headers ("Select a rule", "Enter target domain"), zero borders on cards/buttons, zero gradients/decorative icons, zero hardcoded colors, and strict adherence to clean Material Theme tokens.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:profiles:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-06
- **Decision/Reference:** Decouple Rule Button Color from Form & Apply Green Theme Token for "Always Allow" in `AddDomainRuleBottomSheet`.
- **What Changed:**
  - **M3 Expressive `ButtonGroup` Rule Selector:** Utilized Compose Material 3 1.5 built-in `ButtonGroup` with `ToggleButton` and connected shape styling for the rule selection ("Block" vs "Always Allow").
  - **Decoupled Form Colors:** Form elements (`OutlinedTextField`, `FilterChip` suggestion pills, and the primary submit `Button`) now strictly use brand `primary` colors instead of dynamically shifting to error-red when "Block" is selected.
  - **Green Theme Color for "Always Allow":** Assigned `MaterialTheme.netnestExtendedColors.statusOnline` (green) and `onStatusOnline` as checked colors for the "Always Allow" toggle button.
  - **Error Color for "Block":** Assigned `MaterialTheme.colorScheme.error` and `onError` for the "Block" toggle button.
  - **Preserved User Modifications:** Retained user layout adjustments (20dp horizontal padding, `Icons.Rounded.Close` with primary tint, removal of custom scrollbar).
- **Why It Changed:** User requested: "remove rule button based color for AddWbsiteRuleBottomSheet, and for Always Allow use green color" and "dont touch my changes. use ButtonGroup() in built function for Select a rule buttons".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:profiles:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-06
- **Decision/Reference:** Meaningful, Use-Case Focused Redesign of `AddScheduleBottomSheet` with M3 Expressive `ButtonGroup`.
- **What Changed:**
  - **M3 Expressive `ButtonGroup` Routine Selector:** Replaced loose chip list with built-in `ButtonGroup` connected toggle buttons for primary routines (Bedtime 🌙, Study Hours 📚, and Custom ⚙️), instantly pre-populating smart defaults for curfew hours, days, and naming.
  - **M3 Expressive `ButtonGroup` Repeat Recurrence:** Replaced loose frequency chips with a second connected `ButtonGroup` (Every Day, Weekdays, Weekends) paired with individual day toggle pills underneath.
  - **Clear Cause-and-Effect Time Cards:** Labeled pickers as "Pause internet at" (with red "Internet turns OFF" status cue) and "Resume internet at" (with green "Internet restored" status cue).
  - **Live Impact Preview Card:** Displays a plain-English preview banner summarizing the schedule's active impact (e.g. "Internet pauses overnight (09:00 PM – 07:00 AM) • Repeats on Every Day").
  - **Strict Constraint Adherence:** Zero card/button borders (`border = null`), zero gradient headers or decorative badge icons, clean right-aligned dismiss button (`Icons.Rounded.Close` with primary tint), and 100% MaterialTheme color tokens.
- **Why It Changed:** User request: "redesign the add schedule bottom sheet content. use ButtonGroup() function. make the design meaningful, better use case focusing".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:profiles:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-06
- **Decision/Reference:** Streamline Time Cards & Remove Overnight Summary Card in `AddScheduleBottomSheet`.
- **What Changed:**
  - **Refined Time Card Typography:** Replaced the two stacked label/hint texts with a single, clear header label ("Pause Internet" / "Resume Internet") using semi-bold typography, paired with prominent 20sp bold time displays. Removed secondary hint texts ("Internet turns OFF" / "Internet restored").
  - **Removed Overnight Summary Card:** Removed the "Internet pauses overnight" summary banner and associated helper functions to declutter the sheet and keep the layout focused.
- **Why It Changed:** User request: "there is two texts into pause and resume button, show one better text with better font design. remove the Internet pauses overnight card".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:profiles:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-06
- **Decision/Reference:** Fix Action Buttons in Add Domain Rule & Add Schedule Bottom Sheets via TDD.
- **What Changed:**
  - **Auto-create & Link Dedicated Policy:** Implemented `ensurePolicy()` in `ChildProfileViewModel` which checks for an existing policy, syncs from the repository, or creates a new dedicated parental control policy and links it to the profile.
  - **Initial Sync on Profile Screen:** Added initial synchronization of policies and schedules (`syncPoliciesUseCase` and `syncSchedulesUseCase`) when opening child profiles.
  - **Schedule Filter Enhancement:** Updated `observeChildData()` to ensure schedules matching `childPolicy.id` are visible immediately without waiting for profile entity reload.
  - **TDD Unit Tests:** Added unit tests verifying auto-creation and linking of policies when adding domain rules and schedules for child profiles with null `policyId`.
- **Why It Changed:** User request: "/ponytail-audit /test-driven-development the action buttons of AddWebsiteRuleBottomSheet and AddScheduleBottomSheet doesnt work. fix".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `ChildProfileViewModelTest`, `:feature:profiles:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-06
- **Decision/Reference:** Real App Logos & 2-Line Wrapping for Blocked Apps and Services in `ChildProfileScreen`.
- **What Changed:**
  - **Applied Drawable Logos:** Linked vector drawable logo resources (`ic_logo_youtube`, `ic_logo_tiktok`, `ic_logo_instagram`, `ic_logo_facebook`, `ic_logo_roblox`, `ic_logo_discord`, `ic_logo_pubg_mobile`, `ic_logo_freefire`, `ic_logo_fc_mobile`, `ic_logo_efootball`) into `BlockedServicesGroup` in place of placeholder abbreviation text badges.
  - **Clean Icon Container:** Rendered each logo centered inside an 8dp rounded `surfaceContainerHigh` container with `Color.Unspecified` tint to preserve original brand colors.
  - **2-Line Text Wrapping:** Updated service labels to `maxLines = 2` with `TextOverflow.Ellipsis` for optimal readability and graceful wrapping across screen densities.
  - **Zero Border Compliance:** Removed outline borders (`border = null`) on blocked service cards.
- **Why It Changed:** User request: "i have added icons in drawable for Blocked Apps and Services in ChildProfileScreen, apply those icons and for label use max line 2".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:profiles:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-06
- **Decision/Reference:** Fix Content Filtering & Service Toggles Not Turning On via TDD.
- **What Changed:**
  - **Optimistic State Update:** Refactored `toggleCategory()` and `toggleService()` in `ChildProfileViewModel` to immediately update `_uiState` with optimistic rules so controlled Compose switches flip on/off without snapping back or lagging on async flows.
  - **Robust Policy Provisioning:** Fixed `ensurePolicy()` to query repository policies via `observePoliciesUseCase().first()` before calling `createPolicyUseCase()`, avoiding redundant policies and unique-name constraint violations on the backend.
  - **State Preservation in Child Observer:** Enhanced `observeChildData()` to prevent overwriting active or in-flight policy rules with empty rule lists when Room emits asynchronously.
  - **Whole-Row Clickability:** Applied `Modifier.toggleable(role = Role.Switch)` with `Switch(onCheckedChange = null)` across category rows and service items in `ChildProfileScreen.kt`, allowing user taps anywhere on the row/tile to toggle the switch.
  - **TDD Test Suite:** Added 5 new unit tests in `ChildProfileViewModelTest` verifying optimistic blocking, unblocking, auto-policy creation, error rollback, and service blocking.
- **Why It Changed:** User request: "/ponytail-audit /test-driven-development Content Filtering options doesnt work, those dont turn on. fin out the bug and fix".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `ChildProfileViewModelTest`, `:feature:profiles:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-06
- **Decision/Reference:** Eliminate Device-Level Policy Override and Redundant Device Schedule Blocking.
- **What Changed:**
  - **Single Source of Truth:** Policy-based blocking (Layer 2) and schedule-based blocking (Layer 3) are now strictly profile-based (via Child Profiles).
  - **DevicesScreen Simplification:** Removed policy override badges from `DeviceCard`, removed "Policy Override" from the device dropdown menu, and removed `AssignPolicyOverrideBottomSheet.kt`.
  - **DeviceDetailBottomSheet Streamlining:** Removed the Filtering Policy section and override action button. Unified remaining cards to `RoundedCornerShape(24.dp)` and `containerColor = surface`.
  - **Module Decoupling:** Removed `:domain:policy` dependency from `:feature:devices` `build.gradle.kts` and eliminated `ObservePoliciesUseCase` from `DevicesViewModel`.
- **Why It Changed:** User request: "in devices screen you can see we have some features. we dont need device based policy blocking and device based schedule blocking. remove them. policy blocking and schedule blocking only should be child profile based that we already implemented into child profile screen."
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `DevicesViewModelTest`, `:feature:devices:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-06
- **Decision/Reference:** Streamline DeviceCard and Redesign DeviceDetailsBottomSheet.
- **What Changed:**
  - **DeviceCard Clutter Elimination:** Removed `Model`, `IP`, and `MAC` text lines from `DeviceCard` in `DevicesScreen.kt`. Card now neatly shows device category icon, name, assigned child (if assigned), right chevron button, and anchored DNS Protection toggle.
  - **DeviceDetailsBottomSheet Implementation:** Created `DeviceDetailsBottomSheet.kt` replacing `DeviceActionsBottomSheet.kt`.
    - Header: Device type vector icon (`DeviceIconHelper`), device headline name, and dismiss close (X) icon button with primary tint.
    - Info Container: Structured key-value rows with dividers for `Model`, `IP Address`, and `MAC Address`.
    - Action Rows: "Assign to Child" (displaying current profile or "Unassigned") and "Rename Device" with trailing chevrons.
  - **Strings & Resources:** Added `devices_detail_model`, `devices_detail_ip`, `devices_detail_mac`, and `devices_details_title` string resources.
- **Why It Changed:** User request: "remove Model, IP, MAC from device card. redesign and rename DeviceActionsBottomSheet and there show device type icon, name, model, ip, mac, assigned to child, rename".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `DevicesViewModelTest`, `:feature:devices:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-07
- **Decision/Reference:** Redesign Assigned Child Display in DeviceCard to Pill with Profile Picture.
- **What Changed:**
  - Added `assignedProfileAvatarRes: Int?` to `DeviceUiModel`.
  - Resolved child profile avatar drawable in `DevicesViewModel` via `KidAvatarHelper.getAvatarForProfile(profile.id, profile.description).drawableResId`.
  - Replaced plain text child string in `DeviceCard` with a pill/chip (`Surface(shape = RoundedCornerShape(50))`) displaying the child's circular profile picture and name.
- **Why It Changed:** User request: "in device card, redesign the assigned child text, make it chip/pill with child profile picture".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:devices:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-07
- **Decision/Reference:** Show Connected Time Below Device Headline in DeviceCard.
- **What Changed:**
  - Added `connectedTime: String?` to `DeviceUiModel`.
  - Mapped formatted ISO timestamp from `Device.lastSeen` (fallback `updatedAt`) using `NetNestTimeFormat.formatIsoDateTime` in `DevicesViewModel`.
  - Displayed `Connected: <connectedDisplay>` text below device name in `DeviceCard` matching the pattern used in `AssignDevicesDialog`.
- **Why It Changed:** User request: "in device card show device Connected data below to device name like \"Connected: \". see AssignDevicesDialog, you can see how we showed connected data."
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:devices:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-07
- **Decision/Reference:** Replace ALL Filter with Active and Add Offline Filter Chip.
- **What Changed:**
  - Updated `DeviceFilter` enum from `ALL, UNASSIGNED, PROTECTED, PAUSED` to `ACTIVE, OFFLINE, UNASSIGNED, PROTECTED, PAUSED`.
  - Default selected filter is now `DeviceFilter.ACTIVE`, filtering devices by `it.isOnline`.
  - Added `DeviceFilter.OFFLINE` chip filtering devices by `!it.isOnline`.
  - Added `devices_filter_active` and `devices_filter_offline` string resources.
- **Why It Changed:** User request: "we dont need All filter, replace ALL filter chip to Active chip and show all active devices, and add another chip Offline".
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:devices:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-07
- **Decision/Reference:** Implement Option A — Filtered Protection Events Architecture & Hardware Wear Prevention.
- **What Changed:**
  - Added `ACTIVITY_SYNC_BLOCKED_ONLY: bool = True` to backend settings (`backend/app/core/config.py`).
  - Refactored `activity_sync_service.py` to filter out benign `ALLOW` queries during SQLite ingestion, persisting only security threats, parental controls, and schedule blocks. Tracks `skipped_allowed` while preserving proper timestamp cursor advancement.
  - Added unit test `test_run_activity_sync_skips_allowed_when_blocked_only` in `test_activity_sync_service.py`.
  - Rebranded Android Activity UI to "Protection Events" with reassuring empty states and streamlined filter UX (hiding redundant `Allowed` chip when running under Option A).
- **Why It Changed:** User request & Senior Engineer Architectural Decision: Prevents 100k+ daily SQLite writes on NetNest Box flash storage (SD card/eMMC), eliminating wear-out risk, WAL bloat, and database corruption while providing a high-value Protection Events feed for parents.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`, `backend/app/core/config.py`, `backend/app/services/activity_sync_service.py`, `android/feature/activity/src/main/res/values/strings.xml`, `android/feature/activity/src/main/java/com/vibedevs3/netnest/feature/activity/ActivityScreen.kt`.
- **Affected Tests:** `backend/tests/services/test_activity_sync_service.py`, `:feature:activity:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:data:activity:testDebugUnitTest`.

- **Date:** 2026-11-07
- **Decision/Reference:** Promote Protection Events Activity Screen to Bottom Navigation Bar.
- **What Changed:**
  - Expanded `AppTab` enum from 4 to 5 main destinations (`HOME`, `CHILDREN`, `DEVICES`, `ACTIVITY`, `MORE`).
  - Wired `ic_nav_insights_filled` / `ic_nav_insights_outlined` and strings for `AppTab.ACTIVITY`.
  - Added `activityTabContent` composable slot in `DashboardScreen` and wired top bar and content containers.
  - Redirected `onNavigateToActivity` triggers in Home and More tabs to switch directly to `AppTab.ACTIVITY`.
  - Injected `ActivityScreen` into `DashboardScreen` via `MainActivity` and eliminated redundant standalone navigation route.
  - Updated `AppTabTest` suite to assert 5 locked primary destinations and unique resource mappings.
- **Why It Changed:** User request to make the Activity (Protection Events) screen a primary first-class destination in the bottom navigation bar alongside Home, Children, Devices, and More.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:dashboard:testDebugUnitTest`, `:feature:activity:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-07
- **Decision/Reference:** Activity Tab Icon Restoration, Title Standardization, and Expressive Pull-To-Refresh.
- **What Changed:**
  - Restored dedicated `ic_nav_activity_filled` and `ic_nav_activity_outlined` drawables from repository history to `feature:dashboard`.
  - Updated `AppTab.ACTIVITY` and tests to use `ic_nav_activity_filled` and `ic_nav_activity_outlined`.
  - Renamed Activity screen and top bar titles to concise one-word "Activity" in both dashboard and activity strings.
  - Removed top bar refresh action button from `ActivityScreen`.
  - Implemented `PullToRefreshBox` with `rememberPullToRefreshState()` and `PullToRefreshDefaults.LoadingIndicator` matching `ChildrenScreen` pattern.
- **Why It Changed:** User request: restore activity outlined/filled icons, set topbar title to "Activity", remove refresh button, and match pull-to-refresh UX of Children screen.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:activity:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-07
- **Decision/Reference:** Use Custom Illustration for Activity Empty State.
- **What Changed:**
  - Added empty state illustration `img_empty_activity.png` to `android/feature/activity/src/main/res/drawable/`.
  - Updated `ActivityScreen.kt` to reference `R.drawable.img_empty_activity` with calibrated `illustrationModifier = Modifier.size(width = 220.dp, height = 150.dp).padding(bottom = 16.dp)`.
- **Why It Changed:** User request: use custom empty state artwork asset stored directly in the `features/activity` package resources.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:activity:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-07
- **Decision/Reference:** Redesign Error Message, Error Handling & Related UX with Material 3 Expressive.
- **What Changed:**
  - Designed dual-tier error architecture in `:feature:activity`:
    1. Full-Screen Error State (`ActivityFullScreenError`): Card-free M3 Expressive layout with 72dp squircle emblem container (`RoundedCornerShape(22.dp)`), `errorContainer` surface tint, bold title "Unable to Load Activity", human-friendly diagnosis, and high-emphasis 48dp pill button (`RoundedCornerShape(24.dp)`) with `Icons.Default.Refresh` and "Retry".
    2. Inline Sync Error Banner (`ActivitySyncErrorBanner`): Embedded directly at the top of the event list when cached events exist, preventing list blank-outs on failed pull-to-refresh. Features `errorContainer` surface with subtle border, 36dp badge with warning icon, "Sync Failed" title, error description, compact "Retry" text button, and 36dp touch-accessible "Dismiss" icon button.
  - Added `dismissErrorMessage()` to `ActivityViewModel`.
  - Added exception mapping in `ActivityViewModel` translating raw socket/HTTP/network errors into parent-friendly localized strings (`activity_error_box_unreachable`, `activity_error_timeout`, `activity_error_auth_failed`, `activity_error_server`, `activity_error_generic`) instead of raw stack traces.
  - Added strings in `values/strings.xml` for error states, banners, and dismiss actions.
  - Corrected empty state action button copy from "Retry" to "Refresh Events" (`activity_refresh`).
  - Added comprehensive unit tests in `ActivityViewModelTest`: testing error state preservation during pull-to-refresh (offline-first resilience), `dismissErrorMessage()`, `ConnectException` mapping, and `SocketTimeoutException` mapping.
- **Why It Changed:** User request: redesign error message, error handling, and related UI/UX using professional, production-grade Material 3 Expressive principles with zero bulky AI slop.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:activity:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-07
- **Decision/Reference:** Material 3 Expressive Activity Content Redesign (Surface Cards, 24dp Corners, No Borders, No Nested Cards/Pills).
- **What Changed:**
  - Redesigned `ActivitySummaryHeroCard`: unified 24.dp rounded surface card (`containerColor = MaterialTheme.colorScheme.surface`), zero borders (`border = null`), completely eliminated nested cards and surfaces, displaying clear 3-column metrics with bold M3 typography.
  - Redesigned `ActivityEventCard`: 24.dp rounded corner surface card (`containerColor = MaterialTheme.colorScheme.surface`), zero borders (`border = null`), completely removed nested category/rule cards and removed nested `NetNestStatusPill`. Implemented clean semantic typography for metadata and clean typographic status ("BLOCKED" in error bold, "ALLOWED" in primary semibold).
  - Redesigned Search Field: 24.dp rounded surface field with transparent borders for a seamless borderless search pill.
  - Filter Chips: removed borders (`border = null`) and applied 24.dp pill shape.
  - Action buttons: utilized `OutlinedButton` with 24.dp rounded corners for secondary actions; eliminated custom borders from buttons and cards.
- **Why It Changed:** User request: redesign content of activity screen UI/UX to professional, production-grade Material 3 Expressive without borders, with surface color cards, 24dp rounded corners, zero nested cards, and zero unnecessary chips/pills under cards.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:activity:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-07
- **Decision/Reference:** Option A Enforced & Screen Content Redesigned from Scratch with Compose DrawScope.
- **What Changed:**
  - Enforced Option A end-to-end: `ActivityViewModel` fetches and retains strictly blocked protection events (`action = QueryAction.BLOCK`) in in-memory RAM `StateFlow` without local SQLite storage. All allowed domain logs are completely omitted and prevented from appearing on the Activity screen.
  - Eliminated legacy "Allowed" chip filters and summary metrics from the UI.
  - Redesigned the entire screen content from scratch utilizing Compose `DrawScope` / `Canvas` custom drawing:
    1. `ProtectionFrequencyCanvas`: Draws a multi-bar threat frequency histogram with baseline track, 18 rounded frequency bars (`drawRoundRect`), and a peak threat node indicator (`drawCircle`).
    2. `ProtectionShieldCanvas`: Custom emblem with protective outer arc (`drawArc`) and inner core (`drawCircle`).
    3. `TimelineConnectorCanvas`: Vertical timeline stem track (`drawLine`) and event node (`drawCircle`).
  - Strict UI constraints adhered to: zero borders on cards (`border = null`), surface color containers (`containerColor = MaterialTheme.colorScheme.surface`), 24dp rounded corners (`shape = RoundedCornerShape(24.dp)`), zero nested cards or surfaces, zero unnecessary chips/pills under cards, and `OutlinedButton` with 24dp rounded corners for secondary actions.
  - Updated `ActivityViewModelTest`: added verification asserting Option A contract and zero allowed events retention.
  - All 20 unit tests in `:feature:activity:testDebugUnitTest` and `:feature:dashboard:testDebugUnitTest` passing; clean `:app:assembleDebug`.
- **Why It Changed:** User request: Redesign full screen's content from scratch using `drawScope`, enforce Option A (show just blocked domain logs and not allowed domain logs on RAM not storage), and maintain strict card/button design rules.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:activity:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-07
- **Decision/Reference:** Activity Screen UX Overhaul (Protection Engine Card Removal, Non-Trapping Filter State, Burst Aggregation).
- **What Changed:**
  - Removed `ActivityHeroProtectionCard`, `ProtectionFrequencyCanvas`, and `ProtectionShieldCanvas` from `ActivityScreen.kt`, keeping the screen dedicated to the activity log stream.
  - Resolved filter empty-state trap: Persistent controls (Search bar, Child chips, Device chips) remain visible at all times. Selecting a device with 0 events renders `ActivityFilteredEmptyCard` below the chips with a 1-tap "Show All Activity" button, preserving immediate access to switch between devices.
  - Implemented burst query aggregation (`toAggregatedUiModels`): When apps send dozens of blocked queries in the same second, they are aggregated into a single card with attempt count (`repeatCount` and `×N` badge) instead of flooding the timeline with duplicate lines.
  - Added unit test in `ActivityViewModelTest` verifying rapid duplicate queries in the same burst aggregate into a single item with accurate `repeatCount`.
  - Delivered updated APK to Google Drive via Ditto.
- **Why It Changed:** User feedback: Remove unnecessary protection engine card, fix screen-consuming empty state when tapping devices with 0 logs, and eliminate unlimited duplicate logs at the same second.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:activity:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-07
- **Decision/Reference:** Redesign Filter UI & Filter Chips (`ActivityFilterPill`).
- **What Changed:**
  - Replaced standard `FilterChip` (which rendered as bare transparent text when unselected without borders) with custom tactile `ActivityFilterPill` components.
  - Unselected state now features a solid `surfaceContainerHigh` pill background, clean `onSurface` typography, and distinct chip shape.
  - Selected state features vibrant M3 accent containers (`primary`, `tertiary`, `secondary`, `error`) with high-contrast text and leading icons.
  - Added embedded badge bubbles showing event counts per category (e.g. `Advertising 18`) and total counts.
  - Verified 21/21 unit tests passing, full clean assembleDebug, and delivered build to Google Drive via Ditto.
- **Why It Changed:** User request: Unselected filter chips appeared like bare floating plain text; redesign filter UI and filter chips with proper container and styling.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:activity:testDebugUnitTest`, `:app:assembleDebug`.

- **Date:** 2026-11-07
- **Decision/Reference:** Separate Children and Devices Filter Scopes with M3 Expressive Segmented Selector.
- **What Changed:**
  - Redesigned the Activity filter layout to cleanly separate Children profile filters from Device filters, eliminating user confusion caused by mixing `All Children` and `All Devices` in a single horizontal row.
  - Implemented `ActivityScopeSegmentedBar`: A 24dp rounded tactile segmented switcher (`[ 👤 Children | 📱 Devices ]`) using `surfaceContainerHigh` container with animated `surface` indicator and theme accent color transitions.
  - When `Children` scope is active, displays exclusively children profile pills (`All Children`, child profiles) with person icons and clean names.
  - When `Devices` scope is active, displays exclusively device pills (`All Devices`, connected devices) with router/device icons.
  - Switching between scopes automatically resets the opposite filter to avoid conflicting cross-scope state.
  - Added `All Categories` filter pill with total blocked event count, and calibrated category chips to soft `errorContainer`/`onErrorContainer` tokens.
  - Verified all unit tests passing, full clean assembleDebug, and delivered APK via Ditto.
- **Why It Changed:** User request: Redesign filter style; having two kinds of filters (all children and all devices) in the same row was confusing.
- **Affected Documents:** `docs/06-STATUS/CURRENT_STATUS.md`, `docs/06-STATUS/CHANGELOG.md`.
- **Affected Tests:** `:feature:activity:testDebugUnitTest`, `:app:assembleDebug`.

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

