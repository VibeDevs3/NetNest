#include "config.h"
#include "device_registry.h"
#include "dns_engine.h"
#include "rest_server.h"

#include <WiFi.h>
#include <ESPmDNS.h>
#include <LittleFS.h>
#include <ArduinoJson.h>
#include <time.h>

// Wi-Fi Credentials for testing / staging
const char* WIFI_SSID = "NetNest_Test_Network";
const char* WIFI_PASS = "12345678";

// Task Handlers for Dual-Core FreeRTOS execution
TaskHandle_t g_dns_task_handle = nullptr;

// Real-Time DNS loop pinned to CPU Core 0
void DnsTask(void* parameter) {
    g_dns_engine.start(NETNEST_DNS_PORT);
    
    for (;;) {
        g_dns_engine.process();
        vTaskDelay(pdMS_TO_TICKS(1)); // Yield to prevent watchdog starvation
    }
}

void setup() {
    Serial.begin(115200);
    delay(500);
    Serial.println("\n======================================");
    Serial.println("  NetNest Lite Appliance Initializing ");
    Serial.println("======================================");

    // 1. Mount LittleFS with auto-format if corrupted
    if (!LittleFS.begin(true)) {
        Serial.println("[ERR] LittleFS Mount Failed");
    } else {
        Serial.println("[OK]  LittleFS Mounted Successfully");
        if (!LittleFS.exists("/config")) {
            LittleFS.mkdir("/config");
        }
    }

    // 2. Initialize In-Memory Device & Domain Registry
    g_registry.init();
    Serial.println("[OK]  Device & Policy Registry Initialized");

    // 3. Connect to Local Wi-Fi (Loaded from LittleFS or default)
    String target_ssid = WIFI_SSID;
    String target_pass = WIFI_PASS;
    if (LittleFS.exists("/config/wifi.json")) {
        File wf = LittleFS.open("/config/wifi.json", "r");
        if (wf) {
            JsonDocument wDoc;
            if (deserializeJson(wDoc, wf) == DeserializationError::Ok) {
                const char* s = wDoc["ssid"] | "";
                const char* p = wDoc["password"] | "";
                if (strlen(s) > 0) {
                    target_ssid = String(s);
                    target_pass = String(p);
                    Serial.printf("[INFO] Loaded stored Wi-Fi: %s\n", target_ssid.c_str());
                }
            }
            wf.close();
        }
    }

    WiFi.mode(WIFI_STA);
    WiFi.begin(target_ssid.c_str(), target_pass.c_str());
    Serial.printf("[INFO] Connecting to Wi-Fi '%s'", target_ssid.c_str());

    uint32_t start_connect = millis();
    while (WiFi.status() != WL_CONNECTED && millis() - start_connect < 12000) {
        delay(500);
        Serial.print(".");
    }

    if (WiFi.status() == WL_CONNECTED) {
        Serial.println("\n[OK]  Connected to Wi-Fi!");
        Serial.print("[INFO] Local IP: ");
        Serial.println(WiFi.localIP());
    } else {
        Serial.println("\n[WARN] Wi-Fi connection timed out. Starting Setup Hotspot...");
        WiFi.disconnect();
        WiFi.mode(WIFI_AP);
        WiFi.softAP("NetNest-Lite-Setup", "");
        Serial.print("[INFO] Setup Hotspot IP: ");
        Serial.println(WiFi.softAPIP());
    }

    // 4. Initialize SNTP for Bangladesh Standard Time (UTC+6)
    configTime(NETNEST_TIMEZONE_OFFSET_SEC, NETNEST_DAYLIGHT_OFFSET_SEC, 
               NETNEST_NTP_SERVER_1, NETNEST_NTP_SERVER_2);
    Serial.println("[OK]  SNTP Synchronizing with bd.pool.ntp.org");

    // 5. Start mDNS Responder
    if (MDNS.begin(NETNEST_MDNS_SERVICE)) {
        MDNS.addService("netnest", "tcp", NETNEST_HTTP_PORT);
        MDNS.addServiceTxt("netnest", "tcp", "name", NETNEST_MODEL_NAME);
        MDNS.addServiceTxt("netnest", "tcp", "model", NETNEST_MODEL_NAME);
        MDNS.addServiceTxt("netnest", "tcp", "flavor", NETNEST_FLAVOR);
        MDNS.addServiceTxt("netnest", "tcp", "api", "/api/v1");
        MDNS.addServiceTxt("netnest", "tcp", "fw", NETNEST_FIRMWARE_VERSION);
        Serial.println("[OK]  mDNS Active: _netnest._tcp.local");
    }

    // 6. Start Asynchronous HTTP REST Server on Core 1
    g_rest_server.start(NETNEST_HTTP_PORT);
    Serial.println("[OK]  REST API Server Active on Port 80");

    // 7. Pin Real-Time DNS Engine Task to Core 0
    xTaskCreatePinnedToCore(
        DnsTask,
        "DnsEngineTask",
        8192,               // Stack size (8 KB)
        nullptr,
        configMAX_PRIORITIES - 2, // High priority
        &g_dns_task_handle,
        0                   // CPU Core 0
    );
    Serial.println("[OK]  DNS Engine Task pinned to Core 0 (UDP :53)");
    Serial.println("======================================");
    Serial.println("  NetNest Lite is LIVE and PROTECTING ");
    Serial.println("======================================\n");
}

void loop() {
    // Core 1 loop: handles system maintenance and status blink
    vTaskDelay(pdMS_TO_TICKS(1000));
}
