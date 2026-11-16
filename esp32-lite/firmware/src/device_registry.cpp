#include "device_registry.h"
#include <LittleFS.h>
#include <ArduinoJson.h>

DeviceRegistry g_registry;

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
        strftime(buf, sizeof(buf), "%Y-%m-%dT%H:%M:%SZ", tm_info);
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
            _devices[i].last_seen_epoch = millis() / 1000;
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

DeviceEntry* DeviceRegistry::getOrCreateDevice(uint32_t client_ip) {
    if (xSemaphoreTake(_mutex, pdMS_TO_TICKS(50)) != pdTRUE) {
        return nullptr;
    }

    // Check if already registered
    for (size_t i = 0; i < _device_count; ++i) {
        if (_devices[i].ip == client_ip) {
            _devices[i].last_seen_epoch = millis() / 1000;
            DeviceEntry* ptr = &_devices[i];
            xSemaphoreGive(_mutex);
            return ptr;
        }
    }

    // Add new device if capacity permits
    if (_device_count < MAX_DEVICES) {
        DeviceEntry& dev = _devices[_device_count++];
        dev.ip = client_ip;
        IPAddress ip_addr(client_ip);
        snprintf(dev.ip_str, sizeof(dev.ip_str), "%u.%u.%u.%u", 
                 ip_addr[0], ip_addr[1], ip_addr[2], ip_addr[3]);
        snprintf(dev.friendly_name, sizeof(dev.friendly_name), "Device %s", dev.ip_str);
        dev.protection_enabled = false; // Default: Guests & new devices BYPASS filtering
        dev.bedtime_enabled = false;
        dev.bedtime_start_min = 22 * 60; // 22:00
        dev.bedtime_end_min = 6 * 60;    // 06:00
        dev.last_seen_epoch = millis() / 1000;

        DeviceEntry* ptr = &dev;
        xSemaphoreGive(_mutex);
        saveDevicesToStorage();
        return ptr;
    }

    xSemaphoreGive(_mutex);
    return nullptr;
}

bool DeviceRegistry::toggleProtection(const String& ip_str, bool enabled) {
    if (xSemaphoreTake(_mutex, pdMS_TO_TICKS(100)) != pdTRUE) return false;

    bool found = false;
    for (size_t i = 0; i < _device_count; ++i) {
        if (ip_str.equals(_devices[i].ip_str)) {
            _devices[i].protection_enabled = enabled;
            found = true;
            break;
        }
    }

    xSemaphoreGive(_mutex);
    if (found) saveDevicesToStorage();
    return found;
}

bool DeviceRegistry::updateDevice(const String& ip_str, const String& name, bool bedtime_enabled, 
                                  uint16_t start_min, uint16_t end_min) {
    if (xSemaphoreTake(_mutex, pdMS_TO_TICKS(100)) != pdTRUE) return false;

    bool found = false;
    for (size_t i = 0; i < _device_count; ++i) {
        if (ip_str.equals(_devices[i].ip_str)) {
            if (name.length() > 0) {
                strncpy(_devices[i].friendly_name, name.c_str(), sizeof(_devices[i].friendly_name) - 1);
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

bool DeviceRegistry::matchSuffix(const char* domain, const char* rule) {
    size_t domain_len = strlen(domain);
    size_t rule_len = strlen(rule);

    if (rule_len > domain_len) return false;
    if (strcasecmp(domain, rule) == 0) return true; // Exact match

    // Check if domain ends with ".rule" (e.g. "www.tiktok.com" matches "tiktok.com")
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

    // Check if already in list
    for (size_t i = 0; i < _domain_count; ++i) {
        if (clean.equals(_blocked_domains[i])) {
            xSemaphoreGive(_mutex);
            return true; // Already exists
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
            // Shift remaining elements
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
                    strncpy(dev.friendly_name, obj["name"] | dev.ip_str, sizeof(dev.friendly_name) - 1);
                    dev.protection_enabled = obj["protection_enabled"] | false;
                    dev.bedtime_enabled = obj["bedtime_enabled"] | false;
                    dev.bedtime_start_min = obj["bedtime_start"] | (22 * 60);
                    dev.bedtime_end_min = obj["bedtime_end"] | (6 * 60);
                    dev.last_seen_epoch = obj["last_seen"] | 0;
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
        // Pre-seed the built-in out-of-the-box protection list.
        // Keep in sync with android/.../LiteBuiltInBlocklist.kt and the simulator.
        // DNS filtering cannot isolate Reels/Shorts from the rest of an app, so the
        // Reels categories block the full parent platform by design.
        static const char* const BUILTIN_DEFAULT_DOMAINS[] = {
            // Facebook Reels (whole Facebook)
            "facebook.com", "fb.com", "fb.watch", "fb.me", "fbcdn.net",
            "fbsbx.com", "facebook.net", "messenger.com", "m.me",
            // YouTube Reels / Shorts (whole YouTube)
            "youtube.com", "youtu.be", "yt.be", "ytimg.com", "yt3.ggpht.com",
            "ggpht.com", "googlevideo.com", "youtubei.googleapis.com",
            "youtubekids.com", "youtube-nocookie.com", "youtubeeducation.com",
            "youtubegaming.com",
            // Instagram Reels (whole Instagram)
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
            // Virus / malware / cryptomining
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
    JsonDocument doc;
    JsonArray arr = doc["devices"].to<JsonArray>();

    for (size_t i = 0; i < _device_count; ++i) {
        JsonObject obj = arr.add<JsonObject>();
        obj["ip"] = _devices[i].ip_str;
        obj["name"] = _devices[i].friendly_name;
        obj["protection_enabled"] = _devices[i].protection_enabled;
        obj["bedtime_enabled"] = _devices[i].bedtime_enabled;
        obj["bedtime_start"] = _devices[i].bedtime_start_min;
        obj["bedtime_end"] = _devices[i].bedtime_end_min;
        obj["last_seen"] = _devices[i].last_seen_epoch;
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

    xSemaphoreTake(_mutex, portMAX_DELAY);
    for (size_t i = 0; i < _device_count; ++i) {
        JsonObject obj = arr.add<JsonObject>();
        obj["id"] = (int)(i + 1);
        obj["name"] = _devices[i].friendly_name;
        obj["custom_name"] = _devices[i].friendly_name;
        obj["brand"] = "Generic";
        obj["model"] = "Client";
        obj["device_category"] = "generic";
        obj["confidence_score"] = 0.8;
        obj["ip_address"] = _devices[i].ip_str;
        obj["network_identifier"] = _devices[i].ip_str;
        obj["enabled"] = _devices[i].protection_enabled;
        obj["is_online"] = true;
        obj["created_at"] = "2026-11-15T00:00:00Z";
        obj["updated_at"] = "2026-11-15T00:00:00Z";
    }
    xSemaphoreGive(_mutex);

    String output;
    serializeJson(arr, output);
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
