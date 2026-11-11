package com.vibedevs3.netnest.domain.health.model

enum class DnsShieldStatus {
    SHIELDED,        // Only NetNest Box IP is in active DNS list, no Private DNS or leaks
    LEAK_DETECTED,   // Secondary DNS, IPv6, Private DNS, or external DNS active alongside Box
    OFF_WIFI,        // Mobile data or not on Wi-Fi
    UNKNOWN
}

enum class DnsLeakType {
    NONE,                     // 100% Shielded
    PRIVATE_DNS_OVERRIDE,     // Android Private DNS (DoT) is active (e.g. dns.google)
    SECONDARY_ROUTER_DNS,     // Router is distributing a fallback DNS (e.g. 192.168.0.1, 8.8.8.8)
    IPV6_UNPROTECTED,         // Router is advertising unfiltered IPv6 DNS servers
    NETNEST_NOT_CONFIGURED,   // Connected to Wi-Fi, but NetNest DNS is not in active DNS list
    NETNEST_UNREACHABLE       // NetNest IP is in DNS list, but Port 53 does not respond
}

fun DnsLeakType.shouldWatchRouterDns(): Boolean =
    this == DnsLeakType.NETNEST_NOT_CONFIGURED || this == DnsLeakType.SECONDARY_ROUTER_DNS

enum class RouterBrand(val displayName: String) {
    TENDA("Tenda"),
    TP_LINK("TP-Link"),
    NETIS("Netis"),
    MERCUSYS("Mercusys"),
    HUAWEI("Huawei GPON"),
    ZTE("ZTE GPON"),
    ASUS("ASUS"),
    D_LINK("D-Link"),
    XIAOMI("Xiaomi / Mi"),
    NETGEAR("Netgear"),
    MIKROTIK("MikroTik"),
    GENERIC("Home Router")
}

data class DnsDiagnosticReport(
    val status: DnsShieldStatus,
    val leakType: DnsLeakType = DnsLeakType.NONE,
    val activeDnsServers: List<String>,
    val detectedRouterBrand: RouterBrand,
    val gatewayIp: String?,
    val expectedBoxIp: String?,
    val isPrivateDnsActive: Boolean = false,
    val privateDnsServerName: String? = null,
    val leakingDnsServers: List<String> = emptyList(),
    val isBoxPort53Alive: Boolean = true
)
