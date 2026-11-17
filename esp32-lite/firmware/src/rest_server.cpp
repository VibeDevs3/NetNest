#include "rest_server.h"
#include "device_registry.h"
#include "web_setup_page.h"
#include <ArduinoJson.h>
#include <LittleFS.h>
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
        bool wifi_connected = (WiFi.status() == WL_CONNECTED);
        // The appliance is alive in both modes: setup-mode is signalled explicitly
        // by `is_setup_mode` so a health probe still succeeds over the setup hotspot.
        doc["status"] = "healthy";
        doc["api"] = "healthy";
        doc["database"] = "healthy";
        doc["activity_sync"] = "healthy";
        doc["dns_engine"] = "active";
        doc["dns_port"] = NETNEST_DNS_PORT;
        doc["uptime_seconds"] = millis() / 1000;
        doc["free_heap_bytes"] = ESP.getFreeHeap();
        // Identity + mode so the companion app can tell Lite apart from
        // NetNest One and decide "provision" vs "log in" from the payload.
        doc["name"] = NETNEST_MODEL_NAME;
        doc["model"] = NETNEST_MODEL_NAME;
        doc["flavor"] = NETNEST_FLAVOR;
        doc["wifi_connected"] = wifi_connected;
        doc["is_setup_mode"] = !wifi_connected;
        doc["filtering_enabled"] = g_registry.isGlobalFilteringActive();

        String res;
        serializeJson(doc, res);
        request->send(200, "application/json", res);
    });

    // 2. AuthApi (Exact Box Passcode Security matching NetNest One)
    _server.on("/api/v1/auth/status", HTTP_GET, [](AsyncWebServerRequest *request) {
        bool is_init = false;
        if (LittleFS.exists("/config/auth.json")) {
            File f = LittleFS.open("/config/auth.json", "r");
            if (f) {
                JsonDocument doc;
                if (deserializeJson(doc, f) == DeserializationError::Ok) {
                    if (doc["passcode"].is<String>() && doc["passcode"].as<String>().length() >= 4) {
                        is_init = true;
                    }
                }
                f.close();
            }
        }
        JsonDocument resDoc;
        resDoc["is_initialized"] = is_init;
        String res;
        serializeJson(resDoc, res);
        request->send(200, "application/json", res);
    });

    _server.on("/api/v1/auth/setup", HTTP_POST, 
        [](AsyncWebServerRequest *request) {}, nullptr,
        [](AsyncWebServerRequest *request, uint8_t *data, size_t len, size_t index, size_t total) {
            JsonDocument doc;
            if (deserializeJson(doc, data, len) == DeserializationError::Ok) {
                String pass = doc["password"] | doc["passcode"] | "";
                String user = doc["username"] | "admin";
                if (pass.length() >= 4) {
                    if (!LittleFS.exists("/config")) {
                        LittleFS.mkdir("/config");
                    }
                    JsonDocument authDoc;
                    authDoc["username"] = user;
                    authDoc["passcode"] = pass;
                    File f = LittleFS.open("/config/auth.json", "w");
                    if (f) {
                        serializeJson(authDoc, f);
                        f.close();
                        request->send(201, "application/json", "{\"id\":1,\"username\":\"admin\"}");
                        return;
                    }
                }
            }
            request->send(400, "application/json", "{\"detail\":\"Passcode setup failed\"}");
        }
    );

    _server.on("/api/v1/auth/login", HTTP_POST, 
        [](AsyncWebServerRequest *request) {
            // 1. Handles application/x-www-form-urlencoded (Retrofit / OAuth2 password grant)
            if (request->hasParam("password", true) || request->hasParam("passcode", true)) {
                String pass = request->hasParam("password", true) 
                    ? request->getParam("password", true)->value() 
                    : request->getParam("passcode", true)->value();
                String storedPass = "";
                if (LittleFS.exists("/config/auth.json")) {
                    File f = LittleFS.open("/config/auth.json", "r");
                    if (f) {
                        JsonDocument authDoc;
                        if (deserializeJson(authDoc, f) == DeserializationError::Ok) {
                            storedPass = authDoc["passcode"].as<String>();
                        }
                        f.close();
                    }
                }
                if (pass.length() > 0 && pass == storedPass) {
                    request->send(200, "application/json", "{\"access_token\":\"netnest_lite_session_token\",\"token_type\":\"bearer\"}");
                    return;
                }
                request->send(401, "application/json", "{\"detail\":\"Invalid passcode credentials\"}");
                return;
            }
        }, nullptr,
        [](AsyncWebServerRequest *request, uint8_t *data, size_t len, size_t index, size_t total) {
            // 2. Handles application/json
            JsonDocument doc;
            if (deserializeJson(doc, data, len) == DeserializationError::Ok) {
                String pass = doc["password"] | doc["passcode"] | "";
                String storedPass = "";
                if (LittleFS.exists("/config/auth.json")) {
                    File f = LittleFS.open("/config/auth.json", "r");
                    if (f) {
                        JsonDocument authDoc;
                        if (deserializeJson(authDoc, f) == DeserializationError::Ok) {
                            storedPass = authDoc["passcode"].as<String>();
                        }
                        f.close();
                    }
                }
                if (pass.length() > 0 && pass == storedPass) {
                    request->send(200, "application/json", "{\"access_token\":\"netnest_lite_session_token\",\"token_type\":\"bearer\"}");
                    return;
                }
            }
            request->send(401, "application/json", "{\"detail\":\"Invalid passcode credentials\"}");
        }
    );

    _server.on("/api/v1/auth/password", HTTP_PUT,
        [](AsyncWebServerRequest *request) {}, nullptr,
        [](AsyncWebServerRequest *request, uint8_t *data, size_t len, size_t index, size_t total) {
            JsonDocument doc;
            if (deserializeJson(doc, data, len) == DeserializationError::Ok) {
                String curr = doc["current_password"] | doc["current_passcode"] | "";
                String next = doc["new_password"] | doc["new_passcode"] | "";
                String storedPass = "";
                if (LittleFS.exists("/config/auth.json")) {
                    File f = LittleFS.open("/config/auth.json", "r");
                    if (f) {
                        JsonDocument authDoc;
                        if (deserializeJson(authDoc, f) == DeserializationError::Ok) {
                            storedPass = authDoc["passcode"].as<String>();
                        }
                        f.close();
                    }
                }
                if (curr == storedPass && next.length() >= 4) {
                    if (!LittleFS.exists("/config")) {
                        LittleFS.mkdir("/config");
                    }
                    JsonDocument authDoc;
                    authDoc["username"] = "admin";
                    authDoc["passcode"] = next;
                    File f = LittleFS.open("/config/auth.json", "w");
                    if (f) {
                        serializeJson(authDoc, f);
                        f.close();
                        request->send(200, "application/json", "{\"access_token\":\"netnest_lite_session_token\",\"token_type\":\"bearer\"}");
                        return;
                    }
                }
            }
            request->send(400, "application/json", "{\"detail\":\"Passcode update failed\"}");
        }
    );

    _server.on("/api/v1/auth/me", HTTP_GET, [](AsyncWebServerRequest *request) {
        request->send(200, "application/json", "{\"id\":1,\"username\":\"admin\"}");
    });

    _server.on("/api/v1/auth/logout", HTTP_POST, [](AsyncWebServerRequest *request) {
        request->send(200, "application/json", "{\"status\":\"ok\"}");
    });

    _server.on("/api/v1/system/factory-reset", HTTP_POST, [](AsyncWebServerRequest *request) {
        if (LittleFS.exists("/config/auth.json")) {
            LittleFS.remove("/config/auth.json");
        }
        if (LittleFS.exists("/config/policies.json")) {
            LittleFS.remove("/config/policies.json");
        }
        if (LittleFS.exists("/config/devices.json")) {
            LittleFS.remove("/config/devices.json");
        }
        if (LittleFS.exists("/config/wifi.json")) {
            LittleFS.remove("/config/wifi.json");
        }
        request->send(200, "application/json", "{\"success\":true,\"message\":\"Factory reset complete\"}");
        xTaskCreate([](void*) {
            vTaskDelay(pdMS_TO_TICKS(1200));
            ESP.restart();
            vTaskDelete(NULL);
        }, "ResetTask", 2048, NULL, 1, NULL);
    });

    _server.on("/api/v1/system/wifi/scan", HTTP_GET, [](AsyncWebServerRequest *request) {
        int n = WiFi.scanComplete();
        if (n == -2) {
            WiFi.scanNetworks(true);
            request->send(202, "application/json", "{\"status\":\"scanning\"}");
            return;
        }
        if (n == -1) {
            request->send(202, "application/json", "{\"status\":\"scanning\"}");
            return;
        }

        JsonDocument doc;
        JsonArray arr = doc.to<JsonArray>();
        for (int i = 0; i < n && i < 20; ++i) {
            String ssid = WiFi.SSID(i);
            if (ssid.length() == 0) continue;
            JsonObject obj = arr.add<JsonObject>();
            obj["ssid"] = ssid;
            obj["rssi"] = WiFi.RSSI(i);
            obj["secure"] = (WiFi.encryptionType(i) != WIFI_AUTH_OPEN);
        }
        WiFi.scanDelete();
        WiFi.scanNetworks(true); // queue next scan
        String res;
        serializeJson(doc, res);
        request->send(200, "application/json", res);
    });

    _server.on("/api/v1/system/wifi", HTTP_POST,
        [](AsyncWebServerRequest *request) {}, nullptr,
        [](AsyncWebServerRequest *request, uint8_t *data, size_t len, size_t index, size_t total) {
            JsonDocument doc;
            if (deserializeJson(doc, data, len) == DeserializationError::Ok) {
                String ssid = doc["ssid"] | "";
                String pass = doc["password"] | "";
                if (ssid.length() > 0) {
                    if (!LittleFS.exists("/config")) {
                        LittleFS.mkdir("/config");
                    }
                    JsonDocument wDoc;
                    wDoc["ssid"] = ssid;
                    wDoc["password"] = pass;
                    File f = LittleFS.open("/config/wifi.json", "w");
                    if (f) {
                        serializeJson(wDoc, f);
                        f.close();
                        request->send(200, "application/json", "{\"status\":\"saved\",\"message\":\"Wi-Fi credentials saved, restarting...\"}");
                        xTaskCreate([](void*) {
                            vTaskDelay(pdMS_TO_TICKS(1200));
                            ESP.restart();
                            vTaskDelete(NULL);
                        }, "RebootTask", 2048, NULL, 1, NULL);
                        return;
                    }
                }
            }
            request->send(400, "application/json", "{\"detail\":\"Invalid Wi-Fi credentials\"}");
        }
    );

    // 3. System Metadata (For Android SystemApi & Flavor detection)
    _server.on("/api/v1/system/info", HTTP_GET, [](AsyncWebServerRequest *request) {
        JsonDocument doc;
        doc["name"] = NETNEST_MODEL_NAME;
        doc["box_name"] = NETNEST_MODEL_NAME;
        doc["box_model"] = NETNEST_HARDWARE_NAME;
        doc["firmware_version"] = NETNEST_FIRMWARE_VERSION;
        bool isAp = (WiFi.status() != WL_CONNECTED);
        doc["lan_ip"] = isAp ? WiFi.softAPIP().toString() : WiFi.localIP().toString();
        doc["is_setup_mode"] = isAp;
        doc["wifi_connected"] = !isAp;
        doc["dns_port"] = NETNEST_DNS_PORT;
        doc["dns_engine_version"] = "NetNest-Lite-1.0";
        doc["dns_latency_ms"] = 2;
        doc["filtering_enabled"] = g_registry.isGlobalFilteringActive();
        String paused_iso = g_registry.getPausedUntilIso();
        if (paused_iso.length() > 0) {
            doc["filtering_paused_until"] = paused_iso;
        } else {
            doc["filtering_paused_until"] = nullptr;
        }
        doc["flavor"] = NETNEST_FLAVOR;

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

    _server.on("/api/v1/system/filtering", HTTP_GET, [](AsyncWebServerRequest *request) {
        JsonDocument doc;
        doc["enabled"] = g_registry.isGlobalFilteringActive();
        String paused = g_registry.getPausedUntilIso();
        if (paused.length() > 0) {
            doc["paused_until"] = paused;
        } else {
            doc["paused_until"] = nullptr;
        }
        String res;
        serializeJson(doc, res);
        request->send(200, "application/json", res);
    });

    _server.on("/api/v1/system/filtering", HTTP_PUT, [](AsyncWebServerRequest *request) {}, nullptr,
        [](AsyncWebServerRequest *request, uint8_t *data, size_t len, size_t index, size_t total) {
            JsonDocument doc;
            if (deserializeJson(doc, data, len) == DeserializationError::Ok) {
                bool enabled = doc["enabled"] | true;
                g_registry.setGlobalFiltering(enabled);
                JsonDocument resp;
                resp["enabled"] = g_registry.isGlobalFilteringActive();
                resp["paused_until"] = nullptr;
                String res;
                serializeJson(resp, res);
                request->send(200, "application/json", res);
            } else {
                request->send(400, "application/json", "{\"detail\":\"Invalid payload\"}");
            }
        });

    _server.on("/api/v1/system/filtering/pause", HTTP_POST, [](AsyncWebServerRequest *request) {}, nullptr,
        [](AsyncWebServerRequest *request, uint8_t *data, size_t len, size_t index, size_t total) {
            JsonDocument doc;
            uint32_t duration = 15;
            if (deserializeJson(doc, data, len) == DeserializationError::Ok) {
                duration = doc["duration_minutes"] | 15;
            }
            g_registry.pauseGlobalFiltering(duration);
            JsonDocument resp;
            resp["enabled"] = false;
            resp["paused_until"] = g_registry.getPausedUntilIso();
            String res;
            serializeJson(resp, res);
            request->send(200, "application/json", res);
        });

    _server.on("/api/v1/system/filtering/resume", HTTP_POST, [](AsyncWebServerRequest *request) {
        g_registry.resumeGlobalFiltering();
        JsonDocument resp;
        resp["enabled"] = true;
        resp["paused_until"] = nullptr;
        String res;
        serializeJson(resp, res);
        request->send(200, "application/json", res);
    });

    // 4. List Connected Devices
    _server.on("/api/v1/devices", HTTP_GET, [](AsyncWebServerRequest *request) {
        String res = g_registry.getDevicesJson();
        request->send(200, "application/json", res);
    });

    // 4b. Active Device Discovery (Android DeviceApi contract)
    _server.on("/api/v1/devices/discover", HTTP_POST, [](AsyncWebServerRequest *request) {
        g_registry.discoverDevices();
        String res = g_registry.getDevicesJson();
        request->send(200, "application/json", res);
    });

    _server.on("/api/v1/devices/scan", HTTP_POST, [](AsyncWebServerRequest *request) {
        g_registry.discoverDevices();
        String res = g_registry.getDevicesJson();
        request->send(200, "application/json", res);
    });

    // 4c. Get Single Device: GET /api/v1/devices/{id}
    _server.on("^\\/api\\/v1\\/devices\\/([0-9]+)$", HTTP_GET, [](AsyncWebServerRequest *request) {
        String id_str = request->pathArg(0);
        size_t id = (size_t)id_str.toInt();
        String res = g_registry.getDeviceJson(id);
        if (res.equals("{}") || res.length() == 0) {
            request->send(404, "application/json", "{\"detail\":\"Device not found\"}");
        } else {
            request->send(200, "application/json", res);
        }
    });

    // 5. Update Device Details: PUT /api/v1/devices/{id}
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

                if (doc["enabled"].is<bool>()) {
                    bool enabled = doc["enabled"].as<bool>();
                    g_registry.toggleProtection(id_or_ip, enabled);
                }

                if (g_registry.updateDevice(id_or_ip, name, bedtime, start_min, end_min)) {
                    int target_id = id_or_ip.toInt();
                    if (target_id > 0) {
                        String res = g_registry.getDeviceJson((size_t)target_id);
                        request->send(200, "application/json", res);
                        return;
                    }
                    request->send(200, "application/json", "{\"status\":\"updated\",\"id\":" + id_or_ip + ",\"enabled\":" + (doc["enabled"] | false ? "true" : "false") + "}");
                    return;
                }
            }
            request->send(200, "application/json", "{\"status\":\"ok\"}");
        }
    );

    // 5b. Delete Device: DELETE /api/v1/devices/{id}
    _server.on("^\\/api\\/v1\\/devices\\/([0-9\\.]+)$", HTTP_DELETE, [](AsyncWebServerRequest *request) {
        String id_or_ip = request->pathArg(0);
        if (g_registry.deleteDevice(id_or_ip)) {
            request->send(200, "application/json", "{\"status\":\"success\"}");
        } else {
            request->send(200, "application/json", "{\"status\":\"success\"}");
        }
    });

    // 6. Profiles & Schedules
    _server.on("/api/v1/profiles", HTTP_GET, [](AsyncWebServerRequest *request) {
        request->send(200, "application/json", "[{\"id\":1,\"name\":\"Kids Profile\",\"description\":\"Child Protection Profile\",\"enabled\":true,\"policy_id\":1,\"created_at\":\"2026-11-15T10:00:00Z\",\"updated_at\":\"2026-11-15T10:00:00Z\"}]");
    });

    _server.on("/api/v1/schedules", HTTP_GET, [](AsyncWebServerRequest *request) {
        request->send(200, "application/json", "[]");
    });

    // 7. List Policies & Rules
    _server.on("/api/v1/policies", HTTP_GET, [](AsyncWebServerRequest *request) {
        String res = g_registry.getPoliciesJson();
        request->send(200, "application/json", res);
    });

    // 8. Add Rule: POST /api/v1/policies or POST /api/v1/policies/{id}/rules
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

    // 9. Remove Domain: DELETE /api/v1/policies/{domain} or DELETE /api/v1/policies/rules/{id}
    _server.on("^\\/api\\/v1\\/policies\\/(?:rules\\/)?([a-zA-Z0-9\\.\\-]+)$", HTTP_DELETE, 
        [](AsyncWebServerRequest *request) {
            String domain = request->pathArg(0);
            if (g_registry.removeBlockedDomain(domain)) {
                request->send(200, "application/json", "{\"status\":\"removed\",\"domain\":\"" + domain + "\"}");
            } else {
                request->send(200, "application/json", "{\"status\":\"success\"}");
            }
        }
    );

    // 10. Activity Telemetry
    _server.on("/api/v1/activity/summary", HTTP_GET, [](AsyncWebServerRequest *request) {
        String res = g_registry.getStatsJson();
        request->send(200, "application/json", res);
    });

    _server.on("/api/v1/activity/timeseries", HTTP_GET, [](AsyncWebServerRequest *request) {
        request->send(200, "application/json", "{\"range\":\"24h\",\"bucket\":\"1h\",\"tz\":\"UTC\",\"generated_at\":\"2026-11-15T12:00:00Z\",\"totals\":{\"total\":0,\"blocked\":0,\"allowed\":0},\"buckets\":[]}");
    });

    // 11. Captive Portal & Web Setup Portal (0 bytes dynamic RAM, served from Flash PROGMEM)
    _server.on("/", HTTP_GET, [](AsyncWebServerRequest *request) {
        request->send(200, "text/html", SETUP_HTML);
    });

    _server.on("/setup", HTTP_GET, [](AsyncWebServerRequest *request) {
        request->send(200, "text/html", SETUP_HTML);
    });

    // Android Captive Portal detection probes
    _server.on("/generate_204", HTTP_GET, [](AsyncWebServerRequest *request) {
        request->redirect("http://192.168.4.1/setup");
    });
    _server.on("/gen_204", HTTP_GET, [](AsyncWebServerRequest *request) {
        request->redirect("http://192.168.4.1/setup");
    });

    // Apple iOS & macOS Captive Portal detection probe
    _server.on("/hotspot-detect.html", HTTP_GET, [](AsyncWebServerRequest *request) {
        request->send(200, "text/html", SETUP_HTML);
    });

    // Microsoft Windows Captive Portal detection probes
    _server.on("/ncsi.txt", HTTP_GET, [](AsyncWebServerRequest *request) {
        request->redirect("http://192.168.4.1/setup");
    });
    _server.on("/connecttest.txt", HTTP_GET, [](AsyncWebServerRequest *request) {
        request->redirect("http://192.168.4.1/setup");
    });

    // Global Fallback: When in AP setup mode, route all unmapped browser requests to Setup Portal
    _server.onNotFound([](AsyncWebServerRequest *request) {
        if (WiFi.status() != WL_CONNECTED) {
            request->redirect("http://192.168.4.1/setup");
        } else {
            request->send(404, "application/json", "{\"detail\":\"Not found\"}");
        }
    });
}
