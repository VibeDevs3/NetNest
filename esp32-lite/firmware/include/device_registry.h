#ifndef NETNEST_DEVICE_REGISTRY_H
#define NETNEST_DEVICE_REGISTRY_H

#include "config.h"
#include <IPAddress.h>

struct DeviceEntry {
    uint32_t ip;               // In network byte order (s_addr)
    char ip_str[16];           // "192.168.0.105"
    char mac_str[18];          // "aa:bb:cc:dd:ee:ff"
    char friendly_name[MAX_DEVICE_NAME_LEN];
    char custom_name[MAX_DEVICE_NAME_LEN];
    char brand[24];            // e.g. "Apple", "Samsung", "Google", "Xiaomi"
    char model[48];            // e.g. "Apple iPhone / iPad (.105)"
    char device_category[24];  // e.g. "smartphone", "smart_tv", "computer", "gaming_console"
    float confidence_score;    // e.g. 0.70, 0.40, 0.85
    bool protection_enabled;   // true = filter child; false = bypass parent/guest
    bool bedtime_enabled;      // true = bedtime schedule active
    bool is_online;            // true if active/seen
    uint16_t bedtime_start_min;// e.g. 22:00 = 1320
    uint16_t bedtime_end_min;  // e.g. 06:00 = 360
    uint32_t last_seen_epoch;
    uint32_t created_epoch;
};

class DeviceRegistry {
public:
    DeviceRegistry();
    void init();

    // Device Management & Active Discovery
    bool isDeviceProtected(uint32_t client_ip);
    bool isDeviceInBedtime(uint32_t client_ip, int current_minute_of_day);
    DeviceEntry* getOrCreateDevice(uint32_t client_ip);
    bool toggleProtection(const String& id_or_ip, bool enabled);
    bool updateDevice(const String& id_or_ip, const String& name, bool bedtime_enabled, 
                      uint16_t start_min, uint16_t end_min);
    bool deleteDevice(const String& id_or_ip);
    DeviceEntry* getDeviceById(size_t id);
    DeviceEntry* getDeviceByIpOrMac(const String& id_or_ip);

    // Active Discovery & Telemetry
    bool discoverDevices();
    void sweepSubnetArp();
    void syncFromLwipArp();
    bool lookupMac(uint32_t client_ip, char* mac_out, size_t mac_out_len);
    void classifyDevice(const char* mac_str, const char* ip_str,
                        char* brand_out, size_t brand_len,
                        char* model_out, size_t model_len,
                        char* cat_out, size_t cat_len,
                        float* conf_out);
    void recordDnsTelemetry(uint32_t client_ip, const char* domain);

    // Domain Policy Management
    bool isDomainBlocked(const char* domain);
    bool addBlockedDomain(const String& domain);
    bool removeBlockedDomain(const String& domain);
    
    // Live Telemetry
    void incrementTotalQueries();
    void incrementBlockedQueries();
    uint32_t getTotalQueries();
    uint32_t getBlockedQueries();

    // Global Filtering Controls
    bool isGlobalFilteringActive();
    void setGlobalFiltering(bool enabled);
    void pauseGlobalFiltering(uint32_t duration_minutes);
    void resumeGlobalFiltering();
    bool isPaused();
    String getPausedUntilIso();

    // Storage Persistence
    void loadFromStorage();
    void saveDevicesToStorage();
    void savePoliciesToStorage();

    // Serialization for REST API
    String getDevicesJson();
    String getDeviceJson(size_t id);
    String getPoliciesJson();
    String getStatsJson();

private:
    DeviceEntry _devices[MAX_DEVICES];
    size_t _device_count;

    char _blocked_domains[MAX_BLOCKED_DOMAINS][MAX_DOMAIN_LEN];
    size_t _domain_count;

    uint32_t _total_queries_today;
    uint32_t _blocked_queries_today;

    bool _global_filtering_enabled;
    unsigned long _pause_until_ms;

    SemaphoreHandle_t _mutex;

    bool matchSuffix(const char* domain, const char* rule);
    void registerOrUpdateDeviceWithMac(uint32_t ip, const char* mac);
};

extern DeviceRegistry g_registry;

#endif // NETNEST_DEVICE_REGISTRY_H
