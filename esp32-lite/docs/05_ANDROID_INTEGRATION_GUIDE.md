# NetNest Lite: Android Companion App Integration Guide

> **Target Platform:** Android (Kotlin, Jetpack Compose, Clean Architecture, Room, Hilt)  
> **Status:** APPROVED & ARCHITECTURALLY VERIFIED  

---

## 1. Zero-Breaking-Change Clean Architecture

Because the NetNest Android application strictly adheres to **Clean Architecture** (ADR-007, ADR-017, ADR-018), introducing NetNest Lite requires **zero architectural rewrites**.

- **Domain Layer:** The domain contracts (`GetDevicesUseCase`, `ToggleDeviceProtectionUseCase`, `GetBlockedDomainsUseCase`, `AddBlockedDomainUseCase`) remain completely platform-agnostic.
- **Data Layer:** The `BoxFlavor` enum (`LINUX_PRO` vs `ESP32_LITE`) is determined during mDNS discovery or connection probe and stored in Room/DataStore.
- **Presentation Layer:** Composables dynamically adapt their capability surfaces based on the active `BoxFlavor`.

```
                    ┌──────────────────────────────┐
                    │      Android Presentation    │
                    │   (Jetpack Compose + MVVM)   │
                    └──────────────┬───────────────┘
                                   │
                                   ▼
                    ┌──────────────────────────────┐
                    │         Domain Layer         │
                    │   - Use Cases & Interfaces   │
                    └──────────────┬───────────────┘
                                   │
                                   ▼
                    ┌──────────────────────────────┐
                    │          Data Layer          │
                    │     BoxRepositoryImpl        │
                    └──────┬────────────────┬──────┘
                           │                │
            flavor == PRO  │                │ flavor == LITE
                           ▼                ▼
             ┌──────────────────┐     ┌──────────────────┐
             │  NetNest Pro API │     │ NetNest Lite API │
             │  (FastAPI/Linux) │     │   (ESP32 lwIP)   │
             └──────────────────┘     └──────────────────┘
```

---

## 2. Appliance Flavor Detection via mDNS

During discovery in `ConnectBoxViewModel`, the appliance advertises its identity via mDNS TXT records:

```kotlin
// Domain Model in :core:model
enum class BoxFlavor {
    LINUX_PRO,
    ESP32_LITE
}

data class DiscoveredBox(
    val serviceName: String,
    val host: String,
    val port: Int,
    val model: String,
    val flavor: BoxFlavor
)
```

When parsing the mDNS `NsdServiceInfo`:
```kotlin
val flavorStr = serviceInfo.attributes["flavor"]?.decodeToString()
val flavor = if (flavorStr?.lowercase() == "esp32") {
    BoxFlavor.ESP32_LITE
} else {
    BoxFlavor.LINUX_PRO
}
```

---

## 3. UI Presentation Adaptations for NetNest Lite

When connected to a NetNest Lite box, the companion app optimizes the parent experience around the core 999 BDT value propositions:

### 3.1 Tab 1: Home Dashboard
- **Active Protection Banner:** Shows "NetNest Lite Active" with live green status indicator.
- **Protection Summary Metrics:** 
  - `Protected Devices` (e.g., 2 of 8 devices protected).
  - `Blocked Threats / Domains Today` (e.g., 42 queries filtered).
- **Bedtime Status Chip:** "Bedtime Active (10:00 PM - 6:00 AM)" with one-tap toggle.
- **Router DNS Helper Card:** "Router DNS configured correctly (192.168.0.200)".

### 3.2 Tab 2: Devices & Family (The Core Experience)
- **Instant Device Toggle List:** Every connected device displays an M3 Expressive Switch:
  - `Child's Phone (192.168.0.105)` ➔ **[Switch: ON (Protected)]**
  - `Parent's Laptop (192.168.0.102)` ➔ **[Switch: OFF (Bypass)]**
  - `Guest Phone (192.168.0.118)` ➔ **[Switch: OFF (Bypass)]**
- **Tap Device to Edit:**
  - Friendly Name editor (e.g., "Ayan's Galaxy Tab").
  - Bedtime hours picker (Start time, End time).

### 3.3 Tab 3: Blocked Domains
- **Custom Blacklist Manager:**
  - Simple, clean input field: `"Enter website or app domain (e.g., tiktok.com)"` + Add button.
  - **1-Tap Quick-Block Chips:** Pre-configured shortcuts for the most requested services in Bangladesh:
    - `[+ Block TikTok]` (`tiktok.com`, `tiktokv.com`, `musical.ly`)
    - `[+ Block YouTube]` (`youtube.com`, `googlevideo.com`)
    - `[+ Block Facebook]` (`facebook.com`, `fbcdn.net`)
    - `[+ Block Roblox]` (`roblox.com`)
    - `[+ Block Adult Sites]` (Enables built-in 5,000 domain Bloom filter)
  - List of currently blocked domains with swipe-to-delete.

### 3.4 Tab 4: Schedules
- **Bedtime Hours:** Simple, non-intimidating time window (e.g., `10:00 PM to 06:00 AM`).
- Applies automatically to all devices marked as `Protected`.

### 3.5 Tab 5: More / Box Settings
- **Hardware Info Card:**
  - Model: `NetNest Lite (ESP32)`
  - Firmware Version: `1.0.0`
  - IP Address: `192.168.0.200`
  - Wi-Fi Signal Strength (RSSI): `-58 dBm (Excellent)`
- **One-Tap Actions:**
  - `Change Admin Passcode`
  - `Restart Box`
  - `Check for Firmware Updates (OTA)`

---

## 4. Error Handling & Offline State Management

In compliance with **ADR-017 (Room as Local Source of Truth)**:
- Device lists and domain blocklists are persisted in the local Android Room database.
- If the parent is away from home (not on home Wi-Fi), the app displays:
  > *"Connected to NetNest Lite (Last seen 20 mins ago). You must be on your home Wi-Fi to edit protection rules."*
- When the parent returns home and opens the app, Room syncs in the background within 500 milliseconds.
