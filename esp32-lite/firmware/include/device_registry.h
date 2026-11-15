#ifndef NETNEST_DEVICE_REGISTRY_H
#define NETNEST_DEVICE_REGISTRY_H

#include "config.h"
#include <IPAddress.h>

struct DeviceEntry {
    uint32_t ip;               // In network byte order (s_addr)
    char ip_str[16];           // "192.168.0.105"
    char friendly_name[MAX_DEVICE_NAME_LEN];
    bool protection_enabled;   // true = filter child; false = bypass parent/guest
    bool bedtime_enabled;      // true = bedtime schedule active
    uint16_t bedtime_start_min;// e.g. 22:00 = 1320
    uint16_t bedtime_end_min;  // e.g. 06:00 = 360
    uint32_t last_seen_epoch;
};

class DeviceRegistry {
public:
    DeviceRegistry();
    void init();

    // Device Management
    bool isDeviceProtected(uint32_t client_ip);
    bool isDeviceInBedtime(uint32_t client_ip, int current_minute_of_day);
    DeviceEntry* getOrCreateDevice(uint32_t client_ip);
    bool toggleProtection(const String& ip_str, bool enabled);
    bool updateDevice(const String& ip_str, const String& name, bool bedtime_enabled, 
                      uint16_t start_min, uint16_t end_min);
    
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
};

extern DeviceRegistry g_registry;

#endif // NETNEST_DEVICE_REGISTRY_H
