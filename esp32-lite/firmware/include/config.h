#ifndef NETNEST_CONFIG_H
#define NETNEST_CONFIG_H

#include <Arduino.h>

// Firmware Metadata
#define NETNEST_FIRMWARE_VERSION "1.0.0"
#define NETNEST_MODEL_NAME "NetNest Lite"
#define NETNEST_HARDWARE_NAME "ESP32-WROOM-32"
#define NETNEST_FLAVOR "esp32"

// Network Configuration
#define NETNEST_DNS_PORT 53
#define NETNEST_HTTP_PORT 80
#define NETNEST_MDNS_SERVICE "netnest-lite"
#define NETNEST_DEFAULT_UPSTREAM_DNS "1.1.1.1"
#define NETNEST_FALLBACK_UPSTREAM_DNS "8.8.8.8"

// Bangladesh Standard Time (UTC+6, No Daylight Saving)
#define NETNEST_NTP_SERVER_1 "bd.pool.ntp.org"
#define NETNEST_NTP_SERVER_2 "time.google.com"
#define NETNEST_TIMEZONE_OFFSET_SEC (6 * 3600)
#define NETNEST_DAYLIGHT_OFFSET_SEC 0

// Hardware Resource Capacities
#define MAX_DEVICES 64
#define MAX_BLOCKED_DOMAINS 500
#define MAX_DOMAIN_LEN 64
#define MAX_DEVICE_NAME_LEN 32
#define MAX_CONCURRENT_DNS_QUERIES 128
#define DNS_QUERY_TIMEOUT_MS 2500

// Hardware Status LED Pin (Built-in LED on ESP32 DevKit is usually GPIO 2)
#define STATUS_LED_PIN 2

#endif // NETNEST_CONFIG_H
