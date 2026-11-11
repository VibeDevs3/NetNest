package com.vibedevs3.netnest.domain.health.model

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DnsLeakTypeTest {

    @Test
    fun `secondary router dns keeps the home card rechecking until it clears`() {
        assertTrue(DnsLeakType.SECONDARY_ROUTER_DNS.shouldWatchRouterDns())
    }

    @Test
    fun `a shielded or unrelated leak does not keep polling`() {
        assertFalse(DnsLeakType.NONE.shouldWatchRouterDns())
        assertFalse(DnsLeakType.PRIVATE_DNS_OVERRIDE.shouldWatchRouterDns())
        assertTrue(DnsLeakType.NETNEST_NOT_CONFIGURED.shouldWatchRouterDns())
    }
}
