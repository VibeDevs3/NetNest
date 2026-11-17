#ifndef NETNEST_DNS_ENGINE_H
#define NETNEST_DNS_ENGINE_H

#include "config.h"
#include <WiFiUdp.h>

// DNS Record Types (RFC 1035, RFC 3596, RFC 9460)
#define DNS_TYPE_A     1
#define DNS_TYPE_CNAME 5
#define DNS_TYPE_PTR   12
#define DNS_TYPE_AAAA  28
#define DNS_TYPE_SVCB  64
#define DNS_TYPE_HTTPS 65
#define DNS_TYPE_ANY   255

class DnsEngine {
public:
    DnsEngine();
    void start(uint16_t port = NETNEST_DNS_PORT);
    void process();

private:
    WiFiUDP _server_udp;
    WiFiUDP _client_udp;
    IPAddress _upstream_dns_primary;
    IPAddress _upstream_dns_fallback;
    bool _is_running;

    // Separate buffer for incoming and upstream response packets
    uint8_t _packet_buffer[1024];
    uint8_t _reply_buffer[1024];

    bool parseQNameAndType(const uint8_t* buffer, size_t len, size_t& offset, 
                           char* domain_out, size_t max_out, uint16_t& qtype_out);

    bool isCanaryDomain(const char* domain);
    bool isVpnOrResolverDomain(const char* domain);
    bool getSafeSearchRecord(const char* domain, uint16_t qtype, uint8_t* rdata_out, size_t& rdata_len);

    void sendSinkholeResponse(IPAddress client_ip, uint16_t client_port, 
                              uint8_t* buffer, size_t len, size_t question_end, uint16_t qtype);

    void sendNxdomainResponse(IPAddress client_ip, uint16_t client_port, 
                              uint8_t* buffer, size_t len, size_t question_end);

    void sendSafeSearchResponse(IPAddress client_ip, uint16_t client_port, 
                                uint8_t* buffer, size_t len, size_t question_end,
                                uint16_t qtype, const uint8_t* rdata, size_t rdata_len);

    void sendNoDataResponse(IPAddress client_ip, uint16_t client_port, 
                            uint8_t* buffer, size_t len, size_t question_end);

    void relayToUpstream(IPAddress client_ip, uint16_t client_port, uint8_t* buffer, size_t len);
    int getCurrentMinuteOfDay();
};

extern DnsEngine g_dns_engine;

#endif // NETNEST_DNS_ENGINE_H
