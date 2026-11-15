#include "dns_engine.h"
#include "device_registry.h"
#include <time.h>

DnsEngine g_dns_engine;

DnsEngine::DnsEngine() : _is_running(false) {
    _upstream_dns.fromString(NETNEST_DEFAULT_UPSTREAM_DNS);
}

void DnsEngine::start(uint16_t port) {
    if (_server_udp.begin(port)) {
        _is_running = true;
        _client_udp.begin(0); // Random high port for upstream forwarding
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

bool DnsEngine::parseQName(const uint8_t* buffer, size_t len, size_t& offset, char* domain_out, size_t max_out) {
    size_t out_idx = 0;
    domain_out[0] = '\0';

    while (offset < len) {
        uint8_t label_len = buffer[offset++];
        if (label_len == 0) break; // Zero-length root label marks end of QNAME

        // Compression pointers (highest 2 bits set)
        if ((label_len & 0xC0) == 0xC0) {
            if (offset < len) offset++; // Skip pointer offset byte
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
    return (out_idx > 0);
}

void DnsEngine::sendSinkholeResponse(IPAddress client_ip, uint16_t client_port, uint8_t* buffer, size_t len) {
    if (len < 12) return;

    // Construct RFC 1035 Response Packet
    // 1. Set Flags: QR=1 (Response), AA=0, TC=0, RD=1, RA=1, RCODE=0 (No error)
    buffer[2] = 0x81; // QR=1, Opcode=0, RD=1
    buffer[3] = 0x80; // RA=1, RCODE=0 (No error)

    // 2. Set Counts: QDCOUNT=1, ANCOUNT=1, NSCOUNT=0, ARCOUNT=0
    buffer[6] = 0x00; buffer[7] = 0x01; // ANCOUNT = 1
    buffer[8] = 0x00; buffer[9] = 0x00; // NSCOUNT = 0
    buffer[10] = 0x00; buffer[11] = 0x00;// ARCOUNT = 0

    // 3. Keep original Question section, append Answer section (16 bytes)
    // Find end of Question (after QNAME + 2-byte QTYPE + 2-byte QCLASS)
    size_t q_offset = 12;
    char dummy[256];
    if (!parseQName(buffer, len, q_offset, dummy, sizeof(dummy))) return;
    q_offset += 4; // Skip QTYPE (2) + QCLASS (2)

    if (q_offset + 16 > sizeof(_packet_buffer)) return;

    // Answer Record:
    // Name pointer to original QNAME at offset 12
    buffer[q_offset++] = 0xC0;
    buffer[q_offset++] = 0x0C;
    // Type: A (0x0001)
    buffer[q_offset++] = 0x00;
    buffer[q_offset++] = 0x01;
    // Class: IN (0x0001)
    buffer[q_offset++] = 0x00;
    buffer[q_offset++] = 0x01;
    // TTL: 300 seconds (0x0000012C)
    buffer[q_offset++] = 0x00;
    buffer[q_offset++] = 0x00;
    buffer[q_offset++] = 0x01;
    buffer[q_offset++] = 0x2C;
    // Data length: 4 bytes (IPv4)
    buffer[q_offset++] = 0x00;
    buffer[q_offset++] = 0x04;
    // IP: 0.0.0.0 (Sinkhole)
    buffer[q_offset++] = 0x00;
    buffer[q_offset++] = 0x00;
    buffer[q_offset++] = 0x00;
    buffer[q_offset++] = 0x00;

    // Send UDP response back to client
    _server_udp.beginPacket(client_ip, client_port);
    _server_udp.write(buffer, q_offset);
    _server_udp.endPacket();

    g_registry.incrementBlockedQueries();
}

void DnsEngine::relayToUpstream(IPAddress client_ip, uint16_t client_port, uint8_t* buffer, size_t len) {
    // Forward raw query to upstream DNS (1.1.1.1:53)
    _client_udp.beginPacket(_upstream_dns, 53);
    _client_udp.write(buffer, len);
    _client_udp.endPacket();

    // Await upstream response with short non-blocking timeout (max 80ms)
    uint32_t start_ms = millis();
    while (millis() - start_ms < 80) {
        int reply_len = _client_udp.parsePacket();
        if (reply_len > 0) {
            int bytes_read = _client_udp.read(_packet_buffer, sizeof(_packet_buffer));
            if (bytes_read > 0) {
                // Relay answer directly back to client
                _server_udp.beginPacket(client_ip, client_port);
                _server_udp.write(_packet_buffer, bytes_read);
                _server_udp.endPacket();
            }
            break;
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

    g_registry.incrementTotalQueries();

    // 0. Universal Filtering Gate: If global filtering is turned off or paused, bypass completely
    if (!g_registry.isGlobalFilteringActive()) {
        relayToUpstream(client_ip, client_port, _packet_buffer, len);
        return;
    }

    // 1. Device Registration & Protection Evaluation
    uint32_t raw_ip = (uint32_t)client_ip;
    DeviceEntry* dev = g_registry.getOrCreateDevice(raw_ip);
    bool is_protected = g_registry.isDeviceProtected(raw_ip);

    // 2. Default Bypass: If device is UNPROTECTED (Parent / Guest), bypass filtering completely
    if (!is_protected) {
        relayToUpstream(client_ip, client_port, _packet_buffer, len);
        return;
    }

    // 3. Child Device: Check Bedtime Schedule
    int current_minute = getCurrentMinuteOfDay();
    if (current_minute >= 0 && g_registry.isDeviceInBedtime(raw_ip, current_minute)) {
        sendSinkholeResponse(client_ip, client_port, _packet_buffer, len);
        return;
    }

    // 4. Child Device: Check Domain Blacklist
    size_t offset = 12;
    char queried_domain[256];
    if (parseQName(_packet_buffer, len, offset, queried_domain, sizeof(queried_domain))) {
        if (g_registry.isDomainBlocked(queried_domain)) {
            sendSinkholeResponse(client_ip, client_port, _packet_buffer, len);
            return;
        }
    }

    // 5. Allowed Child Query: Relay upstream
    relayToUpstream(client_ip, client_port, _packet_buffer, len);
}
