package com.vibedevs3.netnest.feature.setup

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DiscoveredBoxUiModelTest {

    @Test
    fun `displayName prefers service name then model`() {
        val named = sample(serviceName = "Living Room", model = "NetNest One")
        assertEquals("Living Room", named.displayName("fallback"))
        assertEquals("NetNest One", named.displayModel())

        val modelOnly = sample(serviceName = "  ", model = "NetNest One")
        assertEquals("NetNest One", modelOnly.displayName("fallback"))
        assertNull(modelOnly.displayModel())

        val same = sample(serviceName = "NetNest One", model = "NetNest One")
        assertEquals("NetNest One", same.displayName("fallback"))
        assertNull(same.displayModel())
        assertTrue(same.isNetNestOne("NetNest One"))
        assertTrue(named.isNetNestOne("NetNest One"))
        assertTrue(sample(serviceName = "NetNest One on lab", model = null).isNetNestOne("NetNest One"))
        assertFalse(sample(serviceName = "Office Box", model = "NetNest Box").isNetNestOne("NetNest One"))
    }

    private fun sample(serviceName: String, model: String?) = DiscoveredBoxUiModel(
        serviceName = serviceName,
        hostAddress = "192.168.0.171",
        port = 8000,
        baseUrl = "http://192.168.0.171:8000/api/v1/",
        isVerified = true,
        model = model
    )
}
