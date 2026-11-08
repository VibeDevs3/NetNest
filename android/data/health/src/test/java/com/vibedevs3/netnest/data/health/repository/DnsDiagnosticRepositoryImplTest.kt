package com.vibedevs3.netnest.data.health.repository

import android.content.ContextWrapper
import com.vibedevs3.netnest.domain.health.model.RouterBrand
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DnsDiagnosticRepositoryImplTest {

    private val fakeContext = object : ContextWrapper(null) {}
    private val repository = DnsDiagnosticRepositoryImpl(fakeContext)

    @Test
    fun `matchBrandByMac correctly identifies all supported router brands`() {
        assertEquals(RouterBrand.TENDA, repository.matchBrandByMac("80:9f:e4:11:22:33"))
        assertEquals(RouterBrand.TENDA, repository.matchBrandByMac("cc:2d:8c:aa:bb:cc"))
        assertEquals(RouterBrand.TP_LINK, repository.matchBrandByMac("50:d4:f7:00:11:22"))
        assertEquals(RouterBrand.TP_LINK, repository.matchBrandByMac("c0:06:c3:33:44:55"))
        assertEquals(RouterBrand.NETIS, repository.matchBrandByMac("00:14:d1:aa:bb:cc"))
        assertEquals(RouterBrand.MERCUSYS, repository.matchBrandByMac("70:4f:57:12:34:56"))
        assertEquals(RouterBrand.HUAWEI, repository.matchBrandByMac("48:46:fb:78:90:12"))
        assertEquals(RouterBrand.ZTE, repository.matchBrandByMac("d4:6e:0e:34:56:78"))
        assertEquals(RouterBrand.ASUS, repository.matchBrandByMac("00:1a:2b:90:12:34"))
        assertEquals(RouterBrand.D_LINK, repository.matchBrandByMac("00:05:5d:ab:cd:ef"))
        assertEquals(RouterBrand.XIAOMI, repository.matchBrandByMac("64:09:80:11:22:33"))
        assertEquals(RouterBrand.MIKROTIK, repository.matchBrandByMac("48:8f:5a:aa:bb:cc"))
        assertEquals(RouterBrand.NETGEAR, repository.matchBrandByMac("00:09:5b:ff:ee:dd"))
        assertEquals(RouterBrand.GENERIC, repository.matchBrandByMac("12:34:56:78:90:ab"))
    }

    @Test
    fun `calculateSecondaryIp correctly calculates paired secondary IP`() {
        assertEquals("192.168.0.172", repository.calculateSecondaryIp("192.168.0.171"))
        assertEquals("192.168.1.101", repository.calculateSecondaryIp("192.168.1.100"))
        assertEquals("192.168.0.253", repository.calculateSecondaryIp("192.168.0.254"))
    }
}
