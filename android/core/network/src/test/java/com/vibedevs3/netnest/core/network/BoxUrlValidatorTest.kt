package com.vibedevs3.netnest.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BoxUrlValidatorTest {

    @Test
    fun `normalizeAndValidate normalizes valid private IPv4 with port`() {
        val result = BoxUrlValidator.normalizeAndValidate("192.168.0.171:8000")
        assertTrue(result.isSuccess)
        assertEquals("http://192.168.0.171:8000/api/v1/", result.getOrNull())
    }

    @Test
    fun `normalizeAndValidate uses scheme default port when port omitted`() {
        val httpNoPort = BoxUrlValidator.normalizeAndValidate("192.168.0.171")
        assertTrue(httpNoPort.isSuccess)
        assertEquals("http://192.168.0.171:80/api/v1/", httpNoPort.getOrNull())

        val httpsNoPort = BoxUrlValidator.normalizeAndValidate("https://192.168.0.171")
        assertTrue(httpsNoPort.isSuccess)
        assertEquals("https://192.168.0.171:443/api/v1/", httpsNoPort.getOrNull())
    }

    @Test
    fun `normalizeAndValidate uses caller supplied default port when port omitted`() {
        val oneResult = BoxUrlValidator.normalizeAndValidate(
            "192.168.0.171",
            defaultPort = BoxUrlValidator.NETNEST_ONE_PORT
        )
        assertTrue(oneResult.isSuccess)
        assertEquals("http://192.168.0.171:8000/api/v1/", oneResult.getOrNull())

        // An explicit port always wins over the caller supplied default.
        val explicit = BoxUrlValidator.normalizeAndValidate(
            "http://192.168.0.171:8000/api/v1/",
            defaultPort = BoxUrlValidator.NETNEST_LITE_PORT
        )
        assertTrue(explicit.isSuccess)
        assertEquals("http://192.168.0.171:8000/api/v1/", explicit.getOrNull())
    }

    @Test
    fun `normalizeAndValidate keeps NetNest Lite port 80 intact`() {
        val softAp = BoxUrlValidator.normalizeAndValidate("http://192.168.4.1/api/v1/")
        assertTrue(softAp.isSuccess)
        assertEquals("http://192.168.4.1:80/api/v1/", softAp.getOrNull())

        val mdns = BoxUrlValidator.normalizeAndValidate("http://netnest-lite.local/api/v1/")
        assertTrue(mdns.isSuccess)
        assertEquals("http://netnest-lite.local:80/api/v1/", mdns.getOrNull())
    }

    @Test
    fun `normalizeAndValidate supports http and https schemes`() {
        val httpResult = BoxUrlValidator.normalizeAndValidate("http://10.0.0.5:8000")
        assertTrue(httpResult.isSuccess)
        assertEquals("http://10.0.0.5:8000/api/v1/", httpResult.getOrNull())

        val httpsResult = BoxUrlValidator.normalizeAndValidate("https://192.168.1.100:8443")
        assertTrue(httpsResult.isSuccess)
        assertEquals("https://192.168.1.100:8443/api/v1/", httpsResult.getOrNull())
    }

    @Test
    fun `normalizeAndValidate supports RFC1918 subnets`() {
        // 10.0.0.0/8
        assertTrue(BoxUrlValidator.normalizeAndValidate("10.254.1.2").isSuccess)
        // 172.16.0.0/12 (172.16 to 172.31)
        assertTrue(BoxUrlValidator.normalizeAndValidate("172.16.0.1:8000").isSuccess)
        assertTrue(BoxUrlValidator.normalizeAndValidate("172.24.10.5:8000").isSuccess)
        assertTrue(BoxUrlValidator.normalizeAndValidate("172.31.255.254:8000").isSuccess)
        // 192.168.0.0/16
        assertTrue(BoxUrlValidator.normalizeAndValidate("192.168.100.50:8000").isSuccess)
        // 169.254.0.0/16 (Link-local)
        assertTrue(BoxUrlValidator.normalizeAndValidate("169.254.1.1:8000").isSuccess)
        // Loopback
        assertTrue(BoxUrlValidator.normalizeAndValidate("127.0.0.1:8000").isSuccess)
        assertTrue(BoxUrlValidator.normalizeAndValidate("localhost:8000").isSuccess)
    }

    @Test
    fun `normalizeAndValidate supports local hostnames`() {
        val mDnsResult = BoxUrlValidator.normalizeAndValidate("netnest.local:8000")
        assertTrue(mDnsResult.isSuccess)
        assertEquals("http://netnest.local:8000/api/v1/", mDnsResult.getOrNull())

        val singleLabelResult = BoxUrlValidator.normalizeAndValidate("netnest-box:8000")
        assertTrue(singleLabelResult.isSuccess)
        assertEquals("http://netnest-box:8000/api/v1/", singleLabelResult.getOrNull())
    }

    @Test
    fun `normalizeAndValidate preserves custom ports`() {
        val result = BoxUrlValidator.normalizeAndValidate("http://192.168.1.200:9090")
        assertTrue(result.isSuccess)
        assertEquals("http://192.168.1.200:9090/api/v1/", result.getOrNull())
    }

    @Test
    fun `normalizeAndValidate rejects public internet IPs`() {
        val googleDns = BoxUrlValidator.normalizeAndValidate("8.8.8.8:8000")
        assertTrue(googleDns.isFailure)

        val cloudflare = BoxUrlValidator.normalizeAndValidate("1.1.1.1:8000")
        assertTrue(cloudflare.isFailure)

        val outside172 = BoxUrlValidator.normalizeAndValidate("172.32.0.1:8000")
        assertTrue(outside172.isFailure)

        val outside172Lower = BoxUrlValidator.normalizeAndValidate("172.15.255.1:8000")
        assertTrue(outside172Lower.isFailure)
    }

    @Test
    fun `normalizeAndValidate rejects external cloud and public domains`() {
        val google = BoxUrlValidator.normalizeAndValidate("http://google.com:8000")
        assertTrue(google.isFailure)

        val cloudApi = BoxUrlValidator.normalizeAndValidate("https://api.netnest.io/api/v1/")
        assertTrue(cloudApi.isFailure)

        val supabase = BoxUrlValidator.normalizeAndValidate("http://xyz.supabase.co:8000")
        assertTrue(supabase.isFailure)
    }

    @Test
    fun `normalizeAndValidate rejects unsupported schemes`() {
        val ftp = BoxUrlValidator.normalizeAndValidate("ftp://192.168.0.171:8000")
        assertTrue(ftp.isFailure)

        val ws = BoxUrlValidator.normalizeAndValidate("ws://192.168.0.171:8000")
        assertTrue(ws.isFailure)
    }

    @Test
    fun `normalizeAndValidate rejects empty or blank input`() {
        assertTrue(BoxUrlValidator.normalizeAndValidate("").isFailure)
        assertTrue(BoxUrlValidator.normalizeAndValidate("   ").isFailure)
    }

    @Test
    fun `isAllowedHost correctly distinguishes private LAN and public addresses`() {
        assertTrue(BoxUrlValidator.isAllowedHost("192.168.0.171"))
        assertTrue(BoxUrlValidator.isAllowedHost("10.0.0.1"))
        assertTrue(BoxUrlValidator.isAllowedHost("172.20.0.1"))
        assertTrue(BoxUrlValidator.isAllowedHost("127.0.0.1"))
        assertTrue(BoxUrlValidator.isAllowedHost("localhost"))
        assertTrue(BoxUrlValidator.isAllowedHost("my-box.local"))
        assertTrue(BoxUrlValidator.isAllowedHost("netnest-box"))

        assertFalse(BoxUrlValidator.isAllowedHost("8.8.4.4"))
        assertFalse(BoxUrlValidator.isAllowedHost("93.184.216.34"))
        assertFalse(BoxUrlValidator.isAllowedHost("example.com"))
        assertFalse(BoxUrlValidator.isAllowedHost("sub.example.org"))
    }

    @Test
    fun `hostOnly strips scheme port and path`() {
        assertEquals("192.168.1.100", BoxUrlValidator.hostOnly("http://192.168.1.100:8000/api/v1/"))
        assertEquals("netnest.local", BoxUrlValidator.hostOnly("https://netnest.local:8000/api/v1"))
        assertEquals("10.0.0.5", BoxUrlValidator.hostOnly("10.0.0.5:8000"))
        assertEquals(null, BoxUrlValidator.hostOnly("   "))
        assertEquals(null, BoxUrlValidator.hostOnly(null))
    }
}
