package com.vibedevs3.netnest.domain.health.model

enum class DnsShieldStatus {
    SHIELDED,        // Only NetNest Box IP is in active DNS list
    LEAK_DETECTED,   // Secondary DNS or external DNS active alongside Box
    OFF_WIFI,        // Mobile data or not on Wi-Fi
    UNKNOWN
}

enum class RouterBrand(val displayName: String) {
    TENDA("Tenda"),
    TP_LINK("TP-Link"),
    NETIS("Netis"),
    MERCUSYS("Mercusys"),
    HUAWEI("Huawei GPON"),
    ZTE("ZTE GPON"),
    GENERIC("Home Router")
}

data class DnsDiagnosticReport(
    val status: DnsShieldStatus,
    val activeDnsServers: List<String>,
    val detectedRouterBrand: RouterBrand,
    val gatewayIp: String?,
    val expectedBoxIp: String?
)
