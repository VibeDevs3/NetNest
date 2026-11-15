# NetNest Lite — ESP32 Parental Control Appliance

> **Codename:** NetNest Lite  
> **Target Retail Price (Bangladesh):** ৳999 – ৳1,299 BDT (~$9 – $12 USD)  
> **Hardware Cost (BOM):** ~৳350 – ৳450 BDT (~$3.50 – $4.50 USD)  
> **Gross Margin:** ~60% – 65%  
> **Status:** Research & Architecture Specification  

---

## 1. Executive Summary

NetNest Lite is an ultra-low-cost, dedicated hardware parental control appliance designed specifically for emerging markets such as Bangladesh. 

While the flagship **NetNest Pro** runs on a full Linux Single Board Computer (Debian, Python FastAPI, SQLite, AdGuard Home), its hardware cost (৳6,000 – ৳10,000+ BDT due to global/local RAM and silicon import inflation) creates a severe barrier to mass adoption in households where the primary home Wi-Fi router cost only ৳1,500 – ৳2,500 BDT.

**NetNest Lite** solves this economic barrier by re-architecting the core parental-control engine onto a sub-৳300 ESP32 microcontroller:
- **Direct DNS Interception:** Microsecond-latency UDP port 53 DNS resolver running on bare metal FreeRTOS / lwIP.
- **Granular Per-Device Control:** Automatically detects client IP (`udp.remoteIP()`) on every DNS query. Parents toggle protection ON for child devices and OFF for parent and guest devices.
- **Custom Domain Blacklist:** Instant blocking of high-friction domains (TikTok, YouTube, Facebook, adult sites, gaming servers).
- **Bedtime & Downtime Scheduling:** Built-in SNTP real-time clock syncing with Bangladesh Standard Time (UTC+6) for automatic evening internet cutoff per child device.
- **Zero Heavy OS Overhead:** Boots in 1.5 seconds, consumes under 1 Watt (runs directly from the home router's USB port), and is immune to SD card filesystem corruption from frequent power outages/load-shedding.

---

## 2. Product Lineup: Lite vs. Pro

| Feature / Dimension | NetNest Lite (ESP32) | NetNest Pro (Linux SBC) |
| :--- | :--- | :--- |
| **Target Retail Price** | **৳999 – ৳1,299 BDT** | **৳6,500 – ৳9,500 BDT** |
| **Hardware BOM** | ~৳380 BDT ($3.50 USD) | ~৳6,500 BDT ($60 USD) |
| **Compute Core** | ESP32 Dual-Core Xtensa 240MHz | Quad-Core ARM Cortex-A53 / A55 |
| **RAM / Storage** | 520 KB SRAM / 4MB SPI Flash | 1GB–2GB RAM / 16GB–32GB eMMC or MicroSD |
| **Power Consumption** | < 1W (Runs off router USB port) | 5W – 10W (Requires dedicated 5V 3A brick) |
| **Boot Time** | **1.5 seconds** (Instant recovery after load-shedding) | 35 – 50 seconds (Linux OS initialization) |
| **Filesystem Durability** | LittleFS / NOR SPI Flash (Wear-leveling, no corruption) | Ext4 on SD card (Risk of corruption on hard power loss) |
| **DNS Filtering Engine** | Native C++ Async UDP Resolver | AdGuard Home Engine |
| **Filter Rule Capacity** | 200–500 custom domains + 5k Bloom filter | 500,000+ Pi-hole/AdGuard regex lists |
| **Per-Device Toggle** | **Yes** (Client IP-based allow/block) | **Yes** (Client IP/MAC tags + Profiles) |
| **Schedule / Bedtime** | **Yes** (SNTP UTC+6 clock per device) | **Yes** (Context-aware: Study Mode, Bedtime, Bonus Time) |
| **Historical Logs** | Live stats + last 50 blocked queries | 30-day deep SQLite analytics |
| **Target Audience** | Mass-market families across Bangladesh | Tech enthusiasts, schools, small offices |

---

## 3. Repository Documentation Map

All research, hardware designs, firmware specs, and roadmaps are organized under this directory:

- [01_RESEARCH_AND_FEASIBILITY.md](docs/01_RESEARCH_AND_FEASIBILITY.md): Deep technical feasibility analysis (networking, packet parsing, memory budgeting, SNTP, router DHCP).
- [02_BOM_AND_COST_ANALYSIS.md](docs/02_BOM_AND_COST_ANALYSIS.md): Component pricing, local sourcing (Dhaka Patuatuly/Nawabpur vs Shenzhen), enclosure, assembly, and financial margins.
- [03_FIRMWARE_ARCHITECTURE.md](docs/03_FIRMWARE_ARCHITECTURE.md): Dual-core FreeRTOS architecture, lwIP socket loops, LittleFS storage, and fail-safe watchdogs.
- [04_API_SPECIFICATION.md](docs/04_API_SPECIFICATION.md): Micro REST API contract (`/api/v1/health`, `/api/v1/devices`, `/api/v1/policies`, `/api/v1/schedules`) compatible with NetNest Android app.
- [05_ANDROID_INTEGRATION_GUIDE.md](docs/05_ANDROID_INTEGRATION_GUIDE.md): How the Android app auto-detects NetNest Lite via mDNS and renders the streamlined parental UI.
- [PLAN.md](PLAN.md): Complete vertical-slice implementation plan with acceptance criteria and checkpoints.
- [TODO.md](TODO.md): Actionable tracking checklist.

---

## 4. How It Works on the Home Network

```
                                  [Home Wi-Fi Router]
                       (DHCP Primary DNS set to: 192.168.0.200)
                                       │
        ┌──────────────────────────────┼──────────────────────────────┐
        │                              │                              │
[Child's Phone]                [Parent's Phone]               [Guest Device]
(192.168.0.105)                (192.168.0.102)                (192.168.0.118)
        │                              │                              │
        │ DNS Query                    │ DNS Query                    │ DNS Query
        ▼                              ▼                              ▼
 ────────────────────────────────────────────────────────────────────────────
                     [NetNest Lite (ESP32 @ 192.168.0.200)]
   1. Read clientIP = udp.remoteIP()
   2. Check Protection Table:
      - 192.168.0.105 (Child)  ➔ PROTECTED ➔ Check Blocklist + Bedtime Clock
                                             - Matched 'tiktok.com' ➔ Reply 0.0.0.0 (BLOCKED)
                                             - Bedtime Active (10PM) ➔ Reply 0.0.0.0 (BLOCKED)
      - 192.168.0.102 (Parent) ➔ UNPROTECTED ➔ Forward to 1.1.1.1 (ALLOWED)
      - 192.168.0.118 (Guest)  ➔ DEFAULT BYPASS ➔ Forward to 1.1.1.1 (ALLOWED)
 ────────────────────────────────────────────────────────────────────────────
```
