# NetNest — Research Notes

## 1. Purpose

This file records technical research and the reasoning behind major implementation choices.

It is not a requirements document.

Requirements live in SRS.md.
Project decisions live in PROJECT.md.
Implementation rules live in SPEC.md and BACKEND.md.

## 2. Network Architecture Research

The selected architecture keeps the existing router as gateway and configures NetNest as the DNS server.

This is materially simpler than making NetNest the gateway for the capstone.

The architecture depends on the router distributing the configured DNS server to clients through DHCP.

Important consequence:

> If a client does not send DNS traffic to NetNest, DNS filtering cannot reliably enforce policy for that traffic.

Therefore DNS verification is a first-class setup feature.

## 3. DNS Research

DNS filtering is appropriate for:
- domain blocking,
- category filtering,
- parental content filtering,
- safe browsing,
- safe search,
- local query logging.

DNS filtering is not equivalent to packet filtering.

Do not claim that DNS-only architecture can guarantee blocking against:
- VPN,
- manual DNS,
- DoH,
- DoT,
- proxies,
- cellular data.

## 4. Filtering Engine Decision

AdGuard Home is selected instead of writing a DNS server from scratch.

Reasons:
- mature DNS filtering,
- Linux/ARM support,
- existing filtering capabilities,
- query statistics,
- parental/safe browsing functionality,
- reduces custom protocol implementation.

NetNest remains the product layer.

## 5. Policy Architecture

The project has three conceptual layers:

```text
Layer 1: DNS
Layer 2: Policy
Layer 3: Schedule
```

This is a product abstraction, not three different network interfaces.

## 6. Device Identity Research

Client identity depends on the actual router.

Possible information:
- IP address,
- MAC/neighbor information,
- DNS client identity,
- router-specific behavior.

Do not assume that MAC address is always visible.

The final demonstration router must be tested.

## 7. Schedule Research

Scheduling must use the NetNest appliance's authoritative time.

The Android phone must not be the authority because the app may be closed or the phone clock may differ.

Cross-midnight schedules are a known edge case.

## 8. Security Research

Security priorities:
- password hashing,
- authorization,
- secure Android storage,
- network security,
- input validation,
- dependency management,
- no secrets in source.

Use OWASP MASVS as the mobile security review framework.

## 9. Hardware Research

Prototype target:
- Orange Pi One.
- 1GB preferred.
- Ethernet.
- Linux.
- microSD.

The 16GB microSD is already available.

The final hardware procurement must verify:
- exact RAM SKU,
- power connector,
- power polarity,
- Linux image compatibility.

## 10. Thermal Research

DNS/API workloads are expected to be lightweight.

Do not purchase a heatsink automatically.

Measure:
- CPU temperature,
- sustained load,
- stability.

Add passive cooling only if measurement justifies it.

## 11. Cost Research

The earlier approximately ৳3,000 complete BOM target is no longer considered reliable.

Current local board pricing places the Orange Pi One around ৳4,000 in the researched listings.

The prototype should minimize additional cost by reusing:
- existing 16GB SD card,
- Ethernet cable,
- HDMI,
- keyboard/mouse.

## 12. Hybrid Local-First Rationale

A fully cloud-controlled architecture introduces unmanageable latency for DNS and renders the product useless during ISP outages. A fully self-hosted, zero-cloud architecture is robust locally but fails to support commercial requirements like remote identity, subscription roaming, or crash telemetry without requiring parents to manage local dynamic DNS or port forwarding.

The Hybrid Local-First architecture resolves this by strictly isolating responsibilities:
- **Cloud** handles identity, pairing, and telemetry.
- **Local Box** handles DNS, policies, and schedules.
This ensures the core value (protecting children) remains resilient, while unlocking standard consumer product features.

## 13. Official/Primary References

Use primary documentation during implementation:

- Android Developers — Architecture:
  https://developer.android.com/topic/architecture

- Android Developers — Network Security Configuration:
  https://developer.android.com/privacy-and-security/security-config

- OWASP MASVS:
  https://mas.owasp.org/MASVS/

- AdGuard Home:
  https://github.com/AdguardTeam/AdGuardHome

- OpenWrt documentation:
  https://openwrt.org/docs/

- Orange Pi:
  https://www.orangepi.org/

## 14. Research Rule

When a future implementation decision depends on current:
- library APIs,
- Android versions,
- hardware availability,
- prices,
- security advisories,

the agent must verify current primary documentation before coding.

Do not treat old research notes as permanently current.
