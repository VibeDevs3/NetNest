#ifndef NETNEST_DNS_ENGINE_H
#define NETNEST_DNS_ENGINE_H

#include "config.h"
#include <WiFiUdp.h>

class DnsEngine {
public:
    DnsEngine();
    void start(uint16_t port = NETNEST_DNS_PORT);
    void process();

private:
    WiFiUDP _server_udp;
    WiFiUDP _client_udp;
    IPAddress _upstream_dns;
    bool _is_running;

    // Buffer for packet processing
    uint8_t _packet_buffer[1024];

    bool parseQName(const uint8_t* buffer, size_t len, size_t& offset, char* domain_out, size_t max_out);
    void sendSinkholeResponse(IPAddress client_ip, uint16_t client_port, uint8_t* buffer, size_t len);
    void relayToUpstream(IPAddress client_ip, uint16_t client_port, uint8_t* buffer, size_t len);
    int getCurrentMinuteOfDay();
};

extern DnsEngine g_dns_engine;

#endif // NETNEST_DNS_ENGINE_H
