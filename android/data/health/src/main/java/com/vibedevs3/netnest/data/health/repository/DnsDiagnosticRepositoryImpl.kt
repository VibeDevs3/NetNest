package com.vibedevs3.netnest.data.health.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.NetworkCapabilities
import com.vibedevs3.netnest.domain.health.model.DnsDiagnosticReport
import com.vibedevs3.netnest.domain.health.model.DnsShieldStatus
import com.vibedevs3.netnest.domain.health.model.RouterBrand
import com.vibedevs3.netnest.domain.health.repository.DnsDiagnosticRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DnsDiagnosticRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : DnsDiagnosticRepository {

    override suspend fun diagnoseDnsHealth(expectedBoxUrl: String?): DnsDiagnosticReport {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return DnsDiagnosticReport(DnsShieldStatus.UNKNOWN, emptyList(), RouterBrand.GENERIC, null, null)

        val activeNetwork = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(activeNetwork)
        val linkProperties = cm.getLinkProperties(activeNetwork)

        if (caps == null || linkProperties == null || !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            return DnsDiagnosticReport(
                status = DnsShieldStatus.OFF_WIFI,
                activeDnsServers = linkProperties?.dnsServers?.mapNotNull { it.hostAddress } ?: emptyList(),
                detectedRouterBrand = RouterBrand.GENERIC,
                gatewayIp = null,
                expectedBoxIp = extractHost(expectedBoxUrl)
            )
        }

        val dnsServers = linkProperties.dnsServers.mapNotNull { it.hostAddress }.filter { it.isNotBlank() }
        val boxIp = extractHost(expectedBoxUrl)
        val gateway = linkProperties.routes.firstOrNull { it.isDefaultRoute }?.gateway?.hostAddress

        val brand = detectRouterBrand(gateway)

        val status = when {
            dnsServers.isEmpty() -> DnsShieldStatus.UNKNOWN
            boxIp != null && dnsServers.all { it == boxIp } -> DnsShieldStatus.SHIELDED
            boxIp != null && dnsServers.contains(boxIp) && dnsServers.size > 1 -> DnsShieldStatus.LEAK_DETECTED
            boxIp != null && !dnsServers.contains(boxIp) -> DnsShieldStatus.LEAK_DETECTED
            else -> DnsShieldStatus.UNKNOWN
        }

        return DnsDiagnosticReport(
            status = status,
            activeDnsServers = dnsServers,
            detectedRouterBrand = brand,
            gatewayIp = gateway,
            expectedBoxIp = boxIp
        )
    }

    private fun extractHost(url: String?): String? {
        if (url.isNullOrBlank()) return null
        val fullUrl = if (!url.startsWith("http://") && !url.startsWith("https://")) "http://$url" else url
        return fullUrl.toHttpUrlOrNull()?.host
    }

    private fun detectRouterBrand(gatewayIp: String?): RouterBrand {
        if (gatewayIp.isNullOrBlank()) return RouterBrand.GENERIC
        val mac = findMacInArp(gatewayIp)?.lowercase() ?: return RouterBrand.GENERIC

        return when {
            mac.startsWith("80:9f:e4") || mac.startsWith("c8:3a:35") || mac.startsWith("04:95:e6") || mac.startsWith("50:2b:73") -> RouterBrand.TENDA
            mac.startsWith("50:d4:f7") || mac.startsWith("e8:48:b8") || mac.startsWith("ec:17:2f") || mac.startsWith("14:cc:20") || mac.startsWith("98:48:27") -> RouterBrand.TP_LINK
            mac.startsWith("00:14:d1") || mac.startsWith("e4:67:1e") || mac.startsWith("08:40:f3") -> RouterBrand.NETIS
            mac.startsWith("70:4f:57") || mac.startsWith("a4:39:b3") -> RouterBrand.MERCUSYS
            mac.startsWith("48:46:fb") || mac.startsWith("78:6a:89") || mac.startsWith("00:46:4b") -> RouterBrand.HUAWEI
            mac.startsWith("d4:6e:0e") || mac.startsWith("84:74:2a") -> RouterBrand.ZTE
            else -> RouterBrand.GENERIC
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
