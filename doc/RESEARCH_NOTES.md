# NetNest Research Notes — September 2026

## Existing technology evidence

Pi-hole documents network-wide DNS sinkhole filtering running on Linux hardware without client-side software. This validates the local DNS appliance pattern.

OpenWrt documents DNS-based filtering, firewall-based site blocking, MAC/IP-specific restrictions, and time restrictions. It also notes that IP blacklists can become stale and that proxies/Tor can circumvent some IP-based restrictions.

Cloudflare documents 1.1.1.1 for Families, which blocks DNS queries associated with malware and optionally adult content. It also documents DoH and DoT, illustrating why encrypted DNS changes the enforcement problem.

## Hardware evidence

Raspberry Pi Zero 2 W:
- 1 GHz quad-core 64-bit Arm Cortex-A53-class processor
- 512 MB LPDDR2
- 2.4 GHz 802.11b/g/n Wi-Fi
- Bluetooth 4.2/BLE
- USB 2.0 OTG
- microSD
- 5 V, 2.5 A product brief power specification

ESP32-S3:
- dual-core Xtensa LX7 up to 240 MHz
- 512 KB SRAM
- 2.4 GHz 802.11b/g/n
- Bluetooth LE
- module variants with substantial flash/PSRAM options
- embedded/RTOS-style architecture rather than a Linux user-space environment

## Engineering implication

Use Linux as the low-risk validation platform for the complete Guard/API/database stack. Use ESP32-S3 as a bounded embedded feasibility experiment. Keep the policy engine independent from platform-specific networking/storage APIs.

## Security implication

DNS-only filtering is a control point, not full traffic inspection. A browser/client can use DoH, a device can use DoT, VPN/proxy/Tor, or another network path. Layer 2 must therefore consider enforcement at the gateway and/or device level if commercial robustness is required.

## Privacy implication

The product should minimize collection. For the capstone, local bounded event logs are enough. A commercial system should have explicit retention, deletion, diagnostics, and telemetry decisions before collecting browsing-related data.

## Sources

1. Pi-hole docs — https://docs.pi-hole.net/
2. OpenWrt parental controls — https://openwrt.org/docs/guide-user/firewall/fw3_configurations/fw3_parent_controls
3. Cloudflare 1.1.1.1 — https://developers.cloudflare.com/1.1.1.1/
4. Cloudflare setup/Families — https://developers.cloudflare.com/1.1.1.1/setup/
5. Raspberry Pi Zero 2 W product brief — https://pip-assets.raspberrypi.com/categories/584-raspberry-pi-zero-2-w/documents/RP-008359-DS-1-raspberry-pi-zero-2-w-product-brief.pdf
6. Espressif ESP32-S3 documentation — https://documentation.espressif.com/esp32-s3-wroom-2_datasheet_en.html
7. RFC 7858 DNS over TLS — https://www.rfc-editor.org/rfc/rfc7858.html
8. FTC COPPA guidance — https://www.ftc.gov/business-guidance/privacy-security/verifiable-parental-consent-childrens-online-privacy-rule
