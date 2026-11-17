#include "device_registry.h"
#include <LittleFS.h>
#include <ArduinoJson.h>
#include <WiFi.h>
#include <WiFiUdp.h>
#include <time.h>
#include <lwip/etharp.h>
#include <lwip/netif.h>
#include <lwip/ip4_addr.h>

DeviceRegistry g_registry;

// Flash-optimized PROGMEM OUI Lookup Table (Zero dynamic RAM consumption)
struct OuiEntry {
    uint8_t b0;
    uint8_t b1;
    uint8_t b2;
    const char* brand;
    const char* model_prefix;
    const char* category;
};

static const OuiEntry PROGMEM_OUIS[] PROGMEM = {
    // Realtek & Intel (PCs, Laptops, Motherboards)
    {0x00, 0xe0, 0x4c, "Realtek", "Desktop / Laptop PC", "computer"},
    {0x48, 0x5d, 0x60, "Realtek", "Desktop / Laptop PC", "computer"},
    {0x54, 0x04, 0xa6, "Realtek", "Desktop / Laptop PC", "computer"},
    {0x70, 0x85, 0xc2, "Realtek", "Desktop / Laptop PC", "computer"},
    {0x9c, 0x5c, 0x8e, "Realtek", "Desktop / Laptop PC", "computer"},
    {0xb8, 0x85, 0x84, "Realtek", "Desktop / Laptop PC", "computer"},
    {0x00, 0x1b, 0x21, "Intel", "Personal Computer", "computer"},
    {0x00, 0x1e, 0x67, "Intel", "Personal Computer", "computer"},
    {0x00, 0x21, 0x6a, "Intel", "Personal Computer", "computer"},
    {0x00, 0x24, 0xd7, "Intel", "Personal Computer", "computer"},
    {0x34, 0x13, 0xe8, "Intel", "Personal Computer", "computer"},
    {0x3c, 0xfd, 0xfe, "Intel", "Personal Computer", "computer"},
    {0x58, 0x91, 0xcf, "Intel", "Personal Computer", "computer"},
    {0x68, 0x05, 0xca, "Intel", "Personal Computer", "computer"},
    {0x7c, 0xb0, 0xc2, "Intel", "Personal Computer", "computer"},
    {0x80, 0x86, 0xf2, "Intel", "Personal Computer", "computer"},
    {0xa4, 0x4c, 0xc8, "Intel", "Personal Computer", "computer"},
    {0xc8, 0x5b, 0x76, "Intel", "Personal Computer", "computer"},

    // Google (Pixel phones, Nest, Chromecast, Home)
    {0x3c, 0x5a, 0x37, "Google", "Google Pixel Phone", "smartphone"},
    {0xd8, 0x3b, 0xbf, "Google", "Google Pixel Phone", "smartphone"},
    {0xf4, 0xf5, 0xe8, "Google", "Google Home / Nest", "smart_speaker"},
    {0x54, 0x60, 0x09, "Google", "Google Nest / Chromecast", "smart_speaker"},
    {0xac, 0x37, 0x43, "Google", "Google Nest Device", "smart_speaker"},
    {0x44, 0x00, 0x10, "Google", "Google Pixel Device", "smartphone"},
    {0xe4, 0xf0, 0x42, "Google", "Google Pixel / Nest", "smartphone"},
    {0xa4, 0x77, 0x33, "Google", "Google Chromecast", "smart_tv"},
    {0x20, 0xdf, 0xb9, "Google", "Google Home", "smart_speaker"},
    {0x00, 0x1a, 0x11, "Google", "Google Device", "smartphone"},

    // LG Electronics (OLED/webOS Smart TVs, Appliances)
    {0x4c, 0xba, 0xd7, "LG Electronics", "LG webOS Smart TV", "smart_tv"},
    {0x74, 0xe6, 0xb8, "LG Electronics", "LG webOS Smart TV", "smart_tv"},
    {0x00, 0x1f, 0x6b, "LG Electronics", "LG Smart TV", "smart_tv"},
    {0x10, 0xf9, 0x6f, "LG Electronics", "LG Smart TV", "smart_tv"},
    {0x20, 0x3d, 0xb2, "LG Electronics", "LG Smart TV", "smart_tv"},
    {0xa8, 0x23, 0xfe, "LG Electronics", "LG Smart TV", "smart_tv"},
    {0xcc, 0x2d, 0x8c, "LG Electronics", "LG Smart TV", "smart_tv"},
    {0xe8, 0xf2, 0xe2, "LG Electronics", "LG Smart TV", "smart_tv"},
    {0x58, 0xfd, 0xb1, "LG Electronics", "LG Smart TV", "smart_tv"},
    {0x88, 0x36, 0x6c, "LG Electronics", "LG Smart TV", "smart_tv"},
    {0xac, 0xfd, 0xce, "LG Electronics", "LG Smart TV", "smart_tv"},
    {0xbc, 0xf5, 0xac, "LG Electronics", "LG Smart TV", "smart_tv"},
    {0x00, 0x05, 0xf9, "LG Electronics", "LG Device", "smart_tv"},
    {0x00, 0x0e, 0x9b, "LG Electronics", "LG Device", "smart_tv"},
    {0x00, 0x19, 0x63, "LG Electronics", "LG Device", "smart_tv"},
    {0x00, 0x1c, 0x62, "LG Electronics", "LG Device", "smart_tv"},
    {0x00, 0x22, 0xa9, "LG Electronics", "LG Device", "smart_tv"},
    {0x00, 0x24, 0x83, "LG Electronics", "LG Device", "smart_tv"},
    {0x00, 0x26, 0xe2, "LG Electronics", "LG Device", "smart_tv"},

    // Apple (iPhone, iPad, Mac, Apple TV, Watch)
    {0xa4, 0xc3, 0xf0, "Apple", "Apple iPhone / iPad", "smartphone"},
    {0xac, 0xbc, 0x32, "Apple", "Apple iPhone / iPad", "smartphone"},
    {0xf0, 0x18, 0x98, "Apple", "Apple iPhone / iPad", "smartphone"},
    {0x3c, 0x22, 0xfb, "Apple", "Apple iPhone / iPad", "smartphone"},
    {0xf8, 0xff, 0xc2, "Apple", "Apple iPhone / iPad", "smartphone"},
    {0xdc, 0xa9, 0x04, "Apple", "Apple Device", "smartphone"},
    {0x80, 0x4e, 0x81, "Apple", "Apple Device", "smartphone"},
    {0xbc, 0xd0, 0x74, "Apple", "Apple Device", "smartphone"},
    {0x14, 0x7d, 0xda, "Apple", "Apple Device", "smartphone"},
    {0x98, 0x01, 0xa7, "Apple", "Apple Device", "smartphone"},
    {0x00, 0xcd, 0xfe, "Apple", "Apple Device", "smartphone"},
    {0x28, 0xcf, 0xe9, "Apple", "Apple Device", "smartphone"},
    {0x40, 0x6c, 0x8f, "Apple", "Apple Device", "smartphone"},
    {0x68, 0x9c, 0x70, "Apple", "Apple Device", "smartphone"},
    {0x70, 0x3e, 0xac, "Apple", "Apple Device", "smartphone"},
    {0x84, 0x38, 0x35, "Apple", "Apple Device", "smartphone"},
    {0x9c, 0x20, 0x7b, "Apple", "Apple Device", "smartphone"},
    {0xa8, 0x5b, 0x78, "Apple", "Apple Device", "smartphone"},
    {0xb8, 0x17, 0xc2, "Apple", "Apple Device", "smartphone"},
    {0xc8, 0x69, 0xcd, "Apple", "Apple Device", "smartphone"},
    {0xd0, 0x81, 0x7a, "Apple", "Apple Device", "smartphone"},
    {0xe0, 0xac, 0xcb, "Apple", "Apple Device", "smartphone"},
    {0xf4, 0x37, 0xb7, "Apple", "Apple Device", "smartphone"},

    // Samsung (Galaxy Phones, Tablets, Smart TVs)
    {0xd8, 0xec, 0x5e, "Samsung", "Samsung Galaxy Device", "smartphone"},
    {0x50, 0x01, 0xd9, "Samsung", "Samsung Galaxy Device", "smartphone"},
    {0x00, 0x12, 0x47, "Samsung", "Samsung Galaxy Device", "smartphone"},
    {0x34, 0x14, 0x5f, "Samsung", "Samsung Galaxy Device", "smartphone"},
    {0x70, 0x2c, 0x1f, "Samsung", "Samsung Galaxy Device", "smartphone"},
    {0xbc, 0x72, 0xb9, "Samsung", "Samsung Galaxy Device", "smartphone"},
    {0xe4, 0x7c, 0xf9, "Samsung", "Samsung Galaxy Device", "smartphone"},
    {0x84, 0x25, 0x19, "Samsung", "Samsung Galaxy Device", "smartphone"},
    {0x9c, 0x28, 0xbf, "Samsung", "Samsung Galaxy Device", "smartphone"},
    {0x00, 0x07, 0xab, "Samsung", "Samsung Smart TV", "smart_tv"},
    {0x18, 0x83, 0xbf, "Samsung", "Samsung Smart TV", "smart_tv"},
    {0x24, 0x4b, 0xfe, "Samsung", "Samsung Smart TV", "smart_tv"},
    {0x38, 0x01, 0x46, "Samsung", "Samsung Device", "smartphone"},
    {0x40, 0x40, 0xa7, "Samsung", "Samsung Device", "smartphone"},
    {0x5c, 0x3a, 0x45, "Samsung", "Samsung Device", "smartphone"},
    {0x68, 0xeb, 0xae, "Samsung", "Samsung Device", "smartphone"},
    {0x80, 0x5b, 0x65, "Samsung", "Samsung Device", "smartphone"},
    {0x90, 0xf1, 0xaa, "Samsung", "Samsung Device", "smartphone"},
    {0xa0, 0xb4, 0x39, "Samsung", "Samsung Device", "smartphone"},
    {0xb4, 0x07, 0xf9, "Samsung", "Samsung Device", "smartphone"},
    {0xc4, 0x73, 0x1e, "Samsung", "Samsung Device", "smartphone"},
    {0xd0, 0xc1, 0xb1, "Samsung", "Samsung Device", "smartphone"},

    // Xiaomi (Phones, Smart Home, Tablets)
    {0x3e, 0x70, 0x94, "Xiaomi", "Xiaomi Smart Device", "smartphone"},
    {0x8e, 0xde, 0xf9, "Xiaomi", "Xiaomi Smart Device", "smartphone"},
    {0x48, 0x2c, 0xa0, "Xiaomi", "Xiaomi Smart Device", "smartphone"},
    {0x28, 0x6c, 0x07, "Xiaomi", "Xiaomi Smart Device", "smartphone"},
    {0x78, 0x11, 0xdc, "Xiaomi", "Xiaomi Smart Device", "smartphone"},
    {0x64, 0x90, 0xc1, "Xiaomi", "Xiaomi Smart Device", "smartphone"},
    {0x50, 0x8f, 0x4c, "Xiaomi", "Xiaomi Smart Device", "smartphone"},
    {0xec, 0xd0, 0x9f, "Xiaomi", "Xiaomi Smart Device", "smartphone"},
    {0x04, 0xcf, 0x8c, "Xiaomi", "Xiaomi Smart Device", "smartphone"},
    {0x18, 0x59, 0x36, "Xiaomi", "Xiaomi Smart Device", "smartphone"},
    {0x20, 0x34, 0xfb, "Xiaomi", "Xiaomi Smart Device", "smartphone"},
    {0x34, 0x80, 0x0d, "Xiaomi", "Xiaomi Smart Device", "smartphone"},
    {0x58, 0x41, 0x20, "Xiaomi", "Xiaomi Smart Device", "smartphone"},
    {0x74, 0x23, 0x44, "Xiaomi", "Xiaomi Smart Device", "smartphone"},
    {0x98, 0xfa, 0xe3, "Xiaomi", "Xiaomi Smart Device", "smartphone"},
    {0xb0, 0x41, 0x1d, "Xiaomi", "Xiaomi Smart Device", "smartphone"},

    // Sony (PlayStation 5, PlayStation 4, Bravia TV)
    {0x00, 0x04, 0x1f, "Sony", "Sony PlayStation Console", "gaming_console"},
    {0xf8, 0x46, 0x1b, "Sony", "Sony PlayStation Console", "gaming_console"},
    {0x70, 0x9e, 0x29, "Sony", "Sony PlayStation Console", "gaming_console"},
    {0xfc, 0x0f, 0xe6, "Sony", "Sony PlayStation Console", "gaming_console"},
    {0x00, 0x24, 0x8d, "Sony", "Sony Bravia Smart TV", "smart_tv"},
    {0x04, 0x98, 0xf3, "Sony", "Sony Bravia Smart TV", "smart_tv"},
    {0x28, 0x0d, 0xfc, "Sony", "Sony Device", "gaming_console"},
    {0x40, 0xb8, 0x37, "Sony", "Sony Device", "gaming_console"},
    {0x58, 0xc3, 0x8b, "Sony", "Sony Device", "gaming_console"},
    {0x78, 0xc8, 0x81, "Sony", "Sony Device", "gaming_console"},
    {0xa8, 0xe3, 0xee, "Sony", "Sony Device", "gaming_console"},
    {0xd4, 0x9a, 0x20, "Sony", "Sony Device", "gaming_console"},

    // Microsoft (Xbox Series X/S, Surface)
    {0x00, 0x15, 0x5d, "Microsoft", "Microsoft Virtual / PC", "computer"},
    {0x7c, 0x1e, 0x52, "Microsoft", "Xbox Gaming Console", "gaming_console"},
    {0x28, 0x18, 0x78, "Microsoft", "Xbox Gaming Console", "gaming_console"},
    {0xdc, 0xb4, 0xc4, "Microsoft", "Xbox Gaming Console", "gaming_console"},
    {0x60, 0x45, 0xbd, "Microsoft", "Microsoft Surface PC", "computer"},
    {0x98, 0x5f, 0xd3, "Microsoft", "Microsoft Surface PC", "computer"},
    {0xb4, 0xae, 0x2b, "Microsoft", "Microsoft Surface PC", "computer"},

    // Nintendo (Switch, Wii U)
    {0x00, 0x1f, 0x32, "Nintendo", "Nintendo Switch Console", "gaming_console"},
    {0x00, 0x26, 0x59, "Nintendo", "Nintendo Switch Console", "gaming_console"},
    {0x34, 0xaf, 0x2c, "Nintendo", "Nintendo Switch Console", "gaming_console"},
    {0x58, 0x2f, 0x40, "Nintendo", "Nintendo Switch Console", "gaming_console"},
    {0x70, 0x48, 0x0f, "Nintendo", "Nintendo Switch Console", "gaming_console"},
    {0x78, 0xa2, 0xa0, "Nintendo", "Nintendo Switch Console", "gaming_console"},
    {0x8c, 0xcd, 0xe8, "Nintendo", "Nintendo Switch Console", "gaming_console"},
    {0x98, 0xb6, 0xe9, "Nintendo", "Nintendo Switch Console", "gaming_console"},
    {0xcc, 0xfb, 0x65, "Nintendo", "Nintendo Switch Console", "gaming_console"},
    {0xd8, 0x6b, 0xf7, "Nintendo", "Nintendo Switch Console", "gaming_console"},
    {0xe0, 0xe7, 0x51, "Nintendo", "Nintendo Switch Console", "gaming_console"},

    // Amazon (Echo, Fire TV, Kindle)
    {0x00, 0xfc, 0x8b, "Amazon", "Amazon Echo / Fire TV", "smart_speaker"},
    {0x0c, 0x47, 0xc9, "Amazon", "Amazon Echo / Fire TV", "smart_speaker"},
    {0x18, 0x74, 0x2e, "Amazon", "Amazon Echo / Fire TV", "smart_speaker"},
    {0x34, 0xd2, 0x70, "Amazon", "Amazon Echo / Fire TV", "smart_speaker"},
    {0x38, 0xf7, 0x3d, "Amazon", "Amazon Echo / Fire TV", "smart_speaker"},
    {0x40, 0xb4, 0xcd, "Amazon", "Amazon Echo / Fire TV", "smart_speaker"},
    {0x44, 0x65, 0x0d, "Amazon", "Amazon Echo / Fire TV", "smart_speaker"},
    {0x48, 0xa1, 0x95, "Amazon", "Amazon Echo / Fire TV", "smart_speaker"},
    {0x50, 0xdc, 0xe7, "Amazon", "Amazon Echo / Fire TV", "smart_speaker"},
    {0x68, 0x37, 0xe9, "Amazon", "Amazon Echo / Fire TV", "smart_speaker"},
    {0x68, 0x54, 0xfd, "Amazon", "Amazon Echo / Fire TV", "smart_speaker"},
    {0x74, 0xc2, 0x46, "Amazon", "Amazon Echo / Fire TV", "smart_speaker"},
    {0x84, 0xd6, 0xd0, "Amazon", "Amazon Echo / Fire TV", "smart_speaker"},
    {0xac, 0x63, 0xbe, "Amazon", "Amazon Echo / Fire TV", "smart_speaker"},

    // Roku (Streaming Stick, Roku TV)
    {0x00, 0x0d, 0x4b, "Roku", "Roku Streaming Device", "smart_tv"},
    {0x08, 0x05, 0x81, "Roku", "Roku Streaming Device", "smart_tv"},
    {0x10, 0x59, 0x32, "Roku", "Roku Streaming Device", "smart_tv"},
    {0x20, 0x82, 0xc0, "Roku", "Roku Streaming Device", "smart_tv"},
    {0x2c, 0xaa, 0x8e, "Roku", "Roku Streaming Device", "smart_tv"},
    {0x84, 0xea, 0x99, "Roku", "Roku Streaming Device", "smart_tv"},
    {0xb0, 0xa7, 0x37, "Roku", "Roku Streaming Device", "smart_tv"},
    {0xcc, 0x6d, 0xa0, "Roku", "Roku Streaming Device", "smart_tv"},
    {0xd8, 0x31, 0x34, "Roku", "Roku Streaming Device", "smart_tv"},

    // Raspberry Pi
    {0xdc, 0xa6, 0x32, "Raspberry Pi", "Raspberry Pi", "computer"},
    {0xe4, 0x5f, 0x01, "Raspberry Pi", "Raspberry Pi", "computer"},
    {0xb8, 0x27, 0xeb, "Raspberry Pi", "Raspberry Pi", "computer"},
    {0x28, 0xcd, 0xc1, "Raspberry Pi", "Raspberry Pi", "computer"},

    // Printers (HP)
    {0x00, 0x1e, 0x0b, "HP", "HP Smart Printer", "printer"},
    {0x00, 0x23, 0x7d, "HP", "HP Smart Printer", "printer"},
    {0x00, 0x25, 0xb3, "HP", "HP Smart Printer", "printer"},

    // Espressif Smart IoT
    {0x24, 0x6f, 0x28, "Espressif", "Smart IoT Device", "iot_device"},
    {0x30, 0xae, 0xa4, "Espressif", "Smart IoT Device", "iot_device"},
    {0x84, 0x0d, 0x8e, "Espressif", "Smart IoT Device", "iot_device"},
    {0x84, 0xf3, 0xeb, "Espressif", "Smart IoT Device", "iot_device"},
    {0xa4, 0xcf, 0x12, "Espressif", "Smart IoT Device", "iot_device"},
    {0xac, 0x67, 0xb2, "Espressif", "Smart IoT Device", "iot_device"},
    {0xb4, 0xe6, 0x2d, "Espressif", "Smart IoT Device", "iot_device"},
    {0xbc, 0xdd, 0xc2, "Espressif", "Smart IoT Device", "iot_device"},
    {0xc4, 0x4f, 0x33, "Espressif", "Smart IoT Device", "iot_device"},
    {0xcc, 0x50, 0xe3, "Espressif", "Smart IoT Device", "iot_device"},
    {0xd8, 0xbc, 0x38, "Espressif", "Smart IoT Device", "iot_device"},
    {0xdc, 0x4f, 0x22, "Espressif", "Smart IoT Device", "iot_device"}
};

static const size_t NUM_PROGMEM_OUIS = sizeof(PROGMEM_OUIS) / sizeof(PROGMEM_OUIS[0]);

DeviceRegistry::DeviceRegistry() : 
    _device_count(0),
    _domain_count(0),
    _total_queries_today(0),
    _blocked_queries_today(0),
    _global_filtering_enabled(true),
    _pause_until_ms(0),
    _mutex(nullptr) {}

void DeviceRegistry::init() {
    _mutex = xSemaphoreCreateMutex();
    loadFromStorage();
}

bool DeviceRegistry::isGlobalFilteringActive() {
    if (xSemaphoreTake(_mutex, pdMS_TO_TICKS(10)) != pdTRUE) {
        return _global_filtering_enabled;
    }
    bool active = _global_filtering_enabled;
    if (_pause_until_ms > 0) {
        if (millis() < _pause_until_ms) {
            active = false;
        } else {
            _pause_until_ms = 0;
            _global_filtering_enabled = true;
            active = true;
        }
    }
    xSemaphoreGive(_mutex);
    return active;
}

void DeviceRegistry::setGlobalFiltering(bool enabled) {
    if (xSemaphoreTake(_mutex, pdMS_TO_TICKS(50)) == pdTRUE) {
        _global_filtering_enabled = enabled;
        if (enabled) {
            _pause_until_ms = 0;
        }
        xSemaphoreGive(_mutex);
    }
}

void DeviceRegistry::pauseGlobalFiltering(uint32_t duration_minutes) {
    if (xSemaphoreTake(_mutex, pdMS_TO_TICKS(50)) == pdTRUE) {
        _global_filtering_enabled = false;
        _pause_until_ms = millis() + (duration_minutes * 60000UL);
        xSemaphoreGive(_mutex);
    }
}

void DeviceRegistry::resumeGlobalFiltering() {
    if (xSemaphoreTake(_mutex, pdMS_TO_TICKS(50)) == pdTRUE) {
        _global_filtering_enabled = true;
        _pause_until_ms = 0;
        xSemaphoreGive(_mutex);
    }
}

bool DeviceRegistry::isPaused() {
    if (xSemaphoreTake(_mutex, pdMS_TO_TICKS(10)) != pdTRUE) {
        return false;
    }
    bool paused = (_pause_until_ms > 0 && millis() < _pause_until_ms);
    xSemaphoreGive(_mutex);
    return paused;
}

String DeviceRegistry::getPausedUntilIso() {
    if (xSemaphoreTake(_mutex, pdMS_TO_TICKS(10)) != pdTRUE) {
        return "";
    }
    if (_pause_until_ms > 0 && millis() < _pause_until_ms) {
        unsigned long remaining_sec = (_pause_until_ms - millis()) / 1000UL;
        time_t now = time(nullptr);
        time_t expire_time = now + remaining_sec;
        struct tm* tm_info = gmtime(&expire_time);
        char buf[32];
        if (tm_info) {
            strftime(buf, sizeof(buf), "%Y-%m-%dT%H:%M:%SZ", tm_info);
        } else {
            snprintf(buf, sizeof(buf), "2026-11-17T00:00:00Z");
        }
        xSemaphoreGive(_mutex);
        return String(buf);
    }
    xSemaphoreGive(_mutex);
    return "";
}

bool DeviceRegistry::isDeviceProtected(uint32_t client_ip) {
    if (xSemaphoreTake(_mutex, pdMS_TO_TICKS(10)) != pdTRUE) {
        return false; // Fail safe: don't block if mutex is contested
    }

    bool protected_state = false;
    for (size_t i = 0; i < _device_count; ++i) {
        if (_devices[i].ip == client_ip) {
            protected_state = _devices[i].protection_enabled;
            _devices[i].last_seen_epoch = time(nullptr);
            _devices[i].is_online = true;
            break;
        }
    }

    xSemaphoreGive(_mutex);
    return protected_state;
}

bool DeviceRegistry::isDeviceInBedtime(uint32_t client_ip, int current_minute) {
    if (xSemaphoreTake(_mutex, pdMS_TO_TICKS(10)) != pdTRUE) {
        return false;
    }

    bool in_bedtime = false;
    for (size_t i = 0; i < _device_count; ++i) {
        if (_devices[i].ip == client_ip && _devices[i].bedtime_enabled) {
            uint16_t start = _devices[i].bedtime_start_min;
            uint16_t end = _devices[i].bedtime_end_min;

            if (start > end) { // Over midnight (e.g., 22:00 to 06:00)
                in_bedtime = (current_minute >= start || current_minute < end);
            } else { // Same day (e.g., 14:00 to 16:00)
                in_bedtime = (current_minute >= start && current_minute < end);
            }
            break;
        }
    }

    xSemaphoreGive(_mutex);
    return in_bedtime;
}

// Low-level lwIP ARP table MAC resolver
bool DeviceRegistry::lookupMac(uint32_t client_ip, char* mac_out, size_t mac_out_len) {
    if (!mac_out || mac_out_len < 18) return false;
    mac_out[0] = '\0';

    if (!netif_default) return false;

    ip4_addr_t target_ip;
    target_ip.addr = client_ip;
    struct eth_addr* eth_ret = nullptr;
    const ip4_addr_t* ip_ret = nullptr;

    ssize_t idx = etharp_find_addr(netif_default, &target_ip, &eth_ret, &ip_ret);
    if (idx >= 0 && eth_ret != nullptr) {
        snprintf(mac_out, mac_out_len, "%02x:%02x:%02x:%02x:%02x:%02x",
                 eth_ret->addr[0], eth_ret->addr[1], eth_ret->addr[2],
                 eth_ret->addr[3], eth_ret->addr[4], eth_ret->addr[5]);
        return true;
    }

    // Trigger an asynchronous ARP request so it can be resolved for subsequent lookups
    etharp_request(netif_default, &target_ip);
    return false;
}

// Flash-optimized classification engine
void DeviceRegistry::classifyDevice(
    const char* mac_str,
    const char* ip_str,
    char* brand_out, size_t brand_len,
    char* model_out, size_t model_len,
    char* cat_out, size_t cat_len,
    float* conf_out
) {
    const char* last_dot = strrchr(ip_str, '.');
    const char* last_octet = last_dot ? (last_dot + 1) : "x";

    if (mac_str && strlen(mac_str) >= 17) {
        unsigned int b[6];
        if (sscanf(mac_str, "%x:%x:%x:%x:%x:%x", &b[0], &b[1], &b[2], &b[3], &b[4], &b[5]) == 6) {
            uint8_t mac_bytes[3];
            mac_bytes[0] = (uint8_t)b[0];
            mac_bytes[1] = (uint8_t)b[1];
            mac_bytes[2] = (uint8_t)b[2];

            // 1. IEEE OUI Table Lookup in Flash (Zero dynamic RAM)
            for (size_t i = 0; i < NUM_PROGMEM_OUIS; ++i) {
                if (mac_bytes[0] == PROGMEM_OUIS[i].b0 &&
                    mac_bytes[1] == PROGMEM_OUIS[i].b1 &&
                    mac_bytes[2] == PROGMEM_OUIS[i].b2) {
                    
                    strncpy(brand_out, PROGMEM_OUIS[i].brand, brand_len - 1);
                    brand_out[brand_len - 1] = '\0';
                    snprintf(model_out, model_len, "%s (.%s)", PROGMEM_OUIS[i].model_prefix, last_octet);
                    strncpy(cat_out, PROGMEM_OUIS[i].category, cat_len - 1);
                    cat_out[cat_len - 1] = '\0';
                    *conf_out = 0.70f;
                    return;
                }
            }

            // 2. Randomized MAC Detection (IEEE 802 Locally Administered Address bit)
            if ((mac_bytes[0] & 0x02) != 0) {
                strncpy(brand_out, "Mobile", brand_len - 1);
                brand_out[brand_len - 1] = '\0';
                snprintf(model_out, model_len, "Mobile Device (.%s)", last_octet);
                strncpy(cat_out, "smartphone", cat_len - 1);
                cat_out[cat_len - 1] = '\0';
                *conf_out = 0.40f;
                return;
            }
        }
    }

    // 3. Fallback for unresolved or generic devices
    strncpy(brand_out, "Generic", brand_len - 1);
    brand_out[brand_len - 1] = '\0';
    snprintf(model_out, model_len, "Device (.%s)", last_octet);
    strncpy(cat_out, "iot_device", cat_len - 1);
    cat_out[cat_len - 1] = '\0';
    *conf_out = 0.20f;
}

// Active non-blocking Subnet ARP sweep
void DeviceRegistry::sweepSubnetArp() {
    IPAddress local_ip = WiFi.localIP();
    if (local_ip == IPAddress(0, 0, 0, 0) || local_ip[0] == 127) return;

    uint8_t b0 = local_ip[0];
    uint8_t b1 = local_ip[1];
    uint8_t b2 = local_ip[2];

    WiFiUDP udp;
    udp.begin(0);

    uint8_t dummy = 0;
    for (uint8_t i = 1; i < 255; ++i) {
        if (i == local_ip[3]) continue; // Skip NetNest appliance self
        IPAddress target(b0, b1, b2, i);
        udp.beginPacket(target, 9); // Port 9: discard port
        udp.write(&dummy, 1);
        udp.endPacket();

        // Issue direct lwIP ARP request to accelerate resolution
        if (netif_default) {
            ip4_addr_t target_ip;
            target_ip.addr = (uint32_t)target;
            etharp_request(netif_default, &target_ip);
        }

        // Cooperative yield every 16 packets
        if ((i % 16) == 0) {
            vTaskDelay(pdMS_TO_TICKS(5));
        }
    }
    udp.stop();

    // Brief settling delay for ARP reply frames to be processed into lwIP cache
    vTaskDelay(pdMS_TO_TICKS(150));
}

// Read resolved entries directly from lwIP internal ARP table
void DeviceRegistry::syncFromLwipArp() {
    if (!netif_default) return;

    IPAddress local_ip = WiFi.localIP();
    IPAddress gateway_ip = WiFi.gatewayIP();

    for (size_t i = 0; i < 32; ++i) {
        ip4_addr_t *ip_entry = nullptr;
        struct netif *netif_entry = nullptr;
        struct eth_addr *eth_entry = nullptr;

        if (etharp_get_entry(i, &ip_entry, &netif_entry, &eth_entry) == 1) {
            if (ip_entry && eth_entry) {
                uint32_t ip_val = ip_entry->addr;
                IPAddress ip_addr(ip_val);

                // Prune infrastructure: Gateway, self, broadcast, multicast
                if (ip_addr == local_ip || ip_addr == gateway_ip || ip_addr[3] == 255 || ip_addr[0] == 127 || ip_addr[0] >= 224) {
                    continue;
                }

                char mac_buf[18];
                snprintf(mac_buf, sizeof(mac_buf), "%02x:%02x:%02x:%02x:%02x:%02x",
                         eth_entry->addr[0], eth_entry->addr[1], eth_entry->addr[2],
                         eth_entry->addr[3], eth_entry->addr[4], eth_entry->addr[5]);

                registerOrUpdateDeviceWithMac(ip_val, mac_buf);
            }
        }
    }
}

void DeviceRegistry::registerOrUpdateDeviceWithMac(uint32_t ip, const char* mac) {
    if (!mac || strlen(mac) < 17) return;

    IPAddress ip_addr(ip);
    char ip_str[16];
    snprintf(ip_str, sizeof(ip_str), "%u.%u.%u.%u", ip_addr[0], ip_addr[1], ip_addr[2], ip_addr[3]);

    if (xSemaphoreTake(_mutex, pdMS_TO_TICKS(50)) != pdTRUE) return;

    DeviceEntry* existing = nullptr;
    for (size_t i = 0; i < _device_count; ++i) {
        if (_devices[i].ip == ip || strcasecmp(_devices[i].mac_str, mac) == 0) {
            existing = &_devices[i];
            break;
        }
    }

    if (existing) {
        existing->ip = ip;
        strncpy(existing->ip_str, ip_str, sizeof(existing->ip_str) - 1);
        strncpy(existing->mac_str, mac, sizeof(existing->mac_str) - 1);
        existing->is_online = true;
        existing->last_seen_epoch = time(nullptr);

        if (existing->confidence_score <= 0.40f) {
            char brand[24], model[48], cat[24];
            float conf = 0.0f;
            classifyDevice(mac, ip_str, brand, sizeof(brand), model, sizeof(model), cat, sizeof(cat), &conf);
            if (conf >= existing->confidence_score) {
                strncpy(existing->brand, brand, sizeof(existing->brand) - 1);
                strncpy(existing->model, model, sizeof(existing->model) - 1);
                strncpy(existing->device_category, cat, sizeof(existing->device_category) - 1);
                existing->confidence_score = conf;
                if (strlen(existing->custom_name) == 0 || strncmp(existing->custom_name, "Device", 6) == 0) {
                    strncpy(existing->friendly_name, model, sizeof(existing->friendly_name) - 1);
                    strncpy(existing->custom_name, model, sizeof(existing->custom_name) - 1);
                }
            }
        }
    } else if (_device_count < MAX_DEVICES) {
        DeviceEntry& dev = _devices[_device_count++];
        dev.ip = ip;
        strncpy(dev.ip_str, ip_str, sizeof(dev.ip_str) - 1);
        strncpy(dev.mac_str, mac, sizeof(dev.mac_str) - 1);

        char brand[24], model[48], cat[24];
        float conf = 0.0f;
        classifyDevice(mac, ip_str, brand, sizeof(brand), model, sizeof(model), cat, sizeof(cat), &conf);

        strncpy(dev.brand, brand, sizeof(dev.brand) - 1);
        strncpy(dev.model, model, sizeof(dev.model) - 1);
        strncpy(dev.device_category, cat, sizeof(dev.device_category) - 1);
        dev.confidence_score = conf;
        strncpy(dev.friendly_name, model, sizeof(dev.friendly_name) - 1);
        strncpy(dev.custom_name, model, sizeof(dev.custom_name) - 1);
        dev.protection_enabled = false;
        dev.bedtime_enabled = false;
        dev.is_online = true;
        dev.bedtime_start_min = 22 * 60;
        dev.bedtime_end_min = 6 * 60;
        dev.created_epoch = time(nullptr);
        dev.last_seen_epoch = time(nullptr);
    }

    xSemaphoreGive(_mutex);
    saveDevicesToStorage();
}

bool DeviceRegistry::discoverDevices() {
    sweepSubnetArp();
    syncFromLwipArp();

    // Check existing devices lacking MAC addresses
    for (size_t i = 0; i < _device_count; ++i) {
        if (strlen(_devices[i].mac_str) == 0) {
            char mac_buf[18];
            if (lookupMac(_devices[i].ip, mac_buf, sizeof(mac_buf))) {
                registerOrUpdateDeviceWithMac(_devices[i].ip, mac_buf);
            }
        }
    }
    return true;
}

DeviceEntry* DeviceRegistry::getOrCreateDevice(uint32_t client_ip) {
    IPAddress local_ip = WiFi.localIP();
    IPAddress gw_ip = WiFi.gatewayIP();
    IPAddress client_addr(client_ip);

    // Prune infrastructure: Gateway, self, broadcast, multicast
    if (client_addr == local_ip || client_addr == gw_ip || client_addr[3] == 255 || client_addr[0] == 127 || client_addr[0] >= 224) {
        return nullptr;
    }

    if (xSemaphoreTake(_mutex, pdMS_TO_TICKS(50)) != pdTRUE) {
        return nullptr;
    }

    // Check if already registered
    for (size_t i = 0; i < _device_count; ++i) {
        if (_devices[i].ip == client_ip) {
            _devices[i].last_seen_epoch = time(nullptr);
            _devices[i].is_online = true;
            DeviceEntry* ptr = &_devices[i];
            xSemaphoreGive(_mutex);

            if (strlen(ptr->mac_str) == 0) {
                char mac_buf[18];
                if (lookupMac(client_ip, mac_buf, sizeof(mac_buf))) {
                    registerOrUpdateDeviceWithMac(client_ip, mac_buf);
                }
            }
            return ptr;
        }
    }

    // Add new device if capacity permits
    if (_device_count < MAX_DEVICES) {
        DeviceEntry& dev = _devices[_device_count++];
        dev.ip = client_ip;
        snprintf(dev.ip_str, sizeof(dev.ip_str), "%u.%u.%u.%u", 
                 client_addr[0], client_addr[1], client_addr[2], client_addr[3]);

        char mac_buf[18] = "";
        char brand[24] = "Generic";
        char model[48] = "Client";
        char cat[24] = "iot_device";
        float conf = 0.20f;

        if (lookupMac(client_ip, mac_buf, sizeof(mac_buf))) {
            strncpy(dev.mac_str, mac_buf, sizeof(dev.mac_str) - 1);
            classifyDevice(mac_buf, dev.ip_str, brand, sizeof(brand), model, sizeof(model), cat, sizeof(cat), &conf);
        } else {
            dev.mac_str[0] = '\0';
            const char* dot = strrchr(dev.ip_str, '.');
            snprintf(model, sizeof(model), "Device (.%s)", dot ? dot + 1 : "x");
        }

        strncpy(dev.brand, brand, sizeof(dev.brand) - 1);
        strncpy(dev.model, model, sizeof(dev.model) - 1);
        strncpy(dev.device_category, cat, sizeof(dev.device_category) - 1);
        dev.confidence_score = conf;
        strncpy(dev.friendly_name, model, sizeof(dev.friendly_name) - 1);
        strncpy(dev.custom_name, model, sizeof(dev.custom_name) - 1);
        dev.protection_enabled = false;
        dev.bedtime_enabled = false;
        dev.is_online = true;
        dev.bedtime_start_min = 22 * 60;
        dev.bedtime_end_min = 6 * 60;
        dev.created_epoch = time(nullptr);
        dev.last_seen_epoch = time(nullptr);

        DeviceEntry* ptr = &dev;
        xSemaphoreGive(_mutex);
        saveDevicesToStorage();
        return ptr;
    }

    xSemaphoreGive(_mutex);
    return nullptr;
}

void DeviceRegistry::recordDnsTelemetry(uint32_t client_ip, const char* domain) {
    if (!domain || strlen(domain) == 0) return;

    if (xSemaphoreTake(_mutex, pdMS_TO_TICKS(10)) != pdTRUE) return;

    DeviceEntry* dev = nullptr;
    for (size_t i = 0; i < _device_count; ++i) {
        if (_devices[i].ip == client_ip) {
            dev = &_devices[i];
            break;
        }
    }

    if (dev) {
        dev->last_seen_epoch = time(nullptr);
        dev->is_online = true;

        // Dynamic passive DNS fingerprinting: refine brand & model if confidence is not definitive
        if (dev->confidence_score < 0.85f) {
            const char* d = domain;
            const char* dot = strrchr(dev->ip_str, '.');
            const char* oct = dot ? (dot + 1) : "x";

            if (strstr(d, "apple.com") || strstr(d, "icloud.com") || strstr(d, "aaplimg.com")) {
                strncpy(dev->brand, "Apple", sizeof(dev->brand) - 1);
                snprintf(dev->model, sizeof(dev->model), "Apple iPhone / iPad (.%s)", oct);
                strncpy(dev->device_category, "smartphone", sizeof(dev->device_category) - 1);
                dev->confidence_score = 0.85f;
            } else if (strstr(d, "samsung.com") || strstr(d, "samsungcloud.com")) {
                strncpy(dev->brand, "Samsung", sizeof(dev->brand) - 1);
                snprintf(dev->model, sizeof(dev->model), "Samsung Galaxy Device (.%s)", oct);
                strncpy(dev->device_category, "smartphone", sizeof(dev->device_category) - 1);
                dev->confidence_score = 0.85f;
            } else if (strstr(d, "miui.com") || strstr(d, "xiaomi.com") || strstr(d, "xiaomi.net")) {
                strncpy(dev->brand, "Xiaomi", sizeof(dev->brand) - 1);
                snprintf(dev->model, sizeof(dev->model), "Xiaomi Smart Device (.%s)", oct);
                strncpy(dev->device_category, "smartphone", sizeof(dev->device_category) - 1);
                dev->confidence_score = 0.85f;
            } else if (strstr(d, "lgtvcommon.com") || strstr(d, "lge.com")) {
                strncpy(dev->brand, "LG Electronics", sizeof(dev->brand) - 1);
                snprintf(dev->model, sizeof(dev->model), "LG webOS Smart TV (.%s)", oct);
                strncpy(dev->device_category, "smart_tv", sizeof(dev->device_category) - 1);
                dev->confidence_score = 0.88f;
            } else if (strstr(d, "playstation.net") || strstr(d, "playstation.com")) {
                strncpy(dev->brand, "Sony", sizeof(dev->brand) - 1);
                snprintf(dev->model, sizeof(dev->model), "Sony PlayStation (.%s)", oct);
                strncpy(dev->device_category, "gaming_console", sizeof(dev->device_category) - 1);
                dev->confidence_score = 0.85f;
            } else if (strstr(d, "msftconnecttest.com") || strstr(d, "windowsupdate.com")) {
                strncpy(dev->brand, "Microsoft", sizeof(dev->brand) - 1);
                snprintf(dev->model, sizeof(dev->model), "Windows PC (.%s)", oct);
                strncpy(dev->device_category, "computer", sizeof(dev->device_category) - 1);
                dev->confidence_score = 0.85f;
            }
        }
    }

    xSemaphoreGive(_mutex);
}

bool DeviceRegistry::toggleProtection(const String& id_or_ip, bool enabled) {
    if (xSemaphoreTake(_mutex, pdMS_TO_TICKS(100)) != pdTRUE) return false;

    int target_id = id_or_ip.toInt();
    bool found = false;
    for (size_t i = 0; i < _device_count; ++i) {
        if ((target_id > 0 && (int)(i + 1) == target_id) || id_or_ip.equals(_devices[i].ip_str) || id_or_ip.equalsIgnoreCase(_devices[i].mac_str)) {
            _devices[i].protection_enabled = enabled;
            found = true;
            break;
        }
    }

    xSemaphoreGive(_mutex);
    if (found) saveDevicesToStorage();
    return found;
}

bool DeviceRegistry::updateDevice(const String& id_or_ip, const String& name, bool bedtime_enabled, 
                                  uint16_t start_min, uint16_t end_min) {
    if (xSemaphoreTake(_mutex, pdMS_TO_TICKS(100)) != pdTRUE) return false;

    int target_id = id_or_ip.toInt();
    bool found = false;
    for (size_t i = 0; i < _device_count; ++i) {
        if ((target_id > 0 && (int)(i + 1) == target_id) || id_or_ip.equals(_devices[i].ip_str) || id_or_ip.equalsIgnoreCase(_devices[i].mac_str)) {
            if (name.length() > 0) {
                strncpy(_devices[i].custom_name, name.c_str(), sizeof(_devices[i].custom_name) - 1);
                _devices[i].custom_name[sizeof(_devices[i].custom_name) - 1] = '\0';
                strncpy(_devices[i].friendly_name, name.c_str(), sizeof(_devices[i].friendly_name) - 1);
                _devices[i].friendly_name[sizeof(_devices[i].friendly_name) - 1] = '\0';
            }
            _devices[i].bedtime_enabled = bedtime_enabled;
            _devices[i].bedtime_start_min = start_min;
            _devices[i].bedtime_end_min = end_min;
            found = true;
            break;
        }
    }

    xSemaphoreGive(_mutex);
    if (found) saveDevicesToStorage();
    return found;
}

bool DeviceRegistry::deleteDevice(const String& id_or_ip) {
    if (xSemaphoreTake(_mutex, pdMS_TO_TICKS(100)) != pdTRUE) return false;

    int target_id = id_or_ip.toInt();
    bool found = false;
    for (size_t i = 0; i < _device_count; ++i) {
        if ((target_id > 0 && (int)(i + 1) == target_id) || id_or_ip.equals(_devices[i].ip_str) || id_or_ip.equalsIgnoreCase(_devices[i].mac_str)) {
            for (size_t j = i; j < _device_count - 1; ++j) {
                _devices[j] = _devices[j + 1];
            }
            _device_count--;
            found = true;
            break;
        }
    }

    xSemaphoreGive(_mutex);
    if (found) saveDevicesToStorage();
    return found;
}

DeviceEntry* DeviceRegistry::getDeviceById(size_t id) {
    if (id > 0 && id <= _device_count) {
        return &_devices[id - 1];
    }
    return nullptr;
}

DeviceEntry* DeviceRegistry::getDeviceByIpOrMac(const String& id_or_ip) {
    int target_id = id_or_ip.toInt();
    for (size_t i = 0; i < _device_count; ++i) {
        if ((target_id > 0 && (int)(i + 1) == target_id) || id_or_ip.equals(_devices[i].ip_str) || id_or_ip.equalsIgnoreCase(_devices[i].mac_str)) {
            return &_devices[i];
        }
    }
    return nullptr;
}

bool DeviceRegistry::matchSuffix(const char* domain, const char* rule) {
    size_t domain_len = strlen(domain);
    size_t rule_len = strlen(rule);

    if (rule_len > domain_len) return false;
    if (strcasecmp(domain, rule) == 0) return true;

    if (domain_len > rule_len && domain[domain_len - rule_len - 1] == '.') {
        return (strcasecmp(domain + (domain_len - rule_len), rule) == 0);
    }
    return false;
}

bool DeviceRegistry::isDomainBlocked(const char* domain) {
    if (xSemaphoreTake(_mutex, pdMS_TO_TICKS(10)) != pdTRUE) {
        return false;
    }

    bool blocked = false;
    for (size_t i = 0; i < _domain_count; ++i) {
        if (matchSuffix(domain, _blocked_domains[i])) {
            blocked = true;
            break;
        }
    }

    xSemaphoreGive(_mutex);
    return blocked;
}

bool DeviceRegistry::addBlockedDomain(const String& domain) {
    String clean = domain;
    clean.trim();
    clean.toLowerCase();
    if (clean.length() == 0 || clean.length() >= MAX_DOMAIN_LEN) return false;

    if (xSemaphoreTake(_mutex, pdMS_TO_TICKS(100)) != pdTRUE) return false;

    for (size_t i = 0; i < _domain_count; ++i) {
        if (clean.equals(_blocked_domains[i])) {
            xSemaphoreGive(_mutex);
            return true;
        }
    }

    if (_domain_count < MAX_BLOCKED_DOMAINS) {
        strncpy(_blocked_domains[_domain_count++], clean.c_str(), MAX_DOMAIN_LEN - 1);
        xSemaphoreGive(_mutex);
        savePoliciesToStorage();
        return true;
    }

    xSemaphoreGive(_mutex);
    return false;
}

bool DeviceRegistry::removeBlockedDomain(const String& domain) {
    String clean = domain;
    clean.trim();
    clean.toLowerCase();

    if (xSemaphoreTake(_mutex, pdMS_TO_TICKS(100)) != pdTRUE) return false;

    bool found = false;
    for (size_t i = 0; i < _domain_count; ++i) {
        if (clean.equals(_blocked_domains[i])) {
            for (size_t j = i; j < _domain_count - 1; ++j) {
                strncpy(_blocked_domains[j], _blocked_domains[j + 1], MAX_DOMAIN_LEN);
            }
            _domain_count--;
            found = true;
            break;
        }
    }

    xSemaphoreGive(_mutex);
    if (found) savePoliciesToStorage();
    return found;
}

void DeviceRegistry::incrementTotalQueries() { _total_queries_today++; }
void DeviceRegistry::incrementBlockedQueries() { _blocked_queries_today++; }
uint32_t DeviceRegistry::getTotalQueries() { return _total_queries_today; }
uint32_t DeviceRegistry::getBlockedQueries() { return _blocked_queries_today; }

void DeviceRegistry::loadFromStorage() {
    // 1. Load Devices
    if (LittleFS.exists("/config/devices.json")) {
        File file = LittleFS.open("/config/devices.json", "r");
        if (file) {
            JsonDocument doc;
            if (deserializeJson(doc, file) == DeserializationError::Ok) {
                JsonArray arr = doc["devices"].as<JsonArray>();
                _device_count = 0;
                for (JsonObject obj : arr) {
                    if (_device_count >= MAX_DEVICES) break;
                    DeviceEntry& dev = _devices[_device_count++];
                    const char* ip = obj["ip"] | "0.0.0.0";
                    strncpy(dev.ip_str, ip, sizeof(dev.ip_str) - 1);
                    IPAddress ip_addr;
                    ip_addr.fromString(dev.ip_str);
                    dev.ip = (uint32_t)ip_addr;

                    const char* mac = obj["mac"] | "";
                    strncpy(dev.mac_str, mac, sizeof(dev.mac_str) - 1);

                    const char* brand = obj["brand"] | "Generic";
                    strncpy(dev.brand, brand, sizeof(dev.brand) - 1);

                    const char* model = obj["model"] | "Client";
                    strncpy(dev.model, model, sizeof(dev.model) - 1);

                    const char* cat = obj["category"] | "iot_device";
                    strncpy(dev.device_category, cat, sizeof(dev.device_category) - 1);

                    dev.confidence_score = obj["confidence"] | 0.5f;

                    const char* name = obj["name"] | dev.model;
                    strncpy(dev.friendly_name, name, sizeof(dev.friendly_name) - 1);

                    const char* custom = obj["custom_name"] | name;
                    strncpy(dev.custom_name, custom, sizeof(dev.custom_name) - 1);

                    dev.protection_enabled = obj["protection_enabled"] | false;
                    dev.bedtime_enabled = obj["bedtime_enabled"] | false;
                    dev.bedtime_start_min = obj["bedtime_start"] | (22 * 60);
                    dev.bedtime_end_min = obj["bedtime_end"] | (6 * 60);
                    dev.last_seen_epoch = obj["last_seen"] | 0;
                    dev.created_epoch = obj["created_at"] | 0;
                    dev.is_online = true;
                }
            }
            file.close();
        }
    }

    // 2. Load Blocked Domains
    if (LittleFS.exists("/config/policies.json")) {
        File file = LittleFS.open("/config/policies.json", "r");
        if (file) {
            JsonDocument doc;
            if (deserializeJson(doc, file) == DeserializationError::Ok) {
                JsonArray arr = doc["blocked_domains"].as<JsonArray>();
                _domain_count = 0;
                for (const char* domain : arr) {
                    if (_domain_count >= MAX_BLOCKED_DOMAINS) break;
                    strncpy(_blocked_domains[_domain_count++], domain, MAX_DOMAIN_LEN - 1);
                }
            }
            file.close();
        }
    } else {
        static const char* const BUILTIN_DEFAULT_DOMAINS[] = {
            // Facebook Reels
            "facebook.com", "fb.com", "fb.watch", "fb.me", "fbcdn.net",
            "fbsbx.com", "facebook.net", "messenger.com", "m.me",
            // YouTube Shorts
            "youtube.com", "youtu.be", "yt.be", "ytimg.com", "yt3.ggpht.com",
            "ggpht.com", "googlevideo.com", "youtubei.googleapis.com",
            "youtubekids.com", "youtube-nocookie.com", "youtubeeducation.com",
            "youtubegaming.com",
            // Instagram Reels
            "instagram.com", "cdninstagram.com", "igcdn.com", "ig.me",
            "instagr.am", "threads.net", "threads.com",
            // TikTok
            "tiktok.com", "tiktokv.com", "tiktokv.us", "tiktokcdn.com",
            "tiktokcdn-in.com", "ttwstatic.com", "byteoversea.com",
            "ibytedtos.com", "ibyteimg.com", "musical.ly",
            // 18+ sites
            "pornhub.com", "xvideos.com", "xvideos2.com", "xnxx.com",
            "xhamster.com", "redtube.com", "youporn.com", "chaturbate.com",
            "stripchat.com", "onlyfans.com", "fansly.com", "manyvids.com",
            "cam4.com", "livejasmin.com", "bongacams.com", "camsoda.com",
            "myfreecams.com", "brazzers.com", "spankbang.com", "beeg.com",
            "porn.com", "tube8.com", "tnaflix.com", "hclips.com",
            "upornia.com", "vjav.com", "javhd.com", "motherless.com",
            "heavy-r.com", "eporner.com", "porntrex.com", "hqporner.com",
            "pornhd.com", "pornone.com", "txxx.com", "ixxx.com",
            "redgifs.com", "literotica.com", "youjizz.com", "jizzbunker.com",
            "sunporno.com", "porn300.com", "pornhat.com", "vrporn.com",
            "nhentai.net", "hanime.tv", "hentaihaven.xxx", "rule34.xxx",
            "e621.net", "adultfriendfinder.com", "ashleymadison.com", "ome.tv",
            "chatroulette.com",
            // Ads & trackers
            "doubleclick.net", "googlesyndication.com", "googleadservices.com",
            "google-analytics.com", "googletagmanager.com",
            "googletagservices.com", "adservice.google.com",
            "amazon-adsystem.com", "adnxs.com", "appnexus.com", "criteo.com",
            "criteo.net", "taboola.com", "outbrain.com", "moatads.com",
            "scorecardresearch.com", "quantserve.com", "quantcount.com",
            "zedo.com", "adcolony.com", "applovin.com",
            "unityads.unity3d.com", "vungle.com", "chartboost.com",
            "supersonicads.com", "mopub.com", "inmobi.com", "startapp.com",
            "tapjoy.com", "adform.net", "smartadserver.com",
            "rubiconproject.com", "pubmatic.com", "openx.net",
            "casalemedia.com", "33across.com", "sharethrough.com", "teads.tv",
            "spotxchange.com", "freewheel.tv", "adsafeprotected.com",
            "serving-sys.com", "flashtalking.com", "mathtag.com",
            "bluekai.com", "demdex.net", "krxd.net", "exelator.com",
            "rlcdn.com", "agkn.com", "hotjar.com", "mixpanel.com",
            "segment.io", "amplitude.com", "branch.io", "adjust.com",
            "appsflyer.com", "kochava.com", "clarity.ms",
            // Malware / cryptomining
            "malware-traffic-analysis.net", "vxvault.net",
            "cybercrime-tracker.net", "malwaredomainlist.com", "bfore.ai",
            "tracker.zemana.com", "amtso.org", "malware.wicar.org",
            "coinhive.com", "coin-hive.com", "crypto-loot.com",
            "cryptoloot.pro", "webminepool.com", "webmine.pro", "minero.cc",
            "authedmine.com", "deepminer.net"
        };

        _domain_count = 0;
        for (const char* domain : BUILTIN_DEFAULT_DOMAINS) {
            if (_domain_count >= MAX_BLOCKED_DOMAINS) break;
            strncpy(_blocked_domains[_domain_count], domain, MAX_DOMAIN_LEN - 1);
            _blocked_domains[_domain_count][MAX_DOMAIN_LEN - 1] = '\0';
            _domain_count++;
        }
        savePoliciesToStorage();
    }
}

void DeviceRegistry::saveDevicesToStorage() {
    if (!LittleFS.exists("/config")) {
        LittleFS.mkdir("/config");
    }
    JsonDocument doc;
    JsonArray arr = doc["devices"].to<JsonArray>();

    for (size_t i = 0; i < _device_count; ++i) {
        JsonObject obj = arr.add<JsonObject>();
        obj["ip"] = _devices[i].ip_str;
        obj["mac"] = _devices[i].mac_str;
        obj["name"] = _devices[i].friendly_name;
        obj["custom_name"] = _devices[i].custom_name;
        obj["brand"] = _devices[i].brand;
        obj["model"] = _devices[i].model;
        obj["category"] = _devices[i].device_category;
        obj["confidence"] = _devices[i].confidence_score;
        obj["protection_enabled"] = _devices[i].protection_enabled;
        obj["bedtime_enabled"] = _devices[i].bedtime_enabled;
        obj["bedtime_start"] = _devices[i].bedtime_start_min;
        obj["bedtime_end"] = _devices[i].bedtime_end_min;
        obj["last_seen"] = _devices[i].last_seen_epoch;
        obj["created_at"] = _devices[i].created_epoch;
    }

    File file = LittleFS.open("/config/devices.json.tmp", "w");
    if (file) {
        serializeJson(doc, file);
        file.close();
        LittleFS.remove("/config/devices.json");
        LittleFS.rename("/config/devices.json.tmp", "/config/devices.json");
    }
}

void DeviceRegistry::savePoliciesToStorage() {
    if (!LittleFS.exists("/config")) {
        LittleFS.mkdir("/config");
    }
    JsonDocument doc;
    JsonArray arr = doc["blocked_domains"].to<JsonArray>();

    for (size_t i = 0; i < _domain_count; ++i) {
        arr.add(_blocked_domains[i]);
    }

    File file = LittleFS.open("/config/policies.json.tmp", "w");
    if (file) {
        serializeJson(doc, file);
        file.close();
        LittleFS.remove("/config/policies.json");
        LittleFS.rename("/config/policies.json.tmp", "/config/policies.json");
    }
}

String DeviceRegistry::getDevicesJson() {
    JsonDocument doc;
    JsonArray arr = doc.to<JsonArray>();

    time_t now = time(nullptr);
    char now_iso[24];
    struct tm* tm_now = gmtime(&now);
    if (tm_now && now > 100000) {
        strftime(now_iso, sizeof(now_iso), "%Y-%m-%dT%H:%M:%SZ", tm_now);
    } else {
        strncpy(now_iso, "2026-11-17T00:00:00Z", sizeof(now_iso));
    }

    xSemaphoreTake(_mutex, portMAX_DELAY);
    for (size_t i = 0; i < _device_count; ++i) {
        JsonObject obj = arr.add<JsonObject>();
        obj["id"] = (int)(i + 1);
        obj["name"] = strlen(_devices[i].custom_name) > 0 ? _devices[i].custom_name : _devices[i].friendly_name;
        obj["custom_name"] = _devices[i].custom_name;
        obj["brand"] = _devices[i].brand;
        obj["model"] = _devices[i].model;
        obj["device_category"] = _devices[i].device_category;
        obj["confidence_score"] = _devices[i].confidence_score;
        obj["ip_address"] = _devices[i].ip_str;
        obj["network_identifier"] = strlen(_devices[i].mac_str) > 0 ? _devices[i].mac_str : _devices[i].ip_str;
        obj["profile_id"] = nullptr;
        obj["override_policy_id"] = nullptr;
        obj["enabled"] = _devices[i].protection_enabled;
        obj["last_seen"] = now_iso;
        obj["is_online"] = _devices[i].is_online;
        obj["presence_updated_at"] = now_iso;
        obj["created_at"] = now_iso;
        obj["updated_at"] = now_iso;
    }
    xSemaphoreGive(_mutex);

    String output;
    serializeJson(arr, output);
    return output;
}

String DeviceRegistry::getDeviceJson(size_t id) {
    if (id == 0) return "{}";

    xSemaphoreTake(_mutex, portMAX_DELAY);
    if (id > _device_count) {
        xSemaphoreGive(_mutex);
        return "{}";
    }

    size_t i = id - 1;
    JsonDocument doc;
    JsonObject obj = doc.to<JsonObject>();

    time_t now = time(nullptr);
    char now_iso[24];
    struct tm* tm_now = gmtime(&now);
    if (tm_now && now > 100000) {
        strftime(now_iso, sizeof(now_iso), "%Y-%m-%dT%H:%M:%SZ", tm_now);
    } else {
        strncpy(now_iso, "2026-11-17T00:00:00Z", sizeof(now_iso));
    }

    obj["id"] = (int)id;
    obj["name"] = strlen(_devices[i].custom_name) > 0 ? _devices[i].custom_name : _devices[i].friendly_name;
    obj["custom_name"] = _devices[i].custom_name;
    obj["brand"] = _devices[i].brand;
    obj["model"] = _devices[i].model;
    obj["device_category"] = _devices[i].device_category;
    obj["confidence_score"] = _devices[i].confidence_score;
    obj["ip_address"] = _devices[i].ip_str;
    obj["network_identifier"] = strlen(_devices[i].mac_str) > 0 ? _devices[i].mac_str : _devices[i].ip_str;
    obj["profile_id"] = nullptr;
    obj["override_policy_id"] = nullptr;
    obj["enabled"] = _devices[i].protection_enabled;
    obj["last_seen"] = now_iso;
    obj["is_online"] = _devices[i].is_online;
    obj["presence_updated_at"] = now_iso;
    obj["created_at"] = now_iso;
    obj["updated_at"] = now_iso;

    xSemaphoreGive(_mutex);

    String output;
    serializeJson(obj, output);
    return output;
}

String DeviceRegistry::getPoliciesJson() {
    JsonDocument doc;
    JsonArray policies = doc.to<JsonArray>();
    JsonObject policy = policies.add<JsonObject>();

    policy["id"] = 1;
    policy["name"] = "NetNest Lite Protection Policy";
    policy["safe_search_enabled"] = false;
    policy["safe_browsing_enabled"] = true;
    policy["parental_control_enabled"] = true;
    policy["enabled"] = true;

    JsonArray rules = policy["rules"].to<JsonArray>();
    xSemaphoreTake(_mutex, portMAX_DELAY);
    for (size_t i = 0; i < _domain_count; ++i) {
        JsonObject r = rules.add<JsonObject>();
        r["id"] = (int)(i + 1);
        r["policy_id"] = 1;
        r["type"] = "DOMAIN";
        r["target"] = _blocked_domains[i];
        r["action"] = "BLOCK";
        r["enabled"] = true;
    }
    xSemaphoreGive(_mutex);

    String output;
    serializeJson(policies, output);
    return output;
}

String DeviceRegistry::getStatsJson() {
    JsonDocument doc;
    doc["queries_today"] = _total_queries_today;
    doc["blocked_today"] = _blocked_queries_today;
    
    size_t protected_count = 0;
    xSemaphoreTake(_mutex, portMAX_DELAY);
    for (size_t i = 0; i < _device_count; ++i) {
        if (_devices[i].protection_enabled) protected_count++;
    }
    doc["total_devices"] = _device_count;
    doc["protected_devices"] = protected_count;
    xSemaphoreGive(_mutex);

    String output;
    serializeJson(doc, output);
    return output;
}
