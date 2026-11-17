#include "dns_engine.h"
#include "device_registry.h"
#include <WiFi.h>
#include <time.h>
#include <string.h>
#include <ctype.h>

DnsEngine g_dns_engine;

DnsEngine::DnsEngine() : _is_running(false) {
    _upstream_dns_primary.fromString(NETNEST_DEFAULT_UPSTREAM_DNS);
    _upstream_dns_fallback.fromString(NETNEST_FALLBACK_UPSTREAM_DNS);
}

void DnsEngine::start(uint16_t port) {
    if (_server_udp.begin(port)) {
        _is_running = true;
        _client_udp.begin(0); // Ephemeral port for upstream forwarding
    }
}

int DnsEngine::getCurrentMinuteOfDay() {
    time_t now;
    time(&now);
    struct tm timeinfo;
    if (localtime_r(&now, &timeinfo) != nullptr) {
        return timeinfo.tm_hour * 60 + timeinfo.tm_min;
    }
    return -1; // Time not synchronized
}

bool DnsEngine::parseQNameAndType(const uint8_t* buffer, size_t len, size_t& offset, 
                                  char* domain_out, size_t max_out, uint16_t& qtype_out) {
    size_t out_idx = 0;
    domain_out[0] = '\0';
    qtype_out = 0;

    while (offset < len) {
        uint8_t label_len = buffer[offset++];
        if (label_len == 0) break; // Root label marks end of QNAME

        // Compression pointers (highest 2 bits set)
        if ((label_len & 0xC0) == 0xC0) {
            if (offset < len) offset++;
            break;
        }

        if (offset + label_len > len) return false;

        if (out_idx > 0 && out_idx < max_out - 1) {
            domain_out[out_idx++] = '.';
        }

        for (uint8_t i = 0; i < label_len; ++i) {
            char c = (char)tolower(buffer[offset++]);
            if (out_idx < max_out - 1) {
                domain_out[out_idx++] = c;
            }
        }
    }

    domain_out[out_idx] = '\0';
    if (out_idx == 0) return false;

    // Read QTYPE (2 bytes) + QCLASS (2 bytes)
    if (offset + 4 > len) return false;

    qtype_out = ((uint16_t)buffer[offset] << 8) | (uint16_t)buffer[offset + 1];
    offset += 4; // Advance past QTYPE (2) and QCLASS (2) to question_end

    return true;
}

static bool domainMatches(const char* domain, const char* rule) {
    size_t dlen = strlen(domain);
    size_t rlen = strlen(rule);
    if (dlen == rlen) {
        return strcasecmp(domain, rule) == 0;
    }
    if (dlen > rlen && domain[dlen - rlen - 1] == '.') {
        return strcasecmp(domain + (dlen - rlen), rule) == 0;
    }
    return false;
}

bool DnsEngine::isCanaryDomain(const char* domain) {
    // Mozilla Firefox DoH Canary (RFC requirement: NXDOMAIN forces Firefox to use network DNS)
    if (domainMatches(domain, "use-application-dns.net")) return true;

    // Apple iCloud Private Relay Canaries (RFC/Apple: NXDOMAIN disables Private Relay on local Wi-Fi)
    if (domainMatches(domain, "mask.icloud.com")) return true;
    if (domainMatches(domain, "mask-h2.icloud.com")) return true;

    return false;
}

bool DnsEngine::isVpnOrResolverDomain(const char* domain) {
    static const char* const VPN_AND_RESOLVER_RULES[] = {
        // DoH & DoT Encrypted DNS Resolvers (Disables Android Private DNS & Browser DoH)
        "dns.google",
        "cloudflare-dns.com",
        "one.one.one.one",
        "1dot1dot1dot1.cloudflare-dns.com",
        "dns.quad9.net",
        "dns.adguard.com",
        "doh.opendns.com",
        "dns.nextdns.io",
        "dns.cleanbrowsing.org",
        "doh.mullvad.net",

        // Cloudflare WARP (1.1.1.1 app bypass)
        "cloudflareclient.com",
        "warp.cloudflare.com",

        // Top Mobile VPNs Popular in Bangladesh & South Asia
        "turbovpn.co",
        "turbovpn.com",
        "innovativeconnecting.com",
        "supervpn.top",
        "supervpn.net",
        "supervpn.org",
        "thundervpn.net",
        "thundervpn.com",
        "signallab.org",
        "protonvpn.com",
        "protonvpn.ch",
        "nordvpn.com",
        "nordsec.com",
        "expressvpn.com",
        "expressapis.com",
        "surfshark.com",
        "surfshark.net",
        "psiphon3.com",
        "psiphon.ca",
        "windscribe.com",
        "cyberghostvpn.com",
        "hotspotshield.com",
        "anchorfree.com",
        "speedify.com",
        "tunnelbear.com",
        "hideman.net",
        "betternet.co",
        "touchvpn.net",
        "hola.org",
        "purevpn.com",
        "zenmate.com",
        "browsec.com",
        "urban-vpn.com"
    };

    const size_t count = sizeof(VPN_AND_RESOLVER_RULES) / sizeof(VPN_AND_RESOLVER_RULES[0]);
    for (size_t i = 0; i < count; ++i) {
        if (domainMatches(domain, VPN_AND_RESOLVER_RULES[i])) {
            return true;
        }
    }
    return false;
}

bool DnsEngine::getSafeSearchRecord(const char* domain, uint16_t qtype, uint8_t* rdata_out, size_t& rdata_len) {
    // 1. Google SafeSearch (forcesafesearch.google.com)
    // Matches google.com, www.google.com, google.com.bd, google.co.in, etc.
    if (strstr(domain, "google.") != nullptr) {
        if (qtype == DNS_TYPE_A) {
            // 216.239.38.120
            rdata_out[0] = 216; rdata_out[1] = 239; rdata_out[2] = 38; rdata_out[3] = 120;
            rdata_len = 4;
            return true;
        } else if (qtype == DNS_TYPE_AAAA) {
            // 2001:4860:4806::78
            static const uint8_t google_ipv6[16] = {
                0x20, 0x01, 0x48, 0x60, 0x48, 0x06, 0x00, 0x00,
                0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x78
            };
            memcpy(rdata_out, google_ipv6, 16);
            rdata_len = 16;
            return true;
        }
    }

    // 2. Bing SafeSearch (strict.bing.com)
    if (strstr(domain, "bing.com") != nullptr) {
        if (qtype == DNS_TYPE_A) {
            // 204.79.197.220
            rdata_out[0] = 204; rdata_out[1] = 79; rdata_out[2] = 197; rdata_out[3] = 220;
            rdata_len = 4;
            return true;
        } else if (qtype == DNS_TYPE_AAAA) {
            // 2620:1ec:c11::200
            static const uint8_t bing_ipv6[16] = {
                0x26, 0x20, 0x01, 0xec, 0x0c, 0x11, 0x00, 0x00,
                0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x02, 0x00
            };
            memcpy(rdata_out, bing_ipv6, 16);
            rdata_len = 16;
            return true;
        }
    }

    // 3. DuckDuckGo SafeSearch (safe.duckduckgo.com)
    if (strstr(domain, "duckduckgo.com") != nullptr) {
        if (qtype == DNS_TYPE_A) {
            // 52.142.124.215
            rdata_out[0] = 52; rdata_out[1] = 142; rdata_out[2] = 124; rdata_out[3] = 215;
            rdata_len = 4;
            return true;
        }
    }

    // 4. YouTube Restricted Mode (restrict.youtube.com)
    // Applied when YouTube is not completely blocked in the domain blacklist
    if (strstr(domain, "youtube.com") != nullptr || strstr(domain, "youtu.be") != nullptr) {
        if (qtype == DNS_TYPE_A) {
            // 216.239.38.119
            rdata_out[0] = 216; rdata_out[1] = 239; rdata_out[2] = 38; rdata_out[3] = 119;
            rdata_len = 4;
            return true;
        } else if (qtype == DNS_TYPE_AAAA) {
            // 2001:4860:4806::77
            static const uint8_t yt_ipv6[16] = {
                0x20, 0x01, 0x48, 0x60, 0x48, 0x06, 0x00, 0x00,
                0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x77
            };
            memcpy(rdata_out, yt_ipv6, 16);
            rdata_len = 16;
            return true;
        }
    }

    return false;
}

void DnsEngine::sendSinkholeResponse(IPAddress client_ip, uint16_t client_port, 
                                     uint8_t* buffer, size_t len, size_t question_end, uint16_t qtype) {
    if (question_end > len || question_end > sizeof(_packet_buffer) - 32) return;

    // For HTTPS (65) or SVCB (64) queries on blocked domains, return NODATA (NOERROR, ANCOUNT=0)
    // so modern browser clients immediately fall back to the sinkholed A/AAAA records
    if (qtype == DNS_TYPE_HTTPS || qtype == DNS_TYPE_SVCB) {
        sendNoDataResponse(client_ip, client_port, buffer, len, question_end);
        g_registry.incrementBlockedQueries();
        return;
    }

    // Construct RFC 1035 Response Packet
    buffer[2] = 0x81; // QR=1, RD=1
    buffer[3] = 0x80; // RA=1, RCODE=0 (No error)
    buffer[6] = 0x00; buffer[7] = 0x01; // ANCOUNT = 1
    buffer[8] = 0x00; buffer[9] = 0x00; // NSCOUNT = 0
    buffer[10] = 0x00; buffer[11] = 0x00;// ARCOUNT = 0

    size_t out_len = question_end;

    // Answer Name Pointer to QNAME at offset 12
    buffer[out_len++] = 0xC0;
    buffer[out_len++] = 0x0C;

    if (qtype == DNS_TYPE_AAAA) {
        // Type: AAAA (0x001C)
        buffer[out_len++] = 0x00; buffer[out_len++] = 0x1C;
        // Class: IN (0x0001)
        buffer[out_len++] = 0x00; buffer[out_len++] = 0x01;
        // TTL: 300 seconds
        buffer[out_len++] = 0x00; buffer[out_len++] = 0x00;
        buffer[out_len++] = 0x01; buffer[out_len++] = 0x2C;
        // Data length: 16 bytes
        buffer[out_len++] = 0x00; buffer[out_len++] = 0x10;
        // IPv6: :: (16 bytes of 0x00)
        memset(buffer + out_len, 0x00, 16);
        out_len += 16;
    } else {
        // Type: A (0x0001) - Default sinkhole
        buffer[out_len++] = 0x00; buffer[out_len++] = 0x01;
        // Class: IN (0x0001)
        buffer[out_len++] = 0x00; buffer[out_len++] = 0x01;
        // TTL: 300 seconds
        buffer[out_len++] = 0x00; buffer[out_len++] = 0x00;
        buffer[out_len++] = 0x01; buffer[out_len++] = 0x2C;
        // Data length: 4 bytes
        buffer[out_len++] = 0x00; buffer[out_len++] = 0x04;
        // IPv4: 0.0.0.0
        buffer[out_len++] = 0x00; buffer[out_len++] = 0x00;
        buffer[out_len++] = 0x00; buffer[out_len++] = 0x00;
    }

    _server_udp.beginPacket(client_ip, client_port);
    _server_udp.write(buffer, out_len);
    _server_udp.endPacket();

    g_registry.incrementBlockedQueries();
}

void DnsEngine::sendNxdomainResponse(IPAddress client_ip, uint16_t client_port, 
                                     uint8_t* buffer, size_t len, size_t question_end) {
    if (question_end > len) return;

    buffer[2] = 0x81; // QR=1, RD=1
    buffer[3] = 0x83; // RA=1, RCODE=3 (NXDOMAIN)
    buffer[6] = 0x00; buffer[7] = 0x00; // ANCOUNT = 0
    buffer[8] = 0x00; buffer[9] = 0x00; // NSCOUNT = 0
    buffer[10] = 0x00; buffer[11] = 0x00;// ARCOUNT = 0

    _server_udp.beginPacket(client_ip, client_port);
    _server_udp.write(buffer, question_end);
    _server_udp.endPacket();
}

void DnsEngine::sendNoDataResponse(IPAddress client_ip, uint16_t client_port, 
                                   uint8_t* buffer, size_t len, size_t question_end) {
    if (question_end > len) return;

    buffer[2] = 0x81; // QR=1, RD=1
    buffer[3] = 0x80; // RA=1, RCODE=0 (NOERROR, but 0 answers)
    buffer[6] = 0x00; buffer[7] = 0x00; // ANCOUNT = 0
    buffer[8] = 0x00; buffer[9] = 0x00; // NSCOUNT = 0
    buffer[10] = 0x00; buffer[11] = 0x00;// ARCOUNT = 0

    _server_udp.beginPacket(client_ip, client_port);
    _server_udp.write(buffer, question_end);
    _server_udp.endPacket();
}

void DnsEngine::sendSafeSearchResponse(IPAddress client_ip, uint16_t client_port, 
                                       uint8_t* buffer, size_t len, size_t question_end,
                                       uint16_t qtype, const uint8_t* rdata, size_t rdata_len) {
    if (question_end > len || question_end + 12 + rdata_len > sizeof(_packet_buffer)) return;

    buffer[2] = 0x81; // QR=1, RD=1
    buffer[3] = 0x80; // RA=1, RCODE=0 (No error)
    buffer[6] = 0x00; buffer[7] = 0x01; // ANCOUNT = 1
    buffer[8] = 0x00; buffer[9] = 0x00; // NSCOUNT = 0
    buffer[10] = 0x00; buffer[11] = 0x00;// ARCOUNT = 0

    size_t out_len = question_end;

    // Pointer to QNAME at offset 12
    buffer[out_len++] = 0xC0;
    buffer[out_len++] = 0x0C;

    // Type
    buffer[out_len++] = (uint8_t)(qtype >> 8);
    buffer[out_len++] = (uint8_t)(qtype & 0xFF);

    // Class: IN (0x0001)
    buffer[out_len++] = 0x00;
    buffer[out_len++] = 0x01;

    // TTL: 600 seconds (SafeSearch cache)
    buffer[out_len++] = 0x00; buffer[out_len++] = 0x00;
    buffer[out_len++] = 0x02; buffer[out_len++] = 0x58;

    // Data length
    buffer[out_len++] = (uint8_t)(rdata_len >> 8);
    buffer[out_len++] = (uint8_t)(rdata_len & 0xFF);

    // RDATA (SafeSearch IP)
    memcpy(buffer + out_len, rdata, rdata_len);
    out_len += rdata_len;

    _server_udp.beginPacket(client_ip, client_port);
    _server_udp.write(buffer, out_len);
    _server_udp.endPacket();
}

void DnsEngine::relayToUpstream(IPAddress client_ip, uint16_t client_port, uint8_t* buffer, size_t len) {
    if (len < 2) return;
    uint16_t query_id = ((uint16_t)buffer[0] << 8) | (uint16_t)buffer[1];

    // Attempt 1: Forward to Primary Upstream (1.1.1.1)
    _client_udp.beginPacket(_upstream_dns_primary, 53);
    _client_udp.write(buffer, len);
    _client_udp.endPacket();

    uint32_t start_ms = millis();
    bool answered = false;

    // Non-blocking poll for up to 350ms on primary
    while (millis() - start_ms < 350) {
        int reply_len = _client_udp.parsePacket();
        if (reply_len > 0) {
            int bytes_read = _client_udp.read(_reply_buffer, sizeof(_reply_buffer));
            if (bytes_read >= 12) {
                // Verify Transaction ID matching to prevent query cross-talk
                uint16_t reply_id = ((uint16_t)_reply_buffer[0] << 8) | (uint16_t)_reply_buffer[1];
                if (reply_id == query_id) {
                    _server_udp.beginPacket(client_ip, client_port);
                    _server_udp.write(_reply_buffer, bytes_read);
                    _server_udp.endPacket();
                    answered = true;
                    break;
                }
            }
        }
        delay(1);
    }

    if (answered) return;

    // Attempt 2: Failover to Secondary Upstream (8.8.8.8) if primary timed out
    _client_udp.beginPacket(_upstream_dns_fallback, 53);
    _client_udp.write(buffer, len);
    _client_udp.endPacket();

    start_ms = millis();
    while (millis() - start_ms < 350) {
        int reply_len = _client_udp.parsePacket();
        if (reply_len > 0) {
            int bytes_read = _client_udp.read(_reply_buffer, sizeof(_reply_buffer));
            if (bytes_read >= 12) {
                uint16_t reply_id = ((uint16_t)_reply_buffer[0] << 8) | (uint16_t)_reply_buffer[1];
                if (reply_id == query_id) {
                    _server_udp.beginPacket(client_ip, client_port);
                    _server_udp.write(_reply_buffer, bytes_read);
                    _server_udp.endPacket();
                    break;
                }
            }
        }
        delay(1);
    }
}

void DnsEngine::process() {
    if (!_is_running) return;

    int packet_size = _server_udp.parsePacket();
    if (packet_size <= 0) return;

    IPAddress client_ip = _server_udp.remoteIP();
    uint16_t client_port = _server_udp.remotePort();

    int len = _server_udp.read(_packet_buffer, sizeof(_packet_buffer));
    if (len < 12) return; // Malformed packet

    // 0. Captive Portal DNS Interception: In Setup Hotspot mode, resolve all A queries to SoftAP IP
    if (WiFi.status() != WL_CONNECTED) {
        size_t offset = 12;
        char queried_domain[256];
        uint16_t qtype = 0;
        if (parseQNameAndType(_packet_buffer, len, offset, queried_domain, sizeof(queried_domain), qtype)) {
            if (qtype == DNS_TYPE_A) {
                IPAddress ap_ip = WiFi.softAPIP();
                if (ap_ip[0] == 0) ap_ip = IPAddress(192, 168, 4, 1);
                uint8_t ip_bytes[4] = { ap_ip[0], ap_ip[1], ap_ip[2], ap_ip[3] };
                sendSafeSearchResponse(client_ip, client_port, _packet_buffer, len, offset, DNS_TYPE_A, ip_bytes, 4);
                return;
            } else {
                sendNoDataResponse(client_ip, client_port, _packet_buffer, len, offset);
                return;
            }
        }
        return;
    }

    g_registry.incrementTotalQueries();

    // 1. Universal Filtering Gate: If global filtering is turned off or paused, bypass completely
    if (!g_registry.isGlobalFilteringActive()) {
        relayToUpstream(client_ip, client_port, _packet_buffer, len);
        return;
    }

    // 1. Device Registration & Telemetry
    uint32_t raw_ip = (uint32_t)client_ip;
    DeviceEntry* dev = g_registry.getOrCreateDevice(raw_ip);

    // Parse QNAME and QTYPE
    size_t offset = 12;
    char queried_domain[256];
    uint16_t qtype = 0;
    bool parsed = parseQNameAndType(_packet_buffer, len, offset, queried_domain, sizeof(queried_domain), qtype);
    if (parsed) {
        g_registry.recordDnsTelemetry(raw_ip, queried_domain);
    }

    // 2. Default Bypass: If device is UNPROTECTED (Parent / Guest), bypass filtering completely
    bool is_protected = g_registry.isDeviceProtected(raw_ip);
    if (!is_protected) {
        relayToUpstream(client_ip, client_port, _packet_buffer, len);
        return;
    }

    if (!parsed) {
        relayToUpstream(client_ip, client_port, _packet_buffer, len);
        return;
    }
    size_t question_end = offset;

    // 3. Anti-Bypass Shield: Intercept Canary Domains (Firefox DoH, Apple Private Relay)
    if (isCanaryDomain(queried_domain)) {
        sendNxdomainResponse(client_ip, client_port, _packet_buffer, len, question_end);
        return;
    }

    // 3b. Anti-Bypass Shield: Block VPN Endpoints & Encrypted DNS Resolvers (WARP, TurboVPN, Private DNS)
    if (isVpnOrResolverDomain(queried_domain)) {
        sendSinkholeResponse(client_ip, client_port, _packet_buffer, len, question_end, qtype);
        return;
    }

    // 4. Child Device: Check Bedtime Schedule
    int current_minute = getCurrentMinuteOfDay();
    if (current_minute >= 0 && g_registry.isDeviceInBedtime(raw_ip, current_minute)) {
        sendSinkholeResponse(client_ip, client_port, _packet_buffer, len, question_end, qtype);
        return;
    }

    // 5. Child Device: Check Domain Blacklist (Built-in + Custom Rules)
    if (g_registry.isDomainBlocked(queried_domain)) {
        sendSinkholeResponse(client_ip, client_port, _packet_buffer, len, question_end, qtype);
        return;
    }

    // 6. Child Device: Enforce SafeSearch Rewrites (Google, Bing, DuckDuckGo, YouTube)
    uint8_t safesearch_ip[16];
    size_t safesearch_len = 0;
    if (getSafeSearchRecord(queried_domain, qtype, safesearch_ip, safesearch_len)) {
        sendSafeSearchResponse(client_ip, client_port, _packet_buffer, len, question_end, 
                               qtype, safesearch_ip, safesearch_len);
        return;
    }

    // 7. Allowed Child Query: Relay upstream with dual failover
    relayToUpstream(client_ip, client_port, _packet_buffer, len);
}
