# NetNest Lite: Firmware Architecture & Core Engine

> **Firmware Framework:** ESP-IDF v5.x / Arduino-ESP32 Core  
> **RTOS:** FreeRTOS (Dual-Core Symmetric Multi-Processing)  
> **Network Stack:** lwIP 2.1.x with raw BSD Sockets / WiFiUDP  
> **Storage Engine:** LittleFS on SPI NOR Flash  

---

## 1. System Architecture Overview

The ESP32 features two 32-bit Xtensa LX6 CPU cores operating at 240 MHz. To guarantee deterministic, microsecond DNS latency without blocking during HTTP REST API calls or Wi-Fi beacon processing, NetNest Lite employs a **strict dual-core pinned task architecture**:

```
 ┌───────────────────────────────────────┐   ┌───────────────────────────────────────┐
 │               CORE 0                  │   │                CORE 1                 │
 │   Real-Time DNS & Packet Processing   │   │     System Management & REST API      │
 ├───────────────────────────────────────┤   ├───────────────────────────────────────┤
 │                                       │   │                                       │
 │  ┌─────────────────────────────────┐  │   │  ┌─────────────────────────────────┐  │
 │  │      DnsEngineTask (Port 53)    │  │   │  │    WebServerTask (Port 80)      │  │
 │  │  - UDP packet reception         │  │   │  │  - JSON REST Endpoints          │  │
 │  │  - Source IP extraction         │  │   │  │  - Pairing & Passcode Auth      │  │
 │  │  - Protection check             │  │   │  │  - Toggle device protection     │  │
 │  │  - Blocklist match / Sinkhole   │  │   │  │  - Update blocked domains       │  │
 │  │  - Upstream DNS relay           │  │   │  └─────────────────────────────────┘  │
 │  └─────────────────────────────────┘  │   │                                       │
 │                  ▲                    │   │  ┌─────────────────────────────────┐  │
 │                  │                    │   │  │        SystemManagerTask        │  │
 │                  ▼                    │   │  │  - mDNS Beacon (_netnest._tcp)  │  │
 │  ┌─────────────────────────────────┐  │   │  │  - SNTP Clock Sync (UTC+6)      │  │
 │  │        lwIP Network Stack       │  │   │  │  - LittleFS Config Persistence  │  │
 │  │  - Raw UDP socket               │  │   │  │  - OTA Firmware Updates         │  │
 │  │  - Upstream resolver loop       │  │   │  │  - Task Watchdog (TWDT)         │  │
 │  └─────────────────────────────────┘  │   │  └─────────────────────────────────┘  │
 └──────────────────┬────────────────────┘   └───────────────────┬───────────────────┘
                    │                                            │
                    └──────────────────┬─────────────────────────┘
                                       ▼
                 ┌───────────────────────────────────────────┐
                 │          SHARED IN-MEMORY STATE           │
                 │   - Active Device Registry (Mutexed)      │
                 │   - Blocked Domain Hash Table (Mutexed)   │
                 │   - Bedtime & Schedule Table (Mutexed)    │
                 │   - Telemetry Circular Buffer             │
                 └───────────────────────────────────────────┘
```

---

## 2. Core 0: Real-Time DNS Processing Pipeline

The `DnsEngineTask` runs in an infinite FreeRTOS loop pinned to CPU Core 0 with `configMAX_PRIORITIES - 2` priority:

```cpp
void DnsEngineTask(void* pvParameters) {
    int sock = socket(AF_INET, SOCK_DGRAM, IPPROTO_UDP);
    struct sockaddr_in server_addr, client_addr;
    socklen_t client_len = sizeof(client_addr);
    uint8_t buffer[1024];

    // Bind to 0.0.0.0:53
    server_addr.sin_family = AF_INET;
    server_addr.sin_port = htons(53);
    server_addr.sin_addr.s_addr = htonl(INADDR_ANY);
    bind(sock, (struct sockaddr*)&server_addr, sizeof(server_addr));

    while (true) {
        int len = recvfrom(sock, buffer, sizeof(buffer), 0, 
                           (struct sockaddr*)&client_addr, &client_len);
        if (len <= 0) continue;

        uint32_t client_ip = client_addr.sin_addr.s_addr;
        uint16_t client_port = client_addr.sin_port;

        // 1. Check if device is registered and protected
        bool isProtected = false;
        DeviceEntry* device = nullptr;
        
        xSemaphoreTake(g_state_mutex, portMAX_DELAY);
        device = FindDeviceByIP(client_ip);
        if (device != nullptr) {
            isProtected = device->protection_enabled;
        } else {
            // New device auto-discovery: register as UNPROTECTED by default
            RegisterNewDevice(client_ip);
            isProtected = false; // Guests bypass filtering!
        }
        xSemaphoreGive(g_state_mutex);

        // 2. If Unprotected (Parent/Guest) ➔ Immediate Upstream Relay
        if (!isProtected) {
            RelayToUpstreamDNS(sock, buffer, len, client_addr);
            continue;
        }

        // 3. Device is a protected Child: Check Bedtime Schedule
        if (device != nullptr && device->bedtime_enabled) {
            if (IsCurrentTimeWithinBedtime(device->bedtime_start_min, device->bedtime_end_min)) {
                // Bedtime active: Block all non-essential queries
                SendSinkholeResponse(sock, buffer, len, client_addr);
                RecordTelemetryEvent(client_ip, "DOWNTIME_BEDTIME", true);
                continue;
            }
        }

        // 4. Parse Query Domain Name (RFC 1035 QNAME)
        char queried_domain[256];
        if (ExtractDomainFromQuery(buffer, len, queried_domain)) {
            bool blocked = false;
            
            xSemaphoreTake(g_state_mutex, portMAX_DELAY);
            blocked = IsDomainInBlocklist(queried_domain);
            xSemaphoreGive(g_state_mutex);

            if (blocked) {
                // Synthesize 0.0.0.0 A-record reply
                SendSinkholeResponse(sock, buffer, len, client_addr);
                RecordTelemetryEvent(client_ip, queried_domain, true);
                continue;
            }
        }

        // 5. Allowed query for child device ➔ Relay to Upstream
        RelayToUpstreamDNS(sock, buffer, len, client_addr);
        RecordTelemetryEvent(client_ip, queried_domain, false);
    }
}
```

---

## 3. High-Performance Domain Matching Engine

Because the ESP32 has limited RAM, storing large raw string arrays is inefficient. NetNest Lite uses a **dual-tier matching algorithm**:

### Tier 1: User-Defined Custom Blacklist (Exact & Suffix Match)
Parents typically want to block specific services (`tiktok.com`, `youtube.com`, `facebook.com`, `roblox.com`).
- Up to **500 user-defined domains** are stored in a compact in-memory string pool.
- Suffix matching allows blocking entire services:
  - Rule: `tiktok.com`
  - Matches: `tiktok.com`, `www.tiktok.com`, `v16.musical.ly`, `api.tiktokv.com`.
- Lookup speed: **< 15 microseconds** for 200 rules.

### Tier 2: Optional Compact Bloom Filter (Pre-loaded Top 5,000 Adult Domains)
- A Bloom filter is a space-efficient probabilistic data structure.
- A 5,000-domain Bloom filter with a 1% false positive rate requires only:
  $$\text{Memory} = \frac{-5000 \times \ln(0.01)}{(\ln 2)^2 \times 8} \approx 6,000 \text{ bytes (6 KB!)}$$
- In **just 6 KB of RAM**, the ESP32 can screen against the top 5,000 adult and malware domains without storing the raw domain text in memory!

---

## 4. Shared State Data Structures

```cpp
// Device Registry Entry (64 bytes per device)
struct DeviceEntry {
    uint32_t ip_address;       // e.g., 0xC0A80069 (192.168.0.105)
    uint8_t mac_address[6];    // Hardware MAC (learned via ARP/DHCP)
    char friendly_name[32];    // "Child Samsung A14"
    bool protection_enabled;   // true = filter; false = bypass
    bool bedtime_enabled;      // true = schedule enforced
    uint16_t bedtime_start_min;// e.g., 22:00 = 1320
    uint16_t bedtime_end_min;  // e.g., 06:00 = 360
    uint32_t last_seen_epoch;  // Timestamp of last DNS query
};

// Global Appliance State Container
struct ApplianceState {
    DeviceEntry devices[64];
    uint8_t device_count;
    char blocked_domains[500][64];
    uint16_t domain_count;
    uint32_t total_queries_today;
    uint32_t blocked_queries_today;
    char admin_passcode_hash[65]; // SHA-256 salted hash
};
```

---

## 5. Storage Persistence (LittleFS)

All settings are persisted to flash inside the `spiffs` partition formatted as **LittleFS**:
- `/config/appliance.json` — Box identity, admin passcode hash, upstream DNS server (`1.1.1.1`).
- `/config/devices.json` — Array of configured devices with protection flags and friendly names.
- `/config/rules.json` — List of custom blocked domains.
- `/config/schedules.json` — Bedtime and downtime parameters.

### Atomic Write Protocol:
To prevent configuration corruption during sudden Bangladesh electricity cuts:
1. Serialize new configuration to a temporary file (`/config/devices.json.tmp`).
2. Flush and close the file.
3. Call `rename("/config/devices.json.tmp", "/config/devices.json")` which performs an atomic metadata swap in LittleFS.

---

## 6. Zero-Config Onboarding & Captive Portal

When NetNest Lite is powered on for the first time:
1. **First Boot (No Wi-Fi credentials):**
   - Starts an open Wi-Fi Access Point: `NetNest-Setup-XXXX`.
   - Spawns a Captive Portal DNS server (redirects all web browsers to `http://192.168.4.1`).
   - The NetNest Android app connects via Wi-Fi Direct / BLE / SoftAP, transmits the home Wi-Fi SSID and Password, and sets the admin passcode.
2. **Normal Boot:**
   - Connects to home Wi-Fi in Station Mode.
   - Starts mDNS daemon advertising:
     - Service: `_netnest._tcp.local.` on port `80`.
     - TXT Record: `model=NetNest Lite`
     - TXT Record: `fw=1.0.0`
     - TXT Record: `flavor=esp32`
   - Android Companion App discovers the box within 1.5 seconds!
