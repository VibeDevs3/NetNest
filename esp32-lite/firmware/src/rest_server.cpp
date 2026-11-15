#include "rest_server.h"
#include "device_registry.h"
#include <ArduinoJson.h>
#include <WiFi.h>

RestServer g_rest_server;

RestServer::RestServer() : _server(NETNEST_HTTP_PORT) {}

void RestServer::start(uint16_t port) {
    setupRoutes();
    _server.begin();
}

void RestServer::setupRoutes() {
    // 1. Health Status
    _server.on("/api/v1/health", HTTP_GET, [](AsyncWebServerRequest *request) {
        JsonDocument doc;
        doc["status"] = "healthy";
        doc["dns_engine"] = "active";
        doc["dns_port"] = NETNEST_DNS_PORT;
        doc["uptime_seconds"] = millis() / 1000;
        doc["free_heap_bytes"] = ESP.getFreeHeap();

        String res;
        serializeJson(doc, res);
        request->send(200, "application/json", res);
    });

    // 2. System Metadata (For Android mDNS & Flavor detection)
    _server.on("/api/v1/system/info", HTTP_GET, [](AsyncWebServerRequest *request) {
        JsonDocument doc;
        doc["name"] = NETNEST_MODEL_NAME;
        doc["model"] = NETNEST_MODEL_NAME;
        doc["hardware"] = NETNEST_HARDWARE_NAME;
        doc["firmware_version"] = NETNEST_FIRMWARE_VERSION;
        doc["flavor"] = NETNEST_FLAVOR;
        doc["local_ip"] = WiFi.localIP().toString();
        doc["dns_port"] = NETNEST_DNS_PORT;

        JsonObject feats = doc["features"].to<JsonObject>();
        feats["per_device_toggle"] = true;
        feats["custom_domain_blacklist"] = true;
        feats["bedtime_schedules"] = true;
        feats["adguard_engine"] = false;
        feats["deep_activity_history"] = false;

        String res;
        serializeJson(doc, res);
        request->send(200, "application/json", res);
    });

    // 3. List Connected Devices
    _server.on("/api/v1/devices", HTTP_GET, [](AsyncWebServerRequest *request) {
        String res = g_registry.getDevicesJson();
        request->send(200, "application/json", res);
    });

    // 4. Toggle Device Protection: PUT /api/v1/devices/{ip}/toggle
    _server.on("^\\/api\\/v1\\/devices\\/([0-9\\.]+)\\/toggle$", HTTP_PUT, 
        [](AsyncWebServerRequest *request) {}, nullptr, 
        [](AsyncWebServerRequest *request, uint8_t *data, size_t len, size_t index, size_t total) {
            String ip_str = request->pathArg(0);
            JsonDocument doc;
            DeserializationError err = deserializeJson(doc, data, len);
            
            if (err == DeserializationError::Ok) {
                bool enabled = doc["protection_enabled"] | false;
                if (g_registry.toggleProtection(ip_str, enabled)) {
                    request->send(200, "application/json", "{\"status\":\"ok\",\"ip\":\"" + ip_str + "\",\"protection_enabled\":" + (enabled ? "true" : "false") + "}");
                    return;
                }
            }
            request->send(400, "application/json", "{\"detail\":\"Failed to toggle protection for device\"}");
        }
    );

    // 5. Update Device Details (Name, Bedtime, or Enabled state)
    _server.on("^\\/api\\/v1\\/devices\\/([0-9\\.]+)$", HTTP_PUT, 
        [](AsyncWebServerRequest *request) {}, nullptr, 
        [](AsyncWebServerRequest *request, uint8_t *data, size_t len, size_t index, size_t total) {
            String id_or_ip = request->pathArg(0);
            JsonDocument doc;
            if (deserializeJson(doc, data, len) == DeserializationError::Ok) {
                String name = doc["name"] | doc["custom_name"] | "";
                bool bedtime = doc["bedtime_enabled"] | false;
                uint16_t start_min = doc["bedtime_start"] | (22 * 60);
                uint16_t end_min = doc["bedtime_end"] | (6 * 60);

                if (doc.containsKey("enabled")) {
                    bool enabled = doc["enabled"].as<bool>();
                    g_registry.toggleProtection(id_or_ip, enabled);
                }

                if (g_registry.updateDevice(id_or_ip, name, bedtime, start_min, end_min)) {
                    request->send(200, "application/json", "{\"status\":\"updated\",\"id\":" + id_or_ip + ",\"enabled\":" + (doc["enabled"] | false ? "true" : "false") + "}");
                    return;
                }
            }
            request->send(200, "application/json", "{\"status\":\"ok\"}");
        }
    );

    // 6. List Policies & Rules
    _server.on("/api/v1/policies", HTTP_GET, [](AsyncWebServerRequest *request) {
        String res = g_registry.getPoliciesJson();
        request->send(200, "application/json", res);
    });

    // 7. Add Rule: POST /api/v1/policies or POST /api/v1/policies/{id}/rules
    _server.on("^\\/api\\/v1\\/policies(?:\\/([0-9]+)\\/rules)?$", HTTP_POST, 
        [](AsyncWebServerRequest *request) {}, nullptr,
        [](AsyncWebServerRequest *request, uint8_t *data, size_t len, size_t index, size_t total) {
            JsonDocument doc;
            if (deserializeJson(doc, data, len) == DeserializationError::Ok) {
                String domain = doc["target"] | doc["domain"] | "";
                if (domain.length() > 0 && g_registry.addBlockedDomain(domain)) {
                    request->send(201, "application/json", "{\"id\":1,\"policy_id\":1,\"type\":\"DOMAIN\",\"target\":\"" + domain + "\",\"action\":\"BLOCK\",\"enabled\":true}");
                    return;
                }
            }
            request->send(400, "application/json", "{\"detail\":\"Invalid or duplicate domain\"}");
        }
    );
            }
            request->send(400, "application/json", "{\"detail\":\"Invalid or duplicate domain\"}");
        }
    );

    // 8. Remove Domain: DELETE /api/v1/policies/{domain}
    _server.on("^\\/api\\/v1\\/policies\\/([a-zA-Z0-9\\.\\-]+)$", HTTP_DELETE, 
        [](AsyncWebServerRequest *request) {
            String domain = request->pathArg(0);
            if (g_registry.removeBlockedDomain(domain)) {
                request->send(200, "application/json", "{\"status\":\"removed\",\"domain\":\"" + domain + "\"}");
            } else {
                request->send(404, "application/json", "{\"detail\":\"Domain not found\"}");
            }
        }
    );

    // 9. Activity Stats
    _server.on("/api/v1/activity/stats", HTTP_GET, [](AsyncWebServerRequest *request) {
        String res = g_registry.getStatsJson();
        request->send(200, "application/json", res);
    });
}
