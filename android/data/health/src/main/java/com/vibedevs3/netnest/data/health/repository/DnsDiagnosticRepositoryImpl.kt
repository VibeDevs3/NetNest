package com.vibedevs3.netnest.data.health.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.NetworkCapabilities
import android.os.Build
import com.vibedevs3.netnest.domain.health.model.DnsDiagnosticReport
import com.vibedevs3.netnest.domain.health.model.DnsLeakType
import com.vibedevs3.netnest.domain.health.model.DnsShieldStatus
import com.vibedevs3.netnest.domain.health.model.RouterBrand
import com.vibedevs3.netnest.domain.health.repository.DnsDiagnosticRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.time.Duration
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DnsDiagnosticRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : DnsDiagnosticRepository {

    override suspend fun diagnoseDnsHealth(expectedBoxUrl: String?): DnsDiagnosticReport = withContext(Dispatchers.IO) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return@withContext DnsDiagnosticReport(
                status = DnsShieldStatus.UNKNOWN,
                leakType = DnsLeakType.NONE,
                activeDnsServers = emptyList(),
                detectedRouterBrand = RouterBrand.GENERIC,
                gatewayIp = null,
                expectedBoxIp = null
            )

        val activeNetwork = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(activeNetwork)
        val linkProperties = cm.getLinkProperties(activeNetwork)

        val boxIp = extractHost(expectedBoxUrl)

        if (caps == null || linkProperties == null || !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            return@withContext DnsDiagnosticReport(
                status = DnsShieldStatus.OFF_WIFI,
                leakType = DnsLeakType.NONE,
                activeDnsServers = linkProperties?.dnsServers?.mapNotNull { it.hostAddress } ?: emptyList(),
                detectedRouterBrand = RouterBrand.GENERIC,
                gatewayIp = null,
                expectedBoxIp = boxIp
            )
        }

        val dnsServers = linkProperties.dnsServers.mapNotNull { it.hostAddress }.filter { it.isNotBlank() }
        val gateway = linkProperties.routes.firstOrNull { it.isDefaultRoute }?.gateway?.hostAddress

        val isPrivateDnsActive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            linkProperties.isPrivateDnsActive
        } else false

        val privateDnsServerName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            linkProperties.privateDnsServerName
        } else null

        val ipv6Servers = dnsServers.filter { it.contains(":") }
        val isBoxPort53Alive = if (boxIp != null) checkDnsPort53Reachability(boxIp) else true

        val secondaryBoxIp = boxIp?.let { calculateSecondaryIp(it) }
        val validBoxIps = setOfNotNull(boxIp, secondaryBoxIp)

        val brand = detectRouterBrand(gateway)

        val (status, leakType, leakingServers) = when {
            dnsServers.isEmpty() -> Triple(DnsShieldStatus.UNKNOWN, DnsLeakType.NONE, emptyList())

            // 1. Android Private DNS (DoT) is active (Bypasses local router DNS completely)
            isPrivateDnsActive -> Triple(
                DnsShieldStatus.LEAK_DETECTED,
                DnsLeakType.PRIVATE_DNS_OVERRIDE,
                listOfNotNull(privateDnsServerName?.ifBlank { null } ?: "Private DNS (DoT)")
            )

            // 2. NetNest Box IP is not in active DNS list at all
            boxIp != null && dnsServers.none { it in validBoxIps } -> Triple(
                DnsShieldStatus.LEAK_DETECTED,
                DnsLeakType.NETNEST_NOT_CONFIGURED,
                dnsServers
            )

            // 3. NetNest Box IP is configured, but Port 53 is not responding
            boxIp != null && !isBoxPort53Alive -> Triple(
                DnsShieldStatus.LEAK_DETECTED,
                DnsLeakType.NETNEST_UNREACHABLE,
                listOf(boxIp)
            )

            // 4. Unprotected IPv6 DNS leak (Android prioritizes IPv6)
            boxIp != null && ipv6Servers.isNotEmpty() && !ipv6Servers.all { it.equals(boxIp, ignoreCase = true) } -> Triple(
                DnsShieldStatus.LEAK_DETECTED,
                DnsLeakType.IPV6_UNPROTECTED,
                ipv6Servers
            )

            // 5. Secondary DNS exists alongside NetNest IP with a foreign DNS server
            boxIp != null && dnsServers.any { it !in validBoxIps } -> Triple(
                DnsShieldStatus.LEAK_DETECTED,
                DnsLeakType.SECONDARY_ROUTER_DNS,
                dnsServers.filter { it !in validBoxIps }
            )

            // 6. 100% Shielded: all active DNS servers are NetNest IPs, Port 53 answering, no Private DNS
            boxIp != null && dnsServers.isNotEmpty() && dnsServers.all { it in validBoxIps } && isBoxPort53Alive && !isPrivateDnsActive -> Triple(
                DnsShieldStatus.SHIELDED,
                DnsLeakType.NONE,
                emptyList()
            )

            else -> Triple(DnsShieldStatus.UNKNOWN, DnsLeakType.NONE, emptyList())
        }

        DnsDiagnosticReport(
            status = status,
            leakType = leakType,
            activeDnsServers = dnsServers,
            detectedRouterBrand = brand,
            gatewayIp = gateway,
            expectedBoxIp = boxIp,
            isPrivateDnsActive = isPrivateDnsActive,
            privateDnsServerName = privateDnsServerName,
            leakingDnsServers = leakingServers,
            isBoxPort53Alive = isBoxPort53Alive
        )
    }

    internal fun calculateSecondaryIp(primaryIp: String): String {
        val parts = primaryIp.split(".")
        if (parts.size == 4) {
            val last = parts[3].toIntOrNull()
            if (last != null) {
                val sec = if (last < 254) last + 1 else last - 1
                return "${parts[0]}.${parts[1]}.${parts[2]}.$sec"
            }
        }
        return primaryIp
    }

    private fun extractHost(url: String?): String? {
        if (url.isNullOrBlank()) return null
        val fullUrl = if (!url.startsWith("http://") && !url.startsWith("https://")) "http://$url" else url
        return fullUrl.toHttpUrlOrNull()?.host
    }

    internal fun checkDnsPort53Reachability(host: String): Boolean {
        // Fast TCP check first
        try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, 53), 700)
                return true
            }
        } catch (_: Exception) {
            // TCP connect failed, try lightweight UDP probe
            return try {
                DatagramSocket().use { socket ->
                    socket.soTimeout = 700
                    // Minimal DNS query header for netnest.local (IN A)
                    val query = byteArrayOf(
                        0x12, 0x34, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00,
                        0x00, 0x00, 0x00, 0x00, 0x07, 'n'.code.toByte(), 'e'.code.toByte(),
                        't'.code.toByte(), 'n'.code.toByte(), 'e'.code.toByte(), 's'.code.toByte(),
                        't'.code.toByte(), 0x05, 'l'.code.toByte(), 'o'.code.toByte(),
                        'c'.code.toByte(), 'a'.code.toByte(), 'l'.code.toByte(), 0x00,
                        0x00, 0x01, 0x00, 0x01
                    )
                    val packet = DatagramPacket(query, query.size, InetAddress.getByName(host), 53)
                    socket.send(packet)
                    val buffer = ByteArray(512)
                    val responsePacket = DatagramPacket(buffer, buffer.size)
                    socket.receive(responsePacket)
                    responsePacket.length > 0
                }
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun detectRouterBrand(gatewayIp: String?): RouterBrand {
        if (gatewayIp.isNullOrBlank()) return RouterBrand.GENERIC

        // Layer 1: MAC OUI Matching via /proc/net/arp
        val mac = findMacInArp(gatewayIp)?.lowercase()
        if (mac != null) {
            val brandFromMac = matchBrandByMac(mac)
            if (brandFromMac != RouterBrand.GENERIC) return brandFromMac
        }

        // Layer 2: Fast HTTP Banner Probe (400ms timeout)
        val brandFromHttp = probeGatewayHttp(gatewayIp)
        if (brandFromHttp != RouterBrand.GENERIC) return brandFromHttp

        // Layer 3: Subnet Heuristics
        return when (gatewayIp) {
            "192.168.31.1" -> RouterBrand.XIAOMI
            "192.168.88.1" -> RouterBrand.MIKROTIK
            "192.168.18.1" -> RouterBrand.HUAWEI
            else -> RouterBrand.GENERIC
        }
    }

    internal fun matchBrandByMac(mac: String): RouterBrand {
        return when {
            mac.startsWith("80:9f:e4") || mac.startsWith("c8:3a:35") || mac.startsWith("04:95:e6") || mac.startsWith("50:2b:73") || mac.startsWith("cc:2d:8c") -> RouterBrand.TENDA
            mac.startsWith("50:d4:f7") || mac.startsWith("e8:48:b8") || mac.startsWith("ec:17:2f") || mac.startsWith("14:cc:20") || mac.startsWith("98:48:27") || mac.startsWith("c0:06:c3") || mac.startsWith("b0:be:76") -> RouterBrand.TP_LINK
            mac.startsWith("00:14:d1") || mac.startsWith("e4:67:1e") || mac.startsWith("08:40:f3") || mac.startsWith("60:a4:4c") -> RouterBrand.NETIS
            mac.startsWith("70:4f:57") || mac.startsWith("a4:39:b3") || mac.startsWith("d8:07:b6") -> RouterBrand.MERCUSYS
            mac.startsWith("48:46:fb") || mac.startsWith("78:6a:89") || mac.startsWith("00:46:4b") || mac.startsWith("20:08:89") || mac.startsWith("00:e0:fc") -> RouterBrand.HUAWEI
            mac.startsWith("d4:6e:0e") || mac.startsWith("84:74:2a") || mac.startsWith("00:1e:73") || mac.startsWith("34:e0:cf") -> RouterBrand.ZTE
            mac.startsWith("00:1a:2b") || mac.startsWith("04:d9:f5") || mac.startsWith("10:bf:48") || mac.startsWith("2c:4d:54") || mac.startsWith("ac:22:0b") -> RouterBrand.ASUS
            mac.startsWith("00:05:5d") || mac.startsWith("00:17:9a") || mac.startsWith("14:d6:4d") || mac.startsWith("28:10:7b") || mac.startsWith("c0:a0:bb") -> RouterBrand.D_LINK
            mac.startsWith("64:09:80") || mac.startsWith("78:11:dc") || mac.startsWith("9c:99:a0") || mac.startsWith("50:64:2b") || mac.startsWith("80:ad:16") -> RouterBrand.XIAOMI
            mac.startsWith("48:8f:5a") || mac.startsWith("64:d1:54") || mac.startsWith("b8:69:f4") || mac.startsWith("cc:2d:e0") -> RouterBrand.MIKROTIK
            mac.startsWith("00:09:5b") || mac.startsWith("20:4e:7f") || mac.startsWith("28:80:88") || mac.startsWith("9c:3d:cf") -> RouterBrand.NETGEAR
            else -> RouterBrand.GENERIC
        }
    }

    private fun probeGatewayHttp(gatewayIp: String): RouterBrand {
        return try {
            val client = OkHttpClient.Builder()
                .connectTimeout(Duration.ofMillis(400))
                .readTimeout(Duration.ofMillis(400))
                .followRedirects(true)
                .build()
            val request = Request.Builder()
                .url("http://$gatewayIp")
                .header("User-Agent", "NetNest-Diagnostic/1.3")
                .build()
            client.newCall(request).execute().use { response ->
                val server = response.header("Server").orEmpty().lowercase()
                val auth = response.header("WWW-Authenticate").orEmpty().lowercase()
                val bodySample = response.peekBody(1024).string().lowercase()

                when {
                    server.contains("tp-link") || auth.contains("tp-link") || bodySample.contains("tp-link") -> RouterBrand.TP_LINK
                    server.contains("goahead") || bodySample.contains("tenda") || auth.contains("tenda") -> RouterBrand.TENDA
                    server.contains("boa") || bodySample.contains("netis") || auth.contains("netis") -> RouterBrand.NETIS
                    bodySample.contains("mercusys") || auth.contains("mercusys") -> RouterBrand.MERCUSYS
                    server.contains("rompager") || bodySample.contains("zte") -> RouterBrand.ZTE
                    server.contains("huawei") || bodySample.contains("huawei") || bodySample.contains("echolife") -> RouterBrand.HUAWEI
                    server.contains("asus") || bodySample.contains("asus") -> RouterBrand.ASUS
                    server.contains("lighttpd") && bodySample.contains("d-link") -> RouterBrand.D_LINK
                    bodySample.contains("miwifi") || bodySample.contains("xiaomi") -> RouterBrand.XIAOMI
                    server.contains("mikrotik") || auth.contains("mikrotik") -> RouterBrand.MIKROTIK
                    server.contains("netgear") || bodySample.contains("netgear") -> RouterBrand.NETGEAR
                    else -> RouterBrand.GENERIC
                }
            }
        } catch (_: Exception) {
            RouterBrand.GENERIC
        }
    }

    private fun findMacInArp(ip: String): String? {
        return try {
            val file = File("/proc/net/arp")
            if (!file.exists()) return null
            file.useLines { lines ->
                for (line in lines) {
                    val tokens = line.trim().split("\\s+".toRegex())
                    if (tokens.size >= 4 && tokens[0] == ip && tokens[3] != "00:00:00:00:00:00") {
                        return@useLines tokens[3]
                    }
                }
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
