# NetNest Research Notes --- September 2026

## Existing Technology

Pi-hole validates network-wide DNS sinkhole filtering on Linux hardware.
OpenWrt documents DNS filtering, firewall/site blocking, MAC/IP
restrictions and time controls. Cloudflare 1.1.1.1 for Families
validates public DNS filtering and illustrates DoH/DoT considerations.

## Technical Limitation

DNS is an enforcement point, not full traffic inspection. Potential
bypasses include manual DNS, DoH, DoT, VPN, proxy/Tor, IPv6 paths and
mobile data. Layer 1 is therefore not advertised as bypass-proof; Layer
2 addresses stronger enforcement.

## Hardware

Linux is the lower-risk platform for Guard/API/database/networking
validation. The academic prototype targets approximately **BDT 3,000
maximum hardware cost**.

ESP32-S3 provides dual-core LX7 up to 240 MHz, 512 KB SRAM, 2.4 GHz
Wi-Fi, BLE, and flash/PSRAM variants. It is attractive for embedded cost
reduction but does not provide a Linux user-space environment. Any
embedded port must be benchmark-driven.

Hardware selection must consider actual local price, RAM, CPU,
persistent storage, networking, power, thermal behavior, availability
and software support.

## Prototype vs Commercial BOM

Prototype uses readily available development hardware. A future
commercial product may use custom PCB, optimized components, integrated
power/networking, enclosure, manufacturing and secure provisioning.
Custom PCB may reduce unit BOM at sufficient volume, but this must be
validated with quotations.

## Commercial Hypothesis

A BDT 3,000 target COGS and BDT 5,000 possible retail price is an
initial hypothesis, not guaranteed profit.

Illustrative: - Retail: BDT 5,000 - Target COGS: BDT 3,000 - Gross
contribution: BDT 2,000 - Gross margin: 40%

Additional costs include assembly, enclosure, packaging, shipping,
payment fees, warranty, support, maintenance, update infrastructure,
relay/cloud costs and marketing.

## Differentiation Hypothesis

NetNest should not claim a new parental-control category. Its
differentiation hypothesis is Bangladesh-focused affordability,
local-first operation, dedicated appliance, simple parent UX,
network-wide control, subscription-free core, and a custom-PCB
commercialization path.

## Research Questions

-   Manual DNS bypass?
-   DoH/DoT behavior?
-   IPv6 bypass?
-   VPN/proxy behavior?
-   MAC randomization?
-   Guard crash/recovery?
-   Upstream DNS failure?
-   Remote authentication failure?
-   Actual DNS latency/throughput/concurrency?
-   Actual hardware RAM/CPU/thermal behavior?

## Sources

Pi-hole: https://docs.pi-hole.net/ OpenWrt:
https://openwrt.org/docs/guide-user/firewall/fw3_configurations/fw3_parent_controls
Cloudflare 1.1.1.1: https://developers.cloudflare.com/1.1.1.1/
Cloudflare Families: https://developers.cloudflare.com/1.1.1.1/setup/
Raspberry Pi Zero 2 W product brief:
https://pip-assets.raspberrypi.com/categories/584-raspberry-pi-zero-2-w/documents/RP-008359-DS-1-raspberry-pi-zero-2-w-product-brief.pdf
ESP32-S3:
https://documentation.espressif.com/esp32-s3-wroom-2_datasheet_en.html
RFC 7858: https://www.rfc-editor.org/rfc/rfc7858.html FTC COPPA
guidance:
https://www.ftc.gov/business-guidance/privacy-security/verifiable-parental-consent-childrens-online-privacy-rule
