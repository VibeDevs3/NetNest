# NetNest Lite: Micro REST API Specification

> **Base URL:** `http://<box-ip>:80/api/v1`  
> **Protocol:** HTTP/1.1 REST  
> **Content-Type:** `application/json`  
> **Authentication:** Bearer Token via `Authorization: Bearer <token>` or Session Header  

---

## 1. Overview & Compatibility

The NetNest Lite micro REST API is designed to be **directly compatible with the NetNest Android Clean Architecture**. It implements a lean, microsecond-optimized subset of the full Linux backend contracts, enabling the Android companion app to interact with either appliance transparently.

---

## 2. Endpoints

### 2.1 System & Health

#### `GET /api/v1/health`
Returns appliance operational status. Used by Android companion app for live reachability and connectivity heartbeats.

**Response (200 OK):**
```json
{
  "status": "healthy",
  "dns_engine": "active",
  "dns_port": 53,
  "upstream_dns": "1.1.1.1",
  "uptime_seconds": 84210,
  "free_heap_bytes": 241520
}
```

---

#### `GET /api/v1/system/info`
Returns hardware and firmware identity metadata.

**Response (200 OK):**
```json
{
  "name": "NetNest Lite",
  "model": "NetNest Lite (ESP32)",
  "hardware": "ESP32-WROOM-32",
  "firmware_version": "1.0.0",
  "flavor": "esp32",
  "mac_address": "C8:F0:9E:4B:12:34",
  "local_ip": "192.168.0.200",
  "dns_port": 53,
  "features": {
    "per_device_toggle": true,
    "custom_domain_blacklist": true,
    "bedtime_schedules": true,
    "adguard_engine": false,
    "deep_activity_history": false
  }
}
```

---

### 2.2 Local Box Authentication

#### `POST /api/v1/auth/login`
Authenticates the parent companion app with the box admin passcode.

**Request Body:**
```json
{
  "passcode": "12345678"
}
```

**Response (200 OK):**
```json
{
  "authenticated": true,
  "token": "esp32_sec_9f81a7b2c0194821e",
  "expires_in_minutes": 11520
}
```

**Error (401 Unauthorized / 429 Rate Limit):**
```json
{
  "detail": "Invalid box passcode. 3 attempts remaining before 5-minute lockout."
}
```

---

### 2.3 Device Management & Per-Device Protection

#### `GET /api/v1/devices`
Returns all discovered network devices on the home LAN.

**Response (200 OK):**
```json
{
  "devices": [
    {
      "id": "192.168.0.105",
      "ip": "192.168.0.105",
      "mac": "74:D4:35:88:99:AA",
      "name": "Rahim's Phone (Galaxy A14)",
      "protection_enabled": true,
      "bedtime_enabled": true,
      "bedtime_start": "22:00",
      "bedtime_end": "06:00",
      "last_seen_epoch": 1731671200
    },
    {
      "id": "192.168.0.102",
      "ip": "192.168.0.102",
      "mac": "AC:BC:32:11:22:33",
      "name": "Father's Laptop",
      "protection_enabled": false,
      "bedtime_enabled": false,
      "last_seen_epoch": 1731671190
    },
    {
      "id": "192.168.0.118",
      "ip": "192.168.0.118",
      "mac": "E0:D5:5E:44:55:66",
      "name": "Guest Device",
      "protection_enabled": false,
      "bedtime_enabled": false,
      "last_seen_epoch": 1731670900
    }
  ]
}
```

---

#### `PUT /api/v1/devices/{ip}/toggle`
Toggles the DNS filtering protection state for a specific device.

**Request Body:**
```json
{
  "protection_enabled": true
}
```

**Response (200 OK):**
```json
{
  "ip": "192.168.0.105",
  "protection_enabled": true,
  "message": "Protection activated for device 192.168.0.105."
}
```

---

#### `PUT /api/v1/devices/{ip}`
Updates friendly name or bedtime parameters for a device.

**Request Body:**
```json
{
  "name": "Rahim's Tablet",
  "bedtime_enabled": true,
  "bedtime_start": "21:30",
  "bedtime_end": "06:30"
}
```

**Response (200 OK):**
```json
{
  "status": "updated",
  "device": {
    "ip": "192.168.0.105",
    "name": "Rahim's Tablet",
    "protection_enabled": true,
    "bedtime_enabled": true,
    "bedtime_start": "21:30",
    "bedtime_end": "06:30"
  }
}
```

---

### 2.4 Domain Policies (Custom Blacklist)

#### `GET /api/v1/policies`
Returns the list of custom blocked domains currently enforced on protected child devices.

**Response (200 OK):**
```json
{
  "blocked_domains": [
    "tiktok.com",
    "tiktokv.com",
    "musical.ly",
    "youtube.com",
    "googlevideo.com",
    "roblox.com",
    "facebook.com"
  ],
  "total_rules": 7,
  "capacity": 500
}
```

---

#### `POST /api/v1/policies`
Adds one or more domains to the custom blocklist.

**Request Body:**
```json
{
  "domain": "instagram.com"
}
```

**Response (201 Created):**
```json
{
  "status": "added",
  "domain": "instagram.com",
  "total_rules": 8
}
```

---

#### `DELETE /api/v1/policies/{domain}`
Removes a domain from the blocklist.

**Response (200 OK):**
```json
{
  "status": "removed",
  "domain": "instagram.com",
  "total_rules": 7
}
```

---

### 2.5 Live Telemetry & Metrics

#### `GET /api/v1/activity/stats`
Returns live telemetry counters. Kept in volatile RAM to prevent SPI flash wear-out.

**Response (200 OK):**
```json
{
  "queries_today": 3410,
  "blocked_today": 128,
  "protected_devices_count": 2,
  "total_devices_count": 12,
  "recent_blocks": [
    {
      "timestamp": 1731671150,
      "client_ip": "192.168.0.105",
      "client_name": "Rahim's Phone",
      "domain": "v16.musical.ly",
      "reason": "BLOCKLIST_MATCH"
    },
    {
      "timestamp": 1731670980,
      "client_ip": "192.168.0.105",
      "client_name": "Rahim's Phone",
      "domain": "roblox.com",
      "reason": "BLOCKLIST_MATCH"
    }
  ]
}
```
