# NetNest --- Production-Level Project Documentation

**Project:** NetNest --- Self-Hosted Parental Network Guardian\
**Tagline:** A Safer Internet, Right at Home.\
**Target:** Final Year Capstone / University Defense Prototype\
**Client Platform:** Android only\
**Web Application:** Out of scope for current release\
**Deployment:** Local/self-hosted; no mandatory cloud or subscription\
**Architecture:** **LOCKED**

------------------------------------------------------------------------

## 1. Executive Summary

NetNest is a low-cost, self-hosted parental network guardian for home
networks. It consists of a small Linux-based hardware appliance
(**NetNest Box**) and an Android parent-control application (**NetNest
App**).

The NetNest Box connects to the family's existing Wi-Fi router through
Ethernet. The existing router remains responsible for Internet
connectivity, Wi-Fi, DHCP, NAT, and normal routing. NetNest does **not**
replace the router and does **not** sit in the normal packet path.

During initial setup, the parent gives NetNest a stable LAN IP and
configures that IP as the DNS server in the existing router. The
router's DHCP service then advertises NetNest as DNS to connected
devices. Parents therefore do not need to configure DNS separately on
every phone, laptop, or tablet.

NetNest runs a local DNS filtering service and applies parental policies
by device/profile. The Android app is used to discover the appliance,
complete setup, register devices, create child profiles, configure
content filters, schedules, temporary policy changes, and view local
activity/statistics.

The system is deliberately local-first. Core operation does not require
a cloud server or recurring subscription.

The capstone prioritizes a working, secure, demonstrable prototype
rather than commercial-scale networking hardware. A future commercial
version can move to a custom PCB, stronger hardware, automated router
integration, and advanced gateway/firewall enforcement without changing
the core product idea.

------------------------------------------------------------------------

# 2. Product Definition

## 2.1 Components

### NetNest Box

Responsibilities:

-   Linux operating system.
-   Local DNS filtering.
-   Policy enforcement.
-   Device/profile configuration.
-   Local REST API.
-   SQLite database.
-   Authentication.
-   Scheduling.
-   Activity/statistics.
-   Health monitoring.
-   Local logs.

### NetNest App

Responsibilities:

-   Local NetNest discovery.
-   Initial setup.
-   Router DNS setup guidance.
-   Administrator authentication.
-   Device management.
-   Child profile management.
-   Filtering policies.
-   Schedules.
-   Temporary pause/allow controls.
-   Activity/statistics.
-   NetNest health/status.

### Existing Home Router

Responsibilities:

-   WAN/Internet connection.
-   Wi-Fi.
-   DHCP.
-   NAT/routing.
-   Advertising NetNest's LAN IP as DNS.

------------------------------------------------------------------------

# 3. Locked Architecture

## 3.1 Network Model

The final architecture is:

``` text
Internet / ISP
      |
      v
Existing Home Router
      |
      +-------------------+-------------------+
      |                   |                   |
 Parent Phone        Child Phone        Other Devices
      |
      |
      +------ Ethernet ------> NetNest Box
```

NetNest is a **DNS enforcement appliance**, not a router replacement.

Example:

``` text
Router LAN IP:  192.168.1.1
NetNest IP:     192.168.1.50

Router DHCP DNS:
Primary DNS = 192.168.1.50
```

A client may receive:

``` text
IP:      192.168.1.101
Gateway: 192.168.1.1
DNS:     192.168.1.50
```

The client continues to use the existing router as its gateway. DNS
resolution goes through NetNest.

## 3.2 Why This Decision Is Locked

This design gives the capstone a strong balance between:

-   Low hardware cost.
-   Simple physical installation.
-   Reuse of the existing router.
-   No second Wi-Fi network.
-   No ISP/ONU replacement.
-   Centralized DNS configuration.
-   Per-device/profile policies.
-   Local operation.
-   Manageable development complexity.

The initial router DNS change is a one-time technical step. The Android
app should make this easier using a setup wizard and router-specific
instructions where possible.

## 3.3 Technical Limitation

DNS filtering works only when DNS requests reach NetNest.

Potential bypass mechanisms include:

-   Manually configured DNS.
-   DNS-over-HTTPS (DoH).
-   DNS-over-TLS (DoT).
-   VPN.
-   Proxy.
-   Cellular/mobile data.

NetNest must therefore not claim absolute protection against every
possible network path. The capstone's core guarantee is **DNS-level
parental control**.

------------------------------------------------------------------------

# 4. Problem Statement

Parents want to protect children from unsafe, inappropriate,
distracting, or excessive Internet use. Existing solutions can require
expensive hardware, subscriptions, cloud accounts, per-device software,
or complex networking configuration.

NetNest provides a low-cost local appliance that centralizes parental
DNS control and exposes a simple Android interface.

Expected user workflow:

1.  Connect NetNest to the router.
2.  Give NetNest a stable LAN IP.
3.  Configure that IP as router DNS.
4.  Open the Android app.
5.  Register child devices.
6.  Create child profiles.
7.  Configure policies.
8.  NetNest applies those policies locally.

------------------------------------------------------------------------

# 5. Objectives

## Primary

1.  Build a functional self-hosted parental network appliance.
2.  Provide centralized DNS content filtering.
3.  Provide per-device and per-profile policies.
4.  Provide time-based policies.
5.  Provide domain/category blocking.
6.  Provide parental protection, safe browsing, and safe search where
    supported.
7.  Provide local activity/statistics.
8.  Provide an Android parent application.
9.  Avoid mandatory cloud infrastructure.
10. Keep the prototype affordable.
11. Provide secure authentication/API access.
12. Produce a defensible final-year capstone system.

## Secondary

-   Make initial setup understandable.
-   Reduce repeated configuration.
-   Keep the architecture modular.
-   Allow future SBC upgrades.
-   Allow future commercial expansion.

------------------------------------------------------------------------

# 6. Scope

## In Scope

### Hardware

-   One Linux-capable SBC.
-   Ethernet.
-   microSD/TF storage.
-   Power adapter.
-   Enclosure.
-   Ethernet/power/data cables.

### Backend

-   Linux.
-   DNS filtering.
-   Policy layer.
-   REST API.
-   SQLite.
-   Authentication.
-   Device management.
-   Profiles.
-   Policies.
-   Schedules.
-   Activity.
-   Health monitoring.

### Android

-   Discovery.
-   Setup wizard.
-   Router DNS instructions.
-   Login.
-   Devices.
-   Profiles.
-   Filters.
-   Schedules.
-   Pause/temporary override.
-   Activity.
-   Health/status.

### Security

-   Password hashing.
-   Authentication tokens/sessions.
-   Authorization.
-   Rate limiting.
-   Input validation.
-   Secure Android secret storage.
-   No plaintext passwords.

## Out of Scope

-   Web dashboard.
-   iOS app.
-   Cloud management.
-   Subscription/payment.
-   Commercial multi-home management.
-   Custom manufactured PCB.
-   Guaranteed VPN/DoH/DoT blocking.
-   Full gateway/router replacement.
-   Remote Internet-based management.

------------------------------------------------------------------------

# 7. Functional Requirements

## FR-001 --- Automatic Boot

NetNest shall boot into Linux and automatically start required services.

**Acceptance:** - No monitor/keyboard required after setup. - DNS
service starts. - API starts. - Database is available.

## FR-002 --- Stable LAN Identity

NetNest shall use a stable LAN IP.

Preferred mechanism:

-   DHCP reservation on the existing router.

A static configuration may be supported as fallback.

## FR-003 --- Router DNS Setup

The Android app shall guide the parent through:

1.  Router brand/model selection.
2.  Opening router settings.
3.  Finding LAN/DHCP/DNS.
4.  Entering NetNest IP.
5.  Saving.
6.  Reconnecting clients.
7.  Running a DNS verification test.

## FR-004 --- NetNest Discovery

The app shall attempt:

1.  Local discovery.
2.  Known hostname.
3.  Manual local IP fallback.
4.  API health verification.

No cloud service is required for discovery.

## FR-005 --- Administrator Authentication

Sensitive configuration requires authentication.

Requirements:

-   Salted password hashing.
-   No plaintext password storage.
-   Authenticated API requests.
-   Server-side authorization.
-   Rate limiting.

## FR-006 --- Device Registration

A device record shall support:

``` text
Device ID
Friendly Name
IP Address
MAC/Network Identifier
Profile
Enabled/Disabled
Last Seen
```

## FR-007 --- Child Profiles

Parents shall be able to:

-   Create.
-   Rename.
-   Edit.
-   Delete.
-   Assign devices.
-   Remove devices.
-   Enable/disable policy.

Example:

``` text
Rahim
  Devices:
    - Rahim Phone
    - Rahim Tablet

  Policy:
    Adult Content: Block
    Gambling: Block
    Safe Search: On
    Bedtime: 22:00–06:00
```

------------------------------------------------------------------------

# 8. Content Filtering

## FR-008 --- Custom Domain Blocking

Parent can block a specific domain.

``` text
example.com -> BLOCK
```

## FR-009 --- Allowlist

Parent can explicitly allow a domain that would otherwise be blocked.

``` text
example.com -> ALLOW
```

The rule precedence must be deterministic and tested.

## FR-010 --- Category Blocking

Recommended categories:

-   Adult content.
-   Gambling.
-   Malware.
-   Phishing.
-   Violence/gore.
-   Drugs.
-   Piracy.
-   Social media.
-   Gaming.
-   Streaming.
-   Distracting websites.
-   Custom categories.

The capstone may prioritize the most important categories if resource
constraints require it.

## FR-011 --- Parental Control

Known adult domains shall be blocked using the filtering engine's
parental-control capability.

## FR-012 --- Safe Browsing

Known malicious/phishing domains should be blocked where supported.

## FR-013 --- Safe Search

Safe-search enforcement should be enabled for supported search engines,
including Google/YouTube where supported by the selected filtering
engine.

Safe search is an additional protection layer, not a complete
replacement for domain filtering.

------------------------------------------------------------------------

# 9. Time and Access Control

## FR-014 --- Recurring Schedules

Schedules shall support:

-   Day of week.
-   Start time.
-   End time.
-   Local timezone.
-   Profile/device association.
-   Enabled/disabled state.

Example:

``` text
Sunday–Thursday
22:00–06:00
Restricted policy
```

## FR-015 --- Bedtime Mode

A profile can enter a restricted DNS policy during bedtime.

The capstone should describe this as policy restriction rather than
claiming guaranteed packet-level Internet shutdown.

## FR-016 --- Temporary Pause

Parent can temporarily pause a profile/device policy.

Example:

``` text
Rahim
Pause policy
30 minutes
```

If the implementation only affects DNS policy, the UI must use accurate
wording such as "Pause DNS protection" rather than "Disconnect
Internet".

## FR-017 --- Temporary Allow

Parent can temporarily relax a policy for a selected duration.

------------------------------------------------------------------------

# 10. Activity and Statistics

## FR-018 --- DNS Activity

Local activity can contain:

``` text
Timestamp
Device
Domain
Allowed/Blocked
Category
Rule Source
```

## FR-019 --- Dashboard Statistics

Example:

``` text
Today
Total Requests: 2,840
Blocked:          412
Allowed:        2,428

Top Blocked Categories:
1. Adult
2. Social Media
3. Gambling
```

## FR-020 --- Per-Device Activity

Example:

``` text
Rahim Phone
Requests: 1,120
Blocked:    185
```

The app must state that DNS activity is not a complete record of every
page visited.

## FR-021 --- Privacy Controls

Support, where implemented:

-   Log retention control.
-   Clearing activity.
-   Reduced logging.
-   Data minimization.

------------------------------------------------------------------------

# 11. System Status

## FR-022 --- Health

Show:

-   NetNest online/offline.
-   API state.
-   DNS state.
-   LAN IP.
-   Uptime.
-   Storage.
-   Memory where available.
-   Last health check.

## FR-023 --- DNS Verification

The app should verify:

``` text
NetNest reachable       OK
API reachable           OK
DNS service             OK
Filtering active        OK
Test blocked domain     BLOCKED
```

This is a key first-time setup feature.

------------------------------------------------------------------------

# 12. Android Application

## 12.1 Platform

**Android only** for the current capstone.

No web application is included.

## 12.2 Recommended Stack

-   Kotlin.
-   Jetpack Compose.
-   ViewModel.
-   Repository pattern.
-   Coroutines/Flow.
-   Retrofit/OkHttp or Ktor client.
-   DataStore.
-   Android Keystore.

Android's current architecture guidance recommends a clear UI/data
separation, repositories, ViewModels, coroutines/flows, and Jetpack
Compose as the modern UI toolkit.

## 12.3 Screens

### Splash / Discovery

-   Find NetNest.
-   Show connection state.

### Setup Wizard

-   Detect NetNest.
-   Show IP.
-   Explain router DNS.
-   Verify DNS.

### Dashboard

-   NetNest health.
-   Devices.
-   Profiles.
-   Blocked requests.
-   Current policy state.
-   Quick controls.

### Profiles

-   Create/edit/delete.
-   Assign devices.
-   Configure policy.

### Devices

-   List devices.
-   Rename.
-   Assign profile.
-   View activity/status.

### Filters

-   Categories.
-   Custom blocklist.
-   Custom allowlist.
-   Parental protection.
-   Safe browsing.
-   Safe search.

### Schedules

-   Create/edit/enable/disable schedules.

### Activity

-   Recent activity.
-   Blocked domains.
-   Allowed domains.
-   Category summaries.

### Settings

-   Administrator.
-   NetNest connection.
-   Log retention.
-   Backup/restore if implemented.
-   System status.

------------------------------------------------------------------------

# 13. Backend Architecture

## 13.1 Linux

Use a lightweight Debian/Armbian-class Linux environment suitable for
the selected SBC.

Use:

-   systemd.
-   ext4.
-   Minimal packages.
-   SSH during development.

## 13.2 DNS Engine

**Do not implement a DNS server from scratch.**

Recommended filtering core:

**AdGuard Home**

Relevant capabilities include:

-   Network-wide DNS filtering.
-   Custom filters.
-   Per-client settings.
-   Parental control.
-   Safe search.
-   Safe browsing.
-   Blocked services.
-   Scheduling.
-   Query logs/statistics.
-   ARM/Linux builds.

NetNest's own layer should provide the product-specific policy model and
Android-facing API.

## 13.3 NetNest Policy Layer

``` text
Profile
 ├── Devices
 ├── Categories
 ├── Custom Block Rules
 ├── Custom Allow Rules
 ├── Safe Search
 ├── Safe Browsing
 ├── Schedules
 └── Temporary Overrides
```

NetNest translates this model into filtering-engine configuration.

------------------------------------------------------------------------

# 14. Technology Stack

  Layer                Decision
  -------------------- --------------------------------
  OS                   Debian/Armbian-class Linux
  DNS                  AdGuard Home
  Backend              Python + FastAPI
  Database             SQLite
  API                  REST/JSON
  Service              systemd
  Android              Kotlin + Jetpack Compose
  Android networking   Retrofit/OkHttp
  Android state        ViewModel + StateFlow
  Preferences          DataStore
  Secret protection    Android Keystore
  Source control       Git
  Testing              Pytest + Android unit/UI tests

------------------------------------------------------------------------

# 15. Database Design

## administrators

``` text
id
username
password_hash
created_at
updated_at
```

## profiles

``` text
id
name
description
enabled
created_at
updated_at
```

## devices

``` text
id
name
mac_address
ip_address
profile_id
last_seen
enabled
created_at
updated_at
```

## policies

``` text
id
profile_id
parental_control_enabled
safe_browsing_enabled
safe_search_enabled
created_at
updated_at
```

## domain_rules

``` text
id
profile_id
domain
rule_type
enabled
created_at
```

`rule_type`:

``` text
BLOCK
ALLOW
```

## categories

``` text
id
name
description
enabled
```

## profile_categories

``` text
profile_id
category_id
enabled
```

## schedules

``` text
id
profile_id
day_of_week
start_time
end_time
timezone
enabled
```

## activity_events

``` text
id
device_id
timestamp
domain
action
category
rule_source
```

## sessions

``` text
id
admin_id
token_hash
created_at
expires_at
revoked_at
```

------------------------------------------------------------------------

# 16. REST API

Base:

``` text
/api/v1
```

## Health

``` http
GET /api/v1/status
```

## Authentication

``` http
POST /api/v1/auth/login
POST /api/v1/auth/logout
POST /api/v1/auth/change-password
```

## Devices

``` http
GET    /api/v1/devices
GET    /api/v1/devices/{id}
POST   /api/v1/devices
PATCH  /api/v1/devices/{id}
DELETE /api/v1/devices/{id}
```

## Profiles

``` http
GET    /api/v1/profiles
GET    /api/v1/profiles/{id}
POST   /api/v1/profiles
PATCH  /api/v1/profiles/{id}
DELETE /api/v1/profiles/{id}
```

## Policies

``` http
GET   /api/v1/profiles/{id}/policy
PATCH /api/v1/profiles/{id}/policy
```

## Rules

``` http
GET    /api/v1/profiles/{id}/rules
POST   /api/v1/profiles/{id}/rules
DELETE /api/v1/rules/{id}
```

## Schedules

``` http
GET    /api/v1/profiles/{id}/schedules
POST   /api/v1/profiles/{id}/schedules
PATCH  /api/v1/schedules/{id}
DELETE /api/v1/schedules/{id}
```

## Activity

``` http
GET /api/v1/activity
GET /api/v1/devices/{id}/activity
GET /api/v1/profiles/{id}/activity
```

## System

``` http
GET /api/v1/system/status
GET /api/v1/system/storage
GET /api/v1/system/dns
```

------------------------------------------------------------------------

# 17. Policy Evaluation

Recommended deterministic order:

``` text
1. System safety rules
2. Explicit ALLOW
3. Explicit BLOCK
4. Category rules
5. Parental control
6. Safe browsing
7. Safe search
8. Default allow
```

Example:

``` text
Social Media category = BLOCK
facebook.com = ALLOW
```

Result:

``` text
facebook.com = ALLOW
other social domains = BLOCK
```

This precedence must be covered by automated tests.

------------------------------------------------------------------------

# 18. DNS Request Flow

``` text
Child Device
    |
    | DNS query
    v
Existing Router
    |
    | DNS = NetNest IP
    v
NetNest DNS
    |
    +--> Identify client
    |
    +--> Find profile
    |
    +--> Evaluate schedule
    |
    +--> Evaluate custom rules
    |
    +--> Evaluate categories
    |
    +--> Evaluate parental/safety rules
    |
    +--> ALLOW -> Upstream DNS
    |
    +--> BLOCK -> Blocked response
```

NetNest is not the default gateway.

------------------------------------------------------------------------

# 19. Router Setup Strategy

The Android app should support:

``` text
Router Brand
Router Model
```

Then show appropriate instructions.

Generic fallback:

``` text
1. Open router settings.
2. Go to LAN / DHCP / DNS.
3. Find Primary DNS.
4. Enter the NetNest IP.
5. Save.
6. Reconnect the child device.
7. Return to NetNest.
8. Run DNS Test.
```

For unsupported routers, the app must clearly say that generic
instructions are being used.

------------------------------------------------------------------------

# 20. Hardware Decision

## Final Prototype Board

**Orange Pi One --- target 1GB RAM variant**

Current Bangladesh market evidence:

-   Electronics.Com.BD lists Orange Pi One at approximately **৳4,000**
    and describes 512MB/1GB DDR3 variants, 10/100 Ethernet, TF storage,
    and Android/Ubuntu/Debian support.
-   PartsBD currently lists Orange Pi One at **৳4,000** and shows it as
    in stock, but the public listing does not clearly expose the RAM
    variant.
-   Therefore, the procurement target is specifically the **1GB
    variant**, and the seller must confirm the RAM SKU before payment.

The official Orange Pi specification confirms 10/100 Ethernet and Linux
support.

## Procurement Checklist

Before buying:

``` text
Model: Orange Pi One
RAM: 1GB preferred
Ethernet: 10/100 RJ45
Storage: microSD/TF
Power: 5V, 2A minimum
```

If only 512MB is available, treat it as a fallback and benchmark it
before committing to the final build.

## Why This Board

The locked architecture does not require:

-   Two Ethernet ports.
-   Wi-Fi on NetNest.
-   High-end CPU.
-   GPU acceleration.
-   Large storage.
-   HDMI during normal operation.

It needs:

-   Linux.
-   Stable Ethernet.
-   Enough RAM for DNS + API + DB.
-   microSD.
-   Low power.
-   Low acquisition cost.

------------------------------------------------------------------------

# 21. Hardware BOM

  Item             Target                                               Cost/Status
  ---------------- ------------------------------- --------------------------------
  Orange Pi One    1GB target                                      \~৳4,000 listing
  microSD          16GB                                               Already owned
  Power adapter    5V/2A+, 4.0×1.7mm                 Verify compatible local source
  Ethernet cable   Cat5e/Cat6                                    Reuse if available
  Case             Simple plastic/3D-printed/DIY                 Keep low/near-zero
  Heatsink         Not initially required                                        ৳0
  HDMI             Development only                              Reuse if available
  Keyboard/mouse   Development only                              Reuse if available

The Orange Pi One uses a 4.0mm × 1.7mm DC connector and the manufacturer
recommends at least a 5V/2A quality supply.

**Power warning:** a generic 5V/2A adapter is not automatically
compatible just because the voltage/current match. The connector size
and polarity must also match.

A local Electronics.Com.BD listing shows a 5V/2A adapter for ৳150, but
its listed plugs are 5.5mm and 4mm, so it must not be assumed compatible
with the Orange Pi One without verification.

## Realistic Prototype Cost

Because the board is currently around ৳4,000 locally, the previous
\~৳3,000 total target is no longer realistic.

A reasonable target is:

``` text
Board              ≈ ৳4,000
Power              ≈ ৳200–৳500 target
Case               ≈ ৳0–৳300
Ethernet            ≈ ৳0–৳200 if needed
SD card             = ৳0

Expected total:
≈ ৳4,200–৳5,000
```

Delivery charges and reused equipment are excluded.

------------------------------------------------------------------------

# 22. Thermal Design

No dedicated heatsink is required initially.

Reason:

-   DNS workloads are lightweight.
-   API traffic is low.
-   SQLite is lightweight.
-   The SBC is low-power.

However, this must be validated through measurement.

Benchmark:

-   CPU temperature.
-   CPU usage.
-   RAM usage.
-   DNS latency.
-   Long-duration stability.

Add passive cooling only if measurements show a need.

------------------------------------------------------------------------

# 23. Storage

The existing 16GB microSD is sufficient for the capstone.

Storage contains:

``` text
Linux
NetNest
AdGuard Home
SQLite
Configuration
Logs
```

Use log rotation and retention limits to reduce SD wear.

Recommended:

-   Short activity retention.
-   Rotated logs.
-   Debug logging disabled in production mode.
-   Clear activity option.

------------------------------------------------------------------------

# 24. Security Architecture

## Threats

-   Unauthorized parent access.
-   Local API attacks.
-   Password guessing.
-   Token theft.
-   Database exposure.
-   Malicious input.
-   Configuration tampering.
-   DNS manipulation.
-   Child bypass attempts.

## Backend

-   Modern password hashing.
-   Salted hashes.
-   Authenticated API.
-   Server-side authorization.
-   Token expiration/revocation.
-   Rate limiting.
-   Input validation.
-   Parameterized SQL.
-   No user-controlled shell commands.
-   Secure file permissions.
-   Least privilege where practical.
-   No unnecessary WAN exposure.

## Android

-   No hardcoded passwords.
-   No plaintext secrets.
-   Android Keystore for cryptographic secrets.
-   Minimal permissions.
-   Cleartext traffic disabled for production endpoints where practical.
-   Safe API parsing.
-   Controlled certificate trust.

Android recommends secure network configuration and cleartext opt-out.
OWASP MASVS specifically covers secure storage, authentication, network
security, privacy, and cryptographic key handling.

------------------------------------------------------------------------

# 25. Privacy

NetNest is local-first.

It should not require:

-   Contacts.
-   GPS.
-   Photos.
-   SMS.
-   Call history.
-   Social credentials.
-   Cloud accounts.

Relevant local data:

-   Device identifiers.
-   DNS queries needed for policy/activity.
-   Policies.
-   Timestamps.
-   Local authentication data.

Data collection must be minimized.

------------------------------------------------------------------------

# 26. Non-Functional Requirements

## NFR-001 Performance

NetNest should add minimal noticeable DNS latency.

Measure:

-   Median DNS latency.
-   p95 DNS latency.
-   Direct-vs-NetNest comparison.

## NFR-002 Availability

Services should start automatically and recover after crashes.

## NFR-003 Reliability

Configuration survives:

-   App restart.
-   Service restart.
-   SBC reboot.

## NFR-004 Usability

A parent must be able to understand:

-   Whether NetNest works.
-   What step they are on.
-   What to do next.
-   Whether a policy is active.

## NFR-005 Maintainability

Keep modules separated:

``` text
API
Policy
DNS Integration
Database
Authentication
Scheduling
Logging
System Monitor
```

## NFR-006 Portability

Avoid unnecessary Orange Pi-specific software logic.

## NFR-007 Security

Use secure coding practices and review against OWASP MASVS.

## NFR-008 Privacy

No cloud requirement for core operation.

## NFR-009 Resource Efficiency

Operate within SBC CPU/RAM/storage limits.

## NFR-010 Recoverability

Support configuration backup/export where practical.

------------------------------------------------------------------------

# 27. Failure Handling

## NetNest powered off

DNS may become unavailable if the router advertises only NetNest. The
app should show NetNest offline.

## Router reboot

DNS configuration should persist.

## NetNest IP changes

Use DHCP reservation or equivalent stable addressing. Warn the parent if
the address changes.

## DNS service crashes

Detect and restart where possible.

## API crashes

systemd should restart the API.

The DNS engine must not depend on the Android app being open.

------------------------------------------------------------------------

# 28. Layered Protection Model

## Layer 1 --- DNS Enforcement

Mandatory/core:

-   Domain blocking.
-   Categories.
-   Parental control.
-   Safe browsing.
-   Safe search.
-   Schedules.
-   Per-profile policy.

## Layer 2 --- Network Awareness

Optional enhancement:

-   Detect local devices.
-   Track client identity.
-   Detect unexpected DNS usage where observable.
-   Report devices not using NetNest DNS.

This is detection/awareness, not guaranteed packet-level blocking.

## Layer 3 --- Advanced Enforcement

Not guaranteed by the locked architecture.

Full packet-level enforcement normally requires NetNest to control the
routing path or endpoint.

Therefore gateway/firewall enforcement belongs to a future commercial
architecture unless the capstone team explicitly adds a compatible
enforcement mechanism.

------------------------------------------------------------------------

# 29. Device Identification

NetNest must test whether the selected router preserves client identity
when forwarding DNS.

Test:

-   IP-based identification.
-   MAC correlation where available.
-   ARP information.
-   Persistent client naming.

If the router hides all client identity and forwards DNS using one
router address, per-device filtering may be limited.

This must be tested using the actual router used in the final
demonstration.

------------------------------------------------------------------------

# 30. AdGuard Home Integration

Architecture:

``` text
Android App
    |
    v
NetNest API
    |
    v
Policy Manager
    |
    v
AdGuard Home
    |
    v
DNS Filtering
```

NetNest owns the user-facing policy model.

AdGuard Home owns low-level DNS filtering.

The Android app should not expose the raw AdGuard Home administrative
interface as the primary parent UI.

------------------------------------------------------------------------

# 31. Why Not Build DNS From Scratch?

A custom DNS implementation would introduce unnecessary risks:

-   Protocol correctness.
-   Caching.
-   Upstream forwarding.
-   Timeouts/retries.
-   DNS security.
-   Filtering.
-   Logging.
-   Safe search.
-   Failure handling.

The project's engineering value is the parental-control product, not
reinventing DNS.

------------------------------------------------------------------------

# 32. Why AdGuard Home

AdGuard Home already provides the major DNS features required by
NetNest:

-   Network-wide DNS blocking.
-   Custom filters.
-   Per-client settings.
-   Parental control.
-   Safe search.
-   Safe browsing.
-   Blocked services.
-   Scheduling.
-   Query logs/statistics.
-   ARM/Linux support.

This lets the team focus on:

-   NetNest policy abstraction.
-   Android UX.
-   Setup.
-   Device/profile management.
-   Authentication.
-   Integration.
-   Testing.

------------------------------------------------------------------------

# 33. Android UX Flow

## First Run

``` text
Install
  ↓
Open NetNest
  ↓
Discover Box
  ↓
Connect
  ↓
Set administrator password
  ↓
Show NetNest IP
  ↓
Router DNS Setup
  ↓
DNS Test
  ↓
Create first profile
  ↓
Register devices
  ↓
Enable protection
  ↓
Dashboard
```

## Daily Use

``` text
Open App
  ↓
Dashboard
  ↓
Select Child
  ↓
Select Device/Profile
  ↓
Change Policy
  ↓
Save
  ↓
NetNest applies policy
```

------------------------------------------------------------------------

# 34. Default Policy

Recommended first-run defaults:

``` text
Parental Control: ON
Safe Browsing: ON
Safe Search: ON
Known malware/phishing: BLOCK
Known adult domains: BLOCK
Schedules: OFF until configured
Custom domains: no rules
```

This gives immediate protection without creating unnecessary
restrictions.

------------------------------------------------------------------------

# 35. Error Handling

The Android app should distinguish:

``` text
NetNest Offline
Unauthorized
DNS Service Down
Invalid Configuration
Network Timeout
Invalid Input
Server Error
```

Avoid generic messages when a useful diagnosis is possible.

Example:

> NetNest is reachable, but the DNS service is not running. Try
> restarting the DNS service.

------------------------------------------------------------------------

# 36. Testing Strategy

Testing categories:

1.  Unit.
2.  Integration.
3.  DNS/network.
4.  Android UI.
5.  Security.
6.  Performance.
7.  Reliability.
8.  User acceptance.

## DNS Tests

### DNS-001

Allowed domain → resolves.

### DNS-002

Blocked domain → blocked.

### DNS-003

Explicit allow override → allowed.

### DNS-004

Active schedule → restricted policy.

### DNS-005

Inactive schedule → normal policy.

## Device Tests

-   Device appears.
-   Rename works.
-   Profile assignment works.
-   Device-specific policy works.
-   Activity maps correctly.
-   Device reappearance works.

## Android Tests

Authentication, profile CRUD, device CRUD, policy CRUD, schedule CRUD,
setup wizard, offline handling, and API errors.

------------------------------------------------------------------------

# 37. Performance Benchmarking

Measure:

## DNS

``` text
Direct DNS median
NetNest median
NetNest p95
```

## Resource

``` text
Idle RAM
Peak RAM
Idle CPU
Peak CPU
Disk usage
Temperature
```

## Load

Test approximately:

``` text
50 requests
100 requests
500 requests
1000 requests
```

The goal is to demonstrate that the low-cost hardware is sufficient for
a normal home network, not to compete with enterprise DNS servers.

------------------------------------------------------------------------

# 38. Security Testing

Test:

-   Weak password rejection.
-   Password hashing.
-   Authentication bypass.
-   Unauthorized API requests.
-   Token expiration.
-   Token reuse after logout.
-   SQL injection.
-   Command injection.
-   Invalid JSON.
-   Oversized payloads.
-   Rate limiting.
-   Sensitive data in logs.
-   Android secret storage.
-   Cleartext communication configuration.
-   Local API exposure.

Review the Android app against OWASP MASVS categories.

------------------------------------------------------------------------

# 39. Development Phases

## Phase 1 --- Hardware/Linux

-   Orange Pi boot.
-   Linux.
-   Ethernet.
-   SSH.
-   Stable IP.

## Phase 2 --- DNS

-   AdGuard Home.
-   Upstream DNS.
-   Basic filtering.
-   Router DNS test.

## Phase 3 --- Backend

-   FastAPI.
-   SQLite.
-   Authentication.
-   Devices.
-   Profiles.
-   Policies.

## Phase 4 --- Policy Integration

-   Block/allow rules.
-   Categories.
-   Parental control.
-   Safe browsing.
-   Safe search.
-   Schedules.

## Phase 5 --- Android

-   Discovery.
-   Login.
-   Setup wizard.
-   Dashboard.
-   Devices.
-   Profiles.
-   Filters.
-   Schedules.
-   Activity.

## Phase 6 --- Integration

-   Android ↔ API.
-   API ↔ database.
-   API ↔ AdGuard Home.
-   DNS ↔ router.
-   Device identification.

## Phase 7 --- Testing

-   Functional.
-   Security.
-   Performance.
-   Reliability.
-   User acceptance.

## Phase 8 --- Defense

-   Final hardware.
-   Final APK.
-   Demo network.
-   Test devices.
-   Demo script.
-   Measurements.
-   Limitations.
-   Future work.

------------------------------------------------------------------------

# 40. Team Roles

## Backend/System Engineer

-   FastAPI.
-   SQLite.
-   AdGuard integration.
-   Authentication.
-   Linux/system services.

## Android Engineer

-   Compose.
-   ViewModels.
-   API client.
-   Setup wizard.
-   Dashboard.
-   Profile/device UI.

## Network Engineer

-   Router DNS.
-   Ethernet.
-   Linux networking.
-   DNS testing.
-   Device identification.
-   Performance tests.

## QA/Documentation

-   Test cases.
-   Security tests.
-   Screenshots.
-   User acceptance.
-   Demo.
-   Documentation.

Roles can overlap between team members.

------------------------------------------------------------------------

# 41. Final Demonstration

Use a controlled network:

``` text
Internet
   |
Existing Router
   |
   +-- Parent Android Phone
   |
   +-- Child Test Phone
   |
   +-- NetNest Box
```

Demo:

1.  Open app.
2.  Show NetNest online.
3.  Show child profile.
4.  Show child device.
5.  Enable parental protection.
6.  Block a safe test domain.
7.  Verify block.
8.  Add allow rule.
9.  Verify allow.
10. Configure bedtime.
11. Demonstrate policy change.
12. Show activity.
13. Show system health.
14. Optionally demonstrate service recovery.

Use controlled test domains rather than inappropriate live content.

------------------------------------------------------------------------

# 42. Known Limitations

## DNS Bypass

Manual DNS, DoH, DoT, VPN, and proxy methods can bypass DNS-only
filtering.

## Cellular Data

Mobile data bypasses the home LAN.

## Router Compatibility

Per-device identification depends on router behavior.

## Initial Setup

The parent must configure router DNS once.

## Hardware

The prototype is not commercial-grade networking hardware.

## No Cloud

No remote Internet management exists in this version.

## Android Only

No iOS or web client is included.

These are known engineering boundaries, not hidden weaknesses.

------------------------------------------------------------------------

# 43. Future Commercial Version

A future product can use:

``` text
Custom NetNest PCB
   |
   +-- Secure Boot
   +-- Dual Ethernet
   +-- Stronger CPU/RAM
   +-- Hardware watchdog
   +-- Better storage
   +-- Thermal design
   +-- Custom enclosure
```

Future software may add:

-   Automatic router integration.
-   Gateway mode.
-   Advanced firewall.
-   DoH/DoT interception.
-   VPN/bypass detection.
-   iOS.
-   Web dashboard.
-   Remote management.
-   Multi-home management.
-   Cloud backup.
-   Family sharing.
-   Commercial update infrastructure.

These are future scope, not capstone requirements.

------------------------------------------------------------------------

# 44. Cost Optimization

Reuse:

-   Existing 16GB SD card.
-   Existing Ethernet cable if available.
-   Existing HDMI.
-   Existing keyboard/mouse.
-   Existing compatible power equipment where electrically safe.

Do not buy unnecessarily:

-   Wi-Fi adapter.
-   Second Ethernet port.
-   Display.
-   SSD.
-   Dedicated heatsink before measurement.
-   Cloud server.
-   Custom PCB.

Software target:

``` text
Linux: Open Source
AdGuard Home: Open Source
FastAPI: Open Source
SQLite: Free
Kotlin: Free
Android Studio: Free
Jetpack Compose: Free
```

No recurring software subscription is required.

------------------------------------------------------------------------

# 45. Whole-System Acceptance Criteria

## Hardware

-   [ ] NetNest boots.
-   [ ] Ethernet works.
-   [ ] Stable IP works.
-   [ ] Power is stable.
-   [ ] Headless operation works.

## DNS

-   [ ] Router sends DNS to NetNest.
-   [ ] Allowed domains resolve.
-   [ ] Blocked domains are blocked.
-   [ ] Allowlist works.
-   [ ] Blocklist works.
-   [ ] Parental protection works.
-   [ ] Safe browsing works.
-   [ ] Safe search works where supported.
-   [ ] Schedules affect policy.

## Backend

-   [ ] API starts automatically.
-   [ ] Database works.
-   [ ] Authentication works.
-   [ ] Device management works.
-   [ ] Profile management works.
-   [ ] Policy management works.
-   [ ] Activity works.
-   [ ] Health works.

## Android

-   [ ] Discovery works.
-   [ ] Login works.
-   [ ] Setup works.
-   [ ] Router instructions work.
-   [ ] Dashboard works.
-   [ ] Devices work.
-   [ ] Profiles work.
-   [ ] Filters work.
-   [ ] Schedules work.
-   [ ] Activity works.
-   [ ] Settings work.

## Security

-   [ ] Passwords hashed.
-   [ ] Android secrets protected.
-   [ ] Unauthorized API requests fail.
-   [ ] Rate limiting works.
-   [ ] SQL injection tests pass.
-   [ ] Sensitive logs reviewed.

## Performance

-   [ ] DNS benchmark completed.
-   [ ] RAM benchmark completed.
-   [ ] CPU benchmark completed.
-   [ ] Temperature benchmark completed.
-   [ ] Sustained stability test completed.

------------------------------------------------------------------------

# 46. Definition of Done

NetNest is complete for the capstone when:

1.  The appliance boots reliably.
2.  Router DNS points to NetNest.
3.  Android connects locally.
4.  Administrator authentication works.
5.  Devices are manageable.
6.  Child profiles are manageable.
7.  Policies are configurable.
8.  DNS filtering follows policies.
9.  Schedules work.
10. Activity/statistics work.
11. Health monitoring works.
12. Core security tests pass.
13. Performance measurements are documented.
14. Limitations are documented.
15. The complete system can run without a NetNest cloud service.
16. The team can explain the architecture, trade-offs, limitations, and
    results during defense.

------------------------------------------------------------------------

# 47. Final Architecture Summary

``` text
                         INTERNET
                             |
                             v
                    EXISTING HOME ROUTER
                    /        |          \
                   /         |           \
                  /          |            \
         Parent Phone    Child Phone    Other Devices
                  \         |            /
                   \        |           /
                    \       |          /
                       LAN / Ethernet
                           |
                           v
                     NETNEST BOX
                           |
             +-------------+-------------+
             |             |             |
          DNS Engine    Policy API    SQLite
             |             |             |
             +-------------+-------------+
                           |
                           v
                      NETNEST APP
                    Android Only
```

Core control path:

``` text
Child Device
    ↓
Existing Router
    ↓
NetNest DNS
    ↓
Policy Evaluation
    ↓
BLOCK or ALLOW
```

Management path:

``` text
Parent Android App
    ↓
Local Network
    ↓
NetNest REST API
    ↓
Policy / Database / DNS Engine
```

------------------------------------------------------------------------

# 48. Final Technology Decision

  Area                           Final Decision
  ------------------------------ -----------------------------------------
  Network architecture           Existing router + LAN-connected NetNest
  NetNest role                   Local DNS parental-control appliance
  Router replacement             No
  Gateway mode                   No for current capstone
  Router DNS                     Points to NetNest
  Parent interface               Android app only
  Web app                        No
  Cloud                          No mandatory cloud
  Subscription                   No
  DNS engine                     AdGuard Home
  Backend                        Python + FastAPI
  Database                       SQLite
  Android                        Kotlin + Jetpack Compose
  OS                             Debian/Armbian-class Linux
  Hardware                       Orange Pi One
  RAM target                     1GB preferred
  Storage                        Existing 16GB microSD
  Ethernet                       10/100 RJ45
  Heatsink                       Not initially required
  Expected prototype cost        Approximately ৳4,200--৳5,000
  Core enforcement               DNS
  Advanced gateway enforcement   Future scope

------------------------------------------------------------------------

# 49. Research References

1.  Pi-hole Post-Install Documentation\
    https://docs.pi-hole.net/main/post-install/

2.  AdGuard Home Official Repository\
    https://github.com/AdguardTeam/AdGuardHome/

3.  AdGuard Home Configuration / Client Policy Documentation\
    https://github.com/AdguardTeam/AdGuardHome/wiki/Configuration

4.  OpenWrt dnsmasq Documentation\
    https://openwrt.org/docs/guide-user/base-system/dhcp.dnsmasq

5.  Orange Pi One Official Hardware Documentation\
    https://www.orangepi.org/html/hardWare/computerAndMicrocontrollers/details/Orange-Pi-One.html

6.  Orange Pi Official Power Supply Documentation\
    https://www.orangepi.org/html/hardWare/powerSuppliesAndCables/details/orange-pi-5V3A-Power-Supply%28II%29.html

7.  Android Architecture Recommendations\
    https://developer.android.com/topic/architecture/recommendations

8.  Android Network Security Configuration\
    https://developer.android.com/privacy-and-security/security-config

9.  OWASP MASVS\
    https://mas.owasp.org/MASVS/

10. Bangladesh hardware pricing references:

    -   Electronics.Com.BD Orange Pi One listing
    -   PartsBD Single Board Computer listing

------------------------------------------------------------------------

# 50. Final Decision Record

  Decision                             Status
  ------------------------------------ -----------------------------------
  NetNest as router replacement        Rejected
  NetNest as gateway                   Rejected for current capstone
  Existing router retained             **LOCKED**
  NetNest connected via Ethernet LAN   **LOCKED**
  Router DNS points to NetNest         **LOCKED**
  Per-device manual DNS                Not required
  Android parent app                   **LOCKED**
  Web dashboard                        Out of scope
  Cloud backend                        Out of scope
  Subscription                         Out of scope
  DNS filtering                        **Core feature**
  AdGuard Home                         **Selected filtering core**
  FastAPI                              **Selected backend**
  SQLite                               **Selected database**
  Orange Pi One                        **Selected prototype hardware**
  1GB RAM                              **Preferred procurement variant**
  16GB SD                              Already owned
  Dedicated heatsink                   Not initially required
  Custom PCB                           Future commercial version
  Gateway/firewall                     Future version
  VPN/DoH absolute blocking            Not promised
  Local-first operation                **Core principle**

------------------------------------------------------------------------

# 51. One-Sentence Product Definition

**NetNest is a low-cost, local-first parental network guardian that uses
a Linux-based Ethernet appliance as the home's DNS policy engine and an
Android app as the parent's control interface, while allowing the
family's existing router and devices to remain unchanged after a
one-time DNS configuration.**
