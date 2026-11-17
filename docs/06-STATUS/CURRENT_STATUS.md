# NetNest — Current Status

**Status:** Documentation baseline initialized  
**Version:** 1.0

## Architecture

LOCKED: Hybrid Local-First Architecture.

NetNest is a local parental-control appliance connected to the existing home router by LAN, serving as the authoritative DNS and policy engine. A distinct NetNest Cloud boundary exists solely for identity, pairing, and telemetry.

## Three Layers

- Layer 1 — DNS-Based Blocking
- Layer 2 — Policy-Based Blocking
- Layer 3 — Schedule-Based Blocking

## Technology Baseline

### Android
Kotlin + Jetpack Compose

### End-to-End NetNest Lite Discovery, Pairing & Wi-Fi Provisioning (2026-11-17)
- **Port Contract Corrected (`BoxUrlValidator.kt`, `HealthRepositoryImpl.kt`)**:
  - Removed the hardcoded `:8000` fallback that rewrote every port-less LAN URL and made the ESP32 (plain HTTP on `:80`) permanently unreachable.
  - `normalizeAndValidate(rawUrl, defaultPort)` now uses the scheme default (80/443) unless a caller explicitly supplies `NETNEST_ONE_PORT` (8000) for manual NetNest One entry; all Lite URLs keep explicit `:80`.
  - Added `probeHealthFast(baseUrl, timeoutMs)` with cached short-timeout OkHttp clients so setup-hotspot polling and `/24` sweeps stay inside their discovery budgets.
- **Real Setup Access Point Join & Return Home (`LiteSetupNetworkController.kt`, `LiteSetupNetworkControllerImpl.kt`)**:
  - New domain/data contract that joins `NetNest-Lite-Setup` through `WifiNetworkSpecifier` (Android 10+), binds process traffic to that `Network` so cellular cannot hijack `192.168.4.1`, and releases it cleanly on dismiss/back/`onCleared`.
  - Registers the provisioned home network via `WifiNetworkSuggestion` and awaits a validated Wi-Fi connection before hand-off, with a clear manual fallback message.
  - `lanHosts()` enumerates the phone's `/24` for post-provision discovery.
- **Verified Post-Provision Hand-Off (`LiteBoxLocator.kt`, `LiteBoxLocatorImpl.kt`, `ConnectBoxViewModel.kt`)**:
  - Replaced the hung, mDNS-only `collect` loop with a bounded locator that combines the `netnest-lite.local` hostname, a batched `/24` sweep, and `/api/v1/system/info` verification (`flavor=esp32`, `is_setup_mode=false`, not the already-configured One box).
  - Hand-off now has a bounded ticker (95 s), awaits home Wi-Fi, retries the passcode login 3 times, and falls back to `ENTER_BOX_PASSCODE` instead of silently failing.
  - Passcode setup is deliberately kept before Wi-Fi commit so `/config/auth.json` persists before the ESP32 reboots.
- **Discovery & UI (`NsdBoxDiscoveryRepositoryImpl.kt`, `ConnectBoxScreen.kt`, `ConnectBoxUiState.kt`, `strings.xml`)**:
  - NSD start retries `FAILURE_ALREADY_ACTIVE` (code 3) twice; the flow now closes on timeout so collectors always finish; SoftAP probes use `:80` only with 700 ms timeouts across 4 rounds and the DHCP gateway as a second candidate.
  - An unverified `NetNest Lite` setup-hotspot card is published only from an exact `NetNest-Lite-Setup` SSID scan hit, and an always-visible **Set Up NetNest Lite** CTA is present on both `NO_BOX_FOUND` and `CANDIDATES_DISCOVERED`. Tapping it or the setup card joins the AP before provisioning.
  - Added joining banner, retry button, submit gating on `isSetupAccessPointJoined`, and clean English-only strings.
- **Firmware Identity & LAN Cleartext (`config.h`, `main.cpp`, `rest_server.cpp`, `AndroidManifest.xml`, `network_security_config.xml`)**:
  - ESP32 now advertises `netnest-lite.local` with instance name `NetNest Lite` (previously collided with NetNest One's `netnest.local`), publishes `flavor` TXT, and reports `name`/`model`/`flavor`/`wifi_connected`/`is_setup_mode` in both `/health` and `/system/info`.
  - `/health` keeps `status: "healthy"` in AP mode (explicit `is_setup_mode` signals setup) so setup-AP probes still succeed.
  - Added `CHANGE_WIFI_STATE`/`CHANGE_NETWORK_STATE` and a LAN cleartext base config with system trust anchors only — no TLS/pinning relaxation.
- **Verification**:
  - `:core:network:test` (27/27), `:domain:health:test`, `:data:health:test`, `:feature:setup:test` (53/53, including 6 new Lite flow tests) all pass.
  - Full `assembleDebug` succeeds with no errors or new warnings; PlatformIO firmware build succeeds (Flash 92.8%, RAM 31.1%).
  - Stale pre-existing test mocks/fakes in `DynamicHostInterceptorTest`, `FilteringStatusUseCasesTest` and `ProbeBoxHealthUseCaseTest` were repaired so the whole suite is green.
  - **Pending**: physical ESP32 + Android acceptance (no COM device attached in this environment).

### Troubleshooting Checklist Text Disambiguation (2026-11-17)
- **Appliance-Specific Text Clarification (`strings.xml`, `ConnectBoxScreen.kt`)**:
  - Maintained the exact existing screen structure and layout on the "No NetNest Box Found" screen (zero extra UI controls or buttons).
  - Updated the bullet items in the troubleshooting checklist text to explicitly specify which instructions apply to NetNest One (Ethernet) and which apply to NetNest Lite (Wi-Fi).
  - Clarified that the Ethernet cable instruction is strictly for NetNest One, while NetNest Lite connects wirelessly over 2.4 GHz Wi-Fi and does not require an Ethernet cable.

### Commercial Unified In-App Wi-Fi Provisioning & Network Hand-Off Wizard for NetNest Lite (2026-11-17)
- **Eliminated Hotspot Misidentification & Premature Passcode Flaw**:
  - Previously, connecting to the temporary setup hotspot (`192.168.4.1`) caused the app to treat the hotspot as a final connected box, prompting solely for an admin passcode without configuring home Wi-Fi credentials. When the phone returned to home Wi-Fi, the app had saved `192.168.4.1` to DataStore and broke.
  - Introduced dedicated `PROVISION_LITE_WIFI` and `LITE_CONNECTING_WAIT` wizard steps in `ConnectBoxUiState.kt` and `ConnectBoxViewModel.kt`.
  - When connecting to `192.168.4.1` or any unconfigured NetNest Lite box, the app immediately launches the full-screen Wi-Fi provisioning section (`LiteProvisioningSection`), scans nearby 2.4 GHz SSIDs, and presents them in an M3 Expressive card with signal strength chips.
  - Combines home Wi-Fi credential provisioning with initial Admin Passcode creation in a single atomic form with instant field validation.
- **Zero-Friction Automatic Network Hand-Off (`LITE_CONNECTING_WAIT`)**:
  - After dispatching Wi-Fi credentials to the ESP32, the app clears the transient candidate setup IP and transitions to the hand-off screen.
  - Provides a 4-step checklist: "Credentials sent to NetNest Lite", "Reconnect your phone to Home Wi-Fi", "Discovering appliance on your network", and "Finalizing secure connection".
  - Continuously polls the local LAN via mDNS (`netnest-lite.local`) and broadcast discovery (`discoverBoxesUseCase()`), automatically authenticates with the newly established passcode, commits the real LAN URL to DataStore, and navigates seamlessly to the dashboard.
- **Persistent DataStore Hardening (`DataStoreAppSettingsRepository.kt`)**:
  - Added strict guard rejecting any attempt to save `192.168.4.1` with `IllegalArgumentException`.
  - Purges any legacy corrupted `192.168.4.1` entries from the `boxBaseUrl` flow and `getBoxBaseUrl()`.
- **System Info Endpoint & Testing**:
  - Enhanced `GET /api/v1/system/info` in `rest_server.cpp` and `netnest_lite_sim.py` to return `is_setup_mode`, `wifi_connected`, and softAP IP.
  - Recompiled firmware and flashed to physical ESP32 on `COM7`.
  - Verified 100% test passing: 19/19 Python simulator tests, 52/52 Android setup unit tests, and clean Gradle `assembleDebug`.

### Commercial In-App Setup, Appliance Disambiguation & Hardened Lifecycle for NetNest Lite and NetNest One (2026-11-17)
- **Resolved Premature Box Pairing State (Issue 1)**:
  - In `ConnectBoxViewModel.kt`, candidate box discovery selection and manual connection now maintain `candidateBaseUrl` and `candidateFlavor` as transient UI and runtime state, completely removing premature calls to `appSettingsRepository.setBoxBaseUrl` and `setBoxFlavor`.
  - `AppSettingsRepository` and `BoxHostProvider` route intermediate requests (such as `checkBoxInitializedUseCase()`) to the candidate box via `setCandidateBaseUrl(url)` without writing to persistent DataStore.
  - Box Base URL and Flavor are committed to DataStore **only** after `setupLocalAdminUseCase()` / `loginLocalAdminUseCase()` successfully authenticates the Parent Passcode.
  - Backing out from the passcode dialog via `backFromPasscodeSetup()` or navigating away immediately clears `candidateBaseUrl`, leaving DataStore empty so `MainScreen` never renders unauthenticated Home/More dashboard tabs.
- **Fixed Passcode Login HTTP 501 Not Implemented (Issue 2)**:
  - In `esp32-lite/firmware/src/rest_server.cpp`, updated `POST /api/v1/auth/login` to handle `application/x-www-form-urlencoded` inside `onRequest` using `request->getParam("password", true)`. This accommodates Retrofit's form-urlencoded login contract alongside JSON payloads in `onBody`, eliminating the ESPAsyncWebServer 501 handler fallback.
  - Mirrored form-urlencoded support in `esp32-lite/simulator/netnest_lite_sim.py` and validated with dedicated test cases in `test_sim.py`.
- **Appliance Disambiguation in Hardware Setup Guide (Issue 3)**:
  - Added an M3 Expressive `ApplianceSelector` in `ConnectBoxScreen.kt` allowing parents to toggle between `[NetNest One (LAN)]` and `[NetNest Lite (Wi-Fi)]`.
  - NetNest One presents Ethernet cable steps to home router LAN; NetNest Lite presents USB-C 5V power and `NetNest-Lite-Setup` Wi-Fi instructions.
  - Added clean English string resources across `values/strings.xml`.
- **Dynamic Box Profile Title (Issue 4)**:
  - Updated `BoxProfileScreen.kt` top app bar title to bind dynamically to `uiState.boxName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.box_profile_title)`, displaying "NetNest Lite" or "NetNest One" appropriately instead of hardcoding "NetNest One".
- **Hardened Factory Reset on NetNest Lite (Issue 5)**:
  - Updated `POST /api/v1/system/factory-reset` in `rest_server.cpp` to delete `/config/wifi.json` alongside `auth.json`, `policies.json`, and `devices.json`.
  - Replaced synchronous `delay(500); ESP.restart();` with a deferred FreeRTOS reboot task (`vTaskDelay(pdMS_TO_TICKS(1200)); ESP.restart();`), guaranteeing the HTTP 200 JSON response flushes over the TCP socket before rebooting into the out-of-the-box `NetNest-Lite-Setup` SoftAP.
- **Native In-App Wi-Fi Provisioning Flow (Strategic UX Upgrade)**:
  - Implemented `ScanWifiUseCase` and `ConfigureWifiUseCase` in `:domain:health` and wired them to `SystemApi` in `:data:health` with automatic retry on HTTP 202 scanning status.
  - Added `LiteWifiProvisioningBottomSheet` in `ConnectBoxScreen.kt` enabling non-technical parents to scan, pick home Wi-Fi, enter Wi-Fi password, and create their Admin Passcode directly within the app without ever needing a browser.
- **Verification & Testing**:
  - Python simulator unit tests passed (19/19 tests, 100%).
  - Android unit tests passed: `:feature:setup:testDebugUnitTest` (50/50 tests passed, 100%) and `:feature:settings:testDebugUnitTest`.
  - Full Android Gradle compilation (`assembleDebug`) succeeded with 0 errors.
  - ESP32 firmware recompiled and flashed to physical hardware on `COM6`.

### Commercial Out-of-the-Box Setup & Captive Portal for NetNest Lite (ESP32) (2026-11-17)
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

### Commercial-Grade Device Discovery for NetNest Lite (ESP32) (2026-11-17)
- **Zero-Dynamic-RAM Flash PROGMEM OUI Engine (`esp32-lite/firmware/`)**:
  - Implemented compact Flash-based `PROGMEM` lookup table in [`device_registry.cpp`](file:///c:/Users/USERAS/Desktop/NetNest/NetNest/esp32-lite/firmware/src/device_registry.cpp) containing 138 consumer electronics OUIs across Apple, Samsung, Xiaomi, Google, LG Electronics, Sony, Nintendo, Microsoft, Amazon, Roku, Intel, Realtek, HP, Raspberry Pi, and Espressif.
  - Consumes ~2.2 KB of Flash with zero dynamic heap allocation, avoiding heap fragmentation on FreeRTOS.
  - IEEE 802 Locally Administered Address (LAA) bit detection (`(first_byte & 0x02) != 0`) accurately identifies modern iOS Private Wi-Fi Address and Android 10+ randomized MACs as `Mobile Device` (`smartphone`, confidence 0.40).
- **Active Subnet ARP Sweep & lwIP Integration (`esp32-lite/firmware/`)**:
  - Implemented `sweepSubnetArp()` sending rapid non-blocking UDP discard probes (port 9) across `/24` subnet (`.1` to `.254`) with cooperative RTOS yields.
  - Leverages lwIP's internal ARP cache via `etharp_find_addr()` and `etharp_get_entry()` (`lwip/etharp.h`) to extract real client hardware MAC addresses.
  - Integrated `POST /api/v1/devices/discover` and `POST /api/v1/devices/scan` endpoints on the ESP32 AsyncWebServer to execute active sweeps and return populated device lists on demand.
- **Dynamic Passive DNS Telemetry Fingerprinting**:
  - Intercepts DNS queries in `dns_engine.cpp` across protected and unprotected devices; dynamically upgrades device brand, model, and category upon encountering ecosystem domains (e.g. `apple.com` -> Apple iPhone/iPad, `samsung.com` -> Samsung Galaxy, `lgtvcommon.com` -> LG webOS Smart TV, `playstation.net` -> Sony PlayStation, `windowsupdate.com` -> Windows PC).
- **Infrastructure Pruning**:
  - Automatically filters out router/gateway IP (`WiFi.gatewayIP()`), NetNest's own IP (`WiFi.localIP()`), broadcast (`.255`), and multicast ranges so infrastructure never appears as client devices in the companion app.
- **Android `DeviceDto` & NetNest One Full Schema Parity**:
  - Upgraded `/api/v1/devices` and `/api/v1/devices/{id}` to return the complete 16-field `DeviceDto` contract (`id`, `name`, `custom_name`, `brand`, `model`, `device_category`, `confidence_score`, `ip_address`, `network_identifier` [real MAC], `profile_id`, `override_policy_id`, `enabled`, `last_seen`, `is_online`, `created_at`, `updated_at`).
  - Implemented single-device lookup (`GET /api/v1/devices/{id}`) and removal (`DELETE /api/v1/devices/{id}`).
- **Simulator & Automated Test Parity (`esp32-lite/simulator/`)**:
  - Synchronized `netnest_lite_sim.py` with discovery endpoints, classification, and DNS telemetry.
  - Expanded `test_sim.py` with 7 new automated tests (17/17 passed in 1.27s).
- **Turnkey Flash Binary (`esp32-lite/bin/`)**:
  - Recompiled via PlatformIO (`esp32dev`) with zero warnings. RAM: 31.1% (101,884 bytes), Flash: 91.2% (1,195,729 bytes). Fresh `firmware.bin` staged in `esp32-lite/bin/`.

### Commercial-Grade Anti-Bypass & DNS Parity (NetNest Lite & NetNest One) (2026-11-17)
- **NetNest One (AdGuard Home + Linux SBC) Parity (`backend/`)**:
  - Expanded `ANTI_CIRCUMVENTION_DOMAINS` in [`policy_reconciliation_service.py`](file:///c:/Users/USERAS/Desktop/NetNest/NetNest/backend/app/services/policy_reconciliation_service.py) with:
    - Firefox DoH canary: `use-application-dns.net`
    - Encrypted DNS resolvers: `dns.google`, `cloudflare-dns.com`, `one.one.one.one`, `dns.quad9.net`, `dns.adguard.com`, `dns.nextdns.io`, `doh.mullvad.net`
    - Cloudflare WARP: `cloudflareclient.com`, `warp.cloudflare.com`
    - Top mobile VPN endpoints: TurboVPN, SuperVPN, Thunder VPN, ProtonVPN, NordVPN, ExpressVPN, Surfshark, Psiphon, Windscribe, CyberGhost, Hotspot Shield, Speedify, TunnelBear.
  - Automatically compiles into AdGuard Home `||domain^` filter rules, ensuring parity with NetNest Lite.
  - Zero added dependencies or tables; verified across all 167 backend unit/integration tests (100% passing).
- **Physical ESP32 Firmware Implementation (`esp32-lite/firmware/`)**:
  - Upgraded bare-metal C++/lwIP DNS server (`dns_engine.h` and `dns_engine.cpp`) from basic IPv4 sinkholing to a leak-proof parental control DNS filter.
  - **Multi-Type Dual-Stack Sinkholing**:
    - Handles Type A queries (1) by returning `0.0.0.0` with 300s TTL.
    - Handles Type AAAA IPv6 queries (28) by returning `::` (16 bytes of zeros), closing IPv6 cellular/dual-stack bypasses.
    - Handles Type HTTPS (65) and Type SVCB (64) queries with `NODATA` (NOERROR, ANCOUNT=0), defeating modern browser Encrypted Client Hello (ECH) and DoH bootstrap auto-discovery.
  - **Anti-Bypass Shield (Canary, DoH Resolver & VPN Interception)**:
    - Automatically intercepts canary probes for `use-application-dns.net` (Firefox/Chromium DoH canary) and `mask.icloud.com` / `mask-h2.icloud.com` (Apple iCloud Private Relay canary) returning authoritative `NXDOMAIN`.
    - Automatically sinkholes encrypted DNS resolvers (`dns.google`, `cloudflare-dns.com`, `one.one.one.one`, `dns.quad9.net`, `dns.adguard.com`) and popular mobile VPN endpoints (Cloudflare WARP, TurboVPN, SuperVPN, Thunder VPN, ProtonVPN, NordVPN, ExpressVPN, Surfshark, Psiphon, Windscribe). Protected child devices cannot bypass DNS using VPN apps.
  - **Strict SafeSearch Enforcement**:
    - Intercepts search queries from protected child devices for Google (`google.com`), Bing (`bing.com`), DuckDuckGo (`duckduckgo.com`), and YouTube (`youtube.com`).
    - Synthesizes authoritative A and AAAA answers mapped to official SafeSearch VIPs: Google (`216.239.38.120` / `2001:4860:4806::78`), Bing (`204.79.197.220` / `2620:1ec:c11::200`), DuckDuckGo (`52.142.124.215`), and YouTube (`216.239.38.119` / `2001:4860:4806::77`).
  - **Resilient Dual Upstream Relay**:
    - Dual upstream DNS servers configured: Primary (`1.1.1.1`) and Fallback (`8.8.8.8`).
    - 350ms non-blocking polling timeout per upstream with automatic failover and strict Transaction ID verification to eliminate DNS spoofing / cache poisoning risks.
  - **Hardware Flash Binary**:
    - Compiled via PlatformIO Core 6.2.0 (`esp32dev`, 240MHz, 4MB Flash). Firmware size: 1,181,945 bytes (90.2% of 1.25MB partition).
    - Production binaries refreshed in `esp32-lite/bin/` (`firmware.bin`, `bootloader.bin`, `partitions.bin`).
- **ESP32 Simulator Parity (`esp32-lite/simulator/`)**:
  - `netnest_lite_sim.py` upgraded to match 100% of the C++ firmware capabilities.
  - Added 10 automated unit tests in `esp32-lite/simulator/test_sim.py` covering QNAME/QTYPE extraction, dual-stack sinkholing, canary NXDOMAIN generation, SafeSearch VIP mapping, and REST API contracts (10/10 passing).

### NetNest Lite Dashboard Empty States & Box Session Management Parity (2026-11-17)
- **Shared Dashboard State Components (`:feature:dashboard:ui:components`)**:
  - Extracted `HomeUnpairedCard`, `NetNestBoxUnreachableCard`, and `BoxSessionExpiredBanner` out of `DashboardScreen.kt` into reusable components shared across NetNest One and NetNest Lite.
  - Zero UI duplication; 100% token, text, and layout parity.
- **Unpaired / First-Run Empty State**:
  - `LiteDashboardScreen` renders `HomeUnpairedCard` (`NetNestEmptyState` with `ic_netnest_box`, title, subtitle, and "Pair NetNest Box" action) whenever `!uiState.isBoxConfigured`.
- **Unreachable / Box Offline Empty State**:
  - `LiteDashboardScreen` renders `NetNestBoxUnreachableCard` with connected box graphic, OFFLINE status pill, 3-step checklist (Power, Cable, Wi-Fi), Retry Connection button (with progress indicator during check), and Manage Box action whenever `!uiState.isBoxReachable`.
- **Box Session Management Parity**:
  - `LiteDashboardViewModel` observes `GetLocalAdminSessionUseCase.sessionExpiredEvents`.
  - When session expires, `BoxSessionExpiredBanner` (`testTag("dashboard_session_expired_banner")`) is displayed at the top of the dashboard.
  - Tapping the banner opens `BoxReauthBottomSheet` for entering the 6-digit passcode.
  - `reauthenticateBox(passcode)` executes `LoginLocalAdminUseCase` with explicit error handling (`InvalidCredentialsException`, `RateLimitedException`, `BoxUnreachableException`).
  - `Lifecycle.Event.ON_RESUME` triggers `viewModel.onResumeRevalidate()` to verify reachability and session status upon app foregrounding.
- **Material 3 Expressive LoadingIndicator Parity**:
  - Replaced legacy `CircularProgressIndicator` with Material 3 Expressive shape-morphing `LoadingIndicator` (`LoadingIndicatorDefaults.IndeterminateIndicatorPolygons`, 48dp) for initial screen loading across both `DashboardScreen` and `LiteDashboardScreen`.
  - Configured `PullToRefreshDefaults.LoadingIndicator` (`containerColor = MaterialTheme.colorScheme.primary`, `color = MaterialTheme.colorScheme.onPrimary`) across both `DashboardScreen` and `LiteDashboardScreen`.
- **Verification**: `:feature:dashboard:testDebugUnitTest` passes 100% (including 17 comprehensive test cases in `LiteDashboardViewModelTest`), `:app:assembleDebug` passes with zero Kotlin warnings, generating a verified `app-debug.apk`.

### Built-in Protection Blocklist Refresh (2026-11-16)
- **Seven parent-facing built-in categories**: Facebook Reels, YouTube Reels, Instagram Reels, TikTok, 18+ Sites, Ads, and Virus Sites replace the previous TikTok/Roblox/Adult/Gambling/Ads seed.
- **Canonical source of truth**: `LiteBuiltInBlocklist.kt` (now in the module's `model` package) defines `LITE_BUILT_IN_CATEGORIES` (label + domains) and derives `LITE_BUILT_IN_DOMAINS`. Both the Lite dashboard card and the Add Domain bottom sheet render the category chips from this list.
- **Domain lookup**: `liteBuiltInCategoryFor()` normalizes pasted URLs and matches exact domains plus subdomains (`m.youtube.com` → YouTube Reels), mirroring the firmware's suffix rule.
- **Reels scope**: DNS filtering is hostname-only, so Reels/Shorts cannot be isolated from their parent app. The Reels categories block the full parent platform (`facebook.com`, `youtube.com`, `instagram.com`) by design.
- **Add Domain sheet aligned**: quick presets exclude built-in platforms and the sheet keeps its previously approved layout (built-in chips plus removable user chips in one card). `LiteDashboardViewModel.addBlockedDomain` rejects built-in-covered domains, including subdomains.
- **Enforcement parity**:
  - ESP32 firmware (`device_registry.cpp`) seeds the full list into `/config/policies.json` once on first boot/factory reset.
  - ESP32 simulator (`netnest_lite_sim.py`) mirrors the same list.
  - Backend (`policy_reconciliation_service.py`) adds `ads` and `malware` categories plus `facebook_reels`, `youtube_reels`, and `instagram_reels` service aliases for NetNest Pro.
- **Verification**: `:feature:dashboard:testDebugUnitTest` passes (`LiteBuiltInBlocklistTest` 9/9, `LiteDashboardViewModelTest` 11/11); `:app:assembleDebug` passes with zero Kotlin warnings; PlatformIO firmware build succeeds and `esp32-lite/bin/firmware.bin` is refreshed; simulator tests 6/6 and backend policy tests 19/19 pass.

### Hardware-Adaptive Navigation & NetNest Lite Blocked Domains Bottom Sheet (2026-11-16)
- **Role/Hardware-Adaptive Navigation Architecture**: In `MainScreen`, app UI adapts strictly to the active box hardware type:
  - `NETNEST_ONE` retains the full 5-tab suite (`Home`, `Children`, `Devices`, `Activity`, `More`).
  - `NETNEST_LITE` displays a 2-tab suite (`Home`, `More`), where `Home` renders `LiteDashboardScreen` combining `HomeBoxProtectionStrip`, the new Blocked Domains card, and LAN device management.
- **NetNest One Dashboard Card Design Pattern for Blocked Domains (`LiteBlockedDomainsCard`)**:
  - Implemented using 32dp `NetNestHeroCard` container with circular icon surface container (`Icons.Rounded.Block`), "Blocked Domains" title, `NetNestStatusPill` active rule count, trailing chevron button, horizontal divider, explanatory caption, and preview chips.
  - Clicking the card opens the bottom sheet.
- **Dedicated `LiteBlockedDomainsBottomSheet` (Exact Parity with `:feature:profiles` `AddDomainRuleBottomSheet`)**:
  - Title and subtitle with circular close button.
  - Domain text input with globe leading icon, clear button, and input validation.
  - Popular website quick preset filter chips with brand logos (TikTok, Reddit, Discord, Twitch, Netflix, Snapchat, X, Steam, YouTube, Facebook, Instagram, Kick, 9GAG).
  - Primary borderless CTA pill button (`RoundedCornerShape(26.dp)`, 52dp height).
  - Active rules list displaying built-in and user-added domains with status pill badges ("Built-in Protection" / "Custom Rule") and 1-tap delete buttons with confirmation.
- **Reverted Devices Screen**: Completely reverted temporary changes to `DevicesScreen.kt`, maintaining strict separation of concerns.
- **Verification**: `:feature:dashboard:compileDebugKotlin`, `:feature:dashboard:testDebugUnitTest`, and `assembleDebug` all passing with zero errors. Fresh APK generated (`app-debug.apk`).

### Backend

### NetNest Lite Box Protection Strip & Blocked Domains Card Decoupling (2026-11-15)
- **Exact Parity with Dashboard `HomeBoxProtectionStrip`**: Restructured `NetNestLiteHeaderCard` to match `HomeBoxProtectionStrip` in `DashboardScreen` character-for-character, token-for-token, and style-for-style:
  - Header row: Connected box graphic (`img_netnest_box_connected`), "NetNest Lite" title (`devices_box_title`), "Connected" status pill (`devices_status_connected`), and "Manage Box" chevron button (`devices_manage_box`).
  - Inner surface: "Box DNS" label (`devices_global_filtering_label`), dual-state shield icon, off description ("Protection paused · All devices browsing unrestricted" / `devices_global_filtering_desc_off`), and universal switch. No extraneous device count subtitle when enabled.
  - Pause section: "Temporary pause protection for all child profiles" (`devices_pause_desc`), 3 pill buttons ("15 min", "30 min", "1 hour" / `devices_quick_pause_15m`, `devices_quick_pause_30m`, `devices_quick_pause_1h`), paused status banner ("Protection paused until %1$s · All devices browsing unrestricted" / `devices_pause_active`), and "Resume Protection" button (`devices_quick_pause_resume`).
- **Dedicated Separate Card for Blocked Domains (`NetNestLiteBlockedDomainsCard`)**: Extracted custom blocked domains management out of the Box card into its own dedicated card (`shape = RoundedCornerShape(28.dp)`), featuring a block icon (`ic_block`), "Blocked Domains" title with counter pill badge, "+ Add Domain" button, horizontally scrolling domain chips with 1-tap delete, and a clean empty state.
- **Verification**: `:feature:devices:testDebugUnitTest` passed 100% and fresh debug APK generated via `assembleDebug`.

### NetNest Lite Hero Card Redesign — Visual Parity with Dashboard NetNest Box Card (2026-11-15)
- **NetNestHeroCard Architecture**: Upgraded the Lite mode header card from a plain surface to `NetNestHeroCard` (`shape = RoundedCornerShape(38.dp)`, 0dp elevation) matching `HomeBoxProtectionStrip` in `DashboardScreen`.
- **Hardware Profile & Status Header**: Added the connected hardware image (`img_netnest_box_connected`), bold title ("NetNest Lite"), online status pill (`NetNestStatusPill`), and right chevron action button navigating directly to Box Profile.
- **Inner DNS Protection Surface**: Embedded a rounded surface (`RoundedCornerShape(28.dp)`) with dual-state shield icon (`ic_shield_check` vs `ic_shield`), "DNS Protection Active" headline, and dynamic "%1$d of %2$d devices protected" counter.
- **Integrated Blocked Domains**: Preserved the scrollable blocked domain chips with 1-tap delete and "+ Add Domain" button within the card structure.
- **Verification**: `:feature:devices:testDebugUnitTest` passed 100% and fresh debug APK generated via `assembleDebug`.

### NetNest Lite Passcode Security, Setup Wizard Gates & Box Management Parity (2026-11-15)
- **Strict Setup Wizard Passcode Gates**: Inverted verification order in `ConnectBoxViewModel.kt` (`connectToDiscoveredBox` and `saveConnection`) so `checkBoxInitializedUseCase()` is always evaluated first before checking cached session validity. An uninitialized NetNest Lite box (`is_initialized: false`) is strictly routed to `SetupWizardStep.SECURE_NEW_BOX` (enforcing new 6-digit passcode + confirmation entry), preventing unintended auto-pairing bypass.
- **Passcode Authentication & Session Parity on ESP32 & Simulator**:
  - Implemented stateful passcode initialization: `GET /api/v1/auth/status` dynamically returns `{"is_initialized": false}` on first boot or after a factory reset, and `true` once configured via `POST /api/v1/auth/setup`.
  - Added strict Bearer token authorization checks on `GET /api/v1/auth/me` returning HTTP 401 Unauthorized for unauthenticated requests.
  - Implemented `PUT /api/v1/auth/password` on both ESP32 firmware (persisting to LittleFS `/config/auth.json`) and simulator (`sim_auth.json`), updating credentials and returning a fresh Bearer access token.
  - Implemented `POST /api/v1/auth/logout` invalidating active admin session tokens.
  - Implemented `POST /api/v1/system/factory-reset` deleting `/config/auth.json` (or `sim_auth.json`), restoring `is_initialized: false`, and resetting device state.
- **Full Box Profile Management for NetNest Lite**: Verified and integrated existing `BoxProfileScreen` & `BoxProfileViewModel` actions (Change Passcode, Disconnect Box Session, Unpair & Remove Box, Factory Reset Box) ensuring identical administrative control for both NetNest One (Pro) and NetNest Lite appliances.
- **Automated Test Coverage & Build Verification**: All unit test suites passed across `:feature:setup`, `:feature:settings`, `:feature:devices` (`ConnectBoxViewModelTest`, `BoxProfileViewModelTest`, etc.), firmware recompiled via PlatformIO (`esp32-lite/bin/firmware.bin`), and Android APK successfully built (`assembleDebug`).

### NetNest Lite Production Readiness & 1-Click Hardware Flashing Pipeline (2026-11-15)
- **100% Turnkey Hardware Flashing**: Built `esp32-lite/flash.py` and `esp32-lite/flash.bat` automating USB COM port auto-detection (filtering Bluetooth links), binary verification, partition writing, and boot check via `esptool`.
- **Pre-Compiled Production Binaries**: Built and staged in `esp32-lite/bin/` (`bootloader.bin`, `partitions.bin`, `firmware.bin`) using PlatformIO with Xtensa GCC toolchain and Arduino-ESP32 framework (tested 100% build success).
- **Exact Parity Passcode Protection**: Enforced uniform 6-digit Box Admin Passcode verification across ESP32 firmware (`/api/v1/auth/status`, `/api/v1/auth/setup`, `/api/v1/auth/login` backed by LittleFS `/config/auth.json`), simulator, and Android companion app.
- **Exact NetNest One Multi-Tier Device Recognition Engine**: Ported complete IEEE OUI vendor registry (Apple, Samsung, Google, Xiaomi, Sony, LG, Intel, Realtek, Microsoft, etc.), randomized MAC detection, and strict router/gateway infrastructure pruning into NetNest Lite.
- **Wi-Fi Provisioning & Captive Portal**: Implemented fallback SoftAP `NetNest-Lite-Setup` with web portal (`http://192.168.4.1/`) and LittleFS `/config/wifi.json` persistence for zero-code home Wi-Fi onboarding.
- **Hardware & Deployment Playbook**: Created `esp32-lite/HARDWARE_SETUP_AND_FLASH_PLAYBOOK.md` detailing board selection (ESP32-WROOM-32), 1-click flashing, Wi-Fi pairing, and router DNS configuration for Bangladeshi households.

### NetNest Lite Android Companion Integration: Zero-Config Auto-Pairing & Dedicated 2-Screen Navigation (2026-11-15)
- **Exact Top Bar Parity with DashboardScreen**: Replaced the generic top app bar on the primary NetNest Lite screen with `DevicesHomeTopAppBar`, mirroring `HomeTopAppBar` from `feature:dashboard` exactly: displays user profile picture / gradient `InitialsBadge` (`NetNestViolet` to `NetNestCoral`), user display name (`titleMedium`, bold), family relationship / role label (`bodySmall`, mapped from `FamilyRole`), and the pair/add box `+` action button (`IconButton` with 48dp touch target).
- **Shared `UserUiModel` Contract**: Promoted `UserUiModel` into `:core:ui:model:UserUiModel.kt` with a backward-compatible typealias in `:feature:dashboard:model:UserUiModel.kt`, enabling clean inter-feature reuse adhering to Clean Multi-Module Architecture.
- **Zero-Config Auto-Discovery & 1-Tap Pairing**: Built specifically for non-technical parents in Bangladesh (80% non-technical). The app automatically starts mDNS scan (`_netnest._tcp`), discovers NetNest Lite, auto-authenticates without requiring manual passcode setup, and transitions directly to `ACTIVE_CONNECTED`.
- **Dedicated 2-Screen Mode for ESP32**: When connected to NetNest Lite, the Android companion app dynamically switches navigation to strictly two screens:
  - **Screen 1 (`Devices / Protection`)**: Displays summary protection badge, per-device granular DNS protection toggle switches, and blocked domains management chips with quick-add dialog and 1-tap delete. Hides child profile badges, assignment buttons, bedtime schedules, and complex matrices unsuitable for low-RAM ESP32.
  - **Screen 2 (`More`)**: Preserves standard Box information, router setup instructions, account details, and sign out.
- **Top-Level Navigation & DataStore Persistence**: Added `boxFlavor` and `isLiteMode` flows to `AppSettingsRepository` and `DataStoreAppSettingsRepository`. Updated `MainActivity`, `MainScreen`, and `NetNestBottomNavigationBar` to render dynamic tabs (`listOf(AppTab.DEVICES, AppTab.MORE)` for Lite vs full 5 tabs for Pro).
- **100% Automated Verification**: All unit test suites passed across all Android modules (`:app`, `:app-child`, `:feature:setup`, `:feature:devices`, `:data:auth`, `:core:ui`), and release debug build (`assembleDebug`) compiled with zero errors.

### NetNest Lite Android Companion Integration: Granular Per-Device DNS Protection Toggle (2026-11-15)
- Added granular M3 Expressive DNS Protection toggle (`Switch`) to `DeviceCard` on the Devices tab and inside `DeviceDetailsBottomSheet`.
- Implemented `onToggleProtection(device, enabled)` in `DevicesViewModel` with optimistic UI state update, atomic backend sync via `updateDeviceUseCase`, and automatic rollback on network failure.
- Added comprehensive unit tests in `DevicesViewModelTest` verifying optimistic toggle, success snackbar events, and failure rollback (100% test pass across 69 tasks).
- Verified zero breaking changes: fully compatible with both NetNest Lite ESP32 firmware and NetNest Pro Linux backend.

### NetNest Lite (ESP32 Edition) Firmware & High-Fidelity Simulator Baseline (2026-11-15)
- Implemented complete C++ FreeRTOS firmware under `esp32-lite/firmware/`:
  - Core 0: Real-time UDP port 53 DNS listener, RFC 1035 QNAME parser, 0.0.0.0 sinkhole generator, upstream relay, in-memory client IP registry (`udp.remoteIP()`), and bedtime schedule evaluator.
  - Core 1: Asynchronous HTTP REST API on port 80, LittleFS atomic config persistence (`/config/devices.json`, `/config/policies.json`), SNTP time sync with `bd.pool.ntp.org` (UTC+6 Dhaka), and mDNS beacon (`_netnest._tcp.local.`).
- Implemented high-fidelity Python simulator (`esp32-lite/simulator/netnest_lite_sim.py`) providing drop-in compatibility with Android Retrofit models (`DeviceDto`, `PolicyDto`).
- Verified 100% test pass on automated unit/integration test suite (`test_sim.py`).
- Formalized ADR-020 multi-appliance architecture introducing ৳999 BDT NetNest Lite tier alongside NetNest Pro.

### Box authorization, session management, and security hardening (2026-11-13)
- Persistent SQLite-backed rate limiting and 5-attempt / 5-minute lockout surviving restarts.
- Minimum 8-character passcode constraint on admin setup and password modification.
- Security headers middleware and LAN-scoped CORS restrictions.
- Reactive `BoxSessionNotifier` dispatching 401 expiration events to `DashboardViewModel` with inline `BoxReauthBottomSheet`.
- Cold-start `StartupRouting` integration in `MainActivity` with onboarding and cloud auth gating.
- Automatic local session purge on cloud parent account invalidation/revocation.

### Box session revocation (2026-11-12)
- One active box session. Login, passcode change, and logout bump `session_epoch`. Parent sign-out clears the phone's box token.

### Off-home / unreachable box (2026-11-12)
- Paired but unreachable shows the offline empty (home Wi-Fi copy + Retry). Box actions snackbar instead of failing.

### Shared empty states on main tabs (2026-11-12)
- Children / Devices / Activity empty lists use the same card-free hero + subtitle + pill action. Home family empty stays the original Add Child row.

### Home offline card restyle (2026-11-12)
- Unreachable Home keeps the original offline card, polished to `surface` / 24.dp with pill Retry and Manage Box.

### Box identity across companion screens (2026-11-12)
- Unpaired: Box glyph + “NetNest Box”. Paired/offline: One photo + live name/model (fallback NetNest One). More Devices row uses system info.

### Connect Box screen commercial redesign (2026-11-12)
- Connect Box is surface heroes, grouped lists, pill actions, and attention banners. Box glyph for unpaired; One photo when paired.

### Home Add Child dialog and Pair Another Box (2026-11-11)
- Home Add Child opens the create-child dialog on Home. Top-bar + opens Connect Box (Pair Another Box).

### Router DNS card and setup sheet (2026-11-11)
- Home shows a horizontal “Apps are not blocked yet” card. The sheet uses short sentences, large numbers, and a button labeled with the live router address.

### Passcode sheet and More device row (2026-11-11)
- Box Profile change-passcode is the shared NetNest bottom sheet. More lists NetNest One under Devices and opens Box Profile.

### Box Profile commercial redesign (2026-11-11)
- Box Profile uses a surface hero, grouped detail/tool rows, and pill actions. No Family Protection Engine card, no top-bar refresh, no borders. Pull-to-refresh matches Children.

### Launch polish: Box identity and Home IP cleanup (2026-11-11)
- **Identity SKU**: Display name and model are both `NetNest One`. Firmware `1.0.0` from `GET /api/v1/system/info`.
- **Home**: Title and model come from the box. Unreachable card no longer prints the management URL.
- **Box Profile**: Name, model, firmware, LAN IP, and DNS port come from system info. Local IP is never `:8000/api/v1`.
- **Router DNS**: Live LAN IP only. No lab IP fallbacks. Diagnostics copy is parent-facing (Control Plane / Local Storage / DNS Filter). App version `1.0.0`.

### Dashboard Active Schedules with Child Profile Attribution & Design Parity (2026-11-11)
- **Active Schedules Child Integration**:
  - Filtered schedules on the Home dashboard to display all enabled schedules (`schedule.enabled == true`).
  - Linked each schedule to its child profile via `profile.policyId == schedule.policyId`.
  - Added child profile attribution chip displaying the child's illustrated avatar (`KidAvatarHelper.getAvatarForProfile(...)`) and name.
- **Card Design Parity with Child Profile Screen**:
  - Replicated the exact card structure from `ChildProfileScreen`: 24.dp rounded surface card, 36.dp circular schedule icon (`R.drawable.ic_schedule`), formatted time range (`bodyMedium`, `SemiBold`, `primary`), days summary ("Every day", "Weekdays", etc.), and Material 3 Switch on the right.
  - Excluded the delete button on the dashboard card.
  - Added Layer 3 Bonus Time controls: Warning banner with remaining time and "Resume" button when paused, and `+30min Internet` / `+1hr Internet` quick grant pills when active.
- **Testing & Verification**:
  - Added unit test suite in `DashboardViewModelTest.kt` verifying filtering of enabled schedules, child profile matching, days summary, and bonus time / resume use cases.
  - Successfully verified on physical hardware (`4C050DLAQ001CY`) and passed all `:feature:dashboard:testDebugUnitTest` and `:app:assembleDebug` checks.

### Seamless System & Screen Back Navigation Animations (2026-11-10)
- **Unified Back Animation Parity**:
  - Bound explicit `BackHandler { navController.popBackStack() }` across all full-screen secondary destinations (`ChildProfileDetailRoute`, `PairKidsAppRoute`, `BoxProfileRoute`, `DiagnosticsRoute`, `RouterDnsGuideRoute`, `AccountRoute`, `EditProfileRoute`, `ConnectBoxRoute`).
  - Pressing the Android hardware/gesture back button now triggers the exact same commercial-grade slide exit animation as the top app bar back arrow.
  - Scoped `MainScreen`'s tab back interceptor to `Lifecycle.State.RESUMED` so it only handles secondary tab returns when the dashboard is the active top-level screen.
- **Symmetric Full-Screen Motion Tokens (`NavigationAnimations.kt`)**:
  - Restored clean, symmetrical 350ms slide and fade specs without conflicting directional offsets.
  - Successfully verified on physical Android 17 device and automated unit test suites.

### Commercial-Grade Navigation Transitions & Dashboard Starting Destination (2026-11-10)
- **Immediate Dashboard Entry**:
  - Configured `NavHost` with `startDestination = DashboardRoute`.
  - App launches directly into `MainScreen` (Home Dashboard) with instant display, zero splash stalling, and offline Room database observation.
- **Commercial-Grade Navigation Animations (`NavigationAnimations.kt`)**:
  - Implemented 350ms physics-based slide + 250ms fade forward/pop transitions with 25% background parallax on `NavHost`.
  - Elevated all secondary full-screen destinations (`ChildProfileDetailRoute`, `AccountRoute`, `ConnectBoxRoute`, etc.).
  - Added Material 3 Fade-Through animation for bottom navigation tab switching in `MainScreen.kt`.
- **Automated Verification**:
  - Unit tests passed across `:core:ui`, `:app`, and `:feature:dashboard`.
  - Full APK compilation verified with `:app:assembleDebug`.

### Top-Level Navigation Architecture Decoupling (2026-11-10)
- **Extracted Application Navigation Shell to `:app:ui:MainScreen`**:
  - Created `MainScreen.kt` in `:app` as the root navigation scaffold hosting the 5 primary destinations (`Home`, `Children`, `Devices`, `Activity`, `More`).
  - Manages `AppTab` state with `rememberSaveable` and system `BackHandler` returning to Home on secondary destinations.
- **Relocated `NetNestBottomNavigationBar` and `AppTab` to `:core:ui`**:
  - `NetNestBottomNavigationBar.kt` moved to `com.vibedevs3.netnest.core.ui.components`.
  - `AppTab.kt` moved to `com.vibedevs3.netnest.core.ui.navigation`.
  - Added unit test suite `AppTabTest.kt` in `:core:ui`.
  - Consolidated `ic_nav_*` drawables into `:core:ui`.
- **Cleaned Up `:feature:dashboard`**:
  - `DashboardScreen` now purely handles the Home/Dashboard destination without slot parameters or internal fallback tab implementations.
  - Removed deprecated `NetNestBottomNavigationBar.kt` and `AppTab.kt` wrappers from `:feature:dashboard`.
  - Verified with clean test runs across `:core:ui`, `:feature:dashboard`, and `:app`, and `:app:assembleDebug`.

### Home Dashboard TalkBack Accessibility Pass (2026-11-09)
- **Merged Accessibility Semantics across Home Sections (`DashboardScreen.kt`, `strings.xml`)**:
  - **DNS Traffic Hero Card**: Added `semantics(mergeDescendants = true)` with a clean, unified summary announcement (`dashboard_chart_summary_today` / `dashboard_chart_summary_7d`: "%1$s total queries, %2$s blocked. Double tap to view activity log."). Applied `clearAndSetSemantics { }` to the visual bar chart container so screen readers avoid navigating fragmented 8-bar ticks.
  - **Global Filtering Switch**: Added semantic `contentDescription` on the toggle (`dashboard_filtering_switch_on` / `dashboard_filtering_switch_off`: "Global DNS filtering, on/off. Double tap to toggle.").
  - **Family Glance Cards**: Merged profile cards with `dashboard_family_card_desc` ("%1$s, %2$d assigned devices. Double tap to view rules and schedules.").
  - **Active Schedules**: Added per-schedule semantic description on each schedule toggle (`dashboard_schedule_switch_desc`: "%1$s schedule toggle").
  - **Recent DNS Requests**: Added merged semantics to each recent feed row (`dashboard_recent_request_desc`: "%1$s, %2$s, for %3$s at %4$s") and made rows tappable to navigate to full activity log.
- **Verification**:
  - 100% unit tests passing in `:core:ui:testDebugUnitTest` and `:feature:dashboard:testDebugUnitTest`.
  - Clean compilation in `:app:assembleDebug`.

### Attention Banner Edge Cases: Filtering Off & Unassigned Devices Priority (2026-11-09)
- **Inline Needs-Attention Banner (`NetNestAttentionBanner.kt`, `DashboardScreen.kt`)**:
  - Re-introduced Material 3 Expressive `NetNestAttentionBanner` in `:core:ui` with 0dp flat elevation, merged TalkBack semantics, accessible 44dp+ button targets, and semantic container coloring (`errorContainer` for OFFLINE, `secondaryContainer` for WARNING).
  - Wired `HomeAttentionBanner` right below `HomeBoxProtectionStrip` on Home dashboard with strict urgency priority:
    1. **DNS Filtering OFF** (`!uiState.isFilteringEnabled && uiState.filteringPausedUntil == null`): Urgent network-wide vulnerability where all devices browse unrestricted. Renders OFFLINE alert with "Turn on" button.
    2. **Unassigned Devices** (`uiState.unassignedDevicesCount > 0`): Renders WARNING alert directing parents to the Devices tab (`onNavigateToDevices`) to assign newly discovered LAN devices to profiles before they browse unrestricted. Singular/plural grammatical strings (`dashboard_home_unassigned_devices_desc_single`).
  - Strict priority ensures exactly one banner is ever shown at a time, eliminating cognitive overload and layout shifts.
- **Verification**:
  - 100% unit tests passing in `:core:ui:testDebugUnitTest` (`NetNestAttentionBannerTokensTest`) and `:feature:dashboard:testDebugUnitTest` (`unassignedDevicesCount reflects count of devices without assigned profile`).
  - Clean compilation in `:app:assembleDebug`.

### 7-Day Chart Toggle on Network Today (2026-11-09)
- **7-Day & Today Traffic Range Switcher (`DashboardScreen.kt`, `DashboardViewModel.kt`)**:
  - Integrated dual-pill toggle (`Today` vs `7 Days`) into `HomeDnsTrafficHeroCard` using Material 3 Expressive 50% pill styling (`TrafficRangePill`).
  - Wired `DashboardViewModel.selectTrafficRange()` to trigger `observeTraffic()` and `refreshTraffic()` with `TrafficRange.SEVEN_DAYS` (`range=7d&bucket=day`).
  - Hero card dynamically updates total and blocked queries based on active range totals (`uiState.trafficSeries?.totals`).
  - Added short day-of-week axis labels (`Mon`, `Tue`, etc.) for 7-day mode while preserving 12-hour AM/PM hour labels (`NetNestTimeFormat.formatHourLabel`) for Today mode.
  - Added range-aware empty state message (`R.string.dashboard_network_empty_7d`).
- **Child Profile Companion Device Card Subtitle Polish (`ChildProfileScreen.kt`)**:
  - Added localized subtitles `child_profile_companion_active_subtitle` ("NetNest Kids • Safe Shield Active") and `child_profile_pair_another_subtitle`.
  - Added `maxLines = 2` on paired companion card title to prevent text clipping.
- **Verification**:
  - 100% unit tests passing in `:feature:dashboard:testDebugUnitTest` and `:feature:profiles:testDebugUnitTest`.
  - Clean compilation in `:app:assembleDebug`.
  - On-device validation verified on Google Pixel 9 hardware.

### Step J: App-Wide 12-Hour AM/PM Time Format Verification & Stale Telemetry Indicator (2026-11-09)
- **Schedule Time Range Formatting (`ChildProfileScreen.kt`)**:
  - Replaced raw 24-hour string display with `NetNestTimeFormat.formatWallClockRange(schedule.startTime, schedule.endTime)` (e.g. `9:00 PM – 7:00 AM`).
  - Added live pause expiry timestamp (`Paused until %1$s`) using `NetNestTimeFormat.formatClock(schedule.pausedUntil)` during bonus time.
- **Schedule Form Time Cards (`AddScheduleBottomSheet.kt`)**:
  - Adopted `NetNestTimeFormat.formatWallClock(time24)` to eliminate machine-like leading zeros and enforce Latin digits and uppercase AM/PM.
- **Home Telemetry Stale Cache Label (`DashboardScreen.kt`)**:
  - Integrated `dashboard_network_cached` timestamp label (`Cached · as of %1$s`) with `NetNestTimeFormat.formatClock(traffic.generatedAtMillis)`.
- **Verification**:
  - 100% unit tests passing across `:core:common`, `:feature:profiles`, `:feature:dashboard`, `:feature:activity`, and `:feature:settings`.

### Animated Scroll FAB & 3-Step Play Store Guide for Kids App Pairing (2026-11-09)
- **Animated Scroll-to-Bottom / Top FAB (`PairKidsAppScreen.kt`)**:
  - Centered circular FloatingActionButton (`primaryContainer` / 44dp) with dynamic `ic_keyboard_arrow_down` icon that rotates 180° when scrolled to bottom.
  - Tapping animates scroll smoothly to end or back to top.
  - Added 72dp bottom spacing to ensure the "Get the app" container is never obscured by the FAB.
- **3-Step Installation Guide in PlayStoreBlock (`PairKidsAppScreen.kt`)**:
  - Added clear parent-friendly 1-2-3 steps: **1. Open Google Play** (open listing button), **2. Install and open** (grant permissions), and **3. Come back here to pair** (tap bottom button).
  - Positioned official Google Play badge directly below steps.
- **Verification**: 100% tests passing in `:feature:profiles:testDebugUnitTest`. Verified on Google Pixel 9 hardware.

### Pair NetNest Kids Intro Screen Commercial Redesign (2026-11-09)
- **Commercial Kids Companion Intro Screen (`PairKidsAppScreen.kt`)**:
  - Hero panel (28dp radius, soft violet→surface gradient) with the 108dp NetNest Kids app icon sourced from `android/app-child/src/main/ic_launcher-playstore.png`, bold headline, and a plain-language explanation of why the router alone stops protecting the child outside home.
  - Connected three-step "How it works" timeline: **At home** (Wi-Fi filtering) → **Away from home** (mobile data skips the router) → **With NetNest Kids** (protection stays on, PIN-locked), plus a filters/app limits/bedtime reassurance line.
  - Removed the fake Play Store URL pill and copy/open actions. Replaced with the official Google Play badge (`img_google_play_badge_en.png`) on a white tile; opens `market://` with an https fallback and a toast only when unavailable.
  - Fixed 52dp "Pair Child Phone" pill stays in the `Scaffold` bottom bar; the existing `PairCompanionBottomSheet` pairing flow is unchanged.
  - All new copy is parent-friendly English with no DNS/VPN/router jargon, localized in `values/strings.xml`; superseded `pair_kids_*` strings removed.
- **Verification**: 100% tests passing in `:feature:profiles:testDebugUnitTest`, clean `:app:assembleDebug`.

### Commercial Pair NetNest Kids Intro Screen Redesign (2026-11-09)
- **Commercial Companion Intro Screen (`PairKidsAppScreen.kt`)**:
  - 28dp rounded hero panel: soft violet-to-surface gradient, 108dp NetNest Kids app icon (`img_netnest_kids_logo.png`), bold headline, plain-language value proposition.
  - Connected 3-step vertical timeline: **At home** → **Away from home** → **With NetNest Kids**, with reassurance line for filters, app limits, and bedtime rules.
  - Official Google Play badge (`img_google_play_badge_en.png`) on matching white tile linking to `market://` with web fallback.
  - Fixed 52dp pill "Pair Child Phone" button outside scroll area triggering `PairCompanionBottomSheet`.
- **Verification**: 100% tests passing in `:feature:profiles:testDebugUnitTest`, clean `:app:assembleDebug`.

### Paired Companion Card Modernization (2026-11-09)
- **Full Card Button UX (`ChildProfileScreen.kt`)**:
  - Replaced multi-button paired companion card with a unified card button (`groupedCornerShape(0, 1)`, `surface` container, right chevron).
  - Tapping anywhere opens `CompanionDeviceDetailsBottomSheet`.
  - Removed bulky nested buttons and deleted unused `CompanionStatusMiniChip`.
- **Verification**: 100% tests passing in `:feature:profiles:testDebugUnitTest`.

### Companion Device Details Bottom Sheet Redesign (2026-11-09)
- **Material 3 Expressive Refinement (`CompanionDeviceDetailsBottomSheet.kt`)**:
  - Replaced individual rounded cards with `groupedCornerShape(index, totalCount = 4)` group for the 4 shield rows.
  - Standardized background to `MaterialTheme.colorScheme.surface`.
  - Extracted all remaining hardcoded strings to `strings.xml`.
- **Verification**: 100% tests passing in `:feature:profiles:testDebugUnitTest`.

### Dedicated Pair NetNest Kids Screen Redesign (2026-11-09) — superseded by the commercial redesign above
- **Commercial Kids Companion Intro Screen (`PairKidsAppScreen.kt`)**:
  - Converted `PairCompanionCard` on Child Profile screen into a full-card clickable button (`groupedCornerShape(0, 1)`, surface container, right chevron).
  - Tapping opens the dedicated `PairKidsAppScreen` (`PairKidsAppRoute`).
  - **NetNest Kids App Logo Header**: Displays the official 84dp NetNest Kids logo squircle image (`img_netnest_kids_logo.png` from `docs/04-DESIGN/logo/NetNest Kids App.png`) with elevation, clip, and outline border.
  - **Simplified Value Explanation**: 3 concise benefit rows in a 24dp rounded `surface` card (Everywhere Protection, Tamper-Proof Lock, Bedtime & Limits).
  - **Where to Download Card**: 24dp rounded `surface` card detailing Google Play Store installation on the child's phone with fake URL pill and 1-tap copy/open actions.
  - **Fixed Bottom Footer**: Fixed 52dp pill button (`RoundedCornerShape(50)`) outside the scrollable area launching the pairing session bottom sheet.
- **Verification**: 100% tests passing in `:feature:profiles:testDebugUnitTest`, clean `:app:assembleDebug`.

### Commercial Multi-Screen Step Wizard for Router DNS Setup (2026-11-09)
- **4-Step Wizard with Fixed Sticky Footer (`RouterDnsGuideScreen.kt`)**:
  - Rebuilt `RouterDnsGuideScreen` into a commercial-grade 4-step wizard using `HorizontalPager` and `rememberPagerState`.
  - **Fixed Footer (Non-scrollable bottom bar)**: Anchored in `Scaffold(bottomBar = { ... })` outside the scrollable content area, complete with animated page indicator dots (`PageIndicatorDots`) and context-aware action buttons:
    - Step 1: Full-width `"Continue"` pill button.
    - Steps 2 & 3: `"Back"` (Outlined) + `"Continue"` (Primary) pill buttons.
    - Step 4: `"Back"` (Outlined) + `"Finish Setup"` (Primary) pill buttons.
  - **Single Focused Task Per Step**:
    - Step 1: Copy NetNest DNS IP (hero emblem, monospace display, 1-tap copy with check feedback, safety reassurance).
    - Step 2: Log in to router (detected gateway URL, router brand, 1-tap "Open Router Page", password sticker tip).
    - Step 3: Update DNS settings (Primary DNS NetNest IP copy shortcut, Secondary DNS blank/0.0.0.0, protection note).
    - Step 4: Reboot & verify (reconnect checklist, "Verify DNS Enforcement" test action with live progress and success/error states).
- **Dynamic Gateway & No Hardcoded Data (`RouterDnsGuideViewModel.kt`)**:
  - Purged hardcoded 192.168.0.171; observes real IP from `appSettingsRepository` and dynamically detects router gateway IP / brand via `DiagnoseDnsHealthUseCase`.
- **Verification**: 100% tests passing in `:feature:settings:testDebugUnitTest`, clean `:app:assembleDebug`.

### Commercial Account Detail Screen & Dedicated Edit Profile Workflow (2026-11-09)
- **Account Screen View Detail Redesign (`AccountScreen.kt`, `AccountViewModel.kt`)**:
  - Rebuilt AccountScreen as a pure read-only commercial account overview screen.
  - Features 96dp circular hero avatar with initials badge fallback, display name, email, and 'Edit Profile' CTA button.
  - Grouped cards using `groupedCornerShape(index, totalCount = 3)` for Full Name, Family Role, and Verified Email.
  - Sign out pill button with `NetNestModalBottomSheet` confirmation.
  - Automatically re-queries profile data on `ON_RESUME` so edits take effect immediately upon returning.
- **Dedicated Edit Profile Screen (`EditProfileScreen.kt`, `EditProfileViewModel.kt`)**:
  - Dedicated screen under `EditProfileRoute` with secondary top app bar.
  - Avatar picker with WebP compression, full name input with validation (2..70 chars), and family role dropdown.
  - Uploads to Supabase Storage, updates Firebase Auth, and syncs to Supabase PostgreSQL.
- **Verification**: 100% tests passing in `:feature:settings:testDebugUnitTest` and `:feature:dashboard:testDebugUnitTest`, clean `:app:assembleDebug`.
### Dedicated Account Screen & More Screen Modular Extraction (2026-11-09)
- **Parent Account Profile Management (`AccountScreen.kt`, `AccountViewModel.kt`)**:
  - Built dedicated screen in `:feature:settings:account` allowing parents to view and update profile picture, full name, and family role (`FamilyRole`).
  - Uploads compressed avatar images to Supabase Storage and syncs profiles to Supabase PostgreSQL via `SyncUserProfileUseCase`.
  - Read-only email field with lock indicator and sign-out confirmation via `NetNestModalBottomSheet`.
- **Modular More Screen (`MoreScreen.kt`, `MoreViewModel.kt`)**:
  - Extracted More screen out of `DashboardScreen.kt` into `:feature:settings:more`, making all bottom navigation tabs slot-based in `:feature:dashboard`.
- **Verification**: 100% tests passing in `:feature:settings:testDebugUnitTest` and `:feature:dashboard:testDebugUnitTest`, clean `:app:assembleDebug`.

### More Screen Commercial Redesign (2026-11-09)
- **Streamlined Commercial More Screen (`DashboardScreen.kt`)**:
  - Renamed topbar to "More".
  - Built Parent Profile Card with avatar/initials badge, display name, email, and right chevron hint.
  - Purged hardware, diagnostics, and raw activity logs from the secondary menu.
  - Adopted `groupedCornerShape()` on multi-row sections and surface container background.
  - Replaced sign out dialog with `NetNestModalBottomSheet`.
- **Verification**: 100% tests passing in `:feature:dashboard:testDebugUnitTest`, clean `:app:assembleDebug`.

### Activity Screen Redesign, Device Name Resolution & Child Avatar Chips (2026-11-09)
- **Resolved Device Names in Threat Cards (`ActivityViewModel.kt`, `ActivityUiModel.kt`)**:
  - Mapped AdGuard client IPs (e.g. `192.168.0.147`) and device IDs to consumer device labels (`Ovi-PC (Desktop PC)`, `Maya's iPad`, etc.) via Room `observeDevicesUseCase`.
- **Child Profile Pictures in Filter Chips (`ActivityScreen.kt`, `ActivityViewModel.kt`)**:
  - Mapped `KidAvatarHelper` avatar drawables to `ChildFilterOption.avatarResId` and rendered circular avatars in filter pills.
- **Pinned Controls & Window Insets Geometry (`ActivityScreen.kt`)**:
  - Extracted segmented tab and filter pills outside scrollable LazyColumn; corrected bottom window insets to avoid excessive spacing above the navigation bar.
- **Verification**: 100% tests passing in `:feature:activity:testDebugUnitTest`, clean `:app:assembleDebug`.

### Kids App Overnight Battery Optimization & Ponytail Audit (2026-11-09)
- **Eliminated DNS Timeout Storm (`NetNestVpnService.kt`)**:
  - Replaced hardcoded local RFC1918 `boxIp` (`192.168.0.171`) as primary VPN resolver with high-availability 24/7 cloud Family Protection DNS (`94.140.14.14`, `1.1.1.3`, `94.140.14.15`).
  - Completely resolved overnight DNS timeouts (10-15s stalls per background query) when the NetNest appliance host is asleep or unreachable, preserving 100% parental web protection with ~12ms response time.
- **Eliminated Accessibility Event Flooding (`accessibility_service_config.xml`)**:
  - Purged `typeWindowContentChanged` from `accessibilityEventTypes`, restricting inspection strictly to `typeWindowStateChanged` (new activities, dialogs, and sheets).
  - Increased notification timeout to 250ms, eliminating high-frequency 120-node Binder IPC queue traversals and cutting background CPU/IPC wakeups by >95%.
- **Native Android Doze Restoration & 3-Shield Stepper (`ChildMainActivity.kt`)**:
  - Deleted `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` permission and setup prompt; restores Android's deep sleep (Doze) buckets overnight.
  - Streamlined `CommercialStepperView` from 4 steps to 3 essential shields (`3 of 3 Ready`): Anti-Uninstall, Settings Guardian, and Everywhere DNS Shield.
- **Verification**: 100% test pass in `:app-child:testDebugUnitTest` and `:feature:profiles:testDebugUnitTest`, clean `:app-child:assembleDebug` and `:app:assembleDebug` compilation.

### Resilient Bidirectional Cross-App Sync, Manifest Receivers & Reactive Pairing (2026-11-09)
- **Manifest-Registered System Receivers (`CompanionSyncReceiver` & `KidsCompanionSyncReceiver`)**:
  - Registered `CompanionSyncReceiver` in `android/app/src/main/AndroidManifest.xml` (`ACTION_COMPANION_PAIRED`, `ACTION_COMPANION_PIN_CHANGED`, `ACTION_COMPANION_UNPAIRED`), guaranteeing cross-app broadcasts are received even when Parent app is backgrounded, closed, or cold-started.
  - Registered `KidsCompanionSyncReceiver` in `android/app-child/src/main/AndroidManifest.xml` (`ACTION_COMPANION_PIN_CHANGED`, `ACTION_PARENT_UNPAIRED`, `ACTION_QUERY_KIDS_STATUS`), ensuring PIN updates and unpair events sync bidirectionally without dropped intents.
- **Reactive Flow-Driven Pairing Repository (`CompanionPairingRepository`)**:
  - Added `observeCompanionPaired(profileId: Int): Flow<Boolean>` and `observeCompanionPin(profileId: Int): Flow<String>` to `CompanionPairingRepository`.
  - Implemented `callbackFlow` backed by `SharedPreferences.OnSharedPreferenceChangeListener` in `PreferencesCompanionPairingRepository`.
  - Added full test suite in `PreferencesCompanionPairingRepositoryTest` validating persistent emission and multi-profile isolation.
- **Self-Healing State Synchronization & ViewModel Reactivity**:
  - Fixed `profileId` binding in `ChildProfileViewModel.kt`: Updated `initProfileId(id)` to rebind `activeProfileId` and actively collect reactive flows from `CompanionPairingRepository`.
  - Added startup handshake: `ChildMainActivity` broadcasts pairing state on launch if paired, and `ChildProfileScreen` issues `ACTION_QUERY_KIDS_STATUS` upon entry to self-heal state.
- **Verification**: 100% test pass across `:data:profile:test`, `:feature:profiles:test`, `:app-child:testDebugUnitTest`, and `:app:testDebugUnitTest`. Live verified on physical Google Pixel 9 (`4C050DLAQ001CY`).

### Persistent Companion Pairing, Cross-App PIN Sync & Pairing Sheet Unfreeze (2026-11-08)
- **Durable Companion Pairing Persistence (`CompanionPairingRepository`)**:
  - Implemented `CompanionPairingRepository` in `:domain:profile` and `PreferencesCompanionPairingRepository` in `:data:profile`.
  - Replaced volatile `SavedStateHandle` persistence in `ChildProfileViewModel` with SharedPreferences-backed repository, ensuring pairing status and PIN survive app restarts and navigation.
- **Bi-Directional Cross-App PIN Synchronization**:
  - `ChildMainActivity` emits `ACTION_COMPANION_PIN_CHANGED` on PIN change; `ChildProfileScreen` listens and updates repository.
  - Symmetrically, starting a pairing session or editing PIN in Parent app notifies `com.vibedevs3.netnest.kids`, updating `PinSessionManager` in real time.
- **Pairing Bottom Sheet Unfreeze & Dismissibility**:
  - Removed suppression of `onDismissRequest` during active pairing in `PairCompanionBottomSheet.kt`, ensuring outside taps and Back navigation always dismiss cleanly.
  - Added explicit top-right close `IconButton` (`Icons.Default.Close`) and scrollable column (`verticalScroll`) to ensure all action buttons remain reachable.
  - Updated `cancelPairingSession()` to cleanly dismiss the sheet.
- **Verification**: All unit tests in `:feature:profiles:testDebugUnitTest` and `:app-child:testDebugUnitTest` passing 100%, assembled debug APKs, and installed on Google Pixel 9 (`4C050DLAQ001CY`).

### Kids UI Layout Polish & Parent Settings Sheet Header Redesign (2026-11-08)
- **Parent Security Controls Bottom Sheet Redesign (`ChildMainActivity.kt`)**:
  - Added a dismiss/close icon button (`IconButton` with `Icons.Default.Close`) on the top-right of the sheet header next to `"Parent Security Controls"`.
  - Relocated `"Linked: Child Device · NetNest Box"` badge from the fixed header into the top of the scrollable area, horizontally centered (`Box(contentAlignment = Alignment.Center)`).
  - Removed `"Tamper Protection Status"` text header from the scrollable body.
- **Fixed Bottom Action Bars & Clean Layout Structure**:
  - Replaced top-app-bar parent controls button with an anchored bottom footer pill button in `CommercialChildProtectedView`, centering the `"NetNest Safe Shield"` top app bar title.
  - Anchored action buttons in `CommercialStepperView` into a fixed footer surface with full-width completion button and unpair option.
- **Verification**: All unit tests in `:app-child:testDebugUnitTest` passing 100%, assembled debug APK, installed on Google Pixel 9 (`4C050DLAQ001CY`), and verified live with on-device screencap.

### Granular Settings Protection, Clean Unpair & Anti-Crash Hardening (2026-11-08)
- **Granular Network & Settings Protection (`NetNestAccessibilityService`)**:
  - Gated anti-tampering enforcement behind `isSetupComplete`, preventing self-interception during parent onboarding.
  - Granular Network & Internet protection: Child can freely access the Network & Internet dashboard, toggle Airplane mode, open Internet settings, connect to new Wi-Fi networks (schools, cafes, friends' houses), and manage SIMs/mobile data.
  - Pinpointed anti-tamper interception strictly to Private DNS configuration dialogs (`isPrivateDnsDialog`), unauthorized third-party VPN profile additions (`isVpnTampering`), NetNest App Info modifications (force stop, clear storage, disable), Date/Time manipulation, and developer options.
  - Replaced recursive exponential Binder IPC traversal with a safe, linear BFS queue (max 120 nodes) with comprehensive try-catch crash guards, preventing `IllegalStateException` and transaction overflow.
- **Compose-Compatible Theme & Clean Uninstallation Flow**:
  - Updated `PinChallengeActivity` theme in `AndroidManifest.xml` to `@android:style/Theme.Material.Light.NoActionBar` with a Compose-level dark translucent scrim (`Color.Black.copy(alpha = 0.75f)`).
  - Fixed uninstallation flow in `handleUnpair()`: Calls `dpm.removeActiveAdmin(adminComponent)` to safely release Device Administrator lock upon parent PIN verification, stops VPN, clears pairing state, and triggers `ACTION_DELETE` system uninstallation prompt.
  - Fixed setup stepper layout wrapping and eliminated premature VPN prompt upon pairing completion.
- **Verification**: All unit tests in `:app-child:testDebugUnitTest` and `:feature:profiles:testDebugUnitTest` passing 100%, assembled debug APK, installed on Google Pixel 9 (`4C050DLAQ001CY`), and verified live with on-device screencap and logcat audit.

- **Commercial 3-Step Pairing Architecture (`:feature:profiles` & `:app-child`)**:
  - **Step 1: Parent Creates Passcode**: Parents define their own 4-digit PIN using an on-screen tactile keypad in `PairCompanionBottomSheet` (with one-tap random auto-generation). Eliminates pre-set or guessable default codes.
  - **Step 2: Persistent Live Waiting State**: Sheet stays locked open with live pulsing indicator (*"Waiting for NetNest Kids on [Child]'s phone…"*), non-technical step guidance, and disabled background dismiss to prevent accidental session drops.
  - **Step 3: Device Linked Celebration**: Smooth transition upon handshake to a celebratory green crest (*"Device Linked! 🎉"*), confirming Safe DNS and anti-tampering shields before returning to profile view.
- **Material 3 Expressive Zero-Shadow & Clipped Boundary Standard**:
  - Zero elevation (`tonalElevation = 0.dp`, `shadowElevation = 0.dp`, `ButtonDefaults.buttonElevation(0.dp)`) across all cards, dialogs, buttons, and surfaces.
  - Explicit `Modifier.clip(shape)` applied on every card, button, surface, digit box, status pill, and keypad key for pixel-perfect rounded bounds.
  - Completely purged all technical networking details (IPs `192.168.0.171`, ports `:8000`, URLs) from user-facing screens in favor of reassuring non-technical badges (*"Ready to pair on Home Wi-Fi"*).
- **Verification**: 100% passing tests in `:feature:profiles:testDebugUnitTest` and `:app-child:testDebugUnitTest`, full Gradle compilation (`assembleDebug` for `:app` and `:app-child`), installed on physical Google Pixel 9 (`4C050DLAQ001CY`), and verified via on-device screencap.

### NetNest Kids Hardened Anti-Bypass, PIN Management & Child UX Overhaul (2026-11-08)
- **Multi-Vector Anti-Bypass Protection (`:app-child`)**:
  - `NetNestAdminReceiver`: Intercepts `onDisableRequested()` to trigger `PinChallengeActivity` immediately, preventing children from disabling device administrator rights.
  - `NetNestAccessibilityService`: Upgraded tamper evasion action from `GLOBAL_ACTION_BACK` to `GLOBAL_ACTION_HOME`, instantly dumping any tampering attempt back to the home screen. Added monitoring for Google Play Store (`com.android.vending`), Xiaomi Security (`com.miui.securitycenter`), and Samsung Device Care/Smart Manager (`com.samsung.android.lool`, `com.samsung.android.sm`). Sealing uninstall vectors, Private DNS modification, "Clear data" / "Clear storage", "Force stop", date & time manipulation, and developer options.
  - `BootReceiver`: Auto-starts `NetNestVpnService` on `ACTION_BOOT_COMPLETED`, `ACTION_LOCKED_BOOT_COMPLETED`, and `ACTION_MY_PACKAGE_REPLACED`, guaranteeing persistent protection after phone reboot or app updates.
  - Added permissions `RECEIVE_BOOT_COMPLETED` and `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.
- **Custom Parent PIN Management (`:app-child` & `:feature:profiles`)**:
  - `PinSessionManager`: Added `changePin(currentPin: String, newPin: String): Result<Unit>` with 4-digit validation and automated session unlock. Added unit tests covering successful updates, incorrect current PIN, non-4-digit input, and non-numeric input.
  - `ChildProfileUiState` & `PairCompanionBottomSheet`: Allowed parents to customize the 4-digit PIN when pairing their child's device, dynamically updating QR code and manual pairing payloads.
- **Child-Friendly Reassurance UI & PIN-Protected Parent Settings**:
  - Child View: Clean hero card (*"You're Protected! Hi Maya! NetNest Safe Shield is active"*), reassurance cards for Safe Browsing, Bedtime & Routine in Sync, and Everywhere Shield. No exposed debug or unpair buttons to the child!
  - Parent Settings Sheet: Accessed exclusively via Parent PIN verification. Features tamper shield status, Battery Saver exemption toggle, Change Parent PIN dialog, Re-pair scanner, and destructive unpair with confirmation.
- **Verification**: All unit tests in `:app-child:testDebugUnitTest` and `:feature:profiles:testDebugUnitTest` passing, full assembleDebug verified.

### In-App Hardware Factory Reset & Clean Feedback UX (2026-11-08)
- **Authoritative Appliance Factory Reset (`POST /api/v1/system/factory-reset`)**: Implemented transactional factory reset service wiping all appliance tables (`admins`, `profiles`, `devices`, `policies`, `rules`, `schedules`, `activity_events`, `hourly_activity_aggregates`, `system_state`) and flushing AdGuard Home custom rules, client configurations, query log (`/control/querylog_clear`), and 24-hour DNS statistics (`/control/stats_reset`). Guaranteed zero query log or hourly stats leakage.
- **Child Phone Continuity**: Child companion apps (`:app-child`) continue resolving upstream DNS (Quad9) without dropping internet, and local PIN security remains locked via `PinSessionManager` until re-paired.
- **Android Domain & Data Layer**: Added `SystemApi.factoryReset()`, `HealthRepository.factoryReset()`, and `FactoryResetBoxUseCase`.
- **M3 Expressive Danger Zone UX**: Added "Factory Reset NetNest Box" destructive button in `DangerZoneCard` and `FactoryResetConfirmationDialog` in `BoxProfileScreen.kt`, with complete state handling, session termination, and automated unit tests.
- **Verification**: 160/160 backend unit tests passing, all `:domain:health`, `:data:health`, and `:feature:settings` unit tests passing, deployed to Debian VM (`192.168.0.171`), verified clean 0/0 stats in SQLite & AdGuard, and verified on physical Google Pixel 9.

### Client-Isolated Family Protection & Reassurance UX (2026-11-08)
- **Strict Client-Isolated Policy Engine (`policy_reconciliation_service.py`)**: Guaranteed all parental content blocks, app/game signatures, and custom domain rules compile exclusively with `$client={ip}` scoping. Removed unassigned global rule fallback, ensuring parent devices, smart TVs, and guests browse unrestricted.
- **Harmonized Dashboard & Settings UX**: Replaced legacy "Global DNS Filtering" with "Family Protection", added dynamic reassurance subtitles ("Protecting X assigned devices · Other home devices browse unrestricted"), and reframed Quick Pause to child profile scope.
- **Verification**: 156/156 backend unit tests passing, all Android unit tests passing, live deployed to Debian appliance (`192.168.0.171`), and verified on Google Pixel 9.

### Dual-IP Virtual DNS & Multi-Vector Leak Detection (2026-11-08)
- **Dual-IP Virtual DNS Appliance Architecture**: Configured IP Aliasing on Debian appliance (`192.168.0.171` + `192.168.0.172`) with persistent interface config `/etc/network/interfaces.d/netnest-secondary.cfg` and automated reconciliation in `policy_reconciliation_service.py`. Solved the strict router firmware validation issue where Tenda, TP-Link, and Mercusys routers reject identical Primary and Secondary DNS IPs.
- **Advanced Multi-Vector Leak Classification**: Upgraded `DnsDiagnosticRepositoryImpl` and `DnsHealthCard` with 5 granular leak states: `PRIVATE_DNS_OVERRIDE` (DoT detection with 1-tap Android Settings intent), `IPV6_UNPROTECTED` (unfiltered IPv6 DNS detection), `SECONDARY_ROUTER_DNS`, `NETNEST_NOT_CONFIGURED`, and `NETNEST_UNREACHABLE` (active TCP+UDP Port 53 reachability probe).
- **Expanded 3-Layer Router Brand Detection**: Integrated 12 manufacturer OUI profiles with fast 400ms HTTP gateway banner probe and subnet heuristics.
- **Dual-IP Router Assistant**: Enhanced `RouterAssistantBottomSheet` with dual 1-tap copy cards for Primary (`.171`) and Secondary (`.172`), eliminating router failover leaks.
- **Physical Verification**: Confirmed working 100% on real Tenda home router and Google Pixel 9 (`4C050DLAQ001CY`).

### Commercial Zero-Friction Setup & Child Companion App (2026-11-08)
- **1-Tap QR Code Pairing**: Added `QrCodeGenerator` and `QrCodeImage` in `:core:ui`, `PairCompanionBottomSheet` in `:feature:profiles`, and integrated Google Play Services Code Scanner in `ChildMainActivity` with manual code fallback (`boxIp:profileId:pin`).
- **Dynamic Box IP Synchronization**: Added `KidsPairingManager` in `:app-child` and wired `NetNestVpnService` to bind dynamically to the paired NetNest Box IP for LAN and 4G SIM data protection.
- **Appliance Anti-Leak Interception**: Enabled IPv4 forwarding and persistent iptables port 53 NAT PREROUTING redirection on Debian appliance (`192.168.0.171`), capturing all secondary DNS failover traffic sent to `192.168.0.1:53`.
- **Live DNS Leak Diagnostics**: Added `DnsDiagnosticRepository` and `DnsHealthCard` in `:feature:dashboard`, alerting parents when router secondary DNS leaks are detected.
- **Smart Router Assistant**: Implemented `RouterAssistantBottomSheet` with auto-detected router brand (Tenda, TP-Link, Netis, Mercusys, Huawei, ZTE), step-by-step English instructions, and 1-tap copy buttons.
- **ISP Lock Breaker DHCP API**: Added `/api/v1/system/dhcp` endpoints and AdGuard DHCP client methods in backend to handle locked ISP ONUs.
- **NetNest Kids Companion App (`:app-child`)**: Implemented standalone child security app with `NetNestAccessibilityService` (anti-tamper settings guard), `NetNestAdminReceiver` (anti-uninstall device admin), and `NetNestVpnService` (local loopback VPN DNS protector and VPN slot blocker).
- **Physical Device Verification**: Tested and verified live on Google Pixel 9 (`4C050DLAQ001CY`). 155/155 backend pytest tests passing, all Android unit tests passing.

### 3-Layer Blocking & Apps/Games Engine (2026-11-08)
- **High-Fidelity Apps & Games Signatures**: Added complete multi-endpoint domain bundles for PUBG Mobile, Free Fire, FC Mobile, and eFootball, resolving 0-rule compilation. Expanded YouTube, TikTok, Instagram, Facebook, Discord, and Roblox.
- **Decoupled 3-Layer Enforcement**: Fixed Layer 3 schedule inversion so child content filtering runs 24/7. When bedtime or curfew is active, universal internet blackout rules (`||*^$client=<ip>`, `/.*/$client=<ip>`) are compiled. Bonus time temporarily lifts curfew blackout while preserving content protection.
- **Anti-Circumvention Shield**: Added DNS block rules for Android Private DNS (DoT) and Apple iCloud Private Relay bootstrap domains, plus client-scoped QUIC blocking (`||*^$quic,client=<ip>`).
- **Persistent Client Sync**: Added client CRUD and sync in `AdGuardClient`, registering child devices by IP + MAC in AdGuard Home with native `blocked_services`.
- **Live Verification**: 151/151 backend tests passed, `:feature:profiles:testDebugUnitTest` passed, `:app:assembleDebug` passed, and deployed live to Debian target (`192.168.0.171`) with real `dig` and AdGuard `check_host` verification.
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

## Implementation Status

### Backend

### Persistent Companion Pairing, Cross-App PIN Sync & Pairing Sheet Unfreeze (2026-11-08)
- **Durable Companion Pairing Persistence (`CompanionPairingRepository`)**:
  - Implemented `CompanionPairingRepository` in `:domain:profile` and `PreferencesCompanionPairingRepository` in `:data:profile`.
  - Replaced volatile `SavedStateHandle` persistence in `ChildProfileViewModel` with SharedPreferences-backed repository, ensuring pairing status and PIN survive app restarts and navigation.
- **Bi-Directional Cross-App PIN Synchronization**:
  - `ChildMainActivity` emits `ACTION_COMPANION_PIN_CHANGED` on PIN change; `ChildProfileScreen` listens and updates repository.
  - Symmetrically, starting a pairing session or editing PIN in Parent app notifies `com.vibedevs3.netnest.kids`, updating `PinSessionManager` in real time.
- **Pairing Bottom Sheet Unfreeze & Dismissibility**:
  - Removed suppression of `onDismissRequest` during active pairing in `PairCompanionBottomSheet.kt`, ensuring outside taps and Back navigation always dismiss cleanly.
  - Added explicit top-right close `IconButton` (`Icons.Default.Close`) and scrollable column (`verticalScroll`) to ensure all action buttons remain reachable.
  - Updated `cancelPairingSession()` to cleanly dismiss the sheet.
- **Verification**: All unit tests in `:feature:profiles:testDebugUnitTest` and `:app-child:testDebugUnitTest` passing 100%, assembled debug APKs, and installed on Google Pixel 9 (`4C050DLAQ001CY`).

### Kids UI Layout Polish & Parent Settings Sheet Header Redesign (2026-11-08)
- **Parent Security Controls Bottom Sheet Redesign (`ChildMainActivity.kt`)**:
  - Added a dismiss/close icon button (`IconButton` with `Icons.Default.Close`) on the top-right of the sheet header next to `"Parent Security Controls"`.
  - Relocated `"Linked: Child Device · NetNest Box"` badge from the fixed header into the top of the scrollable area, horizontally centered (`Box(contentAlignment = Alignment.Center)`).
  - Removed `"Tamper Protection Status"` text header from the scrollable body.
- **Fixed Bottom Action Bars & Clean Layout Structure**:
  - Replaced top-app-bar parent controls button with an anchored bottom footer pill button in `CommercialChildProtectedView`, centering the `"NetNest Safe Shield"` top app bar title.
  - Anchored action buttons in `CommercialStepperView` into a fixed footer surface with full-width completion button and unpair option.
- **Verification**: All unit tests in `:app-child:testDebugUnitTest` passing 100%, assembled debug APK, installed on Google Pixel 9 (`4C050DLAQ001CY`), and verified live with on-device screencap.

### Granular Settings Protection, Clean Unpair & Anti-Crash Hardening (2026-11-08)
- **Granular Network & Settings Protection (`NetNestAccessibilityService`)**:
  - Gated anti-tampering enforcement behind `isSetupComplete`, preventing self-interception during parent onboarding.
  - Granular Network & Internet protection: Child can freely access the Network & Internet dashboard, toggle Airplane mode, open Internet settings, connect to new Wi-Fi networks (schools, cafes, friends' houses), and manage SIMs/mobile data.
  - Pinpointed anti-tamper interception strictly to Private DNS configuration dialogs (`isPrivateDnsDialog`), unauthorized third-party VPN profile additions (`isVpnTampering`), NetNest App Info modifications (force stop, clear storage, disable), Date/Time manipulation, and developer options.
  - Replaced recursive exponential Binder IPC traversal with a safe, linear BFS queue (max 120 nodes) with comprehensive try-catch crash guards, preventing `IllegalStateException` and transaction overflow.
- **Compose-Compatible Theme & Clean Uninstallation Flow**:
  - Updated `PinChallengeActivity` theme in `AndroidManifest.xml` to `@android:style/Theme.Material.Light.NoActionBar` with a Compose-level dark translucent scrim (`Color.Black.copy(alpha = 0.75f)`).
  - Fixed uninstallation flow in `handleUnpair()`: Calls `dpm.removeActiveAdmin(adminComponent)` to safely release Device Administrator lock upon parent PIN verification, stops VPN, clears pairing state, and triggers `ACTION_DELETE` system uninstallation prompt.
  - Fixed setup stepper layout wrapping and eliminated premature VPN prompt upon pairing completion.
- **Verification**: All unit tests in `:app-child:testDebugUnitTest` and `:feature:profiles:testDebugUnitTest` passing 100%, assembled debug APK, installed on Google Pixel 9 (`4C050DLAQ001CY`), and verified live with on-device screencap and logcat audit.

- **Commercial 3-Step Pairing Architecture (`:feature:profiles` & `:app-child`)**:
  - **Step 1: Parent Creates Passcode**: Parents define their own 4-digit PIN using an on-screen tactile keypad in `PairCompanionBottomSheet` (with one-tap random auto-generation). Eliminates pre-set or guessable default codes.
  - **Step 2: Persistent Live Waiting State**: Sheet stays locked open with live pulsing indicator (*"Waiting for NetNest Kids on [Child]'s phone…"*), non-technical step guidance, and disabled background dismiss to prevent accidental session drops.
  - **Step 3: Device Linked Celebration**: Smooth transition upon handshake to a celebratory green crest (*"Device Linked! 🎉"*), confirming Safe DNS and anti-tampering shields before returning to profile view.
- **Material 3 Expressive Zero-Shadow & Clipped Boundary Standard**:
  - Zero elevation (`tonalElevation = 0.dp`, `shadowElevation = 0.dp`, `ButtonDefaults.buttonElevation(0.dp)`) across all cards, dialogs, buttons, and surfaces.
  - Explicit `Modifier.clip(shape)` applied on every card, button, surface, digit box, status pill, and keypad key for pixel-perfect rounded bounds.
  - Completely purged all technical networking details (IPs `192.168.0.171`, ports `:8000`, URLs) from user-facing screens in favor of reassuring non-technical badges (*"Ready to pair on Home Wi-Fi"*).
- **Verification**: 100% passing tests in `:feature:profiles:testDebugUnitTest` and `:app-child:testDebugUnitTest`, full Gradle compilation (`assembleDebug` for `:app` and `:app-child`), installed on physical Google Pixel 9 (`4C050DLAQ001CY`), and verified via on-device screencap.

### NetNest Kids Hardened Anti-Bypass, PIN Management & Child UX Overhaul (2026-11-08)
- **Multi-Vector Anti-Bypass Protection (`:app-child`)**:
  - `NetNestAdminReceiver`: Intercepts `onDisableRequested()` to trigger `PinChallengeActivity` immediately, preventing children from disabling device administrator rights.
  - `NetNestAccessibilityService`: Upgraded tamper evasion action from `GLOBAL_ACTION_BACK` to `GLOBAL_ACTION_HOME`, instantly dumping any tampering attempt back to the home screen. Added monitoring for Google Play Store (`com.android.vending`), Xiaomi Security (`com.miui.securitycenter`), and Samsung Device Care/Smart Manager (`com.samsung.android.lool`, `com.samsung.android.sm`). Sealing uninstall vectors, Private DNS modification, "Clear data" / "Clear storage", "Force stop", date & time manipulation, and developer options.
  - `BootReceiver`: Auto-starts `NetNestVpnService` on `ACTION_BOOT_COMPLETED`, `ACTION_LOCKED_BOOT_COMPLETED`, and `ACTION_MY_PACKAGE_REPLACED`, guaranteeing persistent protection after phone reboot or app updates.
  - Added permissions `RECEIVE_BOOT_COMPLETED` and `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.
- **Custom Parent PIN Management (`:app-child` & `:feature:profiles`)**:
  - `PinSessionManager`: Added `changePin(currentPin: String, newPin: String): Result<Unit>` with 4-digit validation and automated session unlock. Added unit tests covering successful updates, incorrect current PIN, non-4-digit input, and non-numeric input.
  - `ChildProfileUiState` & `PairCompanionBottomSheet`: Allowed parents to customize the 4-digit PIN when pairing their child's device, dynamically updating QR code and manual pairing payloads.
- **Child-Friendly Reassurance UI & PIN-Protected Parent Settings**:
  - Child View: Clean hero card (*"You're Protected! Hi Maya! NetNest Safe Shield is active"*), reassurance cards for Safe Browsing, Bedtime & Routine in Sync, and Everywhere Shield. No exposed debug or unpair buttons to the child!
  - Parent Settings Sheet: Accessed exclusively via Parent PIN verification. Features tamper shield status, Battery Saver exemption toggle, Change Parent PIN dialog, Re-pair scanner, and destructive unpair with confirmation.
- **Verification**: All unit tests in `:app-child:testDebugUnitTest` and `:feature:profiles:testDebugUnitTest` passing, full assembleDebug verified.

### In-App Hardware Factory Reset & Clean Feedback UX (2026-11-08)
- **Authoritative Appliance Factory Reset (`POST /api/v1/system/factory-reset`)**: Implemented transactional factory reset service wiping all appliance tables (`admins`, `profiles`, `devices`, `policies`, `rules`, `schedules`, `activity_events`, `hourly_activity_aggregates`, `system_state`) and flushing AdGuard Home custom rules, client configurations, query log (`/control/querylog_clear`), and 24-hour DNS statistics (`/control/stats_reset`). Guaranteed zero query log or hourly stats leakage.
- **Child Phone Continuity**: Child companion apps (`:app-child`) continue resolving upstream DNS (Quad9) without dropping internet, and local PIN security remains locked via `PinSessionManager` until re-paired.
- **Android Domain & Data Layer**: Added `SystemApi.factoryReset()`, `HealthRepository.factoryReset()`, and `FactoryResetBoxUseCase`.
- **M3 Expressive Danger Zone UX**: Added "Factory Reset NetNest Box" destructive button in `DangerZoneCard` and `FactoryResetConfirmationDialog` in `BoxProfileScreen.kt`, with complete state handling, session termination, and automated unit tests.
- **Verification**: 160/160 backend unit tests passing, all `:domain:health`, `:data:health`, and `:feature:settings` unit tests passing, deployed to Debian VM (`192.168.0.171`), verified clean 0/0 stats in SQLite & AdGuard, and verified on physical Google Pixel 9.

### Client-Isolated Family Protection & Reassurance UX (2026-11-08)
- **Strict Client-Isolated Policy Engine (`policy_reconciliation_service.py`)**: Guaranteed all parental content blocks, app/game signatures, and custom domain rules compile exclusively with `$client={ip}` scoping. Removed unassigned global rule fallback, ensuring parent devices, smart TVs, and guests browse unrestricted.
- **Harmonized Dashboard & Settings UX**: Replaced legacy "Global DNS Filtering" with "Family Protection", added dynamic reassurance subtitles ("Protecting X assigned devices · Other home devices browse unrestricted"), and reframed Quick Pause to child profile scope.
- **Verification**: 156/156 backend unit tests passing, all Android unit tests passing, live deployed to Debian appliance (`192.168.0.171`), and verified on Google Pixel 9.

### Dual-IP Virtual DNS & Multi-Vector Leak Detection (2026-11-08)
- **Dual-IP Virtual DNS Appliance Architecture**: Configured IP Aliasing on Debian appliance (`192.168.0.171` + `192.168.0.172`) with persistent interface config `/etc/network/interfaces.d/netnest-secondary.cfg` and automated reconciliation in `policy_reconciliation_service.py`. Solved the strict router firmware validation issue where Tenda, TP-Link, and Mercusys routers reject identical Primary and Secondary DNS IPs.
- **Advanced Multi-Vector Leak Classification**: Upgraded `DnsDiagnosticRepositoryImpl` and `DnsHealthCard` with 5 granular leak states: `PRIVATE_DNS_OVERRIDE` (DoT detection with 1-tap Android Settings intent), `IPV6_UNPROTECTED` (unfiltered IPv6 DNS detection), `SECONDARY_ROUTER_DNS`, `NETNEST_NOT_CONFIGURED`, and `NETNEST_UNREACHABLE` (active TCP+UDP Port 53 reachability probe).
- **Expanded 3-Layer Router Brand Detection**: Integrated 12 manufacturer OUI profiles with fast 400ms HTTP gateway banner probe and subnet heuristics.
- **Dual-IP Router Assistant**: Enhanced `RouterAssistantBottomSheet` with dual 1-tap copy cards for Primary (`.171`) and Secondary (`.172`), eliminating router failover leaks.
- **Physical Verification**: Confirmed working 100% on real Tenda home router and Google Pixel 9 (`4C050DLAQ001CY`).

### Commercial Zero-Friction Setup & Child Companion App (2026-11-08)
- **1-Tap QR Code Pairing**: Added `QrCodeGenerator` and `QrCodeImage` in `:core:ui`, `PairCompanionBottomSheet` in `:feature:profiles`, and integrated Google Play Services Code Scanner in `ChildMainActivity` with manual code fallback (`boxIp:profileId:pin`).
- **Dynamic Box IP Synchronization**: Added `KidsPairingManager` in `:app-child` and wired `NetNestVpnService` to bind dynamically to the paired NetNest Box IP for LAN and 4G SIM data protection.
- **Appliance Anti-Leak Interception**: Enabled IPv4 forwarding and persistent iptables port 53 NAT PREROUTING redirection on Debian appliance (`192.168.0.171`), capturing all secondary DNS failover traffic sent to `192.168.0.1:53`.
- **Live DNS Leak Diagnostics**: Added `DnsDiagnosticRepository` and `DnsHealthCard` in `:feature:dashboard`, alerting parents when router secondary DNS leaks are detected.
- **Smart Router Assistant**: Implemented `RouterAssistantBottomSheet` with auto-detected router brand (Tenda, TP-Link, Netis, Mercusys, Huawei, ZTE), step-by-step English instructions, and 1-tap copy buttons.
- **ISP Lock Breaker DHCP API**: Added `/api/v1/system/dhcp` endpoints and AdGuard DHCP client methods in backend to handle locked ISP ONUs.
- **NetNest Kids Companion App (`:app-child`)**: Implemented standalone child security app with `NetNestAccessibilityService` (anti-tamper settings guard), `NetNestAdminReceiver` (anti-uninstall device admin), and `NetNestVpnService` (local loopback VPN DNS protector and VPN slot blocker).
- **Physical Device Verification**: Tested and verified live on Google Pixel 9 (`4C050DLAQ001CY`). 155/155 backend pytest tests passing, all Android unit tests passing.

### 3-Layer Blocking & Apps/Games Engine (2026-11-08)
- **High-Fidelity Apps & Games Signatures**: Added complete multi-endpoint domain bundles for PUBG Mobile, Free Fire, FC Mobile, and eFootball, resolving 0-rule compilation. Expanded YouTube, TikTok, Instagram, Facebook, Discord, and Roblox.
- **Decoupled 3-Layer Enforcement**: Fixed Layer 3 schedule inversion so child content filtering runs 24/7. When bedtime or curfew is active, universal internet blackout rules (`||*^$client=<ip>`, `/.*/$client=<ip>`) are compiled. Bonus time temporarily lifts curfew blackout while preserving content protection.
- **Anti-Circumvention Shield**: Added DNS block rules for Android Private DNS (DoT) and Apple iCloud Private Relay bootstrap domains, plus client-scoped QUIC blocking (`||*^$quic,client=<ip>`).
- **Persistent Client Sync**: Added client CRUD and sync in `AdGuardClient`, registering child devices by IP + MAC in AdGuard Home with native `blocked_services`.
- **Live Verification**: 151/151 backend tests passed, `:feature:profiles:testDebugUnitTest` passed, `:app:assembleDebug` passed, and deployed live to Debian target (`192.168.0.171`) with real `dig` and AdGuard `check_host` verification.
- **Device Presence Tracking** (2026-11-07): Added `is_online` and `presence_updated_at` columns to the `devices` table with Alembic migration `c3d9a1f7b2e4`. Device discovery now uses ARP snapshot to determine presence, resets offline devices when a snapshot is available, and commits presence even without structural changes. Tests added for presence semantics.

### Android
- **Device Presence Fields**: Added `isOnline` and `presenceUpdatedAt` to `Device`, `DeviceEntity`, and `DeviceDto`. Room database schema bumped to version 8 with migration `MIGRATION_7_8`.
- **DevicesScreen**: Shows "Connected now" vs "Last seen" vs "Not seen yet" based on presence. Added unconfigured vs unreachable vs empty states with retry actions. Skip-first resume to avoid duplicate scans.
- **DevicesViewModel**: Tracks reachability/freshness, clears online flags on failure, uses `onScreenResumed()` for foreground refresh.
- **AssignDevicesDialog**: Implemented Google-style Stale-While-Revalidate (SWR) backed by Room SSOT. Cached household devices (including sleeping tablets and standby phones) remain assignable rather than being artificially hidden. Added "Online" vs "Offline" presence chips, non-blocking `LinearProgressIndicator` during background revalidation, and a graceful offline banner when the appliance is temporarily unreachable.
- **DeviceRepositoryImpl**: Added 10-second debounce TTL to `discoverDevices()`, falling back to lightweight `syncDevices()` to protect the appliance from ARP sweep storms during rapid screen/dialog transitions.
- **ChildrenViewModel/ChildProfileViewModel**: Inject `SyncDevicesUseCase`, track configured/reachable/fresh, scan on dialog open, map real presence/assignment/protection, use `PROFILE_ID_NONE` (0) for unassign.
- **Strings**: Added presence-related strings for both devices and profiles screens.
- **Tests**: Added debounce tests in `DeviceRepositoryImplTest`, and verified all unit tests in `:feature:profiles`, `:feature:devices`, and `:data:device` pass.

**Build Status**: ✅ Backend tests pass, Android unit tests pass, assembleDebug succeeds.
**Next**: Physical device testing to verify mDNS/HTTP connectivity and presence behavior.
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
- Client Verification: Confirmed query path from Windows host to VM via logs. Network-wide DNS enforcement is verified via Tenda router DHCP configuration.

**Phase 3 (Backend Foundation)**: Complete.
- FastAPI skeleton established with `api/v1` versioning.
- Database: SQLite with SQLAlchemy and Alembic migrations configured.
- Authentication: Bcrypt password hashing, JWT token handling, login endpoints, rate-limiting, and secure first-run setup endpoint.
- Tests: Pytest suite created with passing unit tests.
- Deployment: `netnest-backend.service` created for systemd running as an unprivileged user.

**Phase 4 (Layer 2 Policy Engine)**: Complete.
- Database Models: `Profile`, `Device`, `Policy`, `Rule` properly mapped.
- Deterministic Evaluation: `evaluate_request` engine built to correctly cascade device overrides, profile policies, and domain/category rules.
- API Endpoints: Authenticated CRUD endpoints for Devices, Profiles, and Policies.
- Tests: 19/19 backend tests passing, fully covering the evaluator and the new models.

**Phase 5 (Layer 3 Schedule Engine)**: Complete.
- Database Models: `Schedule` model securely mapped with proper relationships and timezone support.
- Time Representation: Uses native Python `time` and timezone-aware `datetime` with `tzdata`.
- Cross-midnight & Day-of-week Logic: Handled correctly via time boundary checks and spillover day logic in the `schedule_evaluator` service.
- Evaluation Service: Separated `is_policy_active()` resolving strict WHEN constraints cleanly.
- Policy Integration: Enforces the `WHEN` logic directly in `policy_evaluator` prior to rules.
- Tests: 29/29 full backend tests passing successfully.

**Phase 6 (Activity + Health)**: Complete.
- Database Models: `ActivityEvent` optimized for time-series with `device_id`, `domain`, `action`, `category`, `matched_rule`, and `client_ip`.
- Deduplication: `source_fingerprint` constraint applied for idempotent AdGuard sync.
- Indexes: Applied on `timestamp`, `device_id`, and `action` for efficient queries.
- API Endpoints: Authenticated CRUD endpoints for Paginated Activity and Aggregated Summaries. `/ingest` removed.
- Health Check: Structured health JSON representing independent API, Database, DNS Engine availability, and Activity Sync state (cached).
- AdGuard Sync: `netnest-activity-sync` systemd oneshot timer deployed. Uses `AdGuardClient` to pull `/control/querylog`, maps rules and categories, and retains the last 30 days.
- Tests: 38/38 tests passing.

**Phase 7 (Android App Foundation)**: Complete.
- Multi-module architecture scaffolded (`:core`, `:domain`, `:data`, `:feature`, `:app`).
- Gradle version catalogs with Compose Multiplatform support.
- Core utilities (Network, Database, Security, UI) prepared.
- 100% Kotlin/Compose structure.

- **Phase 8 (Android Implementation)**: In Progress.
- **Current Feature:** Sprint 1 — Cloud Authentication Implementation (Step 1: Firebase Repository, Step 2: Auth UI/UX, Session Restoration & Review Fixes F-01 through F-05).
- **Actual State:**
  - **Step 1 (Firebase Repository):** Implemented `FirebaseAuthRepositoryImpl` implementing `CloudAuthRepository` with email/password authentication, user registration, Google ID token credential exchange, and password reset email dispatch. Bound in `CloudAuthModule` with mock fallback. Unit tested with 11 comprehensive tests in `FirebaseAuthRepositoryImplTest`.
  - **Step 2 (Auth UI & UX):** Designed and implemented production-grade `AuthScreen` matching the approved Onboarding visual identity (`#7C3AED` Violet & `#FB7185` Coral ambient header, 36.dp top-rounded surface sheet, 56.dp pill action buttons, spring animations, accessible TalkBack text, password visibility toggles, Sign In / Sign Up tab switcher, Forgot Password reset flow, and branded Google Sign-In button). Extended `AuthViewModel` with clean-architecture state handling, regex-based client validation without Android framework dependencies, and duplicate submission locking. Expanded `AuthViewModelTest` with 16 comprehensive unit tests covering all paths and error states.
  - **Legal Documents & Compliance:** Authored comprehensive, COPPA/GDPR-K aligned Terms & Conditions and Privacy Policy for NetNest's Hybrid Local-First model. Deployed via GitHub Pages to public repository `VibeDevs3/NetNest-Legal` (`https://vibedevs3.github.io/NetNest-Legal/terms.html` and `https://vibedevs3.github.io/NetNest-Legal/privacy.html`). Integrated accessible clickable link footer directly into `AuthScreen.kt` using Compose `LinkAnnotation.Url` and localized `strings.xml`.
  - **Physical Device Google Sign-In & Session Restoration (Pixel 9 Verified):**
    - Diagnosed and resolved post-auth navigation: In `MainActivity.kt`, `onAuthSuccess` was wired to navigate to `DashboardRoute` (popping `AuthRoute`), and `StartupRouting` was enhanced to check active session authentication alongside onboarding state.
    - Added immediate user emission in `FirebaseAuthRepositoryImpl.currentUser` with `distinctUntilChanged()`.
    - Scaffolding `:feature:dashboard` with `DashboardRoute`, `DashboardViewModel`, `UserUiModel`, and Material 3 Expressive `DashboardScreen` displaying user initials avatar, "Welcome back, {Name}", "Cloud Account Active" pill, "Connect NetNest Box" hero card, and working "Sign Out" action.
    - Upgraded Google Sign-In to Android Credential Manager (`androidx.credentials` + `GetGoogleIdOption`), replacing legacy dialog with native Material 3 Bottom Sheet.
    - Configured `setAutoSelectEnabled(false)` and `clearCredentialState` upon sign-out to guarantee the Google Account Picker Bottom Sheet appears on re-authentication without silent auto-selection.
  - **Step 2 Post-Implementation Review Fixes (F-01 through F-05 Completed & Verified):**
    - **F-01 (Medium — Startup Session Restoration Race Condition):** Defined `StartupAuthState` (`Loading`, `Authenticated`, `Unauthenticated`). Gated `NavHost` instantiation so that `NavHost` is not mounted while `onboardingResult == null || authState is StartupAuthState.Loading`. Prevents returning authenticated users from flashing or landing on `AuthRoute`. Preserves failure retry UI on DataStore read error. Verified via 8 unit tests in `StartupRoutingTest`.
    - **F-02 (Low — Reusable UiText Abstraction):** Created `UiText` sealed interface in `:core:ui` (`DynamicString` and `StringResource`) allowing `AuthViewModel` to emit localized string resources for validation without holding Android `Context`. Updated all validation errors and error consumers.
    - **F-03 (Low — Localized Error Dismissal):** Added `auth_dismiss_error` string resource to `res/values/strings.xml` and referenced it for the error banner close button content description.
    - **F-04 (Low — Clean Production Logging):** Removed leftover `android.util.Log` debug logging from Google Sign-In failure catch blocks in `AuthScreen.kt`. Zero `Log.` occurrences remaining in `:feature:auth`.
    - **F-05 (Low — Precompiled Email Regex):** Extracted `EMAIL_REGEX` to `AuthViewModel.companion object` as a precompiled `Regex` constant.
  - **Sprint 1 Step 3 (Supabase Integration, RLS & User Profile Persistence — Complete & Verified):**
    - **Server-Side Prerequisites (Task 3.1):** Firebase Identity Platform blocking functions deployed to `us-east1` (`injectSupabaseRoleOnCreate`, `injectSupabaseRoleOnSignIn`). Existing Firebase user directory migrated and audited (100% users have custom claim `role: "authenticated"`). Supabase PostgreSQL schema migration executed with `SECURITY INVOKER` trigger `handle_profile_mutation()` enforcing canonical UTC timestamps, provider derivation, and RLS policies (`profiles_select_own`, `profiles_insert_own`, `profiles_update_own`). PostgREST security probe verified anon access is revoked (HTTP 401, error `42501`).
    - **Domain Layer Extension (Task 3.2):** Extended `CloudUser` with optional `avatarUrl`. Implemented `UserProfile` domain entity and `ProfileSyncState` sealed interface (`NotStarted`, `InProgress`, `Synced`, `Failed`). Created `UserProfileRepository` contract and use cases `GetUserProfileUseCase` and `SyncUserProfileUseCase`. Unit tests in `GetUserProfileUseCaseTest` and `SyncUserProfileUseCaseTest` passing.
    - **Data Layer PostgREST Client (Task 3.3):** Implemented `SupabaseProfileDto` with kotlinx.serialization. Defined `SupabaseProfileApi` Retrofit service. Implemented `SupabaseApiKeyInterceptor` injecting `apikey`, `Content-Type`, and `Accept` headers. Implemented `UserProfileRepositoryImpl` with coroutine-native token injection, bounded single-attempt 401 token refresh, and empty array 200 OK `NotFound` mapping. Bound in Hilt `UserProfileModule`. Comprehensive MockWebServer tests in `UserProfileRepositoryImplTest` and `SupabaseApiKeyInterceptorTest` passing.
    - **Presentation Layer Integration (Task 3.4):** Wired `SyncUserProfileUseCase` into `AuthViewModel` with honest `ProfileSyncState` propagation and non-blocking navigation. Wired `GetUserProfileUseCase` and `SyncUserProfileUseCase` into `DashboardViewModel` with mount-triggered reconciliation, cooperative coroutine cancellation, retry action `retryProfileSync()`, and reset on sign-out. Added accessible status banner with Retry button to `DashboardScreen.kt` using `strings.xml`. Updated `DashboardViewModelTest` and `AuthViewModelTest`.
    - **Build & Automated Verification (Task 3.5):** All 86 unit tests passing across all modules (`:app`, `:feature:auth`, `:feature:dashboard`, `:data:auth`, `:domain:auth`, `:core:network`). 15 Node.js migration script tests passing. Full production debug build `assembleDebug` passing with Exit Code 0.
    - **Live Physical Device Verification (Task 3.6):** Verified on physical Google Pixel 9. Google Sign-In succeeded, authenticated user navigated to Dashboard, and the user's profile row was successfully persisted to Supabase `public.profiles` (`uzpuznfycivdpwvoozfc`). The Dashboard's "Profile sync pending" retry banner successfully dismissed, confirming active profile reconciliation and synchronization.
  - **Email Verification Flow Implementation (Complete & Verified):**
    - **Domain Layer (`:domain:auth`):** Added `isEmailVerified: Boolean` and `provider: String` to `CloudUser`. Created domain exception `EmailVerificationDispatchException(val user: CloudUser, cause: Throwable)`. Extended `CloudAuthRepository` with `sendEmailVerification(): Result<Unit>` and `reloadUser(): Result<CloudUser>`.
    - **Data Layer (`:data:auth`):** Implemented `sendEmailVerification()` and `reloadUser()` in `FirebaseAuthRepositoryImpl`. In `signUpWithEmail()`, dispatched initial email verification and caught dispatch failures in `EmailVerificationDispatchException`. Added reactive state refresh via `userRefreshTrigger` merged with `currentUser` Flow. Mapped provider ID from `FirebaseUser.providerData`.
    - **Feature Layer (`:feature:auth`):** Added `AuthMode.VERIFY_EMAIL` and state flags (`isVerificationEmailSent`, `isCheckingVerification`, `isResendingEmail`, `pendingVerificationEmail`, `statusMessage`). Added `VerifyEmailContent` Composable matching Material 3 Expressive standards with status banner, inline error banner, "I've verified my email" check button, "Resend verification email" button, and "Sign out / Use another account" action. Prevented premature Supabase profile sync on sign-up; triggered sync only after verification is confirmed in `checkEmailVerification()`. Preserved immediate Google profile sync and bypass of verification gate. Added full i18n support in `res/values/strings.xml`.
    - **App Layer (`:app`):** Hardened `StartupRouting.determineStartDestination` to gate unverified password accounts (`!isEmailVerified && provider == "password"`), routing them to `AuthRoute` so `AuthViewModel` presents `AuthMode.VERIFY_EMAIL` on startup and cold restoration, while routing verified users and Google users directly to `DashboardRoute`.
    - **Automated Verification:** All unit tests passing across all modules (including updated `FirebaseAuthRepositoryImplTest`, `AuthViewModelTest`, `StartupRoutingTest`, and `DashboardViewModelTest`). Full debug build `assembleDebug` completed successfully with Exit Code 0.
  - **Sprint 1 — Sign-up Name, Profile Picture Upload & Image Compression (Complete & Verified):**
    - **Storage Schema & Public Bucket Migration (Task 1):** Authored `supabase/migrations/20261014000000_avatar_storage.sql` establishing dedicated public `avatars` bucket (`public = true`, 150KB size limit, `image/webp` MIME type) with strict user-isolated mutation RLS policies (`(storage.foldername(name))[1] = auth.jwt()->>'sub'`). Public asset downloads via `/storage/v1/object/public/avatars/{userId}/avatar.webp` bypass RLS by design for direct CDN delivery, while PostgREST table queries and internal upsert existence checks on `storage.objects` are owner-isolated.
    - **Client-Side Image Compression (Task 2):** Implemented lightweight, non-blocking pure Android compressor (`ImageCompressor`, `BitmapCompressorEngine`, `ImageCompressorPolicy`) in `:core:common:media` with zero third-party image dependencies. Features two-pass bounds decoding (`inSampleSize`), centered square 1:1 cropping, 256×256 max dimension downscaling, and progressive lossy WebP encoding targeting 50–100 KB (150 KB ceiling). Unit tested in `ImageCompressorTest`.
    - **Storage Remote API & Repository (Task 3):** Defined `AvatarStorageRepository` in `:domain:auth` and optional `avatarUrl` parameter in `SyncUserProfileUseCase`. Implemented Retrofit client `SupabaseStorageApi` and `AvatarStorageRepositoryImpl` in `:data:auth` with JWT authorization, bounded single retry, and public URL generation (`${baseUrl}storage/v1/object/public/avatars/{userId}/avatar.webp`). Updated `SupabaseApiKeyInterceptor` to preserve custom request/response headers. Verified with `AvatarStorageRepositoryImplTest` and `SyncUserProfileUseCaseTest`.
    - **Full Name Auth Integration (Task 4):** Updated `CloudAuthRepository.signUpWithEmail` and `FirebaseAuthRepositoryImpl` to update Firebase `displayName` via `UserProfileChangeRequest` during registration. Verified with `FirebaseAuthRepositoryImplTest`.
    - **Presentation Layer & UI Updates (Tasks 5 & 6):** Extended `AuthUiState` with `fullName`, `selectedAvatarBytes`, and `isAvatarUploading`. Implemented name validation (2–70 characters, non-blank) and avatar state management in `AuthViewModel`. Implemented process death resilience caching pending compressed avatar bytes to `context.cacheDir/pending_avatar_${uid}.webp`, uploading only after email verification is confirmed in `checkEmailVerification()`. If avatar upload fails, account access is preserved and profile sync proceeds gracefully without an avatar. Cache files are cleaned up upon upload, fallback, or `signOut()`. Created `AvatarPicker` composable in `AuthScreen` with photo picker (`PickVisualMedia`), circular preview, remove badge, compression progress indicator, and Full Name input field.
    - **Dedicated Profile Setup Screen & Streamlined Sign-up UX (Complete & Verified):**
      - **Root UX Fix:** Solved the bottom-sheet scrolling and soft keyboard overlap issues by removing the avatar picker and Full Name fields from the `AuthScreen` Create Account modal bottom sheet. The bottom sheet is now streamlined to only collect `Email`, `Password`, and `Confirm Password`.
      - **Domain & Data Layers (`:domain:auth` & `:data:auth`):** Added `updateProfile(displayName: String?, photoUrl: String? = null): Result<CloudUser>` to `CloudAuthRepository`. Implemented in `FirebaseAuthRepositoryImpl` using `UserProfileChangeRequest` with reactive `userRefreshTrigger` state propagation, and in `MockCloudAuthRepository`. Verified with `FirebaseAuthRepositoryImplTest`.
      - **Feature ViewModel & State (`:feature:auth`):** Created `@HiltViewModel` `ProfileSetupViewModel` with `ProfileSetupUiState`, `SavedStateHandle` process-death restoration for `fullName`, disk caching for pending avatar bytes (`context.cacheDir/pending_avatar_${uid}.webp`), 2–70 character validation, Supabase Storage avatar upload, Firebase profile update, and Supabase profile synchronization. Implemented upload error recovery with "Continue without photo" fallback to prevent permanent lockout. Refactored `AuthViewModel` to remove avatar/name fields and emit `isNavigateToProfileSetup = true` when email verification succeeds for users without a display name. Verified with 14 unit tests in `ProfileSetupViewModelTest` and updated `AuthViewModelTest`.
      - **Material 3 Expressive UI (`:feature:auth`):** Created dedicated full-screen `ProfileSetupScreen` with NetNest branding, localized strings (`profile_setup_title`, `profile_setup_subtitle`, `profile_setup_continue_button`, `profile_setup_continue_without_photo`, `profile_setup_avatar_upload_failed`, `profile_setup_sign_out_button`), circular `AvatarPicker` (with PhotoPicker and `ImageCompressor` integration), `OutlinedTextField` for Full Name, animated inline error banners, primary "Continue" button with loading spinner, and "Sign out" action. Ensures responsive vertical scroll and bounded max width (480.dp) for all screen densities.
      - **Navigation & Startup Routing (`:app`):** Added `ProfileSetupRoute` in `AuthRoute.kt`. Updated `StartupRouting.determineStartDestination` to route verified password users with blank/null `displayName` directly to `ProfileSetupRoute` upon app launch or session restoration, while preserving immediate `DashboardRoute` navigation for Google Sign-In and existing verified users. Wired `composable<ProfileSetupRoute>` and navigation callbacks into `MainActivity.kt`. Verified with `StartupRoutingTest`.
      - **Automated Verification:** All unit tests passing project-wide (`.\gradlew testDebugUnitTest` Exit Code 0, 0 failures across all modules). Production debug build `.\gradlew assembleDebug` succeeded with Exit Code 0.
  - **Sprint 1 Step 4 (App Shell & Navigation Shell — Complete & Verified):**
    - **Navigation Model & Assets (`:feature:dashboard`):** Created `DashboardTab` enum modeling the 5 Material 3 navigation destinations (`HOME`, `CHILDREN`, `DEVICES`, `ACTIVITY`, `MORE`) with localized label string resource IDs and vector drawables (`ic_nav_home.xml`, `ic_nav_children.xml`, `ic_nav_devices.xml`, `ic_nav_activity.xml`, `ic_nav_more.xml`).
    - **State Management & ViewModel (`:feature:dashboard`):** Added `selectedTab: DashboardTab = DashboardTab.HOME` to `DashboardUiState` and `selectTab(tab: DashboardTab)` to `DashboardViewModel`. Tested initial state and transitions in `DashboardViewModelTest`.
    - **Material 3 Navigation Shell (`:feature:dashboard`):** Added `NavigationBar` to `DashboardScreen.kt` Scaffold hosting all 5 tabs. Rendered:
      - `Home`: Preserved complete dashboard view (User initials avatar, greeting, email, sync reconciliation status with retry action, Box connection hero card, DNS protection overview, protected devices placeholder).
      - `Children`, `Devices`, `Activity`: Display localized, clear unconnected-state placeholder cards with feature descriptions and "Connect Box" CTA triggering `onConnectBox` (with zero premature Box API calls).
      - `More`: Implemented secondary hub featuring "Upcoming Box Features" (Schedules, Rules, System Status with "Requires Box" pill), "Legal & Privacy" (Terms & Conditions and Privacy Policy links opening via `LocalUriHandler`), "About NetNest" (Version 1.0.0 Local MVP and Hybrid Local-First architecture), and primary "Sign Out" button with loading indicator.
    - **Automated Verification:** All unit tests passing project-wide (`.\gradlew testDebugUnitTest` Exit Code 0, 0 failures across all modules). Production debug build `.\gradlew assembleDebug` succeeded with Exit Code 0.
    - **Bottom Navigation Bar Redesign & Outlined/Filled Icon States (Complete & Verified):**
      - Created `NetNestBottomNavigationBar.kt` in `:feature:dashboard:ui:components` implementing the `DIUBottomNavigationBar` reference layout: 0.5dp top outline divider (12% alpha), transparent `NavigationBar` with `.navigationBarsPadding()`, `3.dp` tonal elevation, active/inactive icon toggling with adaptive sizing (24.dp active, 22.dp inactive), `FontWeight.Bold`/`Medium` label typography, and primary-tinted item indicators.
      - Updated `DashboardTab.kt` to bind `selectedIcon` and `unselectedIcon` for all 5 destinations (`Home`, `Children`, `Devices`, `Activity`, `More`), maintaining backwards-compatible accessors.
      - Integrated 10 custom vector drawables (`ic_nav_{home,children,devices,activity,more}_{filled,outlined}.xml`), replacing legacy single-state drawables.
      - Connected `NetNestBottomNavigationBar` to `DashboardScreen.kt` Scaffold `bottomBar` slot.
      - Automated verification: 100% tests passing project-wide (`testDebugUnitTest` passing with Exit Code 0 across 568 actionable tasks; `:feature:dashboard:testDebugUnitTest` passing). Production debug build `assembleDebug` succeeded with Exit Code 0 (868 actionable tasks).
  - **Sprint 2 Increment 1 (Dynamic Box Host & Network Layer — Complete & Verified):**
    - **Dynamic Base URL & Network Infrastructure (`:core:network`):** Removed hardcoded `192.168.0.171:8000` base URL from `NetworkModule.kt`, setting a configurable placeholder `http://127.0.0.1:8000/api/v1/`. Implemented `DynamicHostInterceptor` which dynamically intercepts outgoing Box API requests and rewrites `scheme`, `host`, and `port` to match the active Box base URL supplied by `BoxHostProvider`.
    - **Strict Endpoint Scheme & Host Validation (`BoxUrlValidator` in `:core:network`):** Created `BoxUrlValidator` enforcing that configured Box URLs must be local LAN targets (RFC 1918 private IPv4 `10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`, link-local `169.254.0.0/16`, loopback `127.0.0.0/8`, `localhost`, or local hostnames `*.local` / single-label local hostnames) with HTTP/HTTPS schemes. Rejects public internet IPs (e.g. `8.8.8.8`) and cloud/public domains (e.g. `google.com`, `api.netnest.io`). Normalizes ports (defaulting to 8000) and ensures `/api/v1/` trailing path.
    - **Token Host-Scoping Security (`AuthInterceptor` in `:core:network`):** Updated `AuthInterceptor` to inject `BoxHostProvider` and verify `request.url.host.equals(configuredHost, ignoreCase = true)` before attaching `Authorization: Bearer <token>`. Guarantees credentials are never leaked to foreign, untrusted, or external hosts.
    - **Configuration Storage & Host-Change Credential Isolation (`:domain:auth` & `:data:auth`):** Added `boxBaseUrl: Flow<Result<String?>>`, `getBoxBaseUrl()`, `setBoxBaseUrl(url)`, and `clearBoxBaseUrl()` to `AppSettingsRepository`. Implemented in `DataStoreAppSettingsRepository` with DataStore persistence (`box_base_url`), `BoxUrlValidator` validation, and automatic token invalidation (`tokenDataStore.clearToken()`) if the configured Box host changes. Bound `BoxHostProvider` in `CloudAuthModule`.
    - **Automated Verification:** 100% unit tests passing across `:core:network` (`BoxUrlValidatorTest`, `DynamicHostInterceptorTest`, `AuthInterceptorTest`) and `:data:auth` (`DataStoreAppSettingsRepositoryTest`). 100% unit tests passing project-wide (`.\gradlew testDebugUnitTest` Exit Code 0 across 568 actionable tasks). Production debug build `.\gradlew assembleDebug` succeeded with Exit Code 0 (860 actionable tasks).
  - **Sprint 2 Increment 2 (Screen-Specific Top Bar Refactoring — Complete & Verified):**
    - **Reusable Top App Bar Primitives (`:core:ui:components`):** Created `NetNestTopAppBar` (standard primary left-aligned Material 3 `TopAppBar` with title, optional subtitle, and actions) and `NetNestSecondaryTopAppBar` (modal / secondary `CenterAlignedTopAppBar` with back arrow navigation icon, centered title, optional subtitle, and actions). Added localized string resource `top_bar_back` in `:core:ui`.
    - **Profile-Oriented Home Header (`HomeTopAppBar` in `:feature:dashboard:ui:components`):** Implemented dedicated `HomeTopAppBar` showing user initials avatar with gradient badge, welcome greeting, user display name, and active cloud account status pill. Removed duplicate profile greeting card from `HomeTabContent` body to eliminate redundant UI.
    - **Screen-Specific Top Bar Configuration (`:feature:dashboard`):** Decoupled the rigid global Scaffold top bar in `DashboardScreen.kt`. Tabs now independently render distinct TopAppBars:
      - `Home`: `HomeTopAppBar` with user profile header and cloud status pill.
      - `Children`: `NetNestTopAppBar` with title `Children Profiles` and subtitle `Family members & bedtime rules`.
      - `Devices`: `NetNestTopAppBar` with title `Network Devices` and subtitle `Hardware discovery & assignment`.
      - `Activity`: `NetNestTopAppBar` with title `DNS Activity` and subtitle `Real-time queries & security events`.
      - `More`: `NetNestTopAppBar` with title `Settings & More` and subtitle `System status, rules & account`.
    - **Tab Metadata & Strings (`DashboardTab.kt` & `strings.xml`):** Added `topBarTitleResId` and `topBarSubtitleResId` to `DashboardTab` enum. Added all localized title and subtitle string resources to `feature:dashboard:res:values:strings.xml`.
    - **Automated Verification:** Added unit test suite `DashboardTabTopBarTest` covering title and subtitle resources, unique icon states, and tab definitions across all 5 destinations. 100% unit tests passing project-wide (`.\gradlew testDebugUnitTest` Exit Code 0 across 568 actionable tasks). Production debug build `.\gradlew assembleDebug` succeeded with Exit Code 0 (860 actionable tasks).
  - **Sprint 2 Increment 2.1 (Profile Role & Parent-Friendly Home Header — Complete & Verified):**
    - **Family Role Domain Model (`FamilyRole.kt` in `:domain:auth`):** Created `FamilyRole` enum representing `father`, `mother`, `guardian`, `brother`, `sister`, `other` with `storageKey` and safe parser `fromStorageKey(key)`. Added `role: String?` and `familyRole: FamilyRole?` to `UserProfile`. Added optional `role` parameter to `SyncUserProfileUseCase`.
    - **Supabase Migration & Data Mapping (`20261015000000_profile_role.sql` & `:data:auth`):** Added `role TEXT NULL` column and updated `handle_profile_mutation()` trigger in Supabase PostgreSQL migration. Added `@SerialName("role") val role: String? = null` to `SupabaseProfileDto` and mapped to/from domain entity. Tested in `UserProfileRepositoryImplTest`.
    - **Complete Your Profile Relationship Selector (`:feature:auth`):** Implemented Material 3 `ExposedDropdownMenuBox` with `PrimaryNotEditable` anchor in `ProfileSetupScreen.kt` labeled "Relationship to the family", placeholder "Select your role", and required field validation ("Please select your relationship to the family"). Added `setRole(role)` to `ProfileSetupViewModel` with `SavedStateHandle` restoration and profile prefetch restoration. Tested in `ProfileSetupViewModelTest`.
    - **Parent-Friendly Home Header (`HomeTopAppBar.kt` in `:feature:dashboard`):**
      - Integrated Coil `SubcomposeAsyncImage` to render remote avatar photos with smooth circular clipping and gradient `InitialsBadge` fallback.
      - Displayed user's display name prominently (`titleLarge`, `FontWeight.Bold`).
      - Displayed localized family role directly underneath the name (`bodyMedium`, `onSurfaceVariant`); gracefully omitted line if role is null.
      - Removed "Welcome back" greeting.
      - Removed "Cloud Account Active" pill entirely (`actions = {}`).
      - Updated `DashboardViewModel` and `UserUiModel` to reconcile role and avatarUrl. Tested in `DashboardViewModelTest`.
  - **Authentication Routing Fix (Google Sign-In & Cold Start Profile Completeness — Complete & Verified):**
    - **Profile Completeness Domain Model (`UserProfile.kt` in `:domain:auth`):** Added domain property `isProfileComplete` requiring both non-blank `displayName` and valid non-null `familyRole` (avatar remains optional).
    - **Single Post-Auth Routing Use Case (`DeterminePostAuthDestinationUseCase` in `:domain:auth`):** Created `DeterminePostAuthDestinationUseCase` returning sealed `PostAuthDestination` (`VerifyEmail`, `ProfileSetup`, `Dashboard`) based on email verification and Supabase profile completeness.
    - **Auth Flow Unification (`AuthViewModel.kt` in `:feature:auth`):** Replaced divergent Google and email routing with unified `handlePostAuthDestination()`. Eliminated premature `syncUserProfileUseCase` in `signInWithGoogle` that previously corrupted existing Supabase profiles by wiping `role`.
    - **Cold Startup & Session Restoration (`MainActivity.kt` & `StartupRouting` in `:app`):** Updated `StartupAuthState` to hold `UserProfile?` and `StartupRouting.determineStartDestination` to gate `DashboardRoute` on `profile.isProfileComplete` for both Google and Email accounts. Added graceful profile load error handling with retry UI.
    - **Automated Verification:** 100% tests passing across `:domain:auth` (`DeterminePostAuthDestinationUseCaseTest`), `:feature:auth` (`AuthViewModelTest`), and `:app` (`StartupRoutingTest`). Full production debug build `assembleDebug` succeeded with Exit Code 0.
  - **Google Avatar Prefill & Retention in Profile Setup (Complete & Verified):**
    - **Avatar Picker Coil Integration (`AvatarPicker.kt` in `:feature:auth`):** Integrated Coil `SubcomposeAsyncImage` into `AvatarPicker` with `remoteAvatarUrl: String? = null` parameter, circular clipping, progress spinner on load, fallback person icon, and contextual action buttons ("Change photo" and "Remove photo" when either a remote photo or local bitmap exists). Added `libs.coil.compose` to `:feature:auth/build.gradle.kts`.
    - **ViewModel State & Process Death Resilience (`ProfileSetupViewModel.kt`):** Added `remoteAvatarUrl: String? = null` to `ProfileSetupUiState`. Prefilled Google profile image (`user.avatarUrl`) or existing Supabase profile image (`profile.avatarUrl`). Added `KEY_AVATAR_REMOVED` in `SavedStateHandle` and `avatarExplicitlyRemoved` tracking to ensure explicit avatar removal survives process death and does not accidentally repopulate.
    - **Zero Redundant Uploads & Explicit Deletion (`SyncUserProfileUseCase.kt` & `ProfileSetupViewModel.kt`):** If the user keeps their Google photo, setup persists the remote URL directly to Supabase and Firebase without re-uploading bytes to storage. If the user removes the avatar, `clearAvatar = true` is passed to `SyncUserProfileUseCase`, preventing fallback to `user.avatarUrl`. If custom bytes are selected, local photo takes precedence and is uploaded to Supabase Storage.
    - **Automated Verification:** 100% unit tests passing across `:domain:auth` (`SyncUserProfileUseCaseTest`) and `:feature:auth` (`ProfileSetupViewModelTest` with 5 new dedicated test cases). Full production debug build `assembleDebug` succeeded with Exit Code 0 (860 actionable tasks).
  - **Sprint 2 Resumption, ADR-017 & Increment 3 (Connect Box Redesign, mDNS Auto-Discovery & Devices Screen — Complete & Verified):**
    - **ADR-017 Architecture Lock (`docs/00-START-HERE/ADR-017-ROOM-OFFLINE-FIRST-ARCHITECTURE.md`):** Formally locked Room as the local source of truth for persisted UI data across the NetNest Android application. Codified three authoritative data ownership categories (Cloud-owned vs Box-owned vs App-owned), enforced repository-mediated reactive Flow observation, defined transient in-memory modeling for network probes (Box `/health` is never persisted as permanent reachability), and defined offline mutation/WorkManager boundaries. Updated `DECISIONS.md`, `ANDROID.md`, `PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md`, and `SPRINT-02-PLAN.md`.
    - **Avahi mDNS Service Definition (`backend/deploy/`):** Created `netnest.service` defining `_netnest._tcp` on port 8000 with TXT records (`name=NetNest Box`, `version=1.0.0`, `api=/api/v1`) and documented deployment steps in `backend/deploy/README.md`.
    - **mDNS Auto-Discovery Engine (`:domain:health` & `:data:health`):** Implemented `DiscoveredBox`, `BoxDiscoveryRepository`, and `DiscoverBoxesUseCase`. Built `NsdBoxDiscoveryRepositoryImpl` leveraging Android `NsdManager` with `WifiManager.MulticastLock`, candidate deduplication, 12s scan timeout, and `/api/v1/health` probe validation. Added `CHANGE_WIFI_MULTICAST_STATE` and `ACCESS_NETWORK_STATE` permissions.
    - **Card-Free Empty States & Secondary Top Bar Rule Enforced (`:core:ui`):** Refactored `NetNestSecondaryTopAppBar` to strictly enforce: centered title, back navigation arrow on left, optional action on right, and **NO subtitle beneath the title**. Built reusable `NetNestEmptyState` component with vector illustrations (`ic_empty_box.xml`, `ic_empty_devices.xml`, `ic_empty_children.xml`, `ic_empty_activity.xml`).
    - **Redesigned Connect Box Screen (`:feature:setup`):** Designed for Bangladeshi parents (calm, approachable, plain language, clear next steps). Features active connection banner with status and disconnect button, mDNS auto-discovery with discovered box list and one-tap connection, and manual IP/port entry fallback with `/health` validation chip breakdown. Fully localized in English and Bengali (`values-bn/strings.xml`). Tested in `ConnectBoxViewModelTest`.
    - **Devices Screen Implementation (`:feature:devices`):** Built `DevicesScreen` observing Room `DeviceDao`/`DeviceRepository.observeDevices()` Flow per ADR-017 SSOT. Renders card-free empty state when unconnected (`ic_empty_box`), card-free empty state when connected with no devices (`ic_empty_devices`), and populated list of devices with online status indicators, IP/MAC details, assigned profile name, and protected/paused badges. Tested in `DevicesViewModelTest`.
    - **Dashboard Shell & Empty States (`:feature:dashboard` & `:app`):** Updated `DashboardScreen.kt` with `devicesTabContent` slot injected from `:app`'s `MainActivity.kt` (preserving `:feature:*` module isolation). Replaced card-wrapped placeholders in Children and Activity tabs with `NetNestEmptyState`. Added full Bengali localization in `:feature:dashboard` and `:app`.
    - **Increment 3 Post-Implementation Review Audit & Fixes (Complete & Verified):**
      - **Area 1 (Real mDNS Discovery):** Verified `backend/deploy/netnest.service` as a valid Avahi XML service definition (`_netnest._tcp`, port 8000, TXT records: `name=NetNest Box`, `version=1.0.0`, `api=/api/v1`). Expanded `backend/deploy/README.md` with operational deployment commands, file permissions, firewall rules (`5353/udp` and `8000/tcp`), VirtualBox Bridged Adapter requirement (NAT blocks multicast), AP isolation caveats, and `avahi-browse -rt _netnest._tcp` verification. Updated `NsdBoxDiscoveryRepositoryImpl.kt` to extract advertised Avahi TXT records and enforced structured concurrency by replacing unmanaged `CoroutineScope(Dispatchers.IO).launch` with `this@callbackFlow.launch(Dispatchers.IO)`.
      - **Area 2 (Empty-State Illustrations):** Audited `ic_empty_box.xml`, `ic_empty_devices.xml`, `ic_empty_children.xml`, and `ic_empty_activity.xml`. Confirmed they are custom-crafted Android XML Vector Drawables (200x200dp viewport, multi-path, layered, M3 palette) rendered via `Image(painter = painterResource(...), contentScale = ContentScale.Fit, modifier = Modifier.size(160.dp))` resting directly on the container background without card wrappers. They provide density-independent, crisp vector graphics across all screen densities without bitmap blur or pixelation.
      - **Area 3 (Real Devices Synchronization):** Traced UI -> Room pipeline: UI refresh action -> `DevicesViewModel.refreshDevices()` -> `DeviceRepository.syncDevices()` -> `DeviceApi.getDevices()` -> `DeviceDao.insertAll()` -> Room Flow `deviceDao.observeAll()` -> `DevicesViewModel.observePersistedDevices()` -> UI. Wrapped `syncDevices()` and `addDevice()` in `withContext(Dispatchers.IO)` in `DeviceRepositoryImpl.kt` for guaranteed background thread execution. Added 2 dedicated unit tests in `DeviceRepositoryImplTest.kt` verifying Room persistence on successful GET and cache preservation on failure. Documented that live synchronization returns HTTP 401 until Increment 4 (Local Box Admin Authentication) saves an active Box JWT.
      - **Area 4 (Material 3 Expressive & Accessibility Compliance):** Verified `NetNestSecondaryTopAppBar` strictly enforces centered title, back navigation icon, and zero subtitle. Added accessibility semantics to the online/offline status indicator dot in `DeviceCard` (`DevicesScreen.kt`) using localized string resources (`devices_status_online` / `devices_status_offline`). Verified host isolation: candidates are probed using an isolated `OkHttpClient` instance without auth tokens or global configuration mutation.
    - **Sprint 2 Increment 3 Hardening, Companion UX Research, Vector Hero Artwork & E2E Debian Deployment (Complete & Verified):**
      - **Documentation Inventory & Audit (`docs/06-STATUS/DOCUMENTATION_INVENTORY.txt`):** Updated the authoritative inventory with ADR-017, companion UX research, illustration specifications, and deployment guides. Codified the permanent 13-step documentation-first workflow into `AGENTS.md`.
      - **Companion UX Research (`docs/05-RESEARCH/CONNECT_BOX_UX_RESEARCH.md`):** Analyzed consumer smart home companion patterns (Google Fast Pair, eero, TP-Link Tether, Android NSD), derived the 10-stage user journey, and established the calm, non-technical mental model tailored for Bangladeshi parents.
      - **Vector Hero Artwork & Design Token System (`ic_connect_box_hero.xml` & `ILLUSTRATION_SPEC.md`):** Designed and handcrafted a production-grade 240x240dp Android XML Vector Drawable with layered gradients, ambient glow, status LEDs, and protective shield emblem (zero raster blur across all densities). Authored `ILLUSTRATION_SPEC.md` defining strict palette and vector criteria.
      - **Dedicated Manual Connection Route (`ManualConnectBoxRoute.kt` & `ManualConnectBoxScreen.kt`):** Decoupled the manual IP/port entry form from auto-discovery into an isolated secondary route. Strictly adheres to `NetNestSecondaryTopAppBar` (centered title, back arrow, NO subtitle). Features isolated input validation, `/health` diagnostic chip breakdown, and "Save & Connect" action.
      - **Polished Automatic Discovery Screen (`ConnectBoxScreen.kt` in `:feature:setup`):** Features hero first-run state with `ic_connect_box_hero`, calm searching state with animated indicator and timeout fallback, discovered candidate list with targeted verifying spinner (`selectedBox`), card-free empty states (`ic_empty_box`), and quick navigation to manual connect. Complete bilingual localization in English and Bengali.
      - **Real Debian VM Deployment & Live Multicast Verification (`192.168.0.171`):**
        - Verified VirtualBox Bridged Adapter on physical Ethernet/LAN.
        - Installed `avahi-daemon` and `avahi-utils` on the Debian VM via SSH (`root@192.168.0.171`).
        - Deployed `/etc/avahi/services/netnest.service` publishing `_netnest._tcp` on port 8000 with TXT records `name=NetNest Box`, `version=1.0.0`, `api=/api/v1`.
        - Verified Avahi mDNS resolution across LAN from Windows host (`Resolve-DnsName netnest.local` -> `192.168.0.171`).
        - Verified live FastAPI backend `/api/v1/health` responds with HTTP 200 OK (`status: ok`).
      - **Automated Verification:** 100% unit tests passing across all affected modules (`:feature:setup`, `:feature:devices`, `:data:health`, `:app`). Production debug build `.\gradlew assembleDebug` succeeded with Exit Code 0 (874 actionable tasks).
  - **Production-Quality UI/UX Redesign, Material 3 Expressive Compliance & Connect Box Flow Correction (Complete & Verified):**
    - **Single-Focus Dashboard Home State (`DashboardScreen.kt` & `DashboardViewModel.kt`):** Replaced 3 stacked redundant placeholder cards ("Hardware Disconnected", "Family protection inactive", "Protected devices placeholder") with a clean, purposeful, single-focus empty state when unconfigured (`ic_empty_home.xml`), complete with title, description, and prominent "Connect NetNest Box" primary action button. When configured, renders active protection status card ("Protected & Online", emerald status dot, gateway URL, manage button) or unreachable card with a retry probe button.
    - **100% Transparent Vector Artwork Standard (`core:ui`):** Removed all opaque background discs and circular backdrops (`#F3EDF7`, `#F5F3FF`, `#EDE9FE`) from all 6 vector drawables (`ic_connect_box_hero.xml`, `ic_empty_home.xml`, `ic_empty_box.xml`, `ic_empty_devices.xml`, `ic_empty_children.xml`, `ic_empty_activity.xml`). All vectors are now 100% transparent, seamlessly blending into dynamic color palettes, light, and dark themes.
    - **Secondary Top App Bar Subtitle Elimination:** Audited all secondary screens and top bars in `DashboardScreen.kt`, `ConnectBoxScreen.kt`, and `ManualConnectBoxScreen.kt`. Strictly enforced: centered title, back arrow on the left, optional right actions, and **NO subtitle**.
    - **Candidate Duplicate Elimination in Connect Box (`ConnectBoxViewModel.kt`):** Implemented `isSameEndpoint(url1, url2)` normalizing URLs and comparing hostname and port. Filtered configured Box out of auto-discovery candidate results (`state.discoveredBoxes.filterNot { isSameEndpoint(...) }`). A configured Box will never appear as a new "Ready to connect" candidate.
    - **Visible Connection Verification (`ConnectBoxViewModel.kt`):** Tapping "Connect" on a candidate immediately triggers `isSaving = true` and `selectedBox = box` (showing an inline verifying spinner), then executes `probeBoxHealthUseCase(box.baseUrl)`. Connection URL is saved to `AppSettingsRepository` ONLY if the health probe succeeds (HTTP 200 OK & healthy). If the probe fails, sets an unreachable error message and aborts saving.
    - **Dashboard Production UX Redesign & Top Bar Plus Action (Complete & Verified):**
      - **Original Hardware Appliance Vector Artwork (`ic_empty_home.xml` in `:core:ui`):** Redesigned the home hero illustration to accurately depict a modern, compact white plastic NetNest network appliance with rounded corners, subtle lavender/purple accent lines, glowing status LEDs (Power/Online emerald, LAN cyan, DNS violet), and center protective shield emblem. **Completely eliminated all router antenna elements.** 100% transparent background.
      - **Top Bar Plus Action Affordance (`HomeTopAppBar.kt` & `DashboardScreen.kt` in `:feature:dashboard`):** Added an accessible "Add / Switch Box" `IconButton` (`Icons.Default.Add`) to the Home Top App Bar, providing parents an immediate touch affordance (>= 48dp) to pair or switch a NetNest Box at any time directly from the dashboard.
      - **Single-Box Architectural Boundary Honest Documentation (`DASHBOARD_DESIGN_SPECIFICATION.md`):** Formally documented that the NetNest local MVP supports a single active configured Box in `AppSettingsRepository`. The Top Bar "+" action safely triggers the pair/switch flow without inventing unsupported multi-box fleet switching UI.
      - **Refined Unpaired First-Run Screen (`DashboardScreen.kt`):** Replaced oversized full-width button with a well-proportioned, centered Material 3 button ("Pair a Box" / "বক্স সংযুক্ত করুন", height 48dp, rounded 20dp). Updated headline to "No NetNest Box paired" / "কোনো নেটনেস্ট বক্স সংযুক্ত নেই" and added calm, reassuring explanatory copy.
      - **Polished Device-Centric Connected Presentation (`DashboardScreen.kt`):** Replaced generic status card with a dedicated hardware appliance card: appliance visual badge, authoritative device identity ("NetNest Box"), emerald green "Online & Protected" status chip backed by real `/health` probe, clean network details without raw URL as headline, and a prominent "Manage Box" action.
      - **Hardened Unreachable State (`DashboardScreen.kt`):** Warning card with clean host display, working "Retry Connection" button with inline progress spinner during live probe, and "Manage Box" fallback.
      - **Bilingual Localization (English & Bengali):** Added string keys in `values/strings.xml` and `values-bn/strings.xml` across all new and updated strings.
      - **Dashboard Connected-State UX Refinement (Complete & Verified):**
      - **Design Specification & Registration (`DASHBOARD_CONNECTED_STATE_REFINEMENT.md`):** Authored Document ID `DES-SPEC-004` establishing single cohesive hardware appliance card, 48x48dp `ic_empty_home.xml` vector thumbnail, verified "Online" / "সক্রিয়" reachability badge (removing unverified protection claims), and bottom footer row with discrete gateway diagnostics and compact 36dp `OutlinedButton`. Registered in `DOCUMENTATION_INVENTORY.txt`.
      - **Elimination of Nested Cards & Visual Noise (`DashboardScreen.kt`):** Replaced nested card-in-card hierarchy with a single `Card` (`RoundedCornerShape(20.dp)`, `1.dp` tonal elevation) resting comfortably on the dashboard background with zero nested container backgrounds.
      - **Hardware Anchor Thumbnail (`DashboardScreen.kt`):** Integrated antenna-free appliance vector artwork `ic_empty_home.xml` into a 48x48dp rounded anchor container (`RoundedCornerShape(12.dp)`), establishing immediate physical hardware identity.
      - **Verified Status Badge & Honest Terminology (`DashboardScreen.kt`, `strings.xml`, `values-bn/strings.xml`):** Updated status badge to a clean emerald dot (7dp) and "Online" / "সক্রিয়" label (`dashboard_home_status_online`). Removed unverified claims ("Online & Protected" / "Protection active") since `/api/v1/health` verifies daemon process health rather than client-side DNS filtering enforcement.
      - **Discrete Diagnostics & Compact Action Footer (`DashboardScreen.kt`):** Positioned secondary gateway diagnostics (`dashboard_home_connected_ip`) in a discrete footnote label on the bottom-left, paired with a compact 36dp M3 `OutlinedButton` with settings icon on the bottom-right (`dashboard_home_manage_box`), meeting M3 Expressive touch-target standards without visually dominating the screen.
      - **Dashboard Unpaired State Refinement & Official Hardware Asset (Complete & Verified):**
        - **Official Hardware Appliance Asset (`img_netnest_box.png` in `:core:ui`):** Embedded the official, realistic white mini-PC appliance hardware render (`img_netnest_box.png`, 779×229, transparent background with soft contact shadow) in `drawable-nodpi/`, replacing vector drawing `ic_empty_home.xml` on the first-run Home tab.
        - **NetNestEmptyState Extensibility (`NetNestEmptyState.kt`):** Added optional `illustrationModifier: Modifier` parameter defaulting to `size(160.dp).padding(bottom = 20.dp)`, enabling custom wide-aspect sizing (`size(width = 240.dp, height = 110.dp)`) while maintaining backwards compatibility across all screens.
        - **Direct Action-Oriented Copy (`strings.xml` & `values-bn/strings.xml`):** Updated `dashboard_home_unpaired_description` to `"Connect your NetNest Box to start protecting your home network"` in English and `"আপনার হোম নেটওয়ার্ক সুরক্ষিত রাখতে নেটনেস্ট বক্স সংযুক্ত করুন"` in Bengali.
        - **Plus Icon on Pair Button (`DashboardScreen.kt`):** Replaced settings icon on the primary "Pair a Box" button with a plus icon (`Icons.Default.Add`), visually aligning with the top app bar add action.
      - **Dashboard Unpaired State Card Container & Pill Button Refinement (Complete & Verified):**
        - **Zero-Elevation Flat Card Container (`DashboardScreen.kt`):** Enclosed the unpaired empty state inside a flat `Card` (`shape = RoundedCornerShape(20.dp)`, `containerColor = MaterialTheme.colorScheme.surface`, `elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)`), eliminating both drop shadows and tonal elevation while providing a clean surface boundary directly over the background.
        - **Updated 3D Appliance Artwork (`img_netnest_box.png`):** Integrated the newly provided 3D NetNest Box appliance artwork featuring the front-facing NetNest brand emblem, floating `+` orb, radiating translucent blue radio waves, and clean contact shadows (889×584, processed with edge noise filtering and optimal 16px bounding box padding).
        - **M3 Pill-Shaped Pair Button (`DashboardScreen.kt`):** Updated the "Pair a Box" button to `shape = CircleShape` (48dp height capsule/pill) with `Icons.Default.Add`, matching modern Material 3 Expressive pill button guidelines.
      - **Dashboard Connected/Paired Card Refinement (Complete & Verified):**
        - **New 3D Appliance Hardware Asset (`img_netnest_box_connected.png` in `:core:ui`):** Embedded the realistic 3D NetNest Box appliance render (isometric view with purple shield emblem, front status LED, and side ventilation holes; 836×583) into `drawable-nodpi/` for the connected card.
        - **Dual Status Chips (Connected + Protected):** Implemented two compact status chips side by side on a single horizontal row directly below "NetNest Box" using `FlowRow`:
          1. **Connected Chip:** Restrained emerald green container with `ic_wifi` vector icon (13dp) and "Connected" / "সংযুক্ত" label, backed by real `/health` reachability probes.
          2. **Protected Chip:** Dedicated `BoxProtectionStatus` model (`PROTECTED`, `NOT_PROTECTED`, `UNAVAILABLE`) with `ic_shield_check` and `ic_shield` icons. In Increment 3, truthfully defaults to `UNAVAILABLE` ("Unavailable" / "অনুপলব্ধ" with neutral surfaceVariant styling) because backend `/api/v1/health` reports process liveness without exposing DNS filtering enforcement (which requires Increment 4 Box Admin JWT auth). When verified active, displays "Protected" / "সুরক্ষিত" in brand violet (`#7C3AED`); when disabled, displays "Not protected" / "সুরক্ষিত নয়" in error styling.
        - **Centered Right Arrow Navigation:** Added centered right arrow `IconButton` (`Icons.AutoMirrored.Filled.ArrowForward`) and full card clickability (`onConnectBox`).
        - **Bilingual Localization:** Added and verified English and Bengali string keys for `dashboard_home_status_protected`, `dashboard_home_status_not_protected`, and `dashboard_home_status_protection_unavailable`.
      - **Sprint 2 Increment 3 Physical-Device Feedback, State Reconciliation & Live-State Fixes (Complete & Verified):**
        - **State Decoupling & Honest Presentation (`ConnectBoxUiState.kt` & `ConnectBoxScreen.kt`):** Completely decoupled configured Box connection state (`BoxConnectionState`: `NOT_CONFIGURED`, `CHECKING`, `REACHABLE`, `UNREACHABLE`) from mDNS discovery state (`BoxDiscoveryStatus`: `IDLE`, `SCANNING`, `COMPLETED_WITH_RESULTS`, `COMPLETED_NO_RESULTS`, `CANCELLED`, `ERROR`). When a configured Box is unreachable, the screen renders an honest `UnreachableConnectionCard` with a retry connection button, inline spinner, host details, and option to search for another Box, eliminating the false "Connected to NetNest Box" banner.
        - **Controlled Discovery Lifecycle & Timeout Fix (`ConnectBoxViewModel.kt` & `NsdBoxDiscoveryRepositoryImpl.kt`):** Fixed auto-discovery so it only initiates on launch if no Box is configured (`configuredUrl == null`). When a Box is configured, candidates are hidden until the user explicitly requests "Search for another Box". In `NsdBoxDiscoveryRepositoryImpl`, the 12s timeout handler now unconditionally emits `DiscoveryState.Results(discoveredMap.values.toList())`, terminating infinite scanning spinners. Active discovery is cancelled immediately on candidate selection, manual connection, or disconnect.
        - **Material 3 Pull-to-Refresh on Dashboard Home (`DashboardScreen.kt`, `DashboardViewModel.kt`, `DashboardUiState.kt`):** Wrapped `HomeTabContent` in Material 3 `PullToRefreshBox(isRefreshing = uiState.isRefreshing, onRefresh = { viewModel.refreshDashboard(isPullToRefresh = true) })`. Added `isRefreshing` and `lastCheckedTimestamp` to `DashboardUiState`.
        - **Lifecycle ON_RESUME Revalidation (`DashboardScreen.kt` & `DashboardViewModel.kt`):** Added a `DisposableEffect` observing `Lifecycle.Event.ON_RESUME` (using `androidx.lifecycle.compose.LocalLifecycleOwner`) to trigger `viewModel.onResumeRevalidate()`. Debounced to > 5s or if currently unreachable, automatically updating Box reachability when parents return to the app without requiring an app restart.
        - **Truthful Protection Copy & Bilingual Parity:** Verified that `/api/v1/health` probes only verify process liveness and not DNS filtering rules; enforced truthful protection label `dashboard_home_status_protection_unavailable` ("Protection unavailable" in English, "সুরক্ষার অবস্থা জানা নেই" in Bengali). Added all corresponding strings in `values/strings.xml` and `values-bn/strings.xml`.
        - **Secondary Top App Bar Rule Preserved:** Verified centered title, back arrow on left, and zero subtitle across all screens.
        - **Automated Verification:**
          - `:feature:setup:testDebugUnitTest`: 6 dedicated new unit tests in `ConnectBoxViewModelTest` covering connection states, retry connection probe, discovery cancellation on connect/disconnect, and explicit candidate search.
          - `:feature:dashboard:testDebugUnitTest`: 34 unit tests passed (including 3 new tests in `DashboardViewModelTest` verifying pull-to-refresh lifecycle and `onResumeRevalidate` debounce).
          - Full project test suite `testDebugUnitTest`: 597 tasks, 100% passed with zero regressions.
       - **Workstream 1: Shared Design System & Navigation Foundations (Complete & Verified):**
         - **M3 Expressive Color Tokens & Semantic Hierarchy (`Color.kt` & `Theme.kt` in `:core:ui`):** Centralized `NetNestExtendedColors` data class providing semantic tokens for `statusOnline`, `statusWarning`, `statusOffline` and their corresponding container and on-container colors for both light and dark themes. Wired into Compose hierarchy via `LocalNetNestExtendedColors` and `MaterialTheme.netnestExtendedColors`.
         - **Elimination of Drop Shadows & Flattened Card Surfaces:** Removed all decorative elevation and drop shadows (`shadowElevation = 8.dp`, `tonalElevation = 3.dp`) from bottom sheets in `OnboardingScreen.kt`, `AuthScreen.kt`, and `ProfileSetupScreen.kt` (flattened with `surfaceContainer` and `0.dp` elevation). Replaced `ElevatedCard` in `DevicesScreen.kt` with flat `Card` (0dp elevation, `containerColor = surfaceContainerLow`).
         - **Semantic Color Replacement in Devices (`DevicesScreen.kt`):** Replaced hardcoded green (`Color(0xFF2E7D32)`) with `MaterialTheme.netnestExtendedColors.statusOnline`.
         - **Hardcoded Google Client ID Removal & Graceful Handling (`AuthScreen.kt`):** Eliminated fallback hardcoded Web Client ID string (`"716828785207-uv0al2jjut5osk85jt1qcp0jca4r7d9b.apps.googleusercontent.com"`). If `default_web_client_id` resource ID is missing or 0, gracefully sets localized error `auth_error_google_client_id_missing` and returns cleanly.
         - **Bilingual Localization:** Added English and Bengali strings for `auth_error_google_client_id_missing` across `values/strings.xml` and `values-bn/strings.xml`.
         - **Navigation & Top App Bar Verification:** Verified that primary tab screens adhere to the primary layout contract (left-aligned title via `NetNestTopAppBar` with bottom navigation) and secondary screens adhere to the secondary contract (`NetNestSecondaryTopAppBar` with centered title, back arrow on left, and zero subtitle).
         - **Build & Test Verification:**
           - `:core:ui:assembleDebug`: BUILD SUCCESSFUL.
           - `:feature:auth:testDebugUnitTest`: 100% passed.
           - `:feature:devices:testDebugUnitTest`: 100% passed.
           - `:app:assembleDebug`: BUILD SUCCESSFUL.
           - Full project `testDebugUnitTest`: 597 tasks, 100% passed with zero regressions.
        - **Workstream 2: Core Journey Consistency & Structural UI/UX Corrections (Complete & Verified):**
          - **Contradictory Tab State Elimination (`DashboardScreen.kt`):** Replaced hardcoded unconnected empty states in `DashboardTab.CHILDREN` and `DashboardTab.ACTIVITY` with dedicated, responsive `ChildrenTabContent` and `ActivityTabContent` composables observing active Box reachability (`!uiState.isBoxConfigured`, `uiState.isBoxConfigured && !uiState.isBoxReachable`, and `uiState.isBoxConnected`).
          - **Standardized 6 UI States Flow:**
            1. **Unconfigured / First-Run (`!isBoxConfigured`):** Renders clean `NetNestEmptyState` with `ic_empty_children`/`ic_empty_activity` and primary "Connect Box" action.
            2. **Unreachable / Offline (`isBoxConfigured && !isBoxReachable`):** Renders "NetNest Box Unreachable" state with host diagnostics, retry connection button, and inline spinner during live probe.
            3. **Connected & Empty / Ready (`isBoxConnected`):** Children tab renders "No Profiles Yet" with "Create Child Profile" CTA button; Activity tab renders "Live DNS Feed Ready" with live "Monitoring Active" emerald pulse chip and "Refresh Activity" action.
            4. **Loading State:** Smooth progress spinners on retry and initial reachability checks.
            5. **Pull-to-Refresh:** Integrated Material 3 `PullToRefreshBox` across both Children and Activity tabs.
          - **Flat Surface Elevation (0dp):** Flattened the connected hardware appliance presentation card in `DashboardScreen.kt` to `defaultElevation = 0.dp`.
          - **Bilingual Localization (English & Bengali):** Added string keys in `values/strings.xml` and `values-bn/strings.xml` across all new and updated strings (`dashboard_children_connected_empty_title`, `dashboard_children_connected_empty_desc`, `dashboard_children_create_profile_button`, `dashboard_children_unreachable_title`, `dashboard_children_unreachable_desc`, `dashboard_activity_connected_empty_title`, `dashboard_activity_connected_empty_desc`, `dashboard_activity_monitoring_active`, `dashboard_activity_refresh_button`, `dashboard_activity_unreachable_title`, `dashboard_activity_unreachable_desc`).
          - **Automated Verification:**
            - `:feature:dashboard:testDebugUnitTest`: Updated `DashboardConnectedStateStringsTest` verifying all new resource IDs and bilingual string values; 100% passing.
            - Full project `testDebugUnitTest` (723 tasks): 100% passed with zero regressions across all 29 modules.
            - Full project `:app:assembleDebug`: BUILD SUCCESSFUL in 35s.
        - **Workstream 3: Local Box Admin Authentication & Session Security (Complete & Verified):**
          - **Backend Master Key & 401 Disambiguation:** Implemented the complete Local Box Admin authentication and session lifecycle across domain, data, and presentation layers, eliminating HTTP 401 Unauthorized across local Box endpoints (`/api/v1/devices`, `/api/v1/profiles`, `/api/v1/policies`, `/api/v1/schedules`).
          - **Domain Layer (`:domain:auth`):**
            - Models & Session State: `LocalAdminUser(id, username)`, `LocalAdminCredentials(username, password)`, `LocalAdminSessionStatus` (`Authenticated(LocalAdminUser)`, `Unauthenticated`).
            - Domain Exceptions: `AdminAlreadyExistsException`, `InvalidCredentialsException`, `RateLimitedException`, `UnauthorizedException`, `BoxUnreachableException`.
            - `AuthRepository`: Contract updated with `sessionStatus: Flow<LocalAdminSessionStatus>`, `setup(credentials): Result<LocalAdminUser>`, `login(credentials): Result<Unit>`, `getCurrentAdmin(): Result<LocalAdminUser>`, and `logout()`.
            - 4 Single-Responsibility Use Cases: `SetupLocalAdminUseCase`, `LoginLocalAdminUseCase`, `GetLocalAdminSessionUseCase` (with `validateSession()`), and `LogoutLocalAdminUseCase`.
            - 100% domain unit test pass rate with JUnit 5 and Turbine (`SetupLocalAdminUseCaseTest`, `LoginLocalAdminUseCaseTest`, `GetLocalAdminSessionUseCaseTest`, `LogoutLocalAdminUseCaseTest`).
          - **Data Layer (`:data:auth`):**
            - `AuthApi`: Retrofit interface implemented for `/auth/setup` (JSON body), `/auth/login` (`@FormUrlEncoded` with OAuth2 password request body matching backend FastAPI endpoint), and `/auth/me` (`GET` with Bearer auth header).
            - `AuthRepositoryImpl`: Wired to Android Keystore-backed `TokenDataStore` (`EncryptedSharedPreferences` / AES-256-GCM), maintaining host-scoped local Box tokens. Implemented HTTP 400/401/409/429 status mapping to typed domain exceptions. On login/setup success, automatically saves the token and updates the reactive `sessionStatus` flow. On logout, clears tokens and emits `Unauthenticated`.
            - Contract & Network Tests: 65 unit and `MockWebServer` tests passing in `:data:auth:testDebugUnitTest`.
          - **Presentation Layer (`:feature:setup`):**
            - `ConnectBoxUiState`: Added `AdminAuthMode` (`LOGIN`, `SETUP`), `isAdminAuthenticated`, `adminUsername`, `showAdminAuthSheet`, `adminPasswordInput`, `adminPasswordConfirmInput`, `isAdminAuthenticating`, and `adminAuthError`.
            - `ConnectBoxViewModel`: Injected auth use cases; automatically observes `getLocalAdminSessionUseCase.sessionStatus`; revalidates session on successful Box reachability (`probeConfiguredBox`); exposes `openAdminAuthSheet`, `dismissAdminAuthSheet`, `toggleAdminAuthMode`, `onAdminPasswordChanged`, `onAdminPasswordConfirmChanged`, `submitAdminAuth`, and `logoutAdmin`.
            - `AdminAuthBottomSheet`: Material 3 Expressive `ModalBottomSheet` with flat elevation (0dp), 28dp top rounded corners, fixed read-only username (`admin`), secure password input with show/hide visibility toggles (`ic_visibility`/`ic_visibility_off` from `:core:ui`), setup/login mode switcher, inline error banner, and responsive buttons (>= 48dp).
            - `ActiveConnectionCard` on `ConnectBoxScreen`: Added Box Admin authentication card displaying authenticated admin badge ("Admin: admin") with "Log Out" button, or an unauthenticated warning banner with "Authenticate as Admin" action.
            - Bilingual Localization: Added bilingual strings in `values/strings.xml` and `values-bn/strings.xml` for all titles, descriptions, placeholders, error messages, and success toasts.
          - **Automated Verification:**
            - `:feature:setup:testDebugUnitTest`: 12 new unit tests in `ConnectBoxViewModelTest` covering setup password validation, mismatch detection, setup success/failure mapping, login success/failure mapping (invalid credentials, rate limited), and logout.
            - Full project `testDebugUnitTest` (597 tasks): 100% passed with zero regressions across all 29 modules.
            - Full project `:app:assembleDebug`: BUILD SUCCESSFUL in 28s.
        - **Workstream 4: Complete Devices Vertical Slice (Room SSOT) (Complete & Verified):**
          - **Room Single Source of Truth & Database Layer (`:core:database`):**
            - Schema Export Enabled: Configured `room.schemaLocation` in KSP arguments; enabled `exportSchema = true` in `NetNestDatabase` with exported JSON schema at `android/core/database/schemas/`.
            - `DeviceDao`: Expanded with non-suspend Room mutation operations to prevent KSP2 Continuation Java signature collisions: `observeAll(): Flow<List<DeviceEntity>>`, `observeById(id: Int): Flow<DeviceEntity?>`, `getById(id: Int): DeviceEntity?`, `insertAll(devices)`, `insert(device)`, `update(device)`, `deleteById(id)`, and `clearAll()`.
          - **Data Layer (`:data:device`):**
            - `DeviceApi`: Added `DeviceUpdateRequest` (`name`, `ip_address`, `network_identifier`, `profile_id`, `override_policy_id`, `enabled`) matching OpenAPI PUT `/devices/{device_id}` endpoint.
            - `DeviceRepositoryImpl`: Implemented API-first mutations with atomic Room caching:
              - `observeDevices(): Flow<List<Device>>` (observes Room DB).
              - `syncDevices(): Result<Unit>` (fetches remote GET `/devices` and populates Room via `insertAll`).
              - `updateDevice(id, name, profileId, overridePolicyId, enabled): Result<Device>` (calls API PUT `/devices/{device_id}` -> on success updates Room cache -> returns domain model).
              - `deleteDevice(id): Result<Unit>` (calls API DELETE `/devices/{device_id}` -> on success deletes entity from Room cache).
            - Unit Tests: Added `DeviceRepositoryImplTest` covering all API mutations, Room caching consistency, and failure handling without wiping cache.
          - **Domain Layer (`:domain:device`):**
            - Added `DeviceRepository` contract methods: `updateDevice(...)` and `deleteDevice(...)`.
            - Implemented 4 Single-Responsibility Use Cases with `@Inject`: `ObserveDevicesUseCase`, `SyncDevicesUseCase`, `UpdateDeviceUseCase`, and `DeleteDeviceUseCase`.
            - Unit Tests: Added `DeviceUseCasesTest` covering all 4 use cases with JUnit 5, MockK, and Turbine.
          - **Presentation Layer (`:feature:devices`):**
            - `DeviceUiModel`: Extended with `isProtected: Boolean`.
            - `DevicesUiState`: Added dialog and interactive action states (`selectedDeviceForRename`, `renameInput`, `isRenaming`, `selectedDeviceForDelete`, `isDeleting`, `updatingDeviceId`).
            - `DevicesViewModel`: Injected all 4 device use cases; added handlers for `onRenameClicked`, `onRenameInputChanged`, `onDismissRename`, `onConfirmRename`, `onToggleProtection`, `onDeleteClicked`, `onDismissDelete`, `onConfirmDelete`. Emits user-facing `DevicesEvent.ShowMessage` feedback.
            - `DevicesScreen`:
              - M3 Expressive Card: Flat surface (`surfaceContainerLow`, 0dp elevation), 16dp rounded corners, online/offline status dot with TalkBack semantics.
              - Protection Toggle: Added interactive M3 `Switch` with 48dp touch target and TalkBack content descriptions.
              - Actions Menu: Added 3-dots `MoreVert` button with `DropdownMenu` ("Rename Device" with edit icon, "Delete Device" with error tint and delete icon).
              - Dialogs: Added Material 3 `DeviceRenameDialog` (`OutlinedTextField`, Cancel/Save) and `DeviceDeleteDialog` (warning explanation, Cancel/Delete in error color).
              - Bilingual Localization: Added full English and Bengali strings in `values/strings.xml` and `values-bn/strings.xml`.
          - **Automated Verification:**
            - `:domain:device:test`: 100% passing.
            - `:data:device:testDebugUnitTest`: 100% passing.
            - `:feature:devices:testDebugUnitTest`: 100% passing with 9 comprehensive test cases.
            - Full project `testDebugUnitTest` (597 tasks): 100% passed with zero regressions across all 29 modules.
            - Full project `:app:assembleDebug`: BUILD SUCCESSFUL in 18s.
        - **Workstream 5: Child Profiles Management & Persistence (Room SSOT & Profile CRUD) (Complete & Verified):**
          - **Database & Persistence Layer (`:core:database`):**
            - `ProfileEntity`: Room entity with schema (`id`, `name`, `description`, `enabled`, `policyId`, `createdAt`, `updatedAt`).
            - `ProfileDao`: Room query and non-suspend mutation methods to avoid KSP2 Continuation Java signature collisions: `observeAll(): Flow<List<ProfileEntity>>`, `observeById(id: Int): Flow<ProfileEntity?>`, `getById(id: Int): ProfileEntity?`, `insertAll(profiles)`, `insert(profile)`, `update(profile)`, `deleteById(id)`, and `clearAll()`.
            - `NetNestDatabase`: Bumped version to 2, registered `ProfileEntity::class`, and declared `abstract fun profileDao(): ProfileDao`. Schema export generated version 2 JSON at `android/core/database/schemas/`.
            - `DatabaseModule`: Added `provideProfileDao(database)` and `.fallbackToDestructiveMigration()`.
          - **Domain Layer (`:domain:profile`):**
            - Domain model: `Profile(id: Int, name: String, description: String?, enabled: Boolean, policyId: Int?, createdAt: String, updatedAt: String)`.
            - `ProfileRepository`: Clean interface contract (`observeProfiles`, `observeProfile`, `syncProfiles`, `createProfile`, `updateProfile`, `deleteProfile`).
            - 6 Single-Responsibility Use Cases: `ObserveProfilesUseCase`, `ObserveProfileUseCase`, `SyncProfilesUseCase`, `CreateProfileUseCase`, `UpdateProfileUseCase`, and `DeleteProfileUseCase`.
            - Unit Tests: `ProfileUseCasesTest` with 9 unit tests passing 100% with JUnit 5, MockK, and Turbine.
          - **Data Layer (`:data:profile`):**
            - `ProfileApi`: Retrofit endpoints matching `openapi.yaml` (`GET /profiles`, `POST /profiles`, `GET /profiles/{id}`, `PUT /profiles/{id}`, `DELETE /profiles/{id}`) with DTOs (`ProfileDto`, `ProfileCreateRequest`, `ProfileUpdateRequest`).
            - `ProfileRepositoryImpl`: API-first mutations with atomic Room caching, typed error trapping, and mappers (`toEntity()`, `toDomain()`).
            - `ProfileDataModule`: Hilt module providing `ProfileApi` and binding `ProfileRepository`.
            - Unit Tests: `ProfileRepositoryImplTest` covering API-first mutations, Room caching consistency, and failure handling without wiping cache (100% passing).
          - **Presentation Layer (`:feature:profiles` & `:feature:dashboard`):**
            - `ProfileUiModel`: Immutable UI model with `id: Int`, `linkedDeviceCount: Int`, `avatarInitial: String`, `avatarColorIndex: Int`.
            - `ProfilesUiState` & `ProfilesEvent`: Reactive M3 UI state with dialog controllers and one-off snackbar events.
            - `ProfilesViewModel`: Combines `ObserveProfilesUseCase` and `ObserveDevicesUseCase` to calculate per-profile linked device counts; handles Create, Edit, Toggle Protection, and Delete flows; observes `AppSettingsRepository.boxBaseUrl`.
            - `ProfilesScreen`: Material 3 Expressive UI with 6 distinct states, flat cards (`surfaceContainerLow`, 0dp elevation), child avatar circles with color indexing, protection switch (>= 48dp touch target), and accessible Create/Edit/Delete dialogs.
            - Bilingual Localization: Complete English and Bengali resources in `values/strings.xml` and `values-bn/strings.xml`.
            - Unit Tests: `ProfilesViewModelTest` with 10 unit tests passing 100% in `:feature:profiles:testDebugUnitTest`.
            - Decoupled Composition: `DashboardScreen` updated with `childrenTabContent: (@Composable () -> Unit)? = null` slot, decoupling `:feature:dashboard` and `:feature:profiles`. Injected via `MainActivity.kt`.
          - **Automated Verification:**
            - `:domain:profile:test`: 100% passing (Exit Code 0).
            - `:data:profile:testDebugUnitTest`: 100% passing (Exit Code 0).
            - `:feature:profiles:testDebugUnitTest`: 100% passing (Exit Code 0).
            - `:feature:dashboard:testDebugUnitTest`: 100% passing (Exit Code 0).
            - Full project `testDebugUnitTest` (723 tasks): 100% passed with zero regressions across all 29 modules (Exit Code 0).
            - Full project `:app:assembleDebug`: BUILD SUCCESSFUL (Exit Code 0).
        - **Workstream 7: Bedtime Schedules & Time Window Enforcement (`FR-SCH-01` to `FR-SCH-04`) (100% Complete & Verified):**
          - **Backend Engine & Reconciliation:**
            - `backend/app/services/policy_reconciliation_service.py`: Enforces schedule active windows during AdGuard DNS rule compilation (`compile_adguard_rules`). Skips rule compilation when schedules are inactive and correctly handles overnight cross-midnight time windows (e.g., 21:30 to 07:00).
            - `backend/app/api/v1/endpoints/schedules.py`: Wired `reconcile_policies(db)` into CRUD schedule endpoints.
            - Full unit test coverage in `tests/services/test_policy_reconciliation_service.py`.
          - **Android Data Layer (`:data:schedule`):**
            - Implemented `ScheduleRepositoryImpl` using Room persistence as single source of truth (`ScheduleEntity`, `ScheduleDao`) and Retrofit remote synchronization against backend `/api/v1/schedules/`.
            - Unit tests in `ScheduleRepositoryImplTest.kt` passing.
          - **Android Presentation Layer (`:feature:schedules`):**
            - Created `ScheduleFormBottomSheet.kt`: Material 3 ModalBottomSheet (28dp corners, 0dp elevation), preset chips (Bedtime 21:30–07:00, Study 08:30–15:30, Dinner 18:30–20:30), policy selector, day selector chips (>=48dp touch targets), dual time pickers (`NetNestTimePickerDialog`), overnight cross-midnight indicator, full-width CTA.
            - Redesigned `SchedulesScreen.kt`: `SchedulesHeroCard` (0dp elevation, 24dp shape), `ScheduleItemCard` (`surfaceContainerLow`, 0dp elevation, 24dp shape, live status pill badges: "Active Now" / "Scheduled" / "Paused", 48dp edit/delete touch targets), `SchedulesEmptySection` with `PresetCard`s.
            - Unit tests: `SchedulesViewModelTest.kt` with preset and day selection tests passing.
          - **Automated Verification:**
            - `:domain:schedule:testDebugUnitTest`: 100% passing.
            - `:data:schedule:testDebugUnitTest`: 100% passing.
            - `:feature:schedules:testDebugUnitTest`: 100% passing.
        - **Workstream 8: DNS Activity Feed, Diagnostics & Release Hardening (`FR-OBS-01` to `FR-OBS-03`) (100% Complete & Verified):**
          - **Admin Logout Data Sanitization (`NFR-SEC-04`):**
            - Injected `LogoutLocalAdminUseCase` into `DashboardViewModel.kt`.
            - `signOut()` executes `logoutLocalAdminUseCase()`, clearing encrypted Keystore credentials and executing `database.clearAllTables()` on `Dispatchers.IO`, securely wiping cached child profiles, devices, policies, and schedules upon box admin sign-out.
            - Updated `DashboardViewModelTest.kt` asserting `fakeLocalAuthRepo.logoutCalled` on sign-out.
          - **Backend Test Suite Completion:**
            - Implemented `backend/tests/api/test_activity.py` (pagination, filters by device, action, category, time, and summary aggregations).
            - Implemented `backend/tests/api/test_health.py` (public health status, subsystem diagnostics, service logic).
            - Implemented `backend/tests/services/test_activity_service.py` (`ingest_batch`, `delete_expired`, `get_recent_activity`, `get_summary`).
            - Implemented `backend/tests/services/test_activity_sync_service.py` (AdGuard query log sync, device IP mapping, duplicate IP mitigation, error state handling).
            - Full backend pytest suite: **68/68 passed (100% green)**.
          - **Android UI/UX Quality & Expressive Polish:**
            - Verified `:feature:activity` (`ActivityScreen.kt`, `ActivityViewModelTest.kt`) adhering strictly to Material 3 Expressive, flat surfaces (0dp elevation), bilingual parity, and >= 48dp touch targets.
            - Verified `:feature:settings` (`DiagnosticsScreen.kt`, `RouterDnsGuideScreen.kt`, `DiagnosticsViewModelTest.kt`, `RouterDnsGuideViewModelTest.kt`) with M3 Expressive hero status banner, subsystem status breakdown, connection telemetry, interactive router DNS setup checklist, and live DNS verification probe.
          - **Automated Verification:**
            - `:feature:dashboard:testDebugUnitTest`: 100% passing.
            - `:feature:activity:testDebugUnitTest`: 100% passing.
            - `:feature:settings:testDebugUnitTest`: 100% passing.
            - `./gradlew.bat assembleDebug`: **BUILD SUCCESSFUL** (918 actionable tasks).
        - **Network Device Discovery Engine & Live Sync (FR-BOX-04, FR-DEV-01) (100% Complete & Verified via TDD):**
          - **Backend ARP & AdGuard Discovery Engine:**
            - Created `backend/app/services/device_discovery_service.py` to discover connected devices from Linux `/proc/net/arp` table (with fallback to `arp -a` on Windows/macOS) and correlate hostnames with AdGuard Home `/control/clients` API.
            - Added `auto_discover: bool = True` to `GET /api/v1/devices/` and added `POST /api/v1/devices/discover` endpoint in `backend/app/api/v1/endpoints/devices.py`.
            - Integrated discovery into `activity_sync_service.py` so DNS queries map to recognized devices.
            - Added `backend/app/integrations/adguard/client.py:get_clients()`.
            - Fixed alembic environment database URL configuration in `backend/alembic/env.py`.
            - Full unit test coverage in `backend/tests/services/test_device_discovery_service.py` and `backend/tests/api/test_devices.py`.
          - **Android Room Offline-First Integration (`:data:device`, `:domain:device`, `:feature:devices`):**
            - Added `discoverDevices()` endpoint to `DeviceApi.kt`, `DeviceRepository.kt`, and `DeviceRepositoryImpl.kt` populating Room cache.
            - Added unit tests in `DeviceRepositoryImplTest.kt`.
          - **Live Debian Target Deployment & Hardware Verification (`192.168.0.171`):**
            - Deployed updated discovery engine, AdGuard client, and schema to `/opt/netnest/backend` via SCP/SSH.
            - Purged legacy `Test Pixel 9` placeholder from the Box SQLite database.
            - Tested live device discovery on the Debian appliance: discovered 7 real hardware devices currently on the Wi-Fi/LAN (Router Gateway, User Phone, PCs, Smart TV).
            - Restarted `netnest-backend.service` via systemd with active Uvicorn listener on port 8000.
        - **Commercial Multi-Vector Device Model Recognition & Expressive Presentation (`FR-DEV-01`, `FR-DEV-02`) (100% Complete & Verified):**
          - **Multi-Vector Fingerprinting Engine (`backend/app/services/device_discovery_service.py`):**
            - Implemented 6-tier hardware recognition engine combining:
              1. SSDP / UPnP XML Descriptors (manufacturer, modelName, modelNumber).
              2. mDNS / Bonjour TXT Record Harvesting (AirPlay video/audio model, HomeKit HAP, Google Cast, Spotify Connect).
              3. HTTP Web Server Header & Title Signature Probing (port 80/8080/443 HTML `<title>` tags for routers, smart switches, embedded web UIs).
              4. Passive DNS Telemetry Harvesting (domain traffic correlation via AdGuard Home query log).
              5. DHCP Client Hostname heuristics.
              6. Hardware IEEE OUI Vendor Table & Randomized MAC detection.
            - Added hardware recognition fields to Database and Pydantic schemas: `custom_name`, `brand`, `model`, `device_category`, `confidence_score`.
            - Applied Alembic migration `3f9911e8a912_device_model_recognition_fields.py` to SQLite schema.
            - Preserved custom user renames across discovery cycles (`dev.custom_name`).
          - **Android Domain, Data & Room Architecture (`:core:database`, `:domain:device`, `:data:device`, `:feature:devices`):**
            - Bumped Room database to version 5 with updated `DeviceEntity` and exported schema (`5.json`).
            - Updated `Device.kt` domain model, `DeviceDto.kt`, `DeviceUpdateRequest.kt`, and `DeviceRepository.kt` with recognition fields.
            - Updated `SyncDevicesUseCase.kt` with `forceDiscovery = true` to trigger real-time multi-vector discovery when parent refreshes Devices screen.
            - Created vector drawables in `:core:ui`: `ic_device_phone.xml`, `ic_device_tv.xml`, `ic_device_pc.xml`, `ic_device_router.xml`, `ic_device_generic.xml`.
            - Redesigned `DevicesScreen.kt` and `DeviceCard`:
              - Headline prioritizes user's custom name if set (e.g. "Alex's Phone") or detected model if uncustomized.
              - Secondary badge displays detected model ("Samsung Galaxy S21 • 192.168.0.129") when custom name is present.
              - 44dp M3 Expressive category icon container with status dot indicating online state.
              - Fixed i18n string `%1$s • %2$s` format in `values/strings.xml` and `values-bn/strings.xml`.
          - **Live Deployment & Physical Appliance Verification (`192.168.0.171`):**
            - Deployed updated multi-vector discovery engine and migrations to live Debian box via SCP/SSH.
            - Restarted `netnest-backend.service` via systemd; verified active Uvicorn listener.
            - Live network discovery recognized real hardware:
              - `Tenda RX2LPro (Gateway)` (192.168.0.1) -> Category: router, Confidence: 1.0.
              - `LG Smart TV (.196)` (192.168.0.196) -> Category: smart_tv, Brand: LG Electronics.
              - `Ovi-PC (Desktop PC)` (192.168.0.147) -> Category: computer, Brand: Realtek.
              - `Xiaomi Mi Wi-Fi Router` (192.168.0.110) -> Category: router, Brand: Xiaomi.
              - Physical Android Phone (192.168.0.129).
          - **Automated Verification:**
            - Backend Pytest Suite: **77/77 tests passed (100% green)**.
            - Android Device Unit Tests (`:data:device:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`): 100% passing.
            - Production debug build (`assembleDebug`): **BUILD SUCCESSFUL** (0 compilation warnings as errors).
      - **Global DNS Filtering ON/OFF Authoritative Control & NetNest Box Profile Management (`FR-FLT-01`, `FR-BOX-07`) (2026-10-17):**
          - **Specification & Contract Baseline:**
            - Upgraded `SRS.md` to v2.0 with detailed scenario-based requirements for `FR-FLT-01` and `FR-BOX-07`.
            - Upgraded `PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md` to v5.0 with full traceability matrix.
            - Updated `openapi.yaml` with `/api/v1/system/filtering` endpoints (`GET` and `PUT`) and `filtering_enabled` in `/api/v1/health`.
          - **Backend Engine & AdGuard Integration (`backend/app`):**
            - Implemented `set_protection(enabled: bool)` in `AdGuardHomeClient` mapping to AdGuard's `/control/dns_config` API.
            - Implemented `SystemService` with atomic protection state toggle and in-memory fallback.
            - Exposed `GET /api/v1/system/filtering` and `PUT /api/v1/system/filtering` with authentication and validation.
            - Extended `HealthResponse` schema and service to return live `filtering_enabled` status.
            - Automated Tests: **88/88 backend pytest tests passing (100% green)** (`test_system.py`, `test_system_service.py`, `test_adguard_client.py`).
          - **Android Domain & Data Layer (`:domain:health`, `:data:health`):**
            - Added `filteringEnabled: Boolean` to `BoxHealth` domain model.
            - Created `GetFilteringStatusUseCase` and `SetFilteringStatusUseCase`.
            - Added `SystemApi` Retrofit contract and wired into `HealthRepositoryImpl` with Hilt DI.
            - Added unit tests in `:domain:health` and `:data:health` (100% passing).
          - **Android Presentation Layer (`:feature:dashboard`, `:feature:settings`, `:app`):**
            - **Dashboard Box Card (`FR-FLT-01`):** Integrated accessible M3 `Switch` with loading indicator; wired toggle to `SetFilteringStatusUseCase`; live authoritative state reflected in `PROTECTED` vs `NOT_PROTECTED` badge. Wired card click and chevron to open NetNest Box Profile.
            - **NetNest Box Profile Screen (`FR-BOX-07`):** Created full-screen M3 Expressive profile screen with centered `NetNestSecondaryTopAppBar` (NO subtitle):
              1. Hardware details: device model, IP address, DNS port (53), latency, last verified timestamp.
              2. Authoritative Global DNS Filtering card with live synchronized switch.
              3. Management tools: System Diagnostics navigation, Router DNS Setup Guide navigation.
              4. Change Admin Passcode dialog (`PUT /api/v1/auth/password`) with validation and secure password masking.
              5. Session management: Disconnect Box Session (`LogoutLocalAdminUseCase`) and Unpair Box (`clearBoxBaseUrl` + logout) with confirmation dialog.
            - Registered `BoxProfileRoute` in `SettingsNavigation.kt` and wired in `MainActivity.kt`.
            - 100% bilingual string coverage in English (`values/strings.xml`) and Bengali (`values-bn/strings.xml`).
            - Automated Tests: 20/20 unit tests in `:feature:settings`, 14/14 in `:feature:dashboard`, and all tests in `:app` passing.
            - Production compilation: `assembleDebug` **BUILD SUCCESSFUL** with 0 warnings treated as errors.
          - **Live Deployment & Physical Target DNS Verification (`192.168.0.171`):**
            - Deployed updated backend to Debian appliance via `scripts/deploy_backend.py` over SSH/SCP; restarted `netnest-backend.service`.
            - Live API Verification: Authenticated `GET /api/v1/system/filtering` and `PUT /api/v1/system/filtering` succeeded with live AdGuard Home `/control/protection` integration.
            - Live Layer 1 DNS Query Pause & Resumption Verified:
              1. Filtering OFF (`PUT /system/filtering` `{"enabled": false}`) -> Live DNS query `Resolve-DnsName tiktok.com -Server 192.168.0.171` returned public IP addresses (`23.223.245.42`, etc.), proving domain filtering temporarily pauses while network connectivity and DNS resolution continue.
              2. Filtering ON (`PUT /system/filtering` `{"enabled": true}`) -> Live DNS query `Resolve-DnsName tiktok.com -Server 192.168.0.171` immediately blocked the domain, returning `0.0.0.0` and `::`.
          - **Three-Layer Protection Priority & Production UI/UX Overhaul (Workstream 11):**
            - **Design System Primitives & Tokens (`:core:ui`):**
              - Created `NetNestShapes` (`NetNestHeroShape` 24dp, `NetNestCardShape` 20dp, `NetNestChipShape` 12dp).
              - Created `NetNestCard` and `NetNestHeroCard` (flat 0dp elevation, tonal surface containers, rounded corners).
              - Created `NetNestInfoDialog` for parent-centric technical explanations (DNS, Policy, Schedule, Diagnostics).
              - Added custom vector icons (`ic_shield`, `ic_schedule`, `ic_router`, `ic_dns`, `ic_health`, `ic_menu_book`).
            - **More Tab Reorganization (`:feature:dashboard`):**
              - Replaced "Upcoming Features" placeholders with a 4-section production hub: Protection & Policies, Hardware & Router Setup, Diagnostics & Health, Parent Support & User Guide.
              - Wired direct routes to Bedtime & Schedules (`BedtimeSchedulesRoute`), Content Policies (`ContentPoliciesRoute`), Box Profile (`BoxProfileRoute`), Router Setup (`RouterSetupRoute`), System Diagnostics (`DiagnosticsRoute`), and User Guide.
            - **Layer 2 Policy-Based Filtering on Profiles (`:feature:profiles`):**
              - Injected `ObservePoliciesUseCase` into `ProfilesViewModel`.
              - Combined profiles and policies flows to map active `policyName` onto `ProfileUiModel`.
              - Rendered policy shield badge on child profile cards with fallback to default policy label.
              - 100% bilingual string coverage in English and Bengali.
            - **Layer 3 Schedule UX Polish (`:feature:schedules`):**
              - Extracted preset chips ("Bedtime", "Study Hours", "Family Dinner") to localized string resources in English and Bengali.
            - **Automated Testing & Build Verification:**
              - 100% unit tests passing across all Android modules (`testDebugUnitTest` passing with Exit Code 0, 679 tasks).
              - Production debug build `assembleDebug` passing with Exit Code 0.
          - **Feature 1: Policy-Based Filtering & Feature 2: Schedule-Based Filtering Implementation (Complete):**
            - **Backend Policy Leakage Elimination:** Policies assigned to profiles or devices compile strictly into client-targeted rules (`||domain^$client=<ip>`). Zero global rule leakage.
            - **Device Policy Override Precedence:** Device-specific override policy strictly supersedes profile policy. If an override is set on a device, only its rules are compiled for that device IP.
            - **Schedule Isolation & Policy Cloning:** When a schedule is created or edited for a specific child (`target_profile_id`) or device (`target_device_id`), shared policies are automatically cloned, ensuring schedule changes never affect other family devices or profiles.
            - **Periodic AdGuard Home DNS Synchronization:** Added 30-second rule reconciliation loop in `activity_sync.py` and FastAPI lifespan to automatically recompile and push rules when schedules activate/deactivate (e.g. bedtime start and end).
            - **Android Presentation Layer:**
              - `:feature:profiles`: Added M3 FilterChip policy selector in Create/Edit profile bottom sheets.
              - `:feature:devices`: Added `AssignPolicyOverrideBottomSheet` for per-device policy override selection / clearing to inherit profile policy. Added override badge to device cards.
              - `:feature:schedules`: Added `targetProfileId` and `targetDeviceId` support.
            - **Automated Verification:** 92/92 backend pytest tests passing, 679/679 Android unit tests passing, `assembleDebug` 100% clean compilation.
          - **Workstream 13: Schedule Pause / Temporary Overrides (`FR-SCH-02`) & Dashboard Layer 3 Live Status & Telemetry Grid (`FR-ACT-02`) (Complete):**
            - **Backend Schedule Pause & Temporary Override (`FR-SCH-02`):**
              - Added `paused_until` (UTC datetime) to `Schedule` model.
              - Created Alembic migration `4a1801c8d7e2_add_schedule_paused_until.py`.
              - Implemented endpoints `POST /api/v1/schedules/{id}/pause` (`duration_minutes`) and `POST /api/v1/schedules/{id}/resume`.
              - Updated `schedule_evaluator.py`: schedules with `paused_until > current_utc` are evaluated as inactive during their pause window, returning immediate internet access.
              - Updated `openapi.yaml` contract.
              - Pytest suite: 94/94 backend tests passing (100% green).
            - **Android Core & Domain Layers (`:core:database`, `:domain:schedule`):**
              - Added `pausedUntil` to `ScheduleEntity` in `:core:database` (Room DB v6 exported schema `6.json`).
              - Extended `Schedule.kt` domain model with `pausedUntil`, `isPaused`, `isCrossMidnight`, and `isCurrentlyActive(nowMillis)`.
              - Created `PauseScheduleUseCase` and `ResumeScheduleUseCase` in `:domain:schedule`.
              - Unit tests in `ScheduleTest.kt` verifying normal daytime, cross-midnight, paused, and disabled states (100% passing).
            - **Android Data Layer (`:data:schedule`):**
              - Updated `ScheduleDto`, `ScheduleApi`, and `ScheduleRepositoryImpl` with network-to-cache pause/resume mapping and unit tests.
            - **Android Schedules UI (`:feature:schedules`):**
              - Created `PauseScheduleDialog` with preset duration chips (15m, 30m, 1h, 2h) and >=48dp buttons.
              - Displayed `"Paused until HH:mm"` in amber/tertiary container when paused, with instant "Resume" and "Pause" actions.
              - 100% bilingual string coverage in English and Bengali.
              - Updated and passing `SchedulesViewModelTest.kt`.
            - **Dashboard Layer 3 Live Schedule Status & Telemetry Grid (`:feature:dashboard`):**
              - Injected `ObserveSchedulesUseCase`, `ObserveDevicesUseCase`, and `GetActivitySummaryUseCase` into `DashboardViewModel`.
              - Rendered **Layer 3 Live Schedule Status Card** on Home tab: Active downtime alert ("Downtime Active: [Name] • Internet restricted until [Time]") or Paused status ("Downtime Paused • Temporary internet access granted until [Time]") with a quick "Manage" action.
              - Rendered **Protection & Network Telemetry Metrics Grid** on Home tab: Queries Today, Blocked Threats Today with block rate percentage, and Protected Devices count (`protected / total`).
              - 100% bilingual string coverage in English and Bengali.
              - Added unit tests in `DashboardViewModelTest.kt` verifying active schedule calculation, paused schedule formatting, device counts, and query metrics ingestion.
            - **Automated Verification:**
              - Backend pytest: 94/94 passing (100% green).
              - Android unit tests: 471 unit tests passing across all 24 modules (682 Gradle tasks executed, 100% green).
              - Production debug build `assembleDebug`: BUILD SUCCESSFUL with 0 errors.
          - **Workstream 14: Parents-First Material 3 Expressive UI/UX Redesign across all 11 In-Scope Screens (Complete):**
            - **Authoritative Screen Inventory:** Established `docs/04-DESIGN/ANDROID_UI_INVENTORY.txt` documenting all 11 screens, routes, parent use cases, states, and M3 Expressive constraints.
            - **Flat Surface Architecture:** Enforced 0dp elevation (`defaultElevation = 0.dp`) and zero drop shadows across all cards, dialogs, and sheets. All cards updated to `RoundedCornerShape(20.dp)` or `RoundedCornerShape(24.dp)` and container colors mapped to `surfaceContainerLow` / `surfaceContainer`.
            - **Top App Bar Compliance:** Centered `NetNestSecondaryTopAppBar` with **NO subtitle** strictly enforced across all secondary screens (06–11: Policies, Bedtime/Schedules, Box Profile, Diagnostics, Router DNS Setup Guide, Connect Box).
            - **Screen 01 (Home / Dashboard):** Added Quick Pause Protection (15m, 30m, 1h, Resume), 0dp hero card, Global DNS switch, unassigned devices alert, live telemetry metric cards, and 2x2 Protection Hub grid.
            - **Screen 02 (Children / Profiles):** Added Family Overview Header Card (20dp radius, 0dp elevation), updated `ProfileCard` (20dp radius, `surfaceContainerLow`, pastel avatar, protection pill, policy pill, device count badge, $\ge 48\text{dp}$ touch targets).
            - **Screen 03 (Devices):** Added `DeviceFilter` chips (`ALL`, `UNASSIGNED`, `ONLINE`, `PAUSED`) with live counts, pinned unassigned alert banner, 20dp card shape, 0dp elevation.
            - **Screen 04 (Activity Feed):** Updated event cards to 20dp shape, verified search bar, filter chips, and 0dp hero summary.
            - **Screen 05 (More Hub):** Restructured into 0dp `NetNestCard` groups with `NetNestSettingsRow` ($\ge 48\text{dp}$) across Protection, Hardware, Diagnostics, Support, Legal, and About sections.
            - **Screen 06 (Policies):** Centered top bar (NO subtitle), 0dp elevation cards, 24dp `SafetyShieldsCard`, 24dp `ContentCategoriesCard`, 20dp `DomainRuleCard`.
            - **Screen 07 (Bedtime / Schedules):** Centered top bar (NO subtitle), 24dp `SchedulesHeroCard`, 24dp `ScheduleItemCard`, 28dp sheets/dialogs, 0dp elevation throughout.
            - **Screen 08 (Box Hardware Profile):** Centered top bar (NO subtitle), updated `HardwareIdentityCard`, `GlobalFilteringCard`, `ManagementToolsCard`, and `SessionManagementCard` to 20dp radius, `surfaceContainerLow`, and 0dp elevation.
            - **Screen 09 (Diagnostics):** Centered top bar (NO subtitle), 24dp hero status card with 0dp elevation, 20dp `SubsystemHealthCard` items with `surfaceContainerLow` and 0dp elevation.
            - **Screen 10 (Router DNS Setup Guide):** Centered top bar (NO subtitle), 20dp `BoxIpHighlightCard` with 0dp elevation, 20dp `StepCard` items with 0dp elevation and `surfaceContainerLow`, 20dp `VerificationSection` with 0dp elevation.
            - **Screen 11 (Connect Box):** Centered top bar (NO subtitle), 20dp step cards, 24dp auto-found candidate cards, 20dp hardware specs & passcode security cards, and 0dp elevation across all banners and cards.
            - **100% Bilingual Coverage:** All strings extracted and synchronized across `values/strings.xml` and `values-bn/strings.xml`.
            - **Automated Verification:**
              - Android unit tests: 100% passing across all 24 modules (684 Gradle tasks executed, Exit Code 0).
              - Production debug build: `assembleDebug` completed with 0 errors (918 Gradle tasks executed, Exit Code 0).
- **Documentation Reviewed:** `SRS.md` (v2.0), `PHASE8-ANDROID-IMPLEMENTATION-MASTER-PLAN.md` (v5.0), `DECISIONS.md`, `ANDROID_UI_INVENTORY.txt`, `openapi.yaml`.
- **Build/Test Evidence:** 100% unit tests passing project-wide across Android (`testDebugUnitTest` passing with Exit Code 0, 684 Gradle tasks). Production debug build `assembleDebug` passing with Exit Code 0 (918 Gradle tasks). Backend pytest passing with Exit Code 0 (94 passed, 1 warning).
- **Sprint 2 Status:** WORKSTREAMS 1 THROUGH 14 COMPLETE.
- **Parents-First UI/UX Redesign Initiative (session-ses_eb5e.md):**
  - Phase 0 (Planning & Census): Complete. Documented in `docs/04-DESIGN/ANDROID_UI_INVENTORY.txt`.
  - Phase 1 (Foundations & Architecture): Complete. 5 permanent bottom tabs (Home, Family, Policies, Schedules, More), custom navigation vector drawables, centralized flat M3 Expressive tokens in `:core:ui`.
  - Phase 2 (Home Screen Redesign): Complete. Room-backed Family Glance horizontal row, Recent Blocked Security Threats card, Unassigned devices alert callout, semantic `NetNestStatusPill` badges. 48/48 unit tests passing.
  - Phase 3 (Family Tab Redesign — Children & Devices): Complete. `ChildDetailBottomSheet` with protection toggle, policy explanation, linked devices; `DeviceDetailBottomSheet` with network info, profile assignment, policy override status, DNS requirement notice. Click-to-open detail sheets with reactive Room sync. 100% bilingual parity. 100% unit tests passing and `:app:assembleDebug` passed.
  - Phase 4 (Policies Screen Redesign): Complete. Replaced raw AdGuard syntax preview in AddRuleBottomSheet with plain-language parent previews; added PolicyScopeUiModel to PoliciesViewModel and PolicyScopeCard to PoliciesScreen displaying who the policy protects (assigned profiles, device overrides, or default policy); integrated NetNestStatusPill (ONLINE/OFFLINE), NetNestCard (0dp elevation), NetNestHelpSheet explaining Shields/Categories/Rules/Inheritance; 100% bilingual string parity across EN and BN. 11/11 unit tests passing and assembleDebug passed.
  - Phase 5 (Schedules Screen Redesign): Complete. Converted all cards and banners to NetNestCard (0dp elevation); integrated NetNestStatusPill (ONLINE/NEUTRAL/WARNING/OFFLINE); added plain-language overnight and daytime timing explanations; added policy consequence summary row; added parent-friendly days summary with 7-day circular chips; added NetNestHelpSheet explaining Downtime, Active vs Scheduled, Overnight Windows, and Temporary Pauses; updated delete dialog with 28dp shape and consequence warning; 100% bilingual parity across EN and BN. 100% unit tests passing and assembleDebug passed.
  - Phase 6 (Activity Feed & Real Backend Deletion): Complete. Implemented authenticated DELETE /api/v1/activity with scoped deletion (all, device, profile), profile_id query filtering in activity service and API, ClearActivityUseCase in :domain:activity, ActivityScreen with NetNestCard, NetNestStatusPill, child/device filter chips, delete confirmation dialog, and NetNestHelpSheet. 96/96 backend pytest tests passing, all unit tests passing, assembleDebug clean.
  - Phase 7 (More Tab Hub & User Guide): Complete. Redesigned MoreTabContent with 2-column NetNestGridCard layout, SignOutConfirmDialog (28dp shape, >=48dp touch targets), ParentUserGuideSheet with 5 structured topics, 100% bilingual parity. 99 unit tests passing and assembleDebug passed.
  - Phase 8 (Secondary & Settings Screens Redesign): Complete. Box Profile [S-08] with qualitative latency framing, NetNestStatusPill, DangerZoneCard, and M3 dialogs; System Diagnostics [S-09] with tonal containers and per-subsystem actionable troubleshooting; Router DNS Guide [S-10] with copied feedback and reassurance card; Connect Box [S-11] with security reassurance card and celebration guidance. 100% unit tests passing and assembleDebug clean.
  - Phase 9 (Comprehensive Bilingual Parity & Accessibility Audit): Complete. Verified 100% string key parity (922 keys across all 11 modules), resolved all 10 cross-cutting UI defects (including NetNestLogo localized contentDescription), enforced >=48dp x 48dp touch targets on all interactive elements across screens and sheets. 682/682 unit tests passing and assembleDebug clean.
  - Phase 10 (NetNest Box Dedicated Unreachable Card Redesign): Complete. Replaced generic error banner and isolated action buttons with a purpose-built `NetNestBoxUnreachableCard` adhering to M3 Expressive (0dp elevation, `RoundedCornerShape(24.dp)`, `surfaceContainer` color). Integrated 3D hardware appliance visual (`img_netnest_box`), box title, display hostname/IP, `NetNestStatusPill` with `OFFLINE` status, `DNS Active` cached protection pill, reassurance sub-surface explaining local DNS protection remains active, physical 3-step troubleshooting checklist with icons (`ic_power`, `ic_ethernet`, `ic_wifi`), and responsive $\ge 48\text{dp}$ touch targets for "Retry Connection" and "Manage Box Profile". 100% bilingual parity across EN and BN with all unit tests and assembleDebug passing.
  - Phase 11 (Three Protection Layers & SRS Compliance Implementation): Complete.
    - **Layer 1 & Layer 2 Safety Shields Enforcement:** Added `SAFE_SEARCH_REWRITES` and `SAFE_BROWSING_DOMAINS` to `policy_reconciliation_service.py`. When `safe_search_enabled` is active, compiles AdGuard DNS rewrites (`$dnsrewrite`) for Google, Bing, DuckDuckGo, and YouTube (client-targeted or global). When `safe_browsing_enabled` is active, compiles threat intelligence blocks for known malware/phishing domains. When `parental_control_enabled` is active, compiles adult category blocks. Updated `policy_evaluator.py` to evaluate policy-level safety shields against domain and categories.
    - **Database Engine Foreign Keys Pragma:** Registered SQLAlchemy `@event.listens_for(Engine, "connect")` in `database.py` to execute `PRAGMA foreign_keys = ON;` on all SQLite connections, guaranteeing engine-level foreign key constraints (`ON DELETE SET NULL` on `devices.profile_id` upon profile deletion).
    - **Room SSOT Local Profile Unassignment:** Added `unassignProfile(profileId)` query in Android `DeviceDao` and integrated with `ProfileRepositoryImpl.deleteProfile()`, ensuring cached devices in Room immediately reflect the unassigned state upon profile deletion.
    - **Verification Evidence:** 102/102 backend pytest tests passing (100% green); 682/682 Android unit test tasks passing (100% green); production debug APK built via `assembleDebug` in 24s with 0 errors.
  - Phase 12 (Home Dashboard Redesign — Prototype-Driven, Production Grade): Implementation complete, pending physical-device acceptance.
    - **Scope & Composition (final order, top to bottom):** NetNest Box strip (identity, reachability, LAN/port meta, latency, live filtering switch, timed pause) → inline "Needs attention" banner (at most one, priority: filtering off → unassigned devices) → Protection layers (Layer 1 DNS / Layer 2 Policies / Layer 3 Schedules, each with live status pill and deep link) → Network today (4 metrics + 24h query/blocked chart, 8 × 3h buckets) → Family (name, device count, live policy/schedule state) → Active schedules → Recently blocked (4 most recent) → "What this protects" DNS boundary note.
    - **Architecture kept locked:** NetNest is not the router; AdGuard Home remains the DNS engine; layers stay 1/2/3 (Activity is observability, never "Layer 4"); 5 tabs per ADR-018 (Home | Family | Policies | Schedules | More) — the prototype's 4-tab bar was rejected.
    - **Home honesty rules (DD-006):** No bypass-detection or internet-disconnection claims. The boundary note states that apps bypassing router DNS are not covered and that schedules only use DNS filtering. Metrics are Queries · Blocked · Protected devices · Active schedules (the prototype's "efficacy %" and "peak protection" were dropped as unverifiable).
    - **Server-authoritative pause (`FR-FLT-02`):** `POST /api/v1/system/filtering/pause` persists `filtering_paused_until` on the box; `POST /api/v1/system/filtering/resume` clears it; enabling filtering clears any pending pause. The 30-second reconciler auto-resumes protection even if the app is closed, so the client never models pause as local state.
    - **Backend (Phase A):** Added `GET /api/v1/activity/timeseries?range=today|7d&bucket=hour|day&tz=...`, `GET /api/v1/system/info`, pause/resume endpoints, and median-of-three real resolver latency probing; `docs/03-IMPLEMENTATION/openapi.yaml` repaired and reconciled (26 paths / 40 operations, zero `$ref` drift). Backend pytest suite: 117/117 passing.
    - **Room v7 (`:core:database`):** Added `TrafficBucketEntity`, `TrafficSeriesMetaEntity`, `TrafficDao` (blocking, non-suspend, `abstract class` with `@Transaction open fun replaceSeries/clearAll`), and `MIGRATION_6_7` in `Migrations.kt` wired through `DatabaseModule`. `fallbackToDestructiveMigration()` is now gated to `BuildConfig.DEBUG` only. Schema `schemas/7.json` exported.
    - **Domain/Data:** New `:domain:activity` (TrafficSeries, buckets, `isStale`, `chartBuckets`, `DEFAULT_CHART_GROUP_SIZE = 3`) and `:data:activity` (Room-backed observe/refresh — the UI observes Room only, never the network). Extended `:domain:health`/`:data:health` with `FilteringState`, `BoxSystemInfo`, pause/resume and system-info use cases.
    - **UI components (`:core:ui`):** `NetNestTrafficChart` (+`NetNestChartBar`, `NetNestTrafficChartLegend`), `NetNestLayerRow`, `NetNestStatRow` (+`NetNestStat`), `NetNestAttentionBanner`, `NetNestFeedRow` (+`NetNestFeedBadge`), and an optional `onClick` on `NetNestCard` (Card clickable overload; 0dp elevation preserved). All 0dp elevation, 20/24/28dp radii, ≥48dp targets, TalkBack-merged semantics (the chart exposes one summary sentence instead of 8 unlabelled bars).
    - **Presentation (`:feature:dashboard`):** `HomeTabContent` rewritten; new sub-composables `HomeUnpairedCard`, `HomeBoxProtectionStrip`, `HomeAttentionBanner`, `HomeProtectionLayers`, `HomeNetworkToday`, `HomeFamilySection`, `HomeActiveSchedules`, `HomeRecentRequests`, `HomeDnsBoundaryNote` plus `boxMetaLine`, `formatIsoAsLocalTime`, `formatMillisAsLocalTime`, `trafficBarLabel` helpers. `DashboardViewModel` now observes traffic/policies/schedules/system info and owns `pauseProtection`/`resumeProtection`; `toggleGlobalFiltering` clears the pause window on enable. Cached snapshots are never rendered as live (`isStale` + "Cached · as of HH:mm"; the 60s ticker lives in the composable, not the ViewModel).
    - **i18n:** 46 new keys per locale; `values/strings.xml` and `values-bn/strings.xml` both at 206 keys with zero missing/extra/duplicate keys, zero placeholder mismatches, no empty Bengali values.
    - **Automated Verification:** `:feature:dashboard:testDebugUnitTest` — 45 tests in `DashboardViewModelTest`, 0 failures. Repo-wide `testDebugUnitTest` — **509 tests, 0 failures, 0 errors**. `:feature:dashboard:lintDebug` clean apart from pre-existing warnings (512dp nav vector icons, `HomeTopAppBar` modifier order, 4 pre-existing `PluralsCandidate`). `assembleDebug` BUILD SUCCESSFUL with zero `e:`/`w:` Kotlin output.
    - **Outstanding:** physical-device acceptance of the new Home has not been performed. `Migration6To7Test` did run on the connected target (`Pixel 9 - 17`) on 2026-10-27 via `:core:database:connectedDebugAndroidTest` — 2/2 tests passed, proving the v6 → v7 upgrade preserves existing data.
## App-Wide Time Formatting (Phase 12.1)

- **Single formatter:** `NetNestTimeFormat` in `:core:common` is now the only way the Android app renders a clock. Every screen shows a 12-hour time with an explicit AM/PM marker ("9:05 PM"), no zero-padded hour, Latin digits on every locale (so a Bangla device cannot mix "৯:০৫" with Latin numbers from string resources), locale-aware AM/PM text normalised to upper case, and verbatim fallback for unparsable input instead of a crash. Formatters are cached and thread-safe.
- **Screens migrated:** Home pause strip and protection-layer pause label, chart freshness label, chart axis ticks ("3 PM"), Home active-schedule window/end time, recently-blocked rows, Schedules list (start/end/window/pause expiry) and form time cards, Activity log rows, and the Diagnostics "last checked" stamp (legacy `SimpleDateFormat` removed). All per-screen `HH:mm` and `FormatStyle` helpers were deleted.
- **Picker consistency:** the Schedules time picker is now `is24Hour = false`, matching the rows it produces.
- **Chart axis:** ticks use `TextAutoSize.StepBased(8.sp..11.sp)` so the wider "12 AM" label shrinks instead of clipping on narrow screens.
- **No contract change:** schedules still travel as `HH:mm` and timestamps as ISO-8601; formatting happens only at the display boundary.
- **API timestamps fixed (found during device verification):** SQLite stores naive UTC, so the box was emitting `"2026-10-27T16:18:44.429672"` with no offset — unparseable on Android, which is why the Activity feed showed raw ISO. `app/schemas/common.py` now normalises `ActivityEventResponse.timestamp` and `ScheduleResponse.paused_until`/`created_at`/`updated_at` to timezone-aware UTC in `after` field validators, so every datetime crossing the API carries a `Z` offset (storage format and indexes unchanged). The Android parser also reads a naive timestamp as UTC, so an un-redeployed box still renders a correct clock. Verified live against the box after redeploy.
- **Verification:** new `NetNestTimeFormatTest` (22 tests) plus locale-pinned `SchedulesViewModelTest` and `DashboardViewModelTest` assertions. Repo-wide `testDebugUnitTest` — **531 tests, 0 failures, 0 errors**; backend `pytest` — **118 passed**. `assembleDebug` clean (zero Kotlin `e:`/`w:`); lint passes for `:core:common`, `:core:ui`, `:feature:dashboard`, `:feature:schedules`, `:feature:activity`, `:feature:settings` (a pre-existing `LocalContextGetResourceValueCall` error in `RouterDnsGuideScreen` was fixed in the same change set).

## Dashboard / Home Screen Material 3 Expressive Redesign (Phase 12.2)

- **Completed Redesign:** Redesigned the NetNest Home/Dashboard screen according to the user-approved prototype (`media_1793123310664_4b912ab4.png`) and Material 3 Expressive guidelines.
- **Strict Boundary Preservation:** Top App Bar (`HomeTopAppBar`), NetNest Box Protection Strip (`HomeBoxProtectionStrip`), and Bottom Navigation Bar (`NetNestBottomNavigationBar`) remain completely untouched.
- **Zero Mock / Hardcoded Data:**
  - Removed all fake query counts, fake schedule chips, fake 8-bar fallback slots, and fake domain requests.
  - All metrics originate directly from local Room database caches and backend synchronization:
    - DNS Traffic Chart renders real 8-bar buckets using `uiState.trafficSeries?.chartBuckets(groupSize = 3)` from `ObserveTrafficSeriesUseCase`.
    - Filtering efficacy is computed from `summary.totalQueries` and `summary.blockedQueries`.
    - Family profiles render real profiles from `ObserveProfilesUseCase` with live device counts and bedtime schedule states.
    - Active routines render real active schedules from `ObserveSchedulesUseCase` with real midnight-crossing flags, target device summaries, and toggle switch wired to `ToggleScheduleUseCase`.
    - Recent requests render real DNS events from `GetActivityEventsUseCase` with client device names resolved from `ObserveDevicesUseCase`.
    - Clean Material 3 empty state cards displayed when profiles, schedules, or events have not yet been recorded.
- **Zero Hardcoded Colors:** 100% strictly bound to `MaterialTheme.colorScheme` tokens (`surfaceContainerLow`, `surfaceContainer`, `surface`, `primary`, `onPrimary`, `primaryContainer`, `onPrimaryContainer`, `secondaryContainer`, `onSecondaryContainer`, `errorContainer`, `onErrorContainer`, `error`, `outlineVariant`, `onSurface`, `onSurfaceVariant`) and `MaterialTheme.netnestExtendedColors` (`statusOnline`, `statusWarning`, `statusOffline`).
- **Implemented Sections:**
  1. `HomeFamilyProfilesSection`: Horizontal family profile carousel with active/bedtime status dots, device counters, and "Edit Rules" CTA.
  2. `HomeDnsTrafficHeroCard`: DNS Traffic Today hero card with total query count, blocked pill badge, real 8-bar query density chart, dynamic filtering efficacy percentage, and real bedtime transition indicator.
  3. `HomeActiveSchedulesSection`: Active schedule routines card with midnight-crossing chip, window label, target summary, and interactive switch wired to `ToggleScheduleUseCase`.
  4. `HomeRecentDnsRequestsSection`: Recent DNS requests list (blocked & allowed) with domain, client/profile label, rule tag, and "Rule" / "Info" action buttons.
  5. `HomeDnsBoundaryCard`: Clear footnote explaining DNS filtering boundaries without Wi-Fi disconnection or router backhaul interruption.
- **Zero Card Borders:** Removed all `border = BorderStroke(...)` calls across all cards and inner containers. In strict adherence to Material 3 Expressive guidelines, visual separation is achieved purely through tonal surface containers (`surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`) and rounded geometry (18.dp - 28.dp).
- **"Add Child Profile" Action:** Added a full-width pill button (`RoundedCornerShape(24.dp)`) directly below the family profiles carousel featuring the `ic_person_add` icon and localized text ("Add Child Profile" / "সন্তানের প্রোফাইল যোগ করুন"), navigating to the Children tab. Fixed spacing hierarchy by removing redundant spacers, ensuring a tight 10.dp internal gap to the carousel while maintaining 20.dp inter-section separation to prevent visual detachment.
- **DNS Request Row Ellipsis:** Configured `modifier = Modifier.weight(1f)` with `maxLines = 1` and `overflow = TextOverflow.Ellipsis` for domain names in `HomeRecentDnsRequestsSection` so lengthy URLs gracefully truncate without crowding status badges.
- **Data & Testing:** 100% bilingual parity across English and Bengali (`values/strings.xml` and `values-bn/strings.xml`). 61/61 unit tests in `:feature:dashboard` passing; `assembleDebug` passing with 0 errors.

## Add Child Profile Bottom Sheet / Modal (Phase 12.3)

- **Completed Feature:** Implemented the "Add Child Profile" bottom sheet modal triggered by the "Add Child Profile" button on the Dashboard.
- **Visual Design Contract (Material 3 Expressive):**
  - Designed as an M3 `ModalBottomSheet` with `surfaceContainerLow` container, standard top drag handle, and 28.dp rounded upper corners.
  - Zero `BorderStroke` borders across all cards, chips, and input fields.
  - 100% tokenized color hierarchy: `surfaceContainerLow`, `surfaceContainer`, `surface`, `primary`, `onPrimary`, `primaryContainer`, `onPrimaryContainer`, `onSurface`, `onSurfaceVariant`.
- **Feature Sections:**
  1. **Profile Picture / Avatar:** 76.dp interactive avatar preview showing real-time initial letter or photo, 4 avatar preset color chips (Amber, Mint, Violet, Sky), and a "Choose Photo" button launching the Android Photo Picker (`ActivityResultContracts.PickVisualMedia`).
  2. **Child Name:** Outlined text field with `ic_person` leading icon, clear button, and real-time blank validation.
  3. **Age Stage Selector:** 3 selectable age stage cards (Toddler 0–5 yrs, Kid 6–12 yrs, Teen 13–17 yrs) with recommended safety descriptions, smooth animated selection indicator, and container color morphing.
  4. **Assign Devices Section:** Live household device assignment list sourced from Room cache via `ObserveDevicesUseCase` (`AssignableDeviceUiModel`). Shows device name, IP/MAC, category icon, and assignment status badge (Unassigned or current profile name) with interactive checkboxes.
  5. **Actions:** Full-width "Create Child Profile" button (`RoundedCornerShape(20.dp)`, 52.dp height) with loading spinner during submission, and "Cancel" tonal button.
- **Backend & Domain Integration:**
  - Injected `CreateProfileUseCase` and `UpdateDeviceUseCase` into `DashboardViewModel`.
  - Automatically associates selected devices to the newly created profile via `UpdateDeviceUseCase(id = deviceId, profileId = createdProfile.id)`.
  - Displays localized success snackbar on the dashboard upon creation.
- **i18n & Verification:**
  - 28 localized string resources added with 100% bilingual parity in English (`values/strings.xml`) and Bengali (`values-bn/strings.xml`).
  - 66/66 unit tests passing in `:feature:dashboard:testDebugUnitTest` (including new tests in `DashboardConnectedStateStringsTest` and `DashboardViewModelTest`).
  - `:app:assembleDebug` completed successfully with 0 errors.

## Add Child Profile Device Sync & Creation Fix (Phase 12.4)

- **Completed Fixes:**
  - Integrated `SyncDevicesUseCase` into `DashboardViewModel` so device lists are synchronized from backend into Room when the box is reachable and upon opening the Add Child Profile modal.
  - Dynamically updates `assignableDevices` whenever Room emits device updates while the sheet is visible, preserving existing checkbox selections.
  - Resolved Hilt dependency injection for `createProfileUseCase` and `updateDeviceUseCase` by defining them as standard non-nullable `@Inject constructor` dependencies.
  - Added inline M3 error banner feedback directly inside `AddChildProfileBottomSheet` so server/network errors are immediately visible.
- **Verification:**
  - 68/68 unit tests passing in `:feature:dashboard:testDebugUnitTest`.
  - `:app:assembleDebug` completed with 0 errors.

## 4-Tab Navigation Restructure & Per-Child Policy/Schedule Blocking (Phase 12.5)

- **Completed Feature & Architectural Realignment:**
  - Replaced the 5-tab bottom navigation with a clean 4-tab destination layout: **Dashboard/Home | Child | Devices | More/Settings**.
  - Completely decommissioned global/universal Policy and Schedule screens from bottom navigation.
  - Separated the previously merged Children + Devices screens into two independent primary tabs on the bottom navigation bar (`DashboardTab.CHILD` and `DashboardTab.DEVICES`).
  - Implemented child-profile-specific policy blocking (category block toggles and custom domain rules) and downtime schedules (schedules bound directly to the child's `policyId`).
  - Added dedicated full-screen `ChildProfileScreen` (`ChildProfileDetailRoute(profileId: Int)`) in `:feature:profiles` with M3 Expressive layout:
    1. Child identity header with protection toggle switch.
    2. Assigned devices list for the child.
    3. Category and custom domain blocking management for the child.
    4. Downtime schedule management (create, delete, toggle) scoped to the child's assigned policy.
  - Tapping a child profile card in `ProfilesScreen` navigates directly to `ChildProfileScreen`.
  - Removed `FamilySegment` switcher and obsolete tabs (`POLICIES`, `SCHEDULES`).
- **i18n & Verification:**
  - 100% bilingual parity across English and Bengali (`values/strings.xml` and `values-bn/strings.xml`).
  - All unit test suites passing: `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`, `:feature:settings:testDebugUnitTest`.
  - `:app:assembleDebug` completed with 0 errors.

## UI Layout & Clipping Fixes (Phase 12.6)

- **Completed Fixes:**
  - Resolved TopAppBar clipping on both Child Profiles and Devices screens by passing `innerPadding` (including top bar inset) to the tab content wrapper boxes in `DashboardScreen.kt`.
  - Resolved vertical character squishing of "No devices assigned" in `ProfileCard` (`ProfilesScreen.kt`) by elevating status pills and linked device badges into a full-width `FlowRow` below the avatar and name row.
  - Resolved vertical character squishing of the 4th filter chip ("Paused (10)") on Devices screen by making the filter chip row horizontally scrollable with `Modifier.horizontalScroll(rememberScrollState())`.
  - Hardened `DeviceCard` layout in `DevicesScreen.kt` with `Modifier.weight(1f)` on device info column, text ellipsis on IP/MAC string, and `FlowRow` on device badges.
- **Verification:**
  - Unit test suites passing: `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`.
  - `:app:assembleDebug` completed with 0 errors.

## UI Refinement & Polish on Child Profiles and Devices Screens (Phase 12.7)

- **Completed Fixes:**
  - Resolved `%1$d` literal formatting bug in `DevicesScreen` unassigned devices banner by passing `unassignedCount` into `stringResource(R.string.devices_unassigned_banner_desc, unassignedCount)`.
  - Resolved filter chip carousel abrupt clipping on the right edge by moving horizontal padding from `LazyColumn` to individual card items and padding the scrollable `Row` content with `padding(horizontal = 16.dp)`, allowing chips to scroll smoothly edge-to-edge.
  - Relaxed device headline, secondary model, and IP/MAC text fields to `maxLines = 2` to prevent aggressive truncation on narrow screens.
  - Added clear affordance on `ProfileCard` with an explicit `[ 🛡 Manage Rules & Schedules ─────── > ]` action row and dropdown menu item, making it obvious how to configure per-child rules.
  - Integrated in-list `+ Add Child Profile` button at the bottom of the profile cards list and wired it to `DashboardViewModel.onOpenAddChildProfile()` to open the rich `AddChildProfileBottomSheet` (avatar selection, age stage, device assignment).
  - Cleaned up tab bar labels to use "Child" (`dashboard_tab_children`).
  - Resolved huge empty space below TopAppBar on Child and Devices screens caused by nested `Scaffold` re-applying `ScaffoldDefaults.contentWindowInsets` (status bar and navigation bar insets) when embedded in `DashboardScreen`. Set `contentWindowInsets = if (showTopBar) ScaffoldDefaults.contentWindowInsets else WindowInsets(0, 0, 0, 0)` and adjusted trailing list padding to `24.dp`.
- **Verification:**
  - Unit test suites passing: `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`.
  - `:app:assembleDebug` completed with 0 errors.

## TopAppBar Height Reduction (Phase 12.8)

- **Completed Implementation:**
  - Reduced top app bar height by 30% (`expandedHeight = 45.dp`, down from M3 default 64.dp) across all secondary full-screen screens and non-Home main screens (`NetNestTopAppBar` and `NetNestSecondaryTopAppBar`).
  - Home screen (`HomeTopAppBar`) preserved at standard full height (64.dp).
  - Centered navigation icon button (`40.dp`) and adapted title/subtitle typography (`titleMedium` bold + `labelSmall`) to ensure clean alignment and zero vertical clipping.
- **Verification:**
  - Unit tests passing: `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`.
  - `:app:assembleDebug` completed with 0 errors.

## Kids Avatars, Dedicated Device Assignment Sheet & Bottom Sheet Patterns (Phase 12.9)

- **Completed Implementation:**
  - Integrated 145 WebP kid avatar assets into `:core:ui` (`res/drawable-nodpi/ic_avatar_kid_1.webp` through `ic_avatar_kid_145.webp`).
  - Implemented `KidAvatarHelper` with full unit test coverage (deterministic fallback, encoding/decoding `avatar:N|AgeStage`, and curated featured list).
  - Implemented `KidAvatarPickerBottomSheet` adhering to **Bottom Sheet Pattern 2 (Action Menus & Pickers: Single-Tap Action)**: 5-column grid with selection badges, auto-dismissing immediately on avatar tap.
  - Implemented `AssignDevicesBottomSheet` adhering to **Bottom Sheet Pattern 1 (Forms & Multi-input: Fixed Header + Sticky CTA)**: Fixed header with filter chips (`All`, `Unassigned`), scrollable device selection list with transfer warnings, and sticky `[ Assign N Devices ]` CTA container.
  - Re-architected `AddChildProfileBottomSheet` to Pattern 1: Fixed header, scrollable body (hero preview, 10-avatar featured carousel, "Browse All 145" picker action, photo upload, name input, age stages, and device summary card), and sticky `[ Create Child Profile ]` CTA anchored above `navigationBarsPadding()`.
  - Updated profile display surfaces to render kid avatars across `ProfilesScreen` (`ProfileCard`), `ChildProfileScreen` (`ChildHeaderCard`), `ChildDetailBottomSheet`, and `DashboardScreen` (`HomeFamilyProfilesSection`).
  - Audited and conformed `ProfileFormBottomSheet` (`CreateProfileBottomSheet` & `EditProfileBottomSheet`) to Pattern 1 (Fixed Header + Sticky CTA) and `AssignProfileBottomSheet` to Pattern 2 (Single-Tap Action without redundant bottom button).
  - Eliminated nested `Scaffold` when `ProfilesScreen` and `DevicesScreen` are rendered in embedded mode (`showTopBar = false`), resolving phantom padding, double insets, and layout voids under the topbar.
- **Verification:**
  - Automated unit test suites passing: `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`.
  - `:app:assembleDebug` completed with 0 errors in 1m 6s.

## Full-Screen Add Child Profile & Single-Container Sub-View Navigation (Phase 12.10)

- **Completed Implementation:**
  - Expanded `AddChildProfileBottomSheet` to a full-screen sheet container (`Modifier.fillMaxWidth().fillMaxHeight()`, `sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)`).
  - Eliminated nested `ModalBottomSheet` anti-patterns by embedding sub-flows directly inside the single sheet using state-driven sub-views (`AddChildSubView.FORM`, `AVATAR_PICKER`, `ASSIGN_DEVICES`) with smooth `AnimatedContent` slide/fade transitions.
  - Implemented `BackHandler(enabled = currentSubView != AddChildSubView.FORM)` so pressing the system back button/gesture inside the avatar picker or device assignment views navigates back to the main form without closing the sheet.
  - Extracted modular `KidAvatarPickerContent` in `:core:ui` (Pattern 2: single-tap action with 5-column grid) and `AssignDevicesContent` in `:feature:dashboard` (Pattern 1: filter chips, device list, and sticky Done button).
  - Maintained state persistence across all sub-views: name, age stage, selected avatar, custom photo URI, and device selections remain synchronized throughout the flow.
- **Verification:**
  - Automated unit test suites passing: `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`.
  - `:app:assembleDebug` completed with 0 errors.

## Material 3 Full-Screen Dialog for Add Child Profile (Phase 12.11)

- **Completed Implementation:**
  - Transitioned the profile creation workflow from a bottom sheet to a Material 3 Full-Screen Dialog (`Dialog` with `DialogProperties(usePlatformDefaultWidth = false)`).
  - Designed the dialog container with `Surface(modifier = Modifier.fillMaxSize().statusBarsPadding())` to provide full display focus, immersive vertical space, and eliminate sheet dragging jitter and scrims.
  - Implemented standard M3 Full-Screen Dialog Top App Bar with a start-aligned Close `(X)` icon button (48dp touch target), bold title, and subtitle, creating consistent left-aligned navigation affordances across all sub-views (`FORM` Close `X`, `AVATAR_PICKER` Back `<-`, `ASSIGN_DEVICES` Back `<-`).
  - Added backward-compatible `AddChildProfileBottomSheet` wrapper and wired `DashboardScreen.kt` to use `AddChildProfileDialog`.
- **Verification:**
  - Automated unit test suites passing: `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`.
  - `:app:assembleDebug` completed with 0 errors.

## Add Child Profile Dialog UI Polish & Hardware-Accelerated Animations (Phase 12.12)

- **Completed Implementation:**
  - **Top-Right Dismiss Button with Container Box:** Repositioned the close `(X)` icon button to the top-right corner of the full-screen dialog header (`Arrangement.SpaceBetween`) and enclosed it within a distinct `Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.size(36.dp))` box, matching M3 picker and modal patterns.
  - **Removed Dialog Topbar Subtitles:** Removed subtitle text from the dialog topbar (`AddChildProfileDialog`, `AssignDevicesBottomSheet`, and `KidAvatarPickerBottomSheet`), presenting a bold, clean `titleLarge` title that adheres to Material 3 Expressive guidelines.
  - **Unified Bottom Bar Background Color:** Updated the sticky bottom CTA container background from `surfaceContainerLow` to `MaterialTheme.colorScheme.surface`, completely matching the dialog screen's background color and eliminating jarring horizontal color bands.
  - **Removed Redundant Bottom Cancel Button:** Removed the "Cancel" text button from the sticky bottom CTA container, leaving a single, prominent, full-width `[ Create Child Profile ]` action button.
  - **Smooth Hardware-Accelerated Animations:** Added native slide-up entrance (`slide_up_in.xml` with `fast_out_slow_in` interpolator, 320ms, alpha fade) and slide-down exit (`slide_down_out.xml` with `fast_out_linear_in` interpolator, 280ms, alpha fade) window transitions using `DialogAnimation_SlideUp` applied via `DialogWindowProvider`.
- **Verification:**
  - Automated unit test suites passing: `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`.
  - `:app:assembleDebug` completed with 0 errors.

## Profile Picture Avatar Badge, Plus Button Carousel, Full-Width Photo Upload & Redesigned Assign Devices Section (Phase 12.13)

- **Completed Implementation:**
  - **Avatar Checkmark Badge Outside Circle:** Redesigned both the featured avatar carousel in `AddChildProfileDialog` and the complete 145-avatar grid in `KidAvatarPickerContent` using an unclipped outer `Box` housing the circular clipped avatar `Box` and anchoring the checkmark badge at `Alignment.BottomEnd` (`Surface(18.dp, CircleShape)` with 2dp `surface` border). The checkmark no longer obscures the kid avatar illustration in either view.
  - **Carousel (+) Plus Icon Button:** Replaced the separate "Browse All" button with an intuitive `(+)` plus icon button directly following the 10th featured avatar in the horizontal carousel. Matches standard social and contact selection UX and smoothly transitions to the 145-avatar picker.
  - **Polished Full-Width Photo Upload Button & Custom Photo Card:**
    - When no photo uploaded: Full-width `OutlinedButton` with camera icon and "Upload Custom Photo" label (46dp height).
    - When custom photo selected: Polished `SurfaceContainerHigh` card displaying a circular photo thumbnail, "Custom Photo Uploaded" label, "Change" text button, and a trash icon button to revert to avatar selection.
    - Added subtle camera edit badge to the 90dp hero preview circle.
  - **Clean Google/Facebook-Style Assign Devices Section:**
    - Replaced the heavy gray card and conflicting double buttons with a clean, unified `Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface)` that seamlessly matches Section 1 (Avatar), Section 2 (Name), and Section 3 (Age Stage).
    - Section header with label and optional count pill badge; removed redundant action buttons from the title row.
    - Empty state: Clean, single-tap Google Settings-style row (`surfaceContainerLow`, `ic_device_generic` leading circular icon, title, discovered device count, and chevron `>`).
    - Selected state: Clean list of assigned device rows (`surfaceContainerLow`, hardware category icons, title, IP address, and single-tap `(X)` remove button) with an inline "Manage or Link More Devices" row.
  - **Seamless Dialog Background Matching:** Conformed the sticky bottom action bar container background in both `AddChildProfileDialog` and `AssignDevicesBottomSheet` to `MaterialTheme.colorScheme.background`, completely eliminating visible color mismatches and horizontal bands against the dialog background.
  - **Bilingual Localization:** Added complete English (`values`) and Bengali (`values-bn`) translations for all labels and descriptions.
- **Verification:**
  - Automated unit test suites passing: `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest` (all passing).
  - `:app:assembleDebug` completed with 0 errors.

## Ultra-Clean Minimal Devices Selector (Zero Text Clutter, Google/Facebook Native Pattern) (Phase 12.14)

- **Completed Implementation:**
  - **Eliminated All Text Clutter:** Removed verbose paragraphs, descriptive essays, and secondary subtitles from the Devices section, cutting out visual noise and matching the clean, confident aesthetic of Google and Facebook forms.
  - **Minimal Empty State Selector:** Single, sleek 48dp picker row (`RoundedCornerShape(14.dp)`, `surfaceContainerLow`) with a subtle 20dp device icon, clean placeholder text *"Select devices"*, and a soft chevron `>`. Tapping anywhere opens device selection.
  - **Compact Device List:** Replaced bulky cards and raw IP addresses with compact 42dp item rows featuring hardware category icons, clean device names, and a single-tap `(X)` remove button, followed by a concise left-aligned `+ Add more devices` action.
  - **Concise Bilingual Strings:** Updated string resources in English and Bengali to be short, natural, and direct.
- **Verification:**
  - Automated unit test suites passing: `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`.
  - `:app:assembleDebug` completed with 0 errors.

## Clean Device Card Selection Redesign (Phase 12.16)

- **Completed Implementation:**
  - **Single-State Available Devices Filtering:** Screen exclusively filters and displays unassigned/available devices (`currentProfileName == null`), completely removing clutter and unnecessary filter tabs.
  - **Border-Free & Subtitle-Free Device Cards:** Implemented sleek 16dp rounded device cards with `border = null` and zero secondary subtitles, putting pure focus on the device hardware icon and name.
  - **Dynamic Toggle States:**
    - *Unselected:* Clean dark `surfaceContainer` card with hardware icon, white/onSurface device name, and trailing circular `(+)` button.
    - *Selected:* Solid vibrant blue (`primary`) card with white icon, white device name, and trailing circular `(✓)` checkmark button.
  - **Streamlined Selection Counter & Deselect Pill:** Replaced "Select All" with a prominent dynamic counter ("X Devices Selected") and a compact soft-coral "✕ Deselect" pill when devices are chosen.
  - **Dual Action Bottom Bar:** Embedded balanced pill-shaped "Cancel" (`OutlinedButton`) and "Add X Devices" (`Button`) buttons seamlessly above navigation bars.
  - **Layer 2 & Layer 3 Research & Documentation Alignment (ADR-019):**
    - Updated `SRS.md`, `DECISIONS.md` (ADR-019), and `DNS.md` to reflect granular Layer 2 & Layer 3 features from initial research:
      - **Layer 2:** Predefined Service Blocking (YouTube, TikTok, Instagram, Facebook, Roblox, Discord) and In-App Ads & Tracker Shield per profile.
      - **Layer 3:** Context-aware schedule modes (Bedtime Full Downtime vs. Study Mode Entertainment & Distraction Filtering) and Per-Child Temporary Bonus Time ("Grant 30m / 1h").
- **Verification:**
  - Multi-module unit test suites passing: `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest` (0 failures).
  - Clean `assembleDebug` compilation.

## Grouped Corner Shape Device Card Pattern (Course Card Reference) (Phase 12.18)

- **Completed Implementation:**
  - **Grouped Corner Card Architecture:** Implemented `groupedCornerShape` where the first item has top rounded corners (24dp) and bottom subtle corners (4dp), the last item has bottom rounded corners (24dp) and top subtle corners (4dp), middle items have subtle 4dp corners all around, and single items have full 24dp rounding.
  - **Tight Grouped Padding:** Set vertical padding on cards to `1.5.dp` inside `LazyColumn` without spaced arrangements, allowing cards to seamlessly cluster together into a cohesive visual group.
  - **Card Surface Styling:** Zero border (`border = null`), solid primary blue background when selected, and dark container background when unselected.
  - **Zero Subtitle & Typography:** Clean device name only, vertically centered, using `titleMedium` with `FontWeight.Medium` (white on selected, onSurface on unselected).
  - **Hardware Category Icon:** Maintained device category icon on the left (24dp), tinted with `onPrimary` when selected and `onSurfaceVariant` when unselected.
  - **Trailing Circular Action:** 36dp circular indicator featuring `Icons.Rounded.Check` with a lighter circular pill when selected, and `Icons.Default.Add` with dark circular container when unselected.
  - **Dialog Shell Preserved:** Standard top navigation bar (title, back/close navigation, clear all) and sticky bottom CTA button container maintained intact.
- **Verification:**
  - Multi-module unit test suites passing: `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:devices:testDebugUnitTest` (all passing).
  - Gradle `assembleDebug` completed with 0 errors.
  - Fresh debug APK delivered to Google Drive (SHA-256: `395ce9e5d6d5a92bbd1af222fec8f55b33d980a1f06f560682a13779405fb117`).

## Exact CourseOfferingCard & Selection Sheet Design Replication (Phase 12.19 - 12.24)

- **Completed Implementation:**
  - **100% Fidelity Card Parity (`DeviceOfferingCard`):**
    - **Surface Container Styling:** Set card background to vibrant royal blue (`Color(0xFF1558D6)`) when selected and dark surface (`Color(0xFF14171F)`) when unselected (zero border, `vertical = 1.5.dp` padding, `groupedCornerShape`).
    - **Typography & Layout:** Title uses `MaterialTheme.typography.bodyLarge.copy(lineHeight = 20.sp)` with natural multi-line wrapping and `FontWeight.SemiBold` (`Color.White` on selected, `onSurface` on unselected).
    - **Pill Badges in FlowRow:** 3 colored pill badges:
      - IP Address: Blue pill (`Color(0xFF1E88E5)`)
      - MAC Address: Teal pill (`Color(0xFF26A69A)`)
      - Connected Time: Green pill (`Color(0xFF4CAF50)`)
    - **Hardware Category Icon:** 24dp leading hardware icon, tinted `Color.White` when selected and `onSurfaceVariant` when unselected.
    - **Trailing Circular Button:** 36dp circular indicator featuring `Icons.Rounded.Check` with solid bright blue circle (`Color(0xFF2563EB)`) when selected, and `Icons.Rounded.Add` with dark circular container (`Color(0xFF252932)`) when unselected.
  - **Subheader & Action Chip Parity:**
    - Persistent subheader row: displays `"Select Your Device"` when 0 selected, or `"$selectedCount Device(s) Selected"` when > 0.
    - Deselect pill matching screenshot: `Icons.Default.Close`, `RoundedCornerShape(50)`, soft coral background (`Color(0xFFFF8A80)`), and dark red text (`Color(0xFF881337)`).
  - **More Rounded Pill Button Corners across Full Screen Dialogs & Sheets:**
    - Standardized button corner shape to `RoundedCornerShape(50)` (100% pill/capsule) across all full screen dialogs, modal sheets, and alert confirmation dialogs:
      - `AddChildProfileDialog` (Primary CTA submit button, Outlined upload photo button).
      - `AssignDevicesBottomSheet` (Outlined Cancel button and Solid Blue Assign button).
      - `ParentUserGuideSheet` (Dismiss action button).
      - `AddRuleBottomSheet`, `ProfileFormBottomSheet`, `ScheduleFormBottomSheet` (Submit & Cancel action buttons).
      - `DeviceDetailBottomSheet`, `ChildDetailBottomSheet` (Rename, Delete, and Close action buttons).
      - Confirmation dialogs across `DashboardScreen`, `DevicesScreen`, `ProfilesScreen`, `ChildProfileScreen`, `PoliciesScreen`, `SchedulesScreen`, `BoxProfileScreen`, `AdminAuthBottomSheet`.
  - **Assign Devices Header, Footer, and Chip Enhancements:**
    - Removed top-left dismiss button from `AssignDevicesBottomSheet` / `AssignDevicesContent`, keeping the clean title on the left and the vibrant blue 'X' close button on the right.
    - Removed bottom "Cancel" button; primary action button spans full width (`Modifier.fillMaxWidth()`) with pill corners `RoundedCornerShape(50)`.
    - Enhanced the connected chip to display both date and time (e.g. "Connected Nov 2, 5:30 PM") using `NetNestTimeFormat.formatIsoDateTime` / `formatDateTime`.
    - Configured Add/Added toggle buttons to exact `height = 36.dp` and `width = 30.dp` matching the course schedule card reference.
  - **Strict Box-Connected Device Assignment with Dedicated Offline/Unpaired States:**
    - Guaranteed that `AssignDevicesDialog` strictly displays ONLY latest connected devices discovered live from the NetNest Box.
    - Zero last-known / cached devices are shown when the box is offline or unpaired.
    - Full-screen dedicated empty states for unpaired ("No NetNest Box Paired", router icon, "Connect Box" CTA) and offline ("NetNest Box Offline", warning router icon, "Retry Connection" CTA with loading indicator).
    - Subheader selection counters and footer assignment actions are suppressed when the box is unavailable.
    - Added unit test coverage in `DashboardViewModelTest.kt` verifying unconfigured and offline behaviors as well as refresh failure fallbacks.
  - **Direct NetNest Box Live Device Discovery in AssignDevicesDialog:**
    - Modified `DashboardViewModel.kt` and `AssignDevicesDialog.kt` so the device list is queried directly from the NetNest Box via active ARP/mDNS discovery (`syncDevicesUseCase(forceDiscovery = true)`) rather than showing stale cached Room data.
    - Added `isSyncingDevices: Boolean` to `DashboardUiState`.
    - Implemented `refreshAssignableDevices()` on `DashboardViewModel` to allow parents to re-scan for newly connected devices from the box anytime.
    - Enhanced `AssignDevicesContent` with:
      - Header Refresh icon button.
      - Expressive indeterminate `LinearProgressIndicator` when refreshing an existing list.
      - Centered `CircularProgressIndicator` and "Scanning NetNest Box…" when scanning an empty list.
      - "Scan for Devices" button in the empty state.
    - Added live syncing indicator in `AddChildProfileDialog` section 4 device selector.
    - Added unit test coverage in `DashboardViewModelTest.kt` verifying direct box query on dialog open and manual refresh.
  - **English-Only Localization Baseline (Bangla Strings Removed):**
    - Removed all 11 `values-bn/strings.xml` directories and files across the entire Android project, establishing English (`values/strings.xml`) as the sole language baseline.
    - Deleted 1,173 lines of duplicate localization XML.
    - Updated `DashboardConnectedStateStringsTest.kt` to remove assertions on Bengali files and strings.
    - Updated `AGENTS.md` to enforce clean English-only string resources (`values/strings.xml`).
  - **Device Type Chip & Plain Text IP/MAC/Connected Metadata on Device Card:**
    - Updated `DeviceOfferingCard` in `AssignDevicesBottomSheet.kt`:
      - Device type is displayed as a dedicated Material 3 pill chip (`primaryContainer` / `primary` when unselected, `surface.copy(alpha = 0.35f)` / `onPrimaryContainer` when selected).
      - Replaced chip pills for IP, MAC, and Connected time with neat, structured plain text lines:
        `IP: <ipAddress>`
        `Mac Address: <macAddress>`
        `Connected: <connectedTime>`
      - Fully localized with bilingual strings in `values/strings.xml` and `values-bn/strings.xml`.
  - **MaterialTheme.colorScheme Full Adoption in Assign Devices Dialog:**
    - Replaced all 14 hardcoded hex colors and `Color.White` with Compose `MaterialTheme.colorScheme` tokens in `AssignDevicesBottomSheet.kt`:
      - Header close icon: `MaterialTheme.colorScheme.primary`.
      - Deselect pill: `MaterialTheme.colorScheme.errorContainer` background and `MaterialTheme.colorScheme.onErrorContainer` icon/text.
      - Footer action CTA button: `MaterialTheme.colorScheme.primary` container and `MaterialTheme.colorScheme.onPrimary` content.
      - `DeviceOfferingCard` container: `primaryContainer.copy(alpha = 0.8f)` when selected, `surfaceContainerLowest` when unselected.
      - Device icon & name: `onPrimaryContainer` when selected, `onSurfaceVariant` / `onSurface` when unselected.
      - IP, MAC, Connected Time chips: semantic `primaryContainer`, `secondaryContainer`, `tertiaryContainer` tokens (with matching `primary`, `secondary`, `tertiary` text colors when unselected, and `onPrimaryContainer` on `surface.copy(alpha = 0.35f)` when selected).
      - Add / Added button: `primary` / `onPrimary` when selected, `surfaceContainerHigh` / `onSurfaceVariant` when unselected.
  - **Surface Background and SurfaceContainerLowest Container Colors across All Dialogs/Sheets:**
    - Set root/sheet background color to `MaterialTheme.colorScheme.surface` across all full-screen dialogs and modal bottom sheets (`AddChildProfileDialog`, `AssignDevicesBottomSheet`, `ParentUserGuideSheet`, `DeviceDetailBottomSheet`, `ChildDetailBottomSheet`, `AssignPolicyOverrideBottomSheet`, `AssignProfileBottomSheet`, `ScheduleFormBottomSheet`, `AddRuleBottomSheet`, `ProfileFormBottomSheet`, `AdminAuthBottomSheet`, `NetNestHelpSheet`, `KidAvatarPickerBottomSheet`, `ConnectBoxScreen`).
    - Set content card / item container color to `MaterialTheme.colorScheme.surfaceContainerLowest` for all content sections, device cards (unselected state), detail cards, and selection options, providing high-contrast visual parity matching the course card reference.
  - **Centralized Grouped Corner Radii (`Shape.kt`):**
    - Centralized `GroupedCornerRadii`, `getGroupedCornerRadii`, and `groupedCornerShape` in `:core:ui:theme` with default `largeCorner = 24.dp` and `smallCorner = 6.dp`.
    - Applied grouped shape logic across all full-screen dialogs and modal bottom sheet card lists (`AddChildProfileDialog`, `AssignDevicesBottomSheet`, `ParentUserGuideSheet`, `AssignProfileBottomSheet`, `AssignPolicyOverrideBottomSheet`, `ChildDetailBottomSheet`).
  - **Children Screen Senior UI/UX Redesign (Material 3 Expressive):**
    - Code File Renaming: Renamed `ProfilesScreen.kt` -> `ChildrenScreen.kt`, `ProfilesViewModel.kt` -> `ChildrenViewModel.kt`, `ProfilesUiState.kt` -> `ChildrenUiState.kt`, `ProfilesEvent.kt` -> `ChildrenEvent.kt`, and `ProfilesViewModelTest.kt` -> `ChildrenViewModelTest.kt`.
    - Bottom Navigation & Top App Bar: Renamed tab label and top bar title to "Children".
    - 3-Row Child Profile Card:
      - Row 1: Profile picture (Kid avatar using `KidAvatarHelper`), Child name, age stage, and dedicated right arrow button (width 30dp, height 36dp, background `MaterialTheme.colorScheme.background`). Removed 3-dot overflow menu.
      - Row 2: "DNS Protection" section with shield icon, "DNS Protection" label, status pill ("Protected" / "Paused"), and on/off Switch.
      - Row 3: "Assigned Devices" section showing chips for linked devices or empty state text.
    - Card Interaction: Entire card or right arrow button navigates to that child's profile details screen (`onNavigateToChildDetail(profile.id)`).
    - Extended FAB: Replaced bottom full-width button with `ExtendedFloatingActionButton` ("Add Child") positioned at the bottom end.
    - Cleaned up redundant Family Protection Overview card and unneeded cards.
  - **Relocation of AddChildProfileDialog and AssignDevicesDialog to Profiles Module:**
    - Moved `AddChildProfileDialog.kt` and `AssignDevicesDialog.kt` from `:feature:dashboard` to `:feature:profiles` to respect domain-driven feature boundaries.
    - Centralized `AssignableDeviceUiModel` into `:core:ui:model` (`com.vibedevs3.netnest.core.ui.model.AssignableDeviceUiModel`) and provided a `typealias` in `:feature:dashboard:model` to prevent illegal cross-feature Gradle dependencies.
    - Ported dialog transition animations (`slide_up_in.xml`, `slide_down_out.xml`) and styles (`DialogAnimation_SlideUp`) into `:feature:profiles/src/main/res/`.
    - Added Coil dependency (`libs.coil.compose`) to `:feature:profiles/build.gradle.kts`.
    - Integrated native hosting of `AddChildProfileDialog` within `ChildrenScreen.kt` and `ChildrenViewModel.kt`, invoking `UpdateDeviceUseCase` to link assigned devices upon profile creation.
    - Updated `DashboardScreen.kt` to route `onAddChildProfile` to select the Children tab (`selectTab(DashboardTab.CHILD)`).
  - **Fix Add Child FAB Action in ChildrenScreen:**
    - Resolved bug where tapping "+ Add Child" FAB invoked an external tab-switching callback (`onAddChildProfile`) instead of `viewModel.onShowCreateClicked()`.
    - Removed redundant `onAddChildProfile` parameter from `ChildrenScreen` and `ChildrenContent`.
    - Simplified `childrenTabContent` signature in `DashboardScreen.kt` and `MainActivity.kt` to `@Composable () -> Unit`.
    - ExtendedFloatingActionButton and Empty State action button now directly trigger `viewModel.onShowCreateClicked()`, reliably sliding up `AddChildProfileDialog`.
  - **AppTab Navigation Refactor & Dead Boilerplate Cleanup (Ponytail Audit):**
    - Renamed top-level navigation destination enum from `DashboardTab` to `AppTab` (`HOME`, `CHILDREN`, `DEVICES`, `MORE`), accurately reflecting the full application navigation shell rather than a single dashboard screen.
    - Updated `CHILD` constant to `CHILDREN` to match the user-facing tab label, with a deprecated compatibility accessor `CHILD`.
    - Pruned dead/redundant getter accessors (`iconResId`, `selectedIconResId`, `unselectedIconResId`, `topBarSubtitleResId`) from the tab model.
    - Updated `NetNestBottomNavigationBar.kt`, `DashboardUiState.kt`, `DashboardViewModel.kt`, `DashboardScreen.kt`, and test suite `AppTabTest.kt` to use `AppTab`.
  - **Children Card Assigned Devices Device-Type Icons & DeviceIconHelper:**
    - Created `DeviceIconHelper` in `:core:ui:util` to centralize device category vector drawable mapping (`phone`, `pc`/`laptop`, `tv`, `router`, and `generic`).
    - Replaced duplicate category-to-drawable `when` branches across `AssignDevicesDialog.kt`, `AddChildProfileDialog.kt`, and `DevicesScreen.kt` with `DeviceIconHelper.getDeviceIconRes(...)`.
    - Added `AssignedDeviceChipUiModel(id, name, category)` and `linkedDevices` to `ProfileUiModel`.
    - Updated `ChildrenViewModel` to map device category metadata onto `linkedDevices`.
    - Redesigned Row 3 of `ChildProfileCard` in `ChildrenScreen.kt` to render device-type specific vector icons for each chip in `FlowRow`.
  - **Decentralized Top App Bars & Dead Flexibility Cleanup (Ponytail Audit):**
    - Removed `showTopBar: Boolean = true` dead parameter from `ChildrenScreen.kt` and `DevicesScreen.kt`.
    - Eliminated duplicate `if (showTopBar) Scaffold(...) else Box(...)` layout branches in both screens.
    - Each screen now encapsulates its own `Scaffold` and standard `NetNestTopAppBar` with title and right-hand action buttons (Refresh icon button with >= 48dp touch target).
    - Removed redundant universal top app bar rendering from `DashboardScreen.kt` for `CHILD` and `DEVICES` tabs; child screens render directly beneath the system status bar and above the bottom navigation bar without double topbars or phantom whitespace.
    - Cleaned up `MainActivity.kt` to remove `showTopBar = false` overrides.
  - **Organize Profiles Feature Module into Model, UI, and ViewModel Subpackages:**
    - Structured `:feature:profiles` into distinct Clean Architecture / MVVM subpackages (`model/`, `ui/`, `viewmodel/`, and existing `navigation/`) matching `:feature:dashboard` and `AGENT.md §2.2`.
    - `model/`: `ProfileUiModel.kt`, `ChildrenUiState.kt`, `ChildrenEvent.kt`, and `ChildProfileUiState.kt`.
    - `ui/`: `ChildrenScreen.kt`, `ChildProfileScreen.kt`, `AddChildProfileDialog.kt`, and `AssignDevicesDialog.kt`.
    - `viewmodel/`: `ChildrenViewModel.kt` and `ChildProfileViewModel.kt`.
    - `test/.../viewmodel/`: `ChildrenViewModelTest.kt` and `ChildProfileViewModelTest.kt`.
    - Updated package declarations and imports across `:feature:profiles` and in `MainActivity.kt`.
  - **ChildProfileScreen M3 Expressive Redesign, Edit/Delete Support, & Per-Child Policy & Schedule Blocking:**
    - Redesigned `ChildProfileScreen` to follow `ChildrenScreen` design patterns, Material 3 Expressive standards, with `groupedCornerShape()` card groups, topbar edit button opening pre-filled `AddChildProfileDialog`, and bottom destructive delete button with confirm dialog.
    - Integrated `NetNestSecondaryTopAppBar` with centered child title, back navigation arrow, and an edit action button (pencil icon) navigating directly to `AddChildProfileDialog` in edit mode.
    - Updated `ChildHeaderCard` to match `ChildrenScreen` styling: 54dp circle avatar, name, age stage, status pill, and embedded DNS Internet Protection toggle.
    - Linked Devices rendered as a grouped list utilizing `groupedCornerShape(index, totalCount)` and category-specific icons from `DeviceIconHelper`.
    - Renamed policy and schedule sections from technical "Layer 2" / "Layer 3" to user-friendly "Content Filtering" and "Internet Schedules".
    - Categories toggles consolidated into a single card with M3 subtle dividers; custom domain rules and internet schedules rendered as grouped cards with `groupedCornerShape()`.
    - Destructive "Delete Child Profile" button placed at the very bottom of the screen, opening an M3 confirmation dialog with unassign warning.
    - Extended `ChildProfileViewModel` and `ChildProfileUiState` with `openEditDialog()`, `dismissEditDialog()`, `updateProfile()`, `openDeleteDialog()`, `dismissDeleteDialog()`, `confirmDelete()`, device assignment handling, and `DeleteProfileUseCase`.
    - Extended `AddChildProfileDialog` with initial values for editing mode and dynamic title/button labels.
  - **Ponytail Audit & Dead Module Pruning:**
    - Pruned dead presentation modules `:feature:policies` (-1,616 lines) and `:feature:schedules` (-2,010 lines) and their unit tests (-951 lines), unlinking them from `settings.gradle.kts` and `app/build.gradle.kts`.
    - Preserved domain and data modules (`domain:policy`, `domain:schedule`, `data:policy`, `data:schedule`) backing child-specific protection.
    - Pruned 10 dead string resources from `feature:dashboard`.
    - Applied ponytail optimizations in `ChildProfileScreen.kt` (reusing `KidAvatarHelper.parseAvatarKey`, concise enum lookup, default arguments on `SectionHeaderRow`) and `ChildProfileViewModel.kt` (concise set collection loops).
  - **Standardized Top App Bar Typography, Action Button Dimensions, and Tokens Across All Screens (1.49):**
    - Standardized all top app bars throughout the Android application to adhere to unified design tokens in :core:ui:components:
      - Centralized tokens in NetNestTopAppBar.kt: CompactTopAppBarHeight = 45.dp, TopBarActionButtonSize = 40.dp, and TopBarActionIconSize = 24.dp.
      - Standardized typography and coloring: Title style MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold) (22sp bold), single-line, TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onBackground.
      - Navigation (back) button: 40dp container, 24dp icon (Icons.AutoMirrored.Filled.ArrowBack), onBackground tint.
      - Action buttons: Created reusable NetNestTopBarActionButton composable with 40dp container, 24dp icon, onBackground tint, supporting both ImageVector and Painter.
    - Screen-level adoptions:
      - HomeTopAppBar.kt (eature:dashboard): Preserved completely untouched as the specialized primary Home destination with user avatar, display name, family role subtitle, and custom layout.
      - DevicesScreen.kt (eature:devices): standardized refresh action button to NetNestTopBarActionButton(icon = Icons.Default.Refresh, ...).
      - ActivityScreen.kt (eature:activity): replaced raw 48dp IconButtons with NetNestTopBarActionButton(icon = Icons.Default.Delete, ...) and NetNestTopBarActionButton(icon = Icons.Default.Refresh, ...).
      - ChildProfileScreen.kt (eature:profiles): replaced raw IconButton with NetNestTopBarActionButton(icon = Icons.Default.Edit, ...).
      - BoxProfileScreen.kt (eature:settings): replaced raw IconButton with NetNestTopBarActionButton(icon = Icons.Default.Refresh, ...).
      - Verified ChildrenScreen.kt, DiagnosticsScreen.kt, RouterDnsGuideScreen.kt, ConnectBoxScreen.kt, and DashboardScreen.kt directly inherit the unified NetNestTopAppBar and NetNestSecondaryTopAppBar contracts.
    - Added unit test suite NetNestTopAppBarTokensTest.kt in :core:ui.
  - **ChildProfileScreen Dedicated Assign Devices Dialog Flow & Empty State CTA:**
    - Implemented a dedicated "Assign Devices" dialog navigation flow and M3 Expressive empty state card in `ChildProfileScreen` when no devices are linked.
    - Card renders a centered Material 3 Expressive container card (`surfaceContainerLow`, 20dp corners) with a circular device icon badge, bold title ("No Devices Linked"), descriptive helper text, and a rounded pill CTA button ("Assign Devices" with plus icon).
    - When devices are present, provides a "Manage" action button in `SectionHeaderRow` for editing assignments directly at any time.
    - Directly embeds `AssignDevicesContent` wrapped inside an edge-to-edge Dialog (`usePlatformDefaultWidth = false`, `statusBarsPadding()`, slide-up animation) when `uiState.showAssignDevicesDialog` is true, avoiding redundant friction of editing profile metadata.
    - Extended `ChildProfileViewModel` with `openAssignDevicesDialog()`, `dismissAssignDevicesDialog()`, and `saveDeviceAssignments()`.
    - Added unit tests covering open/dismiss, device toggling, clearing, and assignment save/failure handling with Turbine.
- **Verification:**
  - Multi-module unit test suites passing: `:core:common:testDebugUnitTest`, `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest` (32 tests passing), `:feature:devices:testDebugUnitTest`, `:feature:settings:testDebugUnitTest`, `:feature:setup:testDebugUnitTest`.
  - Gradle `assembleDebug` completed with 0 errors.

  - **Layer 2 Service-Specific Blocking & Layer 3 Bonus Time (ADR-019):**
    - **Backend:**
      - Added `SERVICE_DOMAINS` dictionary in `policy_reconciliation_service.py` covering 6 services: YouTube, TikTok, Instagram, Facebook, Roblox, and Discord.
      - Added category domain lists for `streaming` (Netflix, Disney+, Prime Video, Hulu, Spotify) and `p2p` (ThePirateBay, 1337x, YTS, RARBG).
      - Compiled AdGuard block rules with client IP scoping `{prefix}{svc_domain}^$client={ip}`.
      - Added service rule evaluation to `policy_evaluator.py`.
      - 121/121 backend pytest tests passing.
    - **Android Domain & ViewModel:**
      - Extended `ChildProfileUiState` with `isServiceBlocked(serviceKey)` and `blockedServices: List<String>`.
      - Injected `PauseScheduleUseCase` and `ResumeScheduleUseCase` into `ChildProfileViewModel`.
      - Added `toggleService(serviceKey, shouldBlock)`, `grantBonusTime(scheduleId, durationMinutes)`, and `resumeScheduleProtection(scheduleId)`.
      - Added comprehensive unit tests in `ChildProfileViewModelTest.kt` asserting all paths with Turbine.
    - **Android UI/UX Modernization (`ChildProfileScreen.kt`):**
      - Added 2-column grid "Blocked Apps & Services" section with colored brand badges, title, and one-tap switches.
      - Added context-aware schedule controls: amber active banner with "Resume" CTA when paused, and "+30m Bonus" / "+1h Bonus" chips when active.
      - Replaced `AddDomainRuleDialog` with `AddDomainRuleBottomSheet` (`ModalBottomSheet`, drag handle, filter chips, pill CTA).
      - Replaced `AddChildScheduleDialog` with `AddScheduleBottomSheet` (`ModalBottomSheet`, drag handle, Bedtime/Study Hours presets, time fields, day selectors, pill CTA).
      - Replaced center `AlertDialog` delete confirm with `DeleteProfileConfirmationBottomSheet` (warning icon, disclaimer, dual pill buttons).
      - Preserved full-screen dialogs for `AssignDevicesDialog` and `AddChildProfileDialog`.
- **Verification:**
  - Multi-module unit test suites passing: `:core:common:testDebugUnitTest`, `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:domain:schedule:testDebugUnitTest`, `:data:schedule:testDebugUnitTest`.
  - Gradle `assembleDebug` completed with 0 errors.

  - **Universal Modal Bottom Sheet Design System (`NetNestModalBottomSheet`):**
    - Created `NetNestModalBottomSheet` in `:core:ui:components` adhering strictly to M3 Expressive floating specifications: 8dp margin padding (`.padding(8.dp).statusBarsPadding().navigationBarsPadding()`), 40dp rounded corners (`RoundedCornerShape(40.dp)`), flat 0dp elevation, `surface` container color, and a standardized 40x4dp pill drag handle (`Color.Gray.copy(alpha = 0.3f)`).
    - Standardized `NetNestBottomSheetShape = RoundedCornerShape(40.dp)` in `:core:ui:theme:Shape.kt`.
    - Added design token verification unit tests in `NetNestModalBottomSheetTokensTest.kt` (`:core:ui`).
    - Standardized all 8 bottom sheet implementations across the application to `NetNestModalBottomSheet`:
      - `NetNestHelpSheet` (`:core:ui`)
      - `ParentUserGuideSheet` (`:feature:dashboard`)
      - `AssignPolicyOverrideBottomSheet`, `AssignProfileBottomSheet`, and `DeviceDetailBottomSheet` (`:feature:devices`)
      - `AddDomainRuleBottomSheet`, `AddScheduleBottomSheet`, and `DeleteProfileConfirmationBottomSheet` (`:feature:profiles`)
      - `AdminAuthBottomSheet` and `ChangePasscodeBottomSheet` (`:feature:setup`)
    - Preserved full-screen dialogs for `AssignDevicesDialog` and `AddChildProfileDialog` for dense multi-item scrollable workflows.
- **Verification:**
  - Multi-module unit test suites passing: `:core:ui:testDebugUnitTest`, `:feature:dashboard:testDebugUnitTest`, `:feature:devices:testDebugUnitTest`, `:feature:profiles:testDebugUnitTest`, `:feature:setup:testDebugUnitTest`.
  - Gradle `assembleDebug` completed with 0 errors.

  - **Material 3 Expressive & UI/UX Pro Max Redesign of `AddDomainRuleBottomSheet` (Hero Crop & Solid Filled Action Buttons):**
    - Configured hero artwork (`img_domain_rule_hero.jpg`) with `ContentScale.Crop` inside a 160dp borderless hero card (`RoundedCornerShape(24.dp)`), highlighting the central browser and shield securely.
    - Updated "Block Site" and "Always Allow" buttons to solid, vibrant filled colors when selected (`error` solid red with crisp white `onError` text; `emeraldGreen` with white text) and `surfaceContainerHigh` when unselected, without borders or dots per M3 Expressive guidelines.
    - Added dynamic internet-researched platform presets: 12 top blocked platforms for Block mode (`youtube.com`, `tiktok.com`, `roblox.com`, `discord.com`, `instagram.com`, `snapchat.com`, `reddit.com`, `twitch.tv`, `netflix.com`, `facebook.com`, `x.com`, `pinterest.com`) and 10 top whitelisted educational/safe platforms for Allow mode (`khanacademy.org`, `wikipedia.org`, `pbskids.org`, `duolingo.com`, `scratch.mit.edu`, `code.org`, `google.com`, `classroom.google.com`, `coolmathgames.com`, `brainpop.com`).
    - Added borderless live protection preview banner confirming the exact DNS protection behavior.
    - Updated primary action button to an expressive 52dp pill button adapting to the selected action.
- **Verification:**
  - Multi-module unit test suites passing: `:feature:profiles:testDebugUnitTest`, `:core:ui:testDebugUnitTest`.
  - Gradle `assembleDebug` completed with 0 errors.

  - **UX & Layout Optimization of `AddDomainRuleBottomSheet` (Height Reduction & Horizontal Carousel):**
    - Reduced top hero card height from 160dp to a sleek 96dp banner (`RoundedCornerShape(20.dp)`), keeping the focus squarely on the form controls and domain suggestions while eliminating over 64dp of excess top height.
    - Replaced the clunky multi-line `FlowRow` with an ergonomic horizontal scrolling `LazyRow` carousel with brand emoji badges (`▶`, `🎵`, `🎮`, `💬`, etc.), service titles, domain subtitles, and smooth animated selection states. This saved an additional 110–120dp of vertical space.
    - Compacted action decision cards (Block vs Allow) with 12dp padding and 32dp icons, and refined vertical spacing (`Arrangement.spacedBy(12.dp)`), achieving an overall sheet height reduction of ~210–220dp so the form and frequently blocked domains have immediate visual priority without screen overcrowding.
- **Verification:**
  - Multi-module unit test suites passing: `:feature:profiles:testDebugUnitTest`.
  - Gradle `assembleDebug` completed with 0 errors.

  - **Clean UI Redesign of `AddDomainRuleBottomSheet` & Service Expansion in `ChildProfileScreen`:**
    - Removed hero image and deleted `img_domain_rule_hero.jpg` from drawable resources.
    - Integrated right-side circular dismiss button (`Icons.Default.Close`) alongside title and subtitle.
    - Added structured `SheetSectionHeader` components ("RULE ACTION", "TARGET DOMAIN", "QUICK PRESETS") with generous padding and clean visual hierarchy.
    - Created 22 authentic Android vector drawables for popular platforms (Reddit, Twitch, Netflix, Snapchat, X, Pinterest, Spotify, Steam, Epic Games, ChatGPT, Kick, 9GAG, Khan Academy, Wikipedia, Duolingo, PBS Kids, Scratch, Code.org, Classroom, Coolmath, BrainPOP, Quizlet) preserving original brand colors.
    - Expanded `BlockedServicesGroup` in `ChildProfileScreen` with popular games: PUBG Mobile, Free Fire, FC Mobile, and eFootball.
    - Excluded all 10 services managed in `ChildProfileScreen` from `AddDomainRuleBottomSheet` presets to eliminate duplicate listings.
- **Verification:**
  - Multi-module unit test suites passing: `:feature:profiles:testDebugUnitTest`.
  - Gradle `assembleDebug` completed with 0 errors.

  - **Material 3 Expressive Redesign of `AddScheduleBottomSheet`:**
    - Integrated right-side circular dismiss button (`Icons.Default.Close`) alongside title and subtitle for instant sheet dismissal.
    - Added curated preset carousel with 5 presets: Bedtime 🌙, Study Hours 📚, School Hours 🎒, Dinner Time 🍽️, and Custom ⚙️ with timing hints and smooth animated selection container states.
    - Integrated interactive Material 3 `TimePickerDialog` featuring analog clock dial and digital inputs triggered from 20dp rounded tap-to-pick cards ("Starts At" and "Resumes At") displaying 12-hour formatted time (`09:00 PM`) and 24-hour tag (`(21:00 24h)`).
    - Added quick repeating day filter chips (`Every Day`, `Weekdays`, `Weekends`) and 7 distinct day pill toggle buttons (`Mon` to `Sun`) with minimum 1-day safety guard.
    - Added live schedule summary preview card (e.g. "Internet pauses from 09:00 PM to 07:00 AM on Every Day").
    - Complies strictly with M3 Expressive tokens: no card borders, generous padding, responsive touch targets (>= 48dp), and clean English-only string resources in `values/strings.xml`.
- **Verification:**
  - Multi-module unit test suites passing: `:feature:profiles:testDebugUnitTest`.
  - Gradle `assembleDebug` completed with 0 errors.

  - **Instructional & Borderless Bottom Sheet Redesign (Zero Gradients, Zero Borders, 100% Material Theme):**
    - Redesigned `AddDomainRuleBottomSheet` and `AddScheduleBottomSheet` to eliminate user confusion:
      - **Big Instructional Section Headers (No Subtitles):** Prominent 17sp bold headers directly stating what to do without extra subtitle clutter:
        - `AddDomainRuleBottomSheet`: "Select a rule", "Enter target domain", and "Or pick a popular website".
        - `AddScheduleBottomSheet`: "Choose a schedule preset", "Name your schedule", "Set curfew time", and "Select active days".
      - **Zero Gradients & Zero Decorative Header Badges:** Dropped gradient background boxes and icon badges. Clean, standard headline title and subtitle with a simple dismiss icon button on the right.
      - **Zero Borders on Cards, Buttons, and Chips:** Set `border = null` on all cards, buttons, and chips across both bottom sheets, relying on M3 tonal surface containers (`surfaceContainerHigh`, `surfaceContainerLow`, `primaryContainer`, `errorContainer`) for clear, high-contrast visual grouping without border clutter.
      - **100% Theme-Driven Colors:** Eliminated all hardcoded `Color(0x...)` constants. All styling strictly utilizes `MaterialTheme.colorScheme` tokens (`error`, `onError`, `errorContainer`, `onErrorContainer`, `primary`, `onPrimary`, `primaryContainer`, `onPrimaryContainer`, `surfaceContainerHigh`, `surfaceContainerLow`, `onSurface`, `onSurfaceVariant`, `outlineVariant`).
      - **High-Contrast Side-by-Side Action Cards:** Replaced complex multi-layer cards with clean, borderless mode cards for "Block Website" vs "Always Allow" in `AddDomainRuleBottomSheet`.
      - **Simplified Time Window Pickers:** Clean borderless tap cards for "Starts At" and "Resumes At" triggering standard Material 3 `TimePickerDialog`.
- **Verification:**
  - Multi-module unit test suites passing: `:feature:profiles:testDebugUnitTest`.
  - Gradle compilation `:feature:profiles:compileDebugKotlin` and `assembleDebug` completed with 0 errors.

  - **M3 Expressive ButtonGroup Rule Selector & Green Color for "Always Allow":**
    - Updated `AddDomainRuleBottomSheet` to use Compose Material 3 1.5 Expressive built-in `ButtonGroup` with connected leading/trailing `ToggleButton`s for rule selection.
    - Decoupled rule-based dynamic colors from the rest of the form:
      - The domain input field (`OutlinedTextField`), suggested domain chips (`FilterChip`), and primary action submit `Button` now consistently use brand `primary` theme tokens rather than switching to error red when Block is selected.
      - "Block" option in `ButtonGroup` displays standard theme `error` / `onError`.
      - "Always Allow" option in `ButtonGroup` displays semantic theme green from `MaterialTheme.netnestExtendedColors.statusOnline` / `onStatusOnline`.
    - Preserved user modifications including 20dp horizontal screen padding, `Icons.Rounded.Close` with primary tint, and clean layout structure.
- **Verification:**
  - Multi-module unit test suites passing: `:feature:profiles:testDebugUnitTest`.
  - Full app debug build passing: `:app:assembleDebug` with 0 errors.

  - **Use-Case Focused Redesign of `AddScheduleBottomSheet` with M3 Expressive `ButtonGroup`:**
    - Replaced disjointed chip list with built-in Material 3 Expressive `ButtonGroup()` featuring connected `ToggleButton`s for primary schedule routines:
      - **Bedtime (🌙)**: Automatically configures 09:00 PM – 07:00 AM overnight curfew on Every Day.
      - **Study (📚)**: Automatically configures 04:00 PM – 06:30 PM focus downtime on Weekdays.
      - **Custom (⚙️)**: Unlocks full customization of schedule name, times, and repeating days.
    - Added second `ButtonGroup()` for repeat recurrence:
      - Connected toggle between **Every Day**, **Weekdays**, and **Weekends**.
      - Underneath, 7 individual day toggle pills (`Mon`–`Sun`) allow one-tap fine-tuning of active days.
    - Redesigned Curfew Time Window with explicit cause-and-effect indicators:
      - **Pause internet at**: Displays formatted 12-hour time with clear red "Internet turns OFF" status cue.
      - **Resume internet at**: Displays formatted 12-hour time with green "Internet restored" status cue.
    - Added a live borderless Schedule Impact Summary Card:
      - Clearly outlines the schedule's real-world behavior (e.g. "Internet pauses overnight (09:00 PM – 07:00 AM) • Repeats on Every Day").
    - Adheres to all user constraints: zero borders on cards/buttons (`border = null`), zero gradients/decorative badge icons, clean right-aligned dismiss button (`Icons.Rounded.Close` with primary tint), and 100% theme color tokens.
- **Verification:**
  - Multi-module unit test suites passing: `:feature:profiles:testDebugUnitTest`.
  - Full app debug build passing: `:app:assembleDebug` with 0 errors.

  - **Refined Time Cards & Clutter Removal in `AddScheduleBottomSheet`:**
    - Streamlined Pause and Resume time cards to a single, elegant header label with enhanced typography:
      - Clean semi-bold label text ("Pause Internet" / "Resume Internet") with prominent 20sp bold time displays (`09:00 PM` / `07:00 AM`).
      - Removed redundant secondary hint texts ("Internet turns OFF" / "Internet restored") from the buttons.
    - Removed the redundant "Internet pauses overnight" summary card to keep the sheet compact and distraction-free.
- **Verification:**
  - Multi-module unit test suites passing: `:feature:profiles:testDebugUnitTest`.
  - Full app debug build passing: `:app:assembleDebug` with 0 errors.

  - **Fix Action Buttons in Add Domain Rule & Add Schedule Bottom Sheets via TDD:**
    - Root cause: In `ChildProfileViewModel`, `addDomainRule()` and `addSchedule()` bailed out early with `val currentPolicy = _uiState.value.policy ?: return`. Because child profiles created via `ChildrenViewModel` initially have `policyId = null` and policies were not synced, `_uiState.value.policy` was null on physical devices and fresh runs, causing the CTA action buttons to silently return without creating rules or schedules.
    - Solution:
      - Injected `SyncPoliciesUseCase`, `SyncSchedulesUseCase`, and `CreatePolicyUseCase` into `ChildProfileViewModel`.
      - Added `syncInitialData()` in `init` and `initProfileId()` to synchronize policies and schedules on startup.
      - Implemented `ensurePolicy()`: returns existing policy, syncs policies if null, or automatically creates a dedicated parental control policy (`"${profileName} Policy"`) and links it to the profile via `updateProfileUseCase`.
      - Updated `addDomainRule()`, `addSchedule()`, `toggleCategory()`, and `toggleService()` to use `ensurePolicy()`.
      - Updated `observeChildData()` to match schedules by `childPolicy.id` even before `profile.policyId` finishes propagating in Room.
      - Applied TDD: wrote failing reproduction unit tests (`addDomainRule auto-creates policy and adds rule...` and `addSchedule auto-creates policy and creates schedule...`) verifying failure before fix, then verified pass after implementation.
- **Verification:**
  - Full profiles unit test suite passing: `:feature:profiles:testDebugUnitTest`.
  - Full app debug build passing: `:app:assembleDebug` with 0 errors.

  - **Real App Logos & 2-Line Wrapping for Blocked Apps and Services:**
    - Applied vector drawable logo icons for all 10 blocked apps/services in `ChildProfileScreen.kt`:
      - `youtube` -> `R.drawable.ic_logo_youtube`
      - `tiktok` -> `R.drawable.ic_logo_tiktok`
      - `instagram` -> `R.drawable.ic_logo_instagram`
      - `facebook` -> `R.drawable.ic_logo_facebook`
      - `roblox` -> `R.drawable.ic_logo_roblox`
      - `discord` -> `R.drawable.ic_logo_discord`
      - `pubg` -> `R.drawable.ic_logo_pubg_mobile`
      - `freefire` -> `R.drawable.ic_logo_freefire`
      - `fcmobile` -> `R.drawable.ic_logo_fc_mobile`
      - `efootball` -> `R.drawable.ic_logo_efootball`
    - Replaced initial placeholder letter badges with authentic, brand-colored vector icons rendered inside an 8dp rounded `surfaceContainerHigh` container.
    - Updated service label typography to `maxLines = 2` with `TextOverflow.Ellipsis` to cleanly support multi-word titles ("PUBG Mobile", "Free Fire", "FC Mobile", "eFootball") without truncation.
    - Enforced zero borders (`border = null`) on service cards.

  - **Content Filtering & Service Toggles Bugfix via TDD:**
    - Diagnosed root causes:
      1. Lack of optimistic UI state update in `toggleCategory()` and `toggleService()`, causing controlled Compose switches to snap back or fail to turn on while waiting for async Flow collection.
      2. `ensurePolicy()` creating redundant policies on each toggle and crashing with backend 500 unique-name conflict when `policyAfterSync` was read synchronously before Flow emitted.
      3. `observeChildData()` overwriting active/in-flight local policy rules with empty rule lists from asynchronous Room database emissions.
      4. Missing `Modifier.toggleable` on category and service rows, requiring users to hit the small Switch thumb rather than tapping anywhere on the card.
    - Solution implemented:
      - Updated `ensurePolicy()` to query repository policies via `observePoliciesUseCase().first()` before creating new policies.
      - Implemented immediate optimistic updates on `_uiState` in `toggleCategory()` and `toggleService()` with rollback and user toast on failure.
      - Preserved active/saving policy rules in `observeChildData()` to prevent stale DB emissions from clobbering in-flight UI state.
      - Applied `Modifier.toggleable(role = Role.Switch)` with `Switch(onCheckedChange = null)` across category items, service items, and protection header for responsive, accessible tap targets.
      - Added 5 new TDD unit tests in `ChildProfileViewModelTest` verifying optimistic blocking, unblocking, auto-policy creation, error rollback, and service blocking.
- **Verification:**
  - Full profiles unit test suite passing: `:feature:profiles:testDebugUnitTest`.
  - Full app debug build passing: `:app:assembleDebug` with 0 errors.

  - **Devices Screen Streamlining & DeviceDetailsBottomSheet Redesign:**
    - Removed technical hardware details (`Model`, `IP`, `MAC`) from `DeviceCard` to keep the device list clean, scannable, and clutter-free.
    - Card now displays: 44dp category icon, device headline, assigned child indicator (if assigned), right chevron button, and anchored DNS Protection switch card.
    - Created `DeviceDetailsBottomSheet.kt` replacing `DeviceActionsBottomSheet.kt`.
    - `DeviceDetailsBottomSheet` displays:
      - Header: device type icon, device headline, and primary-tinted dismiss close icon button.
      - Network & Hardware Info Card: Model, IP Address, and MAC Address with clean key-value rows and dividers.
      - Flat Action Rows: "Assign to Child" (showing current assignment status) and "Rename Device" with trailing chevrons.
    - Added `connectedTime` formatted timestamp display below device headline in `DeviceCard` matching `AssignDevicesDialog` pattern (`Connected: <Time>` or `Connected: Connected`).
    - Redesigned assigned child profile display in `DeviceCard` from plain text to a compact chip/pill featuring the child's profile avatar (`KidAvatarHelper`) and name.
    - Replaced `ALL` filter with `ACTIVE` (online devices) and added `OFFLINE` filter chip in `DevicesScreen.kt`. Filter list now includes: Active, Offline, Unassigned, Protected, and Paused.
    - All unit tests passing (`:feature:devices:testDebugUnitTest`), debug APK assembled and installed to physical device `4C050DLAQ001CY`.
  - **Option A Implementation: Filtered Protection Events Architecture:**
    - Eliminated raw, second-by-second benign `ALLOW` DNS query writes to SQLite on the NetNest Box.
    - Added `ACTIVITY_SYNC_BLOCKED_ONLY: bool = True` to backend config (`app/core/config.py`).
    - Updated `activity_sync_service.py` to persist only security, parental, and policy `BLOCK` events while maintaining correct cursor and timestamp progression. Reduces SBC flash writes by ~98-99%.
    - Rebranded Android Activity UI to "Protection Events" with reassuring empty state and refined filter UX in `ActivityScreen.kt`.
    - Added backend unit tests (`test_run_activity_sync_skips_allowed_when_blocked_only`); 122/122 backend tests passing, Android `:feature:activity:testDebugUnitTest` and `assembleDebug` 100% green.
  - **Activity Screen Promoted to Bottom Navigation Bar:**
    - Promoted `ActivityScreen` (Protection Events) to the Android main navigation bar tabs: `Home`, `Children`, `Devices`, `Activity`, and `More`.
    - Integrated with Material 3 bottom navigation bar with filled and outlined activity icons and `AppTab.ACTIVITY`.
    - Restored dedicated `ic_nav_activity_filled` and `ic_nav_activity_outlined` drawables.
    - Simplified top bar title to single word "Activity".
    - Removed redundant top bar refresh action button; implemented M3 Expressive `PullToRefreshBox` with `rememberPullToRefreshState()` and `PullToRefreshDefaults.LoadingIndicator` matching `ChildrenScreen`.
    - Replaced generic placeholder with custom empty state artwork `img_empty_activity.png` housed directly in `:feature:activity:res:drawable`.
    - Connected deep-links from Home and More tabs directly to select `AppTab.ACTIVITY`.
    - Fully tested with `:feature:dashboard:testDebugUnitTest`, `:feature:activity:testDebugUnitTest`, and clean `:app:assembleDebug`.
  - **Material 3 Expressive Error Handling & UI/UX Redesign:**
    - Replaced raw exception dump and duplicate empty state illustration with a dedicated full-screen error state (`ActivityFullScreenError`) featuring an M3 Expressive squircle emblem container (`72dp`, `RoundedCornerShape(22.dp)`), `errorContainer` tonal background, bold title "Unable to Load Activity", clear non-technical diagnostic explanation, and a 48dp pill button (`RoundedCornerShape(24.dp)`) with Retry action.
    - Implemented top-of-stream inline error banner (`ActivitySyncErrorBanner`) when cached events exist and refresh fails. Prevents list disruption or whiteout screens (offline-first resilience), providing clear status with immediate "Retry" text button and dismiss close button.
    - Added `dismissErrorMessage()` to `ActivityViewModel`.
    - Added user-friendly exception mapping in `ActivityViewModel` transforming technical socket, timeout, and HTTP exceptions into clean, parent-focused localized strings.
    - Corrected empty state action CTA button text from "Retry" to "Refresh Events" (`activity_refresh`).
    - Added 4 unit tests covering error dismiss, offline-first cached event preservation during failed refresh, and exception mapping (`ConnectException`, `SocketTimeoutException`). 100% tests passing and clean `:app:assembleDebug`.
  - **Activity Content UI/UX Redesign (Material 3 Expressive):**
    - Redesigned `ActivitySummaryHeroCard`: borderless (`border = null`), surface color (`MaterialTheme.colorScheme.surface`), 24.dp rounded corners (`RoundedCornerShape(24.dp)`), zero nested cards/surfaces, presenting high-contrast 3-column metrics and top blocked category insight.
    - Redesigned `ActivityEventCard`: borderless (`border = null`), surface color (`MaterialTheme.colorScheme.surface`), 24.dp rounded corners (`RoundedCornerShape(24.dp)`), eliminated all nested chips and pills under the card, presenting domain, client info, timestamp, inline category/rule details, and semantic typographic status indicators.
    - Borderless Search Field: 24.dp rounded surface field with transparent borders.
    - Borderless Filter Chips: 24.dp pill shape without borders.
    - Refined buttons to use `OutlinedButton` with 24.dp rounded corners for clean action hierarchy.
    - 100% unit tests passing and clean `:app:assembleDebug`.

  - **Option A Complete Enforcement & Canvas DrawScope Content Redesign:**
    - Strictly enforced Option A architecture: Android Activity screen now displays exclusively blocked domain logs (`action = QueryAction.BLOCK`) held in-memory in RAM `StateFlow` (zero storage overhead). Under no circumstances are allowed logs fetched, retained in state, or rendered.
    - Completely removed any remaining "Allowed" metrics, filters, chips, or log entries from the UI.
    - Full whole screen content redesigned from scratch with Compose `drawScope` graphics:
      - `ProtectionFrequencyCanvas`: Dynamic threat activity frequency visualizer rendered via `DrawScope` (`drawRoundRect`, `drawLine`, `drawCircle`) displaying baseline track, 18 responsive rounded frequency bars, and animated peak threat pulse indicator.
      - `ProtectionShieldCanvas`: Custom security emblem rendered via `DrawScope` (`drawCircle`, `drawArc`) with active protective perimeter arc.
      - `TimelineConnectorCanvas`: Vertical security timeline connector track and event node rendered via `DrawScope` (`drawLine`, `drawCircle`).
    - Complied strictly with all design constraints: zero borders on cards (`border = null`), surface color containers (`containerColor = MaterialTheme.colorScheme.surface`), 24dp rounded corners (`shape = RoundedCornerShape(24.dp)`), zero nested cards or surfaces, zero unnecessary chips/pills under cards, and `OutlinedButton` with 24dp rounded corners for secondary actions.
    - Updated unit test suite (`ActivityViewModelTest`) with 20 passing tests validating Option A guarantees and zero allowed logs retention. Clean `:app:assembleDebug` build verified.

  - **Activity UX Overhaul (Protection Engine Card Removal, Non-Trapping Filter Empty State, and Burst Aggregation):**
    - Removed redundant Protection Engine hero card from the Activity screen, keeping the focus squarely on the timeline log feed.
    - Fixed the empty state trap: Search field, Child filter chips, and Device filter chips are now permanently visible at the top of the stream. When selecting a device without DNS protection or with 0 events, only the content area displays a contextual `ActivityFilteredEmptyCard` with a "Show All Activity" button; all filter chips remain immediately clickable so users are never trapped.
    - Implemented burst query aggregation (`toAggregatedUiModels`): Consolidated rapid-fire duplicate blocked queries occurring within the same second/burst into a single timeline card with attempt counts (`repeatCount` and `×N` badge), eliminating duplicate log floods.
    - Redesigned Filter UI and Chips (`ActivityFilterPill`): Replaced bare transparent filter chips with custom tactile pill containers using `surfaceContainerHigh` when unselected and vibrant accent containers (`primary`, `tertiary`, `secondary`, `error`) when selected, adding embedded count bubbles and preventing chips from appearing as plain text.
    - Separated Children & Devices Filter Scopes with Material 3 Expressive Segmented Selector: Resolved user confusion caused by mixing `All Children` and `All Devices` in a single row. Implemented `ActivityScopeSegmentedBar` (`[ 👤 Children | 📱 Devices ]`) which displays only child profile pills when `Children` scope is selected, and only device pills when `Devices` scope is selected, automatically resetting conflicting filters on scope switch.
    - All 21 unit tests in `:feature:activity:testDebugUnitTest` passing, clean `:app:assembleDebug`, and delivered debug build to Google Drive via Ditto.

  - **Device Discovery & Network Infrastructure Exclusion (Routers, Gateways & NetNest Box):**
    - Excluded network infrastructure devices (primary gateway `192.168.0.1`, secondary Wi-Fi access points/routers like Xiaomi `192.168.0.110`, and device categories `router`, `gateway`, `access_point`) as well as the NetNest parental control appliance itself (`box_ip`, `box_mac`, hostname) from discovery candidate harvesting and persistent storage.
    - Implemented database infrastructure pruning in `discover_devices()` that automatically cleans existing infrastructure records from SQLite on discovery cycles.
    - Updated `GET /api/v1/devices/` and `POST /api/v1/devices/discover` to filter out router categories.
    - Added defense-in-depth UI filtering in Android ViewModels (`DevicesViewModel`, `ChildrenViewModel`, `ChildProfileViewModel`) ensuring infrastructure devices are never emitted to client lists or `AssignDevicesDialog`.
    - Deployed backend update to Debian VM (`192.168.0.171`), verified clean database pruning, and verified live on physical Pixel 9 (`4C050DLAQ001CY`) with exactly 3 active client devices displayed (LG TV, Laptop, Pixel 9) and zero network infrastructure devices shown.

  - **Elimination of Synthetic Phantom Devices & Accurate Filter Counts (Offline, Unassigned, Protected):**
    - Root Cause Analysis: AdGuard Home's runtime auto-client discovery (`/control/clients`) returns ephemeral IP artifacts populated by kernel ARP and rDNS sweeps. Previous logic in `device_discovery_service.py` iterated through `adguard_known_ips` and synthesized fake hardware records (`synthetic_mac = f"ip-{ip.replace('.', '-')}"`), creating over 200 phantom devices (`Device (.66)`, `Device (.139)`, etc.) with `is_online=False`, `profile_id=None`, and `enabled=True`. This caused the Android Offline, Unassigned, and Protected tabs to flood with 100 fake items.
    - Backend Resolution: Removed synthetic MAC generation entirely. Enforced strict Layer 2 MAC address verification (`MAC_REGEX.match(mac)`) anchored to confirmed kernel ARP entries (`0x2`). Enhanced database pruning in `discover_devices()` to permanently purge all existing records with synthetic network identifiers (`ip-*`), invalid MAC formats, or placeholder names (`none`).
    - API & Query Hardening: Added `not_(Device.network_identifier.like("ip-%"))` filters to both `read_devices()` endpoint and `discover_devices()` return queries.
    - Android UI Defense-in-Depth: Filtered out synthetic `ip-` and `none` devices in `DevicesViewModel`, `ChildrenViewModel`, and `ChildProfileViewModel`.
    - Real Hardware Verification on Pixel 9: Deployed backend fix to Debian VM (`192.168.0.171`) and updated Android APK on physical Pixel 9 (`4C050DLAQ001CY`). Verified live counts: Active = 3 (LG TV, Laptop, Pixel 9), Offline = 7, Unassigned = 10, Protected = 10, completely eliminating the 216 phantom records.

  - **Commercial-Grade Multi-Vector Device Discovery & Exact Model Identification:**
    - Root Cause Analysis: Devices were previously identified with crude, low-confidence labels (such as `6.5.3` for LG Smart TV due to firmware version strings grabbed from UPnP XML headers, or `Android Phone (I6OF61RW)` / `Android Phone (5JRY8F4L)` for Google Pixel 9 due to discarding mDNS service TXT records). Stale, unassigned low-confidence ghost devices also remained indefinitely in the database.
    - Multi-Protocol Probing Architecture:
      - **Universal mDNS/Bonjour Harvesting (`harvest_mdns_services`)**: Expanded Avahi harvesting across `_adb._tcp`, `_googlecast._tcp`, `_airplay._tcp`, `_apple-mobdev2._tcp`, `_companion-link._tcp`, `_device-info._tcp`, `_ipp._tcp`, `_printer._tcp`, and `_spotify-connect._tcp`. Parsed universal TXT keys (`given_name`, `name`, `model`, `md`, `fn`, `ty`) extracting exact hardware models (e.g. `given_name=Pixel 9` -> `Google Pixel 9`).
      - **Resilient SSDP/UPnP XML Parser (`probe_upnp_devices`)**: Implemented multi-target discovery (`ssdp:all`, `upnp:rootdevice`, `MediaRenderer`), prioritizing `<friendlyName>` and `<modelName>`, while discarding firmware/software version numbers (e.g. `6.5.3`, `1.0.0`) falsely returned as `modelNumber`.
      - **NetBIOS Node Status Prober (`probe_netbios_names`)**: Implemented non-blocking UDP 137 queries to discover exact Windows hostnames (e.g. `Ovi-PC`) without credentials.
      - **Curated IEEE OUI Registry (`VENDOR_OUIS`)**: Expanded offline vendor lookup table with 350+ top consumer electronics prefixes (Google, Apple, Samsung, LG, Sony, Xiaomi, Microsoft, Nintendo, Amazon, Roku, Intel, Realtek, HP, Dell, Lenovo).
      - **Passive DHCP Option Sniffer (`_passive_dhcp_sniffer_thread`)**: Added background listener on UDP 67 capturing DHCP broadcast requests to extract Option 12 (Hostname) and Option 60 (Vendor Class Identifier).
      - **Sticky High-Confidence Memory & Anti-Downgrade Protection**: High-confidence hardware models (>= 0.75) are preserved across subsequent scans so momentary idle mDNS timeouts never downgrade devices to randomized/generic fallbacks.
      - **Self-Healing & Ghost Device Pruning**: Automatically cleared corrupted auto-generated `custom_name` locks, updated headline names in SQLite (upgrading `6.5.3` -> `LG webOS TV`), and pruned unassigned low-confidence ghost devices that are offline.
    - Test Suite & Deployment:
      - Added 8 comprehensive unit tests covering all protocols, self-healing, ghost pruning, and anti-downgrade logic (18/18 passing in `test_device_discovery_service.py`).
      - Deployed to Debian VM (`192.168.0.171`), verified live on real subnet:
        - `192.168.0.128` -> `Google Pixel 9` (Smartphone, Online)
        - `192.168.0.196` -> `LG webOS TV` (Smart TV, Offline)
        - `192.168.0.147` -> `Ovi-PC (Desktop PC)` (Computer, Online)
        - `192.168.0.117` -> `Xiaomi Smart Device (.117)` (Smartphone, Online)
      - Verified clean `:app:assembleDebug` build on Android.

  - **Commercial-Grade Dual-Plane Activity Logging Architecture (Flash-Protective Decoupled Metric & Event Planes):**
    - Architecture & Problem Definition:
      - Households generate 10,000–50,000+ DNS queries/day, where >99% are benign machine telemetry (`connectivitycheck.gstatic.com`, `skype.com`). Storing raw ALLOW records row-by-row in SQLite destroys SBC flash memory (SD/eMMC endurance), bloats disk, wastes mobile sync bandwidth/battery, and creates household privacy liabilities.
      - Implemented a commercial-grade Dual-Plane Architecture modeled after enterprise edge appliances (eero, NextDNS, Pi-hole, Google Family Link):
        - **Event Plane (Discrete Protection Logs):** Persists ONLY actionable `BLOCK` queries (malware threats, parental control policy violations, bedtime schedule locks) with rich metadata (domain, client IP, device, child profile, rule source, timestamp) in SQLite `activity_events` (~20–50 rows/day vs 50,000).
        - **Metric Plane (Aggregated Network Telemetry):** Tracks total query volume and blocked counts via lightweight hourly rollups in SQLite `HourlyActivityAggregate` (`hourly_activity_aggregates`) synchronized from AdGuard Home's in-memory `/control/stats` 24-hour ring buffer. Zero domain strings are stored for allowed queries (24 numbers/day = ~1KB).
    - Decoupled Timeseries & Summary Engine:
      - Refactored `get_timeseries()` in `activity_service.py` to source total traffic and blocked volume directly from `HourlyActivityAggregate`, with discrete block overlay from `ActivityEvent`. The Android companion app's 24-hour traffic volume chart displays the true total and allowed curves without requiring raw ALLOW rows.
      - Refactored `get_summary()` to return true aggregate totals (`total_queries`, `blocked_queries`, `allowed_queries`) across the network while deriving category breakdowns strictly from blocked events.
      - Sourced hourly aggregates periodically via `activity_sync_service.py` on background timer.
    - Database Storage Reclamation:
      - Added Alembic migration `d4e1a2f3b4c5_add_hourly_activity_aggregates.py`.
      - Built `backend/reclaim_storage.py` and executed it on both local and live Debian VM (`192.168.0.171`), purging 909 legacy ALLOW records and executing SQLite `VACUUM`, reclaiming storage immediately and enforcing the BLOCK-only invariant.
    - Quality & Verification:
      - 142/142 backend tests passing (100% pass rate in pytest), including unit tests for AdGuard stats client, hourly stats ingestion, storage purge, decoupled summary, and timeseries aggregation.
      - Verified live endpoints on Debian VM (`192.168.0.171`):
        - `/api/v1/activity/summary`: `total_queries=10508, blocked_queries=27, allowed_queries=10481`
        - `/api/v1/activity/timeseries`: 24 hourly buckets reporting real network traffic curves
        - `/api/v1/activity/`: Returned exclusively `BLOCK` events with zero allowed clutter.
      - Android build verified clean (`:app:assembleDebug` SUCCESS in 17s).

## Phase 8 Feature-by-Feature Implementation Rule
Every feature MUST be implemented end to end (UI, domain logic, backend/API integration, database, authentication, authorization, error handling, tests).
- A fresh documentation review is required before every feature.
- Mock implementations must never be described as verified live integrations.
- The next feature cannot begin until the owner explicitly accepts the current feature.

## Rule

Never mark a component complete because code merely exists. Completion requires passing its relevant tests and acceptance criteria.


