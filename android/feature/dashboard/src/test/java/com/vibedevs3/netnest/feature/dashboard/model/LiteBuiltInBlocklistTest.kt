package com.vibedevs3.netnest.feature.dashboard.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LiteBuiltInBlocklistTest {

    @Test
    fun `seven built-in categories are defined in product order`() {
        assertEquals(
            listOf(
                "facebook_reels",
                "youtube_reels",
                "instagram_reels",
                "tiktok",
                "adult",
                "ads",
                "malware"
            ),
            LITE_BUILT_IN_CATEGORIES.map { it.key }
        )
    }

    @Test
    fun `built-in domain set is the union of all categories`() {
        val expected = LITE_BUILT_IN_CATEGORIES.flatMap { it.domains }.toSet()
        assertEquals(expected, LITE_BUILT_IN_DOMAINS)
    }

    @Test
    fun `built-in domains are unique and valid hostnames`() {
        val all = LITE_BUILT_IN_CATEGORIES.flatMap { it.domains }

        assertEquals(all.toSet().size, all.size, "Duplicate domains are not allowed")
        all.forEach { domain ->
            assertFalse(domain.contains("://"), "$domain must not contain a scheme")
            assertFalse(domain.contains("/"), "$domain must not contain a path")
            assertTrue(domain.contains('.'), "$domain must contain a dot")
            assertTrue(domain.length < 64, "$domain is too long for the ESP32 buffer")
            assertEquals(domain.lowercase(), domain, "$domain must be lowercase")
        }
    }

    @Test
    fun `reels categories block the full parent platform`() {
        fun domains(key: String): List<String> =
            LITE_BUILT_IN_CATEGORIES.first { it.key == key }.domains

        assertTrue(domains("facebook_reels").contains("facebook.com"))
        assertTrue(domains("youtube_reels").contains("youtube.com"))
        assertTrue(domains("instagram_reels").contains("instagram.com"))
    }

    @Test
    fun `tiktok adult ads and malware categories are non-empty`() {
        listOf("tiktok", "adult", "ads", "malware").forEach { key ->
            val category = LITE_BUILT_IN_CATEGORIES.first { it.key == key }
            assertTrue(category.domains.isNotEmpty(), "$key should have at least one domain")
        }
    }

    @Test
    fun `lookup matches exact built-in domains`() {
        assertEquals("facebook_reels", liteBuiltInCategoryFor("facebook.com")?.key)
        assertEquals("youtube_reels", liteBuiltInCategoryFor("youtube.com")?.key)
        assertEquals("instagram_reels", liteBuiltInCategoryFor("instagram.com")?.key)
        assertEquals("tiktok", liteBuiltInCategoryFor("tiktok.com")?.key)
        assertEquals("adult", liteBuiltInCategoryFor("pornhub.com")?.key)
        assertEquals("ads", liteBuiltInCategoryFor("doubleclick.net")?.key)
        assertEquals("malware", liteBuiltInCategoryFor("coinhive.com")?.key)
    }

    @Test
    fun `lookup matches subdomains the way the firmware does`() {
        assertEquals("youtube_reels", liteBuiltInCategoryFor("m.youtube.com")?.key)
        assertEquals("youtube_reels", liteBuiltInCategoryFor("www.youtube.com")?.key)
        assertEquals("facebook_reels", liteBuiltInCategoryFor("web.facebook.com")?.key)
    }

    @Test
    fun `lookup normalizes pasted URLs and casing`() {
        assertEquals(
            "youtube_reels",
            liteBuiltInCategoryFor("  HTTPS://WWW.YouTube.com/shorts/abc?t=1  ")?.key
        )
        assertEquals("adult", liteBuiltInCategoryFor("pornhub.com.")?.key)
    }

    @Test
    fun `lookup ignores domains that only look similar`() {
        assertNull(liteBuiltInCategoryFor("notyoutube.com"))
        assertNull(liteBuiltInCategoryFor("youtube.com.evil.example"))
        assertNull(liteBuiltInCategoryFor("roblox.com"))
        assertNull(liteBuiltInCategoryFor(""))
        assertNull(liteBuiltInCategoryFor("nodots"))
    }
}
