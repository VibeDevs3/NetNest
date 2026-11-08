package com.vibedevs3.netnest.domain.health.usecase

import com.vibedevs3.netnest.domain.health.model.DnsDiagnosticReport
import com.vibedevs3.netnest.domain.health.model.DnsShieldStatus
import com.vibedevs3.netnest.domain.health.model.RouterBrand
import com.vibedevs3.netnest.domain.health.repository.DnsDiagnosticRepository
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DiagnoseDnsHealthUseCaseTest {

    @Test
    fun `invoke delegates to repository and returns diagnostic report`() = runTest {
        val expectedReport = DnsDiagnosticReport(
            status = DnsShieldStatus.LEAK_DETECTED,
            activeDnsServers = listOf("192.168.0.171", "192.168.0.1"),
            detectedRouterBrand = RouterBrand.TENDA,
            gatewayIp = "192.168.0.1",
            expectedBoxIp = "192.168.0.171"
        )

        val fakeRepo = object : DnsDiagnosticRepository {
            override suspend fun diagnoseDnsHealth(expectedBoxUrl: String?): DnsDiagnosticReport {
                return expectedReport
            }
        }

        val useCase = DiagnoseDnsHealthUseCase(fakeRepo)
        val result = useCase("http://192.168.0.171:8000")

        assertEquals(expectedReport, result)
        assertEquals(DnsShieldStatus.LEAK_DETECTED, result.status)
        assertEquals(RouterBrand.TENDA, result.detectedRouterBrand)
    }

    @Test
    fun `invoke handles null url and returns shielded report`() = runTest {
        val shieldedReport = DnsDiagnosticReport(
            status = DnsShieldStatus.SHIELDED,
            activeDnsServers = listOf("192.168.0.171"),
            detectedRouterBrand = RouterBrand.TP_LINK,
            gatewayIp = "192.168.0.1",
            expectedBoxIp = "192.168.0.171"
        )

        val fakeRepo = object : DnsDiagnosticRepository {
            override suspend fun diagnoseDnsHealth(expectedBoxUrl: String?): DnsDiagnosticReport {
                return shieldedReport
            }
        }

        val useCase = DiagnoseDnsHealthUseCase(fakeRepo)
        val result = useCase(null)

        assertEquals(DnsShieldStatus.SHIELDED, result.status)
    }
}
