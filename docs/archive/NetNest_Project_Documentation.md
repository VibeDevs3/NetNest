# NetNest --- Complete Project Documentation

**Project:** NetNest --- Self-Hosted Parental Network Guardian\
**Tagline:** A Safer Internet, Right at Home.\
**Document Type:** Complete Project / Engineering Documentation\
**Project Type:** Final Year Capstone Project\
**Client Platform:** Android only\
**Deployment Model:** Local-first / Self-hosted\
**Architecture Status:** Final / Locked\
**Requirements Baseline:** NetNest SRS v1.0

------------------------------------------------------------------------

# 1. Executive Summary

NetNest is a low-cost, local-first parental network guardian designed to
help parents manage and protect children's Internet access within a home
network.

The system consists of a small Linux-based hardware appliance called the
**NetNest Box** and an Android application called the **NetNest App**.

The NetNest Box connects to the family's existing Wi-Fi router through
Ethernet. The existing router remains responsible for Internet
connectivity, Wi-Fi, DHCP, NAT, and routing. NetNest does not replace
the router and does not become the network gateway in the current
capstone architecture.

During initial setup, the parent configures the NetNest Box's local IP
address as the DNS server in the existing router. The router then
distributes that DNS configuration to connected clients through DHCP. As
a result, the parent does not need to manually configure DNS on every
phone, laptop, or tablet.

NetNest applies parental controls through three core layers:

1.  **Layer 1 --- DNS-Based Blocking:** determines what
    domains/categories can be blocked.
2.  **Layer 2 --- Policy-Based Blocking:** determines which
    child/device/profile is affected.
3.  **Layer 3 --- Schedule-Based Blocking:** determines when a policy is
    active.

The parent manages these controls through the Android application.

The current capstone intentionally excludes a web dashboard, iOS
application, mandatory cloud service, subscription system, and full
gateway/firewall replacement. These may be considered in a future
commercial version.

------------------------------------------------------------------------

# 2. Project Background

Internet access has become a normal part of children's education,
communication, entertainment, and social interaction. At the same time,
unrestricted Internet access can expose children to inappropriate
content, malicious websites, excessive social media use, gaming
distractions, gambling, and other online risks.

Many existing parental-control approaches depend on:

-   Installing software separately on every device.
-   Using cloud-based services.
-   Paying recurring subscription fees.
-   Replacing or substantially modifying the home router.
-   Configuring complicated network infrastructure.

These approaches can be inconvenient for families that want a simple,
locally controlled solution.

NetNest addresses this problem by introducing a small local network
appliance that provides centralized DNS-based parental control while
allowing the family to keep using its existing router.

------------------------------------------------------------------------

# 3. Problem Statement

Parents need a practical way to control and monitor children's Internet
access without requiring expensive enterprise networking equipment,
recurring subscriptions, or complicated per-device configuration.

The problem can be summarized as follows:

> **How can a low-cost home-network appliance provide centralized,
> profile-based, and schedule-based parental Internet control while
> allowing the family to keep its existing router and manage the system
> through a simple Android application?**

The project must address several related problems:

### 3.1 Inappropriate Content

Children may access adult, gambling, malicious, phishing, or otherwise
unsuitable domains.

### 3.2 Lack of Centralized Control

Parents may need to configure multiple devices separately.

### 3.3 Different Children Have Different Rules

A family may have multiple children with different ages and different
Internet requirements.

### 3.4 Time-Based Internet Use

A parent may want different restrictions during bedtime, school hours,
study time, or other periods.

### 3.5 Setup Complexity

Network-level parental control can become difficult when parents are
required to manually configure every device.

### 3.6 Cost

Commercial networking appliances and subscription-based parental-control
services may be too expensive for the intended student/capstone
prototype and for cost-sensitive households.

------------------------------------------------------------------------

# 4. Proposed Solution

NetNest solves the problem by placing a small Linux-based appliance on
the local network and using it as the home's DNS filtering point.

The existing router remains unchanged in its primary role.

The parent performs a one-time DNS configuration:

``` text
Existing Router
      |
      | DNS = NetNest LAN IP
      |
      v
NetNest Box
```

After this configuration, devices receiving their network settings from
the router can use NetNest as their DNS server.

The parent then uses the Android application to configure:

-   Child profiles.
-   Devices.
-   Domain rules.
-   Categories.
-   Parental controls.
-   Safe browsing.
-   Safe search.
-   Time schedules.
-   Temporary overrides.
-   Activity information.

The NetNest Box stores the configuration locally and applies policies
through its DNS filtering engine.

------------------------------------------------------------------------

# 5. Product Vision

NetNest aims to provide:

> **A simple, affordable, local-first parental network guardian that
> lets parents decide what their children can access, which devices are
> affected, and when restrictions are active.**

The product is intentionally designed around three questions:

``` text
WHAT?
↓
Layer 1 — DNS-Based Blocking

WHO?
↓
Layer 2 — Policy-Based Blocking

WHEN?
↓
Layer 3 — Schedule-Based Blocking
```

------------------------------------------------------------------------

# 6. Product Components

## 6.1 NetNest Box

The NetNest Box is the physical Linux-based appliance.

Responsibilities:

-   Linux operating system.
-   DNS filtering.
-   Policy management.
-   Schedule evaluation.
-   Local database.
-   REST API.
-   Authentication.
-   Activity logging.
-   System monitoring.

## 6.2 NetNest App

The NetNest App is the Android parent-control application.

Responsibilities:

-   Discover NetNest.
-   Guide initial setup.
-   Authenticate the administrator.
-   Manage devices.
-   Manage child profiles.
-   Configure filtering.
-   Configure schedules.
-   View activity.
-   View system health.

## 6.3 Existing Home Router

The existing router remains responsible for:

-   Internet connection.
-   Wi-Fi.
-   DHCP.
-   NAT.
-   Routing.

The router's main change is that its DNS configuration points to
NetNest.

------------------------------------------------------------------------

# 7. Final Architecture

## 7.1 Network Architecture

``` text
                         INTERNET
                             |
                             v
                    EXISTING HOME ROUTER
                    /        |          \
                   /         |           \
                  v          v            v
             Parent      Child Device   Other Devices
             Device
                              |
                              |
                         DNS Request
                              |
                              v
                         NETNEST BOX
                              |
                    +---------+---------+
                    |         |         |
                   DNS     Policy    Schedule
                  Engine    Engine     Engine
                    |         |         |
                    +---------+---------+
                              |
                              v
                        Allow / Block
```

## 7.2 Management Architecture

``` text
Parent Android App
        |
        | Local Network
        v
NetNest REST API
        |
        +---- SQLite
        |
        +---- Policy Engine
        |
        +---- Schedule Engine
        |
        +---- DNS Filtering Engine
```

------------------------------------------------------------------------

# 8. The Three NetNest Layers

These three layers are the official conceptual model of the project.

## 8.1 Layer 1 --- DNS-Based Blocking

Layer 1 answers:

> **What should be blocked?**

This layer performs the basic DNS-level filtering.

Examples:

-   Block specific domains.
-   Block inappropriate categories.
-   Block malicious/phishing domains.
-   Block gambling domains.
-   Apply parental-content filtering.
-   Apply safe browsing.
-   Apply safe search where supported.

Example:

``` text
facebook.com       → ALLOW
bad-example.com    → BLOCK
gambling-site.com  → BLOCK
```

## 8.2 Layer 2 --- Policy-Based Blocking

Layer 2 answers:

> **Who should the rule apply to?**

A parent creates profiles and assigns devices to them.

Example:

``` text
Rahim
  |
  +-- Phone
  +-- Tablet

Policy:
  Adult Content = BLOCK
  Gambling      = BLOCK
  Gaming        = BLOCK
  Social Media  = ALLOW
```

Another child can have a different policy.

## 8.3 Layer 3 --- Schedule-Based Blocking

Layer 3 answers:

> **When should the policy be active?**

Example:

``` text
Study Time:
18:00 – 20:00

Bedtime:
22:00 – 06:00
```

The schedule activates the relevant profile/device policy during the
configured period.

------------------------------------------------------------------------

# 9. Core Feature Set

## 9.1 DNS Filtering

-   Domain blocking.
-   Category filtering.
-   Custom blocklist.
-   Custom allowlist.
-   Parental filtering.
-   Safe browsing.
-   Safe search where supported.

## 9.2 Device Management

-   Device discovery/registration.
-   Device naming.
-   Device assignment.
-   Device removal.
-   Last-seen information.
-   Profile association.

## 9.3 Child Profiles

-   Create profile.
-   Edit profile.
-   Delete profile.
-   Enable/disable profile.
-   Assign multiple devices.
-   Configure independent policies.

## 9.4 Policy Management

-   Category rules.
-   Domain rules.
-   Allowlist.
-   Blocklist.
-   Parental control.
-   Safe browsing.
-   Safe search.
-   Policy precedence.

## 9.5 Schedule Management

-   Daily schedules.
-   Weekly schedules.
-   Bedtime.
-   Study-time restrictions.
-   Enable/disable schedule.
-   Temporary override.

## 9.6 Activity

-   DNS request activity.
-   Blocked requests.
-   Allowed requests.
-   Category summaries.
-   Device-level activity where identifiable.
-   Profile-level summaries.

## 9.7 System Monitoring

-   NetNest online/offline.
-   API status.
-   DNS status.
-   Database status.
-   Storage.
-   Uptime.
-   Basic resource information.

------------------------------------------------------------------------

# 10. Functional Requirements Summary

The complete detailed requirements are defined in **NetNest SRS v1.0**.

The major functional groups are:

  ID Range         Area
  ---------------- ---------------------------
  FR-001--FR-003   Boot and network
  FR-101--FR-111   Layer 1 DNS filtering
  FR-201--FR-212   Layer 2 policy control
  FR-301--FR-310   Layer 3 scheduling
  FR-401--FR-404   Device/profile management
  FR-501--FR-513   Android application
  FR-601--FR-607   Activity/reporting
  FR-701--FR-706   System administration

The SRS is the authoritative source for individual requirement
acceptance criteria.

------------------------------------------------------------------------

# 11. Non-Functional Requirements

NetNest must satisfy the following quality requirements.

## Performance

DNS filtering should introduce minimal additional latency for normal
home use.

Measurements:

-   Median DNS latency.
-   p95 DNS latency.
-   CPU usage.
-   RAM usage.
-   Storage usage.

## Availability

Services shall start automatically after reboot.

## Reliability

Configuration shall survive:

-   App restart.
-   Backend restart.
-   DNS service restart.
-   NetNest reboot.

## Security

The system shall provide:

-   Password hashing.
-   Authentication.
-   Authorization.
-   Session/token expiry.
-   Rate limiting.
-   Input validation.
-   Parameterized database queries.
-   Secure file permissions.
-   No plaintext passwords.

## Privacy

Core functionality shall remain local.

The system shall not require:

-   Contacts.
-   GPS.
-   SMS.
-   Photos.
-   Social accounts.

## Maintainability

The backend shall use modular components.

## Testability

Policy, scheduling, API, DNS, and Android components should be
independently testable.

## Resource Efficiency

The system must operate within the CPU, RAM, storage, and thermal limits
of the selected SBC.

------------------------------------------------------------------------

# 12. User Roles

## Parent / Administrator

The primary user.

Can:

-   Configure NetNest.
-   Manage devices.
-   Create profiles.
-   Configure policies.
-   Configure schedules.
-   View activity.
-   View system health.

## Child

Uses devices on the network.

Does not have access to NetNest administration.

## Developer

Development-only access to:

-   SSH.
-   Logs.
-   Diagnostics.
-   Service management.

------------------------------------------------------------------------

# 13. Android Application

## 13.1 Platform Decision

The capstone includes:

**Android only.**

There is no web application in the current project scope.

## 13.2 Recommended Technology

-   Kotlin.
-   Jetpack Compose.
-   ViewModel.
-   Repository pattern.
-   Coroutines/Flow.
-   Retrofit/OkHttp.
-   DataStore.
-   Android Keystore.

## 13.3 Main Screens

### Discovery

Find NetNest on the local network.

### Setup Wizard

Guide the parent through initial configuration.

### Dashboard

Show:

-   NetNest health.
-   Child profiles.
-   Devices.
-   Blocked activity.
-   Active schedules.

### Profiles

Create/edit/delete profiles.

### Devices

Register, rename, assign, and remove devices.

### Filters

Configure:

-   Categories.
-   Blocklist.
-   Allowlist.
-   Parental control.
-   Safe browsing.
-   Safe search.

### Schedules

Configure:

-   Days.
-   Start time.
-   End time.
-   Profile/device.
-   Enable/disable.

### Activity

Show local DNS activity and summaries.

### Settings

Show:

-   NetNest connection.
-   Administrator settings.
-   Storage/log options.
-   System health.

------------------------------------------------------------------------

# 14. Initial Setup Flow

The target user experience is:

``` text
Power NetNest
      ↓
Connect Ethernet to router
      ↓
Find NetNest in Android app
      ↓
Create administrator password
      ↓
View NetNest LAN IP
      ↓
Open router settings
      ↓
Set NetNest IP as DNS
      ↓
Save router configuration
      ↓
Return to app
      ↓
Run DNS verification
      ↓
Create child profile
      ↓
Register child device
      ↓
Configure policy
      ↓
Configure schedule
      ↓
Protection Active
```

The setup is intentionally **simple but not zero-technical**, because
the parent must perform a one-time router DNS configuration.

------------------------------------------------------------------------

# 15. Router Integration

NetNest does not replace the router.

The router continues to provide:

``` text
DHCP
NAT
Wi-Fi
Gateway
Internet Access
```

NetNest provides:

``` text
DNS
Filtering
Policy
Scheduling
Activity
```

The parent configures:

``` text
Router DNS
      ↓
NetNest LAN IP
```

Afterward, DHCP can distribute that DNS configuration to clients.

------------------------------------------------------------------------

# 16. DNS Request Flow

Example:

A child opens:

``` text
example.com
```

The device needs the domain's IP address.

Flow:

``` text
Child Device
    ↓
DNS Query
    ↓
NetNest
    ↓
Identify Client
    ↓
Find Profile
    ↓
Check Active Schedule
    ↓
Check Domain Rule
    ↓
Check Category Rule
    ↓
Check Safety Policy
    ↓
ALLOW or BLOCK
```

If allowed:

``` text
NetNest
   ↓
Upstream DNS
   ↓
IP Address
   ↓
Child Device
```

If blocked:

``` text
NetNest
   ↓
Blocked DNS Response
```

------------------------------------------------------------------------

# 17. Policy Model

A profile can contain:

``` text
Profile
├── Assigned Devices
├── Category Policies
├── Domain Rules
├── Parental Control
├── Safe Browsing
├── Safe Search
└── Schedules
```

Example:

``` text
Profile: Rahim

Devices:
- Rahim Phone
- Rahim Tablet

Categories:
- Adult      BLOCK
- Gambling   BLOCK
- Malware    BLOCK
- Gaming     BLOCK
- Social     ALLOW

Safety:
- Parental Control ON
- Safe Browsing ON
- Safe Search ON

Schedule:
- Bedtime 22:00–06:00
```

------------------------------------------------------------------------

# 18. Policy Precedence

Policy precedence must be deterministic.

The recommended model is:

1.  Explicit profile/device allow rule.
2.  Explicit profile/device block rule.
3.  Category rule.
4.  Parental/safety rule.
5.  Default policy.

Example:

``` text
Social Media = BLOCK

facebook.com = ALLOW
```

Expected:

``` text
facebook.com → ALLOW
Other social domains → BLOCK
```

The exact precedence must be implemented and covered by automated tests.

------------------------------------------------------------------------

# 19. Scheduling Model

Schedules contain:

``` text
Schedule ID
Target Profile/Device
Days
Start Time
End Time
Timezone
Policy/Action
Enabled
```

Example:

``` text
Study Time
Sunday–Thursday
18:00–20:00
Restricted policy
```

Example:

``` text
Bedtime
Every day
22:00–06:00
Restricted policy
```

Schedules that cross midnight must be explicitly tested.

------------------------------------------------------------------------

# 20. Temporary Controls

The parent may temporarily override an active restriction.

Examples:

``` text
Allow for 30 minutes
Pause restriction for 1 hour
```

The application must communicate the actual scope accurately.

If the implementation changes only DNS policy, it must not claim that
the device has physically been disconnected from the Internet.

------------------------------------------------------------------------

# 21. Activity and Statistics

NetNest can store local DNS activity.

Example record:

``` text
Timestamp
Device
Domain
Action
Category
Rule Source
```

Example dashboard:

``` text
Today's DNS Requests: 2,840
Blocked:                412
Allowed:              2,428
```

Category summary:

``` text
Adult       180
Social       90
Gambling     42
Malware      12
```

Activity represents DNS-level observations. It should not be described
as a complete record of every page or application used.

------------------------------------------------------------------------

# 22. Backend Architecture

## 22.1 Components

``` text
FastAPI
  |
  +-- Authentication
  |
  +-- Device Service
  |
  +-- Profile Service
  |
  +-- Policy Service
  |
  +-- Schedule Service
  |
  +-- Activity Service
  |
  +-- System Service
  |
  +-- DNS Integration
  |
  +-- SQLite
```

## 22.2 REST API

Base:

``` text
/api/v1
```

Main groups:

``` text
/auth
/status
/system
/devices
/profiles
/policies
/rules
/schedules
/activity
```

------------------------------------------------------------------------

# 23. Database Design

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
ip_address
mac_address / identifier
profile_id
enabled
last_seen
created_at
updated_at
```

## policies

``` text
id
profile_id
parental_control
safe_browsing
safe_search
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

## category_rules

``` text
profile_id
category
enabled
```

## schedules

``` text
id
profile_id
days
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

# 24. DNS Filtering Engine

The project should not implement a DNS server from scratch.

The selected filtering core is:

**AdGuard Home**

The reason is that the project needs mature DNS functionality such as:

-   DNS filtering.
-   Custom rules.
-   Client-oriented configuration.
-   Parental controls.
-   Safe search.
-   Safe browsing.
-   Scheduling capabilities.
-   Query logs/statistics.
-   Linux/ARM support.

NetNest adds its own product layer around the DNS engine rather than
exposing the filtering engine as the parent-facing product.

------------------------------------------------------------------------

# 25. Security Architecture

## Authentication

-   Local administrator account.
-   Password hashing.
-   Authenticated API.
-   Session/token expiry.
-   Rate limiting.

## Authorization

Only authenticated administrators can modify:

-   Devices.
-   Profiles.
-   Policies.
-   Schedules.
-   Settings.

## Backend Security

-   Parameterized SQL.
-   Input validation.
-   No shell commands from untrusted input.
-   Secure file permissions.
-   No plaintext credentials.
-   No sensitive information in logs.

## Android Security

-   No hardcoded credentials.
-   Android Keystore for sensitive secrets.
-   Minimal permissions.
-   Secure network configuration.
-   Safe API handling.

------------------------------------------------------------------------

# 26. Privacy Model

NetNest is local-first.

Core data remains on the NetNest Box.

The system should not require:

-   Cloud account.
-   Contact access.
-   GPS.
-   SMS.
-   Photos.
-   Social login.

Relevant local information may include:

-   Device identifiers.
-   DNS activity.
-   Policy configuration.
-   Schedule configuration.
-   Authentication data.

Data retention should be minimized.

------------------------------------------------------------------------

# 27. Hardware Architecture

## 27.1 Prototype Board

The current hardware target is:

**Orange Pi One --- 1GB RAM preferred**

The locked architecture does not require:

-   Two Ethernet ports.
-   Built-in Wi-Fi.
-   High-end CPU.
-   GPU acceleration.
-   Large storage.

It requires:

-   Linux.
-   Ethernet.
-   Sufficient RAM.
-   microSD.
-   Stable power.

## 27.2 Storage

A **16GB microSD card** is already available for the project.

This is sufficient for:

-   Linux.
-   Backend.
-   DNS filtering engine.
-   SQLite.
-   Configuration.
-   Logs.

## 27.3 Power

A compatible 5V power adapter is required.

Connector size and polarity must be verified before use.

## 27.4 Ethernet

A normal Ethernet cable connects:

``` text
Existing Router LAN
        ↓
NetNest Ethernet
```

## 27.5 Enclosure

A simple low-cost enclosure is sufficient for the capstone prototype.

## 27.6 Heatsink

A dedicated heatsink is not initially required.

Thermal behavior should be measured during testing. Passive cooling can
be added if the benchmark indicates a problem.

------------------------------------------------------------------------

# 28. Prototype Cost Strategy

The project prioritizes low cost.

Already available:

``` text
16GB microSD = ৳0 additional cost
```

Potentially reusable:

-   Ethernet cable.
-   HDMI cable.
-   Keyboard.
-   Mouse.

Target hardware:

``` text
Orange Pi One ≈ ৳4,000 local listing
Power adapter  ≈ low-cost compatible unit
Case           ≈ simple/DIY
Ethernet       ≈ reuse if possible
SD card        = already owned
```

The original approximately ৳3,000 total target is no longer treated as
realistic because current local board pricing is higher.

A realistic prototype target is approximately:

``` text
৳4,200–৳5,000
```

depending on power supply, case, cable, and delivery.

The project should not purchase unnecessary hardware such as:

-   Wi-Fi adapter.
-   Second Ethernet adapter.
-   SSD.
-   Display.
-   Dedicated heatsink before testing.

------------------------------------------------------------------------

# 29. Hardware Acceptance Criteria

Before final procurement:

-   Confirm exact Orange Pi One model.
-   Confirm **1GB RAM variant if available**.
-   Confirm Ethernet.
-   Confirm TF/microSD support.
-   Confirm compatible power connector.
-   Confirm Linux image availability.
-   Confirm board stability.

If only a 512MB variant is available, it must be benchmarked before it
is accepted as the final prototype board.

------------------------------------------------------------------------

# 30. Performance Requirements

The prototype shall be benchmarked.

## DNS

Measure:

``` text
Direct DNS median
NetNest DNS median
NetNest DNS p95
```

## System

Measure:

``` text
CPU
RAM
Storage
Temperature
Uptime
```

## Stability

Run a sustained workload and measure:

-   DNS success rate.
-   API availability.
-   Memory growth.
-   Service restarts.
-   Temperature.

The goal is reliable operation for a normal home network.

------------------------------------------------------------------------

# 31. Testing Strategy

Testing will cover:

1.  Unit testing.
2.  Integration testing.
3.  DNS testing.
4.  Policy testing.
5.  Schedule testing.
6.  Android UI testing.
7.  Security testing.
8.  Performance testing.
9.  Reliability testing.
10. User acceptance testing.

------------------------------------------------------------------------

# 32. Layer 1 Test Cases

## DNS-001

Allowed domain resolves.

## DNS-002

Blocked domain is blocked.

## DNS-003

Custom block rule works.

## DNS-004

Custom allow rule works.

## DNS-005

Category block works.

## DNS-006

Parental protection works.

## DNS-007

Safe browsing works where supported.

## DNS-008

Safe search works where supported.

------------------------------------------------------------------------

# 33. Layer 2 Test Cases

## POLICY-001

Device can be registered.

## POLICY-002

Device can be assigned to a profile.

## POLICY-003

Profile policy affects assigned device.

## POLICY-004

Two profiles can have different policies.

## POLICY-005

Allow/block precedence behaves according to the documented policy model.

## POLICY-006

Removing a device from a profile removes the associated profile policy.

------------------------------------------------------------------------

# 34. Layer 3 Test Cases

## SCHEDULE-001

Active schedule applies restriction.

## SCHEDULE-002

Expired schedule stops applying restriction.

## SCHEDULE-003

Weekly recurring schedule works.

## SCHEDULE-004

Cross-midnight bedtime works.

## SCHEDULE-005

Disabled schedule has no effect.

## SCHEDULE-006

Temporary override works.

------------------------------------------------------------------------

# 35. Android Testing

The Android application shall be tested for:

-   Discovery.
-   Authentication.
-   Setup.
-   Router DNS guidance.
-   DNS verification.
-   Device management.
-   Profile management.
-   Policy management.
-   Schedule management.
-   Activity.
-   Offline state.
-   API failure.
-   Authentication failure.
-   Session expiration.

------------------------------------------------------------------------

# 36. Security Testing

Test:

-   Weak password handling.
-   Password hashing.
-   Authentication bypass.
-   Unauthorized API requests.
-   Token expiry.
-   Token revocation.
-   SQL injection.
-   Command injection.
-   Invalid payloads.
-   Oversized payloads.
-   Rate limiting.
-   Sensitive logging.
-   Android secret storage.
-   Cleartext network configuration.

The Android security review should consider OWASP MASVS categories for
storage, authentication, network security, privacy, and cryptographic
practices.

------------------------------------------------------------------------

# 37. Failure Handling

## NetNest Offline

The Android app should clearly show that the appliance is unreachable.

## DNS Service Failure

The backend should detect the failure and attempt recovery where
appropriate.

## API Failure

systemd should restart the backend service where configured.

## Router Reboot

Router DNS configuration should persist.

## NetNest Reboot

Policies and configuration should remain stored.

## IP Change

The project should use DHCP reservation or equivalent stable addressing
to minimize this problem.

------------------------------------------------------------------------

# 38. Important Limitations

NetNest is a DNS-based parental-control appliance in the current
capstone architecture.

It does not guarantee protection against:

-   Manual DNS configuration.
-   DNS-over-HTTPS.
-   DNS-over-TLS.
-   VPN.
-   Proxy.
-   Cellular data.

NetNest also does not provide complete packet-level firewall enforcement
because it is not the network gateway.

These limitations must be explicitly acknowledged during project
defense.

------------------------------------------------------------------------

# 39. Why the Current Architecture Was Selected

The final architecture was selected because it provides a practical
balance between:

-   Cost.
-   Implementation complexity.
-   User experience.
-   Existing-router compatibility.
-   Centralized control.
-   Local operation.
-   Capstone feasibility.

Making NetNest the full gateway/router would provide stronger
enforcement but would also significantly increase networking complexity
and hardware requirements.

The current architecture instead focuses the capstone on the actual
parental-control product:

``` text
DNS
+
Policy
+
Schedule
+
Android Management
```

------------------------------------------------------------------------

# 40. Why Android Only

The project currently targets an Android application because:

-   It is sufficient for the capstone.
-   It reduces development scope.
-   It allows more time for networking, backend, security, and testing.
-   A web dashboard is not necessary for the current defense.
-   iOS support can be considered later.

------------------------------------------------------------------------

# 41. Development Architecture

## Backend Modules

``` text
netnest/
├── api/
├── auth/
├── devices/
├── profiles/
├── policies/
├── schedules/
├── dns/
├── activity/
├── system/
├── database/
└── tests/
```

## Android Modules

Conceptually:

``` text
ui/
data/
domain/
network/
auth/
devices/
profiles/
policies/
schedules/
activity/
settings/
```

The exact package structure may evolve during implementation without
changing the requirements.

------------------------------------------------------------------------

# 42. Development Phases

## Phase 1 --- Hardware and Linux

-   Obtain board.
-   Install Linux.
-   Configure Ethernet.
-   Establish SSH.
-   Configure stable IP.

## Phase 2 --- DNS

-   Install AdGuard Home.
-   Configure upstream DNS.
-   Test filtering.
-   Configure router DNS.

## Phase 3 --- Backend

-   FastAPI.
-   SQLite.
-   Authentication.
-   Device API.
-   Profile API.
-   Policy API.
-   Schedule API.

## Phase 4 --- Policy Integration

-   Layer 1 filtering.
-   Layer 2 policies.
-   Layer 3 schedules.
-   Activity.

## Phase 5 --- Android

-   Discovery.
-   Setup.
-   Login.
-   Dashboard.
-   Devices.
-   Profiles.
-   Policies.
-   Schedules.
-   Activity.

## Phase 6 --- Integration

-   Android ↔ API.
-   API ↔ database.
-   API ↔ DNS engine.
-   Router ↔ NetNest.
-   Device identification.

## Phase 7 --- Testing

-   Functional.
-   Security.
-   Performance.
-   Reliability.
-   User acceptance.

## Phase 8 --- Defense Preparation

-   Final hardware.
-   Final APK.
-   Controlled network.
-   Test devices.
-   Demo script.
-   Measurements.
-   Documentation.
-   Known limitations.

------------------------------------------------------------------------

# 43. Team Responsibilities

## Backend/System

-   Linux.
-   FastAPI.
-   SQLite.
-   Authentication.
-   DNS integration.
-   Policy engine.

## Android

-   Compose UI.
-   API integration.
-   Setup wizard.
-   Dashboard.
-   Devices.
-   Profiles.
-   Policies.
-   Schedules.

## Network

-   Router setup.
-   DNS behavior.
-   Device identification.
-   Network testing.
-   Performance testing.

## QA/Documentation

-   Test cases.
-   Security tests.
-   Benchmarks.
-   User testing.
-   Screenshots.
-   Defense documentation.

Team members may share responsibilities.

------------------------------------------------------------------------

# 44. Final Demonstration Scenario

The final defense should use a controlled home network.

``` text
Internet
   |
Existing Router
   |
   +---- Parent Android Phone
   |
   +---- Child Test Phone
   |
   +---- NetNest Box
```

Demonstration sequence:

1.  Show NetNest Box.
2.  Show Android app.
3.  Show NetNest discovery.
4.  Show administrator login.
5.  Show NetNest IP.
6.  Show router DNS configuration.
7.  Run DNS verification.
8.  Create child profile.
9.  Register child device.
10. Enable Layer 1 filtering.
11. Configure Layer 2 policy.
12. Configure Layer 3 bedtime/study schedule.
13. Test blocked domain.
14. Test allowed domain.
15. Test profile-specific policy.
16. Test schedule.
17. Show activity.
18. Show system status.
19. Demonstrate persistence after restart.
20. Explain limitations.

Controlled test domains should be used instead of inappropriate live
content.

------------------------------------------------------------------------

# 45. Future Commercial Version

The capstone architecture can evolve into a commercial product.

Possible future hardware:

``` text
Custom NetNest PCB
├── Stronger CPU
├── More RAM
├── Dual Ethernet
├── Secure Boot
├── Hardware Watchdog
├── Better Storage
├── Thermal Management
└── Custom Enclosure
```

Possible future software:

-   Automatic router integration.
-   Gateway mode.
-   Firewall enforcement.
-   DoH/DoT handling.
-   VPN/bypass detection.
-   iOS app.
-   Web dashboard.
-   Remote management.
-   Cloud backup.
-   Multi-home support.
-   Commercial update infrastructure.

These features are not required for the current capstone.

------------------------------------------------------------------------

# 46. Project Success Criteria

The project will be considered successful when:

### Architecture

-   Existing router remains functional.
-   NetNest operates as the local DNS control appliance.
-   Android app communicates with NetNest.

### Layer 1

-   DNS blocking works.
-   Categories work.
-   Custom domain rules work.
-   Safety filtering works.

### Layer 2

-   Devices can be managed.
-   Profiles can be created.
-   Policies can differ by profile/device.
-   Rules are applied correctly.

### Layer 3

-   Schedules can be created.
-   Active schedules change policy behavior.
-   Bedtime/study schedules work.
-   Temporary overrides work.

### Application

-   Android setup works.
-   Dashboard works.
-   Device management works.
-   Profile management works.
-   Policy management works.
-   Schedule management works.
-   Activity works.

### Security

-   Authentication works.
-   Passwords are protected.
-   Unauthorized operations fail.
-   Basic security tests pass.

### Reliability

-   Configuration survives reboot.
-   Services restart.
-   DNS remains functional under normal conditions.

### Performance

-   DNS latency is measured.
-   CPU/RAM usage is measured.
-   Thermal behavior is measured.
-   Sustained stability is measured.

------------------------------------------------------------------------

# 47. Final Technology Stack

  Area                   Final Decision
  ---------------------- -----------------------------------------
  Network architecture   Existing router + LAN-connected NetNest
  NetNest role           Local parental-control appliance
  Gateway                Existing router
  DNS                    NetNest
  Layer 1                DNS-based blocking
  Layer 2                Policy-based blocking
  Layer 3                Schedule-based blocking
  Client app             Android only
  Web app                Out of scope
  Cloud                  Not required
  Subscription           None
  OS                     Debian/Armbian-class Linux
  DNS engine             AdGuard Home
  Backend                Python + FastAPI
  Database               SQLite
  API                    REST/JSON
  Android                Kotlin + Jetpack Compose
  Secure storage         Android Keystore
  Hardware               Orange Pi One, 1GB preferred
  Storage                Existing 16GB microSD
  Network                Ethernet
  Cooling                No heatsink initially
  Prototype target       Approximately ৳4,200--৳5,000

------------------------------------------------------------------------

# 48. Final Architecture Diagram

``` text
                         INTERNET
                             |
                             v
                  +----------------------+
                  |   EXISTING ROUTER    |
                  |----------------------|
                  | Wi-Fi                |
                  | DHCP                 |
                  | NAT                  |
                  | Gateway              |
                  +----------+-----------+
                             |
              +--------------+--------------+
              |              |              |
              v              v              v
        Parent Phone    Child Phone    Other Devices
                             |
                             | DNS
                             v
                  +----------------------+
                  |     NETNEST BOX      |
                  |----------------------|
                  | Linux                |
                  | DNS Engine           |
                  | Policy Engine        |
                  | Schedule Engine      |
                  | FastAPI              |
                  | SQLite               |
                  | Activity             |
                  +----------+-----------+
                             ^
                             |
                       Local Network
                             |
                  +----------+-----------+
                  |     NETNEST APP      |
                  |    Android Only      |
                  +----------------------+
```

------------------------------------------------------------------------

# 49. Final Product Model

The complete NetNest model can be summarized as:

``` text
Existing Router
      +
NetNest Box
      +
Android App
      |
      v
--------------------------------
Layer 1 — DNS-Based Blocking
"What to block?"
--------------------------------
      |
      v
--------------------------------
Layer 2 — Policy-Based Blocking
"Who should be affected?"
--------------------------------
      |
      v
--------------------------------
Layer 3 — Schedule-Based Blocking
"When should it be active?"
--------------------------------
```

------------------------------------------------------------------------

# 50. Final Decision Record

The following decisions are locked for the current capstone:

  Decision                                 Status
  ---------------------------------------- ------------------------
  Existing router retained                 LOCKED
  NetNest connected through Ethernet LAN   LOCKED
  NetNest is not the gateway               LOCKED
  Router DNS points to NetNest             LOCKED
  Android-only parent app                  LOCKED
  Web application                          OUT OF SCOPE
  Cloud backend                            OUT OF SCOPE
  Subscription                             OUT OF SCOPE
  Layer 1 = DNS-Based Blocking             LOCKED
  Layer 2 = Policy-Based Blocking          LOCKED
  Layer 3 = Schedule-Based Blocking        LOCKED
  Linux-based SBC                          LOCKED
  AdGuard Home                             SELECTED
  FastAPI                                  SELECTED
  SQLite                                   SELECTED
  Orange Pi One                            PROTOTYPE TARGET
  1GB RAM                                  PREFERRED
  16GB microSD                             ALREADY AVAILABLE
  Dedicated heatsink                       NOT INITIALLY REQUIRED
  Custom PCB                               FUTURE
  Gateway/firewall enforcement             FUTURE
  Absolute VPN/DoH bypass prevention       NOT CLAIMED

------------------------------------------------------------------------

# 51. Final One-Sentence Definition

> **NetNest is a low-cost, local-first parental network guardian that
> uses a Linux-based Ethernet appliance to perform DNS-based blocking,
> applies those controls through device/profile-based policies,
> activates them according to schedules, and gives parents centralized
> control through an Android application while allowing the existing
> home router to remain in place.**

------------------------------------------------------------------------

# 52. Relationship to the SRS

This document describes the complete project context, solution,
architecture, features, implementation direction, hardware, testing,
limitations, and future scope.

**NetNest SRS v1.0 remains the authoritative requirements baseline.**

If a conflict appears between this documentation and the SRS:

> **The SRS requirement takes priority.**

The three-layer model is fixed:

> **Layer 1 = DNS-Based Blocking**\
> **Layer 2 = Policy-Based Blocking**\
> **Layer 3 = Schedule-Based Blocking**
