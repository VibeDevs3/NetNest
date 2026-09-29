# NetNest — Self-Hosted Parental Network Guardian

## 1. Project Overview

NetNest is a local-first home-network parental-control appliance. The capstone implementation (Layer 1) is a working prototype that sits on a household LAN, provides controlled DNS resolution, identifies local devices, applies per-device policies, schedules access, and exposes a parent management interface. Layer 2 defines the architecture and engineering roadmap required to evolve the prototype into a commercially deployable product.

**Tagline:** A Safer Internet, Right at Home.

### Core product model

```text
Parent App / Local Dashboard
            |
         Local API
            |
+---------------------------+
|       NetNest Box         |
|                           |
|  NetNest Guard            |
|   - DNS service            |
|   - Policy engine          |
|   - Blocklists             |
|   - Scheduler              |
|   - Device registry        |
|   - Audit/event log        |
|                           |
|  Config DB                |
+-------------+-------------+
              |
          Home LAN
       /      |       \
   Phone    Tablet    Laptop
              |
           Internet
```

## 2. Research Basis

Existing systems demonstrate that local DNS filtering is practical. Pi-hole describes itself as a DNS sinkhole running on Linux hardware and supports network-wide blocking without client-side software. OpenWrt documents both DNS-based filtering and firewall/time-based parental-control approaches. Cloudflare 1.1.1.1 for Families demonstrates public DNS filtering for malware and adult-content categories. These establish that the core technical mechanism is proven; NetNest's differentiation is productization around a simple dedicated appliance, local-first administration, per-device family policies, and an affordable capstone-to-commercial path.

DNS filtering has important limits. DoH encrypts DNS queries between a client and resolver, and DoT provides encrypted DNS over TLS. A client using its own DoH/DoT endpoint, VPN, proxy, mobile data, or other path can bypass a simple LAN DNS policy. Layer 1 therefore explicitly does **not** promise complete bypass resistance.

Hardware research indicates two useful prototype classes. Raspberry Pi Zero 2 W provides a 1 GHz quad-core 64-bit Cortex-A53-class SoC, 512 MB RAM, Wi-Fi, USB 2.0 OTG and a 5 V supply requirement. ESP32-S3 provides 2.4 GHz 802.11b/g/n, Bluetooth LE, dual-core LX7 up to 240 MHz, 512 KB SRAM, and optional PSRAM/flash on modules. The ESP32-S3 is attractive for a low-cost embedded prototype but has far less system memory and general-purpose OS capability than a Linux SBC. Therefore the architecture should keep the Guard interfaces portable so the prototype can be validated on Linux first and then experimentally ported to ESP32-S3 if feasible.

## 3. Goals

### Layer 1 — Capstone prototype

The prototype must demonstrate:

1. NetNest Box connected to a real home router/LAN.
2. NetNest Guard operating as a local DNS service.
3. Device discovery/registration using IP, MAC, DHCP/hostname information where available.
4. Parent-defined allow/block rules.
5. Category/service/domain blocking using curated lists.
6. Per-device policies.
7. Time schedules.
8. Persistent configuration.
9. Local parent dashboard/app communication through an authenticated API.
10. Basic DNS query/event logs for troubleshooting and demo purposes.
11. Repeatable automated tests and a documented hardware test procedure.

### Layer 2 — Commercial roadmap

Layer 2 is primarily architecture and selected proof-of-concepts, not a requirement to finish every commercial feature in the capstone. It covers:

- Production-grade hardware/PCB/enclosure.
- Secure boot and signed updates.
- OTA software/firmware update pipeline.
- Stronger DNS-bypass mitigation and encrypted-DNS handling.
- IPv6-first/dual-stack enforcement.
- Optional gateway/firewall enforcement.
- Remote management.
- Outside-home protection via VPN/relay architecture.
- Cloud service only where it adds clear value.
- Production mobile app and account/family model.
- Privacy-preserving telemetry/diagnostics.
- Manufacturing, warranty, support, and lifecycle management.

## 4. Non-Goals for Layer 1

- Protecting devices while they are on mobile data.
- Full remote access from outside the home.
- Full VPN client/server deployment.
- Deep packet inspection.
- Inspecting HTTPS page contents.
- Individual-video content moderation on YouTube/Facebook/etc.
- AI content moderation.
- Replacing the household router.
- Claiming 100% bypass-proof filtering.
- Production certification or mass manufacturing.

## 5. Functional Requirements

### FR-01 Device discovery

NetNest shall discover active LAN clients using DHCP lease data, ARP/neighbour information, or platform-equivalent mechanisms.

### FR-02 Device registry

A parent shall be able to rename a discovered device and assign it to a family profile.

### FR-03 Policy assignment

A policy shall be assignable to one device or family profile.

### FR-04 Domain blocking

The Guard shall return a block response for domains present in an active deny rule/list.

### FR-05 Allow rules

Explicit allow rules shall override lower-priority category/blocklist rules according to a documented precedence model.

### FR-06 Category/service blocking

The system shall support at least a small curated set of categories/services suitable for a capstone demonstration.

### FR-07 Scheduling

A policy shall support weekly time windows such as bedtime/offline periods.

### FR-08 Upstream resolution

Allowed DNS queries shall be forwarded to a configurable upstream resolver.

### FR-09 Cache

The DNS layer should cache responses where technically appropriate to reduce latency and upstream load.

### FR-10 Dashboard

The management UI shall display device status, active policy, filtering state, and basic events.

### FR-11 Authentication

Administrative API access shall require authentication. Secrets must not be hard-coded into source control.

### FR-12 Persistence

Policies, device names, schedules, and essential configuration shall survive service restart.

### FR-13 Audit/events

The system shall retain a bounded local event log sufficient to diagnose filtering behavior without collecting unnecessary browsing history.

### FR-14 Recovery

A documented reset/recovery procedure shall restore a known-good configuration.

### FR-15 Update design

The architecture shall leave a clear path for signed update packages in Layer 2.

## 6. Non-Functional Requirements

- **Performance:** normal DNS decisions should be fast enough for ordinary household browsing; target p95 local decision latency should be measured rather than assumed.
- **Reliability:** Guard should recover automatically after a process/service restart.
- **Privacy:** data should remain local by default; do not store full browsing histories unless a future requirement explicitly justifies it.
- **Security:** least privilege, authenticated administration, input validation, secure secret storage, and no debug credentials in production builds.
- **Usability:** a parent should be able to discover a device and apply a policy without networking expertise.
- **Maintainability:** DNS, policy engine, API, persistence, and UI should have clean interfaces.
- **Portability:** Guard policy logic should not be tightly coupled to a specific hardware platform.

## 7. Reference Architecture

### Layer 1 logical components

```text
NetNest Box
|
+-- Network adapter / LAN interface
+-- Device Discovery
|     +-- DHCP/lease reader
|     +-- ARP/neighbour reader
|     +-- device registry
|
+-- NetNest Guard
|     +-- DNS listener
|     +-- policy evaluator
|     +-- category matcher
|     +-- scheduler
|     +-- cache
|     +-- upstream resolver client
|     +-- event logger
|
+-- Local API
|     +-- authentication
|     +-- device endpoints
|     +-- policy endpoints
|     +-- schedule endpoints
|     +-- status/events endpoints
|
+-- Config DB
|     +-- devices
|     +-- profiles
|     +-- policies
|     +-- schedules
|     +-- settings
+-- Management UI
```

### Recommended prototype deployment

For the first integration test, use a Linux SBC or Linux host as the NetNest Box and place it on the same LAN as the test clients. This reduces embedded debugging risk and lets the team validate the protocol and policy model before optimizing hardware.

A second hardware track can test ESP32-S3 feasibility after the core Guard contract is stable.

## 8. DNS Decision Model

```text
DNS Query(device, qname, qtype)
        |
        v
Identify device
        |
        v
Load effective policy
        |
        +---- scheduled block? ---- YES ---> BLOCK
        |
        +---- explicit allow? ------ YES ---> ALLOW
        |
        +---- explicit deny? ------- YES ---> BLOCK
        |
        +---- category deny? ------- YES ---> BLOCK
        |
        +---- service deny? -------- YES ---> BLOCK
        |
        +-------------------------------> UPSTREAM
```

The exact precedence must be frozen in `SPEC.md` and covered by unit tests. A reasonable default is: emergency/system block > schedule block > explicit allow > explicit deny/category rules, but the implementation team may choose a different deterministic model and document it. The key requirement is consistency and testability.

## 9. Data Model

Suggested relational/SQLite model:

- `devices(id, mac, ip, hostname, display_name, profile_id, first_seen, last_seen, status)`
- `profiles(id, name, enabled)`
- `policies(id, profile_id, enabled, default_action, created_at, updated_at)`
- `policy_rules(id, policy_id, type, value, action, priority)`
- `schedules(id, profile_id, weekday_mask, start_time, end_time, action)`
- `settings(key, value)`
- `events(id, timestamp, device_id, event_type, domain_hash_or_domain, result, metadata)`

For privacy, storing only what the prototype needs is preferred. If domains are stored, define retention and a clear local-only purpose.

## 10. API Shape

Example REST resources:

```text
GET    /api/v1/status
GET    /api/v1/devices
POST   /api/v1/devices/{id}/name
GET    /api/v1/profiles
POST   /api/v1/profiles
GET    /api/v1/policies
POST   /api/v1/policies
PUT    /api/v1/policies/{id}
GET    /api/v1/schedules
POST   /api/v1/schedules
GET    /api/v1/events
POST   /api/v1/auth/login
POST   /api/v1/auth/logout
```

The UI should never directly manipulate the database.

## 11. Hardware Engineering

### Prototype A — Linux SBC

Recommended for the first working appliance prototype because it can run a conventional Linux networking stack and established DNS/server software. Raspberry Pi Zero 2 W is a compact reference platform with 512 MB RAM and 2.4 GHz Wi-Fi; however, its single USB 2.0 OTG interface and wireless-only networking can make a production-like gateway topology awkward. An Ethernet-capable SBC or USB Ethernet adapter may be preferable for a wired test rig.

Prototype hardware should include:

- SBC
- stable 5 V power supply sized for the selected board
- microSD/eMMC as applicable
- Ethernet interface or USB Ethernet for deterministic LAN testing
- enclosure or 3D-printed case
- status LED(s)
- optional reset button
- optional small OLED only if it improves setup/debugging

### Prototype B — ESP32-S3 feasibility

ESP32-S3 is a compelling low-cost embedded candidate because it provides Wi-Fi, BLE, dual-core processing, and optional PSRAM/flash. However, it lacks the general-purpose memory/storage/process model of Linux. Do not assume it can host every Linux-oriented component. Benchmark actual RAM usage, concurrent DNS clients, rule-list size, cache size, TLS requirements, logging, and OTA footprint.

ESP32-S3 experimental target:

- ESP-IDF
- station mode for connecting to the home router
- optional SoftAP for setup only if needed
- lightweight DNS server implementation
- compact rule store
- NVS/flash configuration
- watchdog and recovery
- OTA design proof-of-concept

If the ESP32 prototype cannot meet memory/performance/reliability targets, retain the Linux SBC architecture for the capstone and document ESP32 as a low-cost future hardware research path.

### Production hardware direction — Layer 2

A commercial unit should likely move toward:

- custom PCB
- reliable Ethernet/Wi-Fi topology appropriate to the chosen deployment model
- protected power input
- ESD considerations
- secure boot capability
- hardware watchdog
- factory provisioning
- serial/JTAG disabled or locked in production
- signed firmware/software
- enclosure thermal and RF validation
- local regulatory/certification review before sale

## 12. Hardware Topology Decision

The easiest Layer 1 topology is **DNS appliance on the existing router LAN**:

```text
ISP
 |
Router/Wi-Fi AP
 |
+---- NetNest Box
 |
+---- Child Phone
+---- Parent Phone
+---- Laptop
```

This topology avoids replacing the router. It requires the router/DHCP configuration to make NetNest the DNS server, or the test network can be configured manually. A stronger Layer 2 gateway topology can place NetNest inline or make it the network gateway, improving enforcement but greatly increasing networking complexity.

## 13. Security Threat Model

Threats to document and test:

1. Child changes DNS to a public resolver.
2. Browser enables DoH.
3. Device uses DoT.
4. Device uses a VPN.
5. Device uses a proxy/Tor.
6. Device switches to mobile data.
7. IPv6 bypasses IPv4-only enforcement.
8. MAC randomization changes device identity.
9. Parent credentials are stolen.
10. Local attacker accesses the management API.
11. Malicious or malformed DNS queries exhaust resources.
12. Corrupt update package is installed.

Layer 1 mitigation should prioritize authenticated management, deterministic policy behavior, device identity handling, safe defaults, and clear documentation of bypass limitations. Layer 2 should investigate gateway enforcement, encrypted-DNS policy, IPv6 enforcement, secure boot, signed updates, and VPN/remote routing.

## 14. Testing Strategy

### Unit tests

- domain matching
- wildcard/subdomain matching
- rule precedence
- schedule evaluation
- policy serialization
- device identity mapping
- DNS response generation

### Integration tests

- client → NetNest DNS → upstream
- blocked domain
- allowed domain
- device-specific rule
- schedule transition
- restart and persistence
- multiple clients
- cache behavior

### Hardware tests

- boot/reboot
- power-cycle recovery
- LAN connectivity
- Wi-Fi stability if wireless is used
- sustained DNS query load
- flash/database integrity
- thermal observation
- reset/recovery

### Security tests

- invalid credentials
- API authorization
- malformed requests
- DNS bypass attempts
- DoH/DoT observation
- IPv6 behavior
- unauthorized local API access

### Capstone acceptance demo

1. Connect NetNest Box to test router.
2. Connect a child phone to Wi-Fi.
3. Discover phone in NetNest.
4. Rename it.
5. Apply a blocking policy.
6. Demonstrate a blocked domain/service.
7. Demonstrate an allowed domain.
8. Configure bedtime schedule.
9. Demonstrate schedule enforcement.
10. Restart NetNest and show policy persistence.
11. Show event/status information.
12. Explain known limitations and bypass paths.

## 15. Success Metrics

Use measurable targets instead of vague claims:

- Device discovery success rate in the test LAN.
- DNS decision p50/p95 latency.
- Maximum tested concurrent clients.
- Maximum tested rule count.
- Policy persistence after N restarts/power cycles.
- Schedule accuracy.
- Block/allow test accuracy over a curated test set.
- Recovery time after service failure.
- RAM/flash/storage utilization on target hardware.
- False-positive rate in the curated allow/block test set.

## 16. Commercialization Principles

Layer 2 should not simply add features. It should validate a product thesis:

- parents want simple setup;
- local processing/privacy is valuable;
- subscription-free core control is commercially viable;
- hardware BOM + assembly + warranty + support can fit the target market;
- the product can be maintained securely for years.

A future business model must account for COGS, PCB/assembly, enclosure, power supply, shipping, payment fees, warranty replacements, support, software maintenance, update infrastructure, and any cloud/relay costs.

## 17. Research and Design Conclusions

1. DNS filtering is technically proven and appropriate for a capstone prototype.
2. DNS filtering is not equivalent to full traffic/content filtering.
3. Existing open-source and commercial products validate the category, so NetNest must differentiate through product simplicity, local-first operation, affordability, and family UX rather than claiming novel DNS technology.
4. Linux SBC is the lower-risk route to a working prototype.
5. ESP32-S3 should be treated as a measured feasibility track, not a hard requirement until resource benchmarks succeed.
6. A gateway/firewall architecture is a Layer 2 hardening path, not the initial MVP topology.
7. Outside-home/mobile-data protection belongs in Layer 2.

## 18. Primary References

- Pi-hole documentation: https://docs.pi-hole.net/
- OpenWrt parental controls: https://openwrt.org/docs/guide-user/firewall/fw3_configurations/fw3_parent_controls
- Cloudflare 1.1.1.1: https://developers.cloudflare.com/1.1.1.1/
- Cloudflare Families: https://developers.cloudflare.com/1.1.1.1/setup/
- Raspberry Pi Zero 2 W product brief: https://pip-assets.raspberrypi.com/categories/584-raspberry-pi-zero-2-w/documents/RP-008359-DS-1-raspberry-pi-zero-2-w-product-brief.pdf
- ESP32-S3 documentation: https://documentation.espressif.com/esp32-s3-wroom-2_datasheet_en.html
- RFC 7858 (DNS over TLS): https://www.rfc-editor.org/rfc/rfc7858.html
- FTC COPPA guidance: https://www.ftc.gov/business-guidance/privacy-security/verifiable-parental-consent-childrens-online-privacy-rule

## 19. Engineering Rule

Do not let the mobile UI drive the architecture. The network enforcement engine is the core product. The UI is a client of the local API, and the API is a client of the policy/configuration layer. Hardware must be replaceable without rewriting policy semantics.
