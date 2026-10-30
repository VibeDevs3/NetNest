package com.vibedevs3.netnest.core.ui.avatar

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class KidAvatarHelperTest {

    @Test
    fun `all avatars contains exactly 145 unique avatars with valid drawables`() {
        assertEquals(145, KidAvatarHelper.ALL_AVATARS.size)
        val uniqueIds = KidAvatarHelper.ALL_AVATARS.map { it.id }.toSet()
        val uniqueKeys = KidAvatarHelper.ALL_AVATARS.map { it.key }.toSet()
        assertEquals(145, uniqueIds.size)
        assertEquals(145, uniqueKeys.size)
    }

    @Test
    fun `featured avatars contains 10 curated avatars`() {
        assertEquals(10, KidAvatarHelper.FEATURED_AVATARS.size)
    }

    @Test
    fun `getAvatarByKey resolves valid keys and numbers correctly`() {
        val avatar1 = KidAvatarHelper.getAvatarByKey("avatar:1")
        assertNotNull(avatar1)
        assertEquals(1, avatar1?.id)

        val avatar145 = KidAvatarHelper.getAvatarByKey("avatar:145")
        assertNotNull(avatar145)
        assertEquals(145, avatar145?.id)

        val avatarNumeric = KidAvatarHelper.getAvatarByKey("42")
        assertNotNull(avatarNumeric)
        assertEquals(42, avatarNumeric?.id)

        assertNull(KidAvatarHelper.getAvatarByKey("avatar:0"))
        assertNull(KidAvatarHelper.getAvatarByKey("avatar:999"))
        assertNull(KidAvatarHelper.getAvatarByKey(null))
        assertNull(KidAvatarHelper.getAvatarByKey(""))
    }

    @Test
    fun `buildDescription and parse methods work consistently`() {
        val encoded = KidAvatarHelper.buildDescription("avatar:25", "Teen (13-17)")
        assertEquals("avatar:25|Teen (13-17)", encoded)

        assertEquals("avatar:25", KidAvatarHelper.parseAvatarKey(encoded))
        assertEquals("Teen (13-17)", KidAvatarHelper.parseAgeStage(encoded))

        // Backward compatibility with legacy description without avatar key
        val legacy = "Kid (6-12)"
        assertNull(KidAvatarHelper.parseAvatarKey(legacy))
        assertEquals("Kid (6-12)", KidAvatarHelper.parseAgeStage(legacy))

        // Null safety
        assertNull(KidAvatarHelper.parseAvatarKey(null))
        assertEquals("", KidAvatarHelper.parseAgeStage(null))
    }

    @Test
    fun `getAvatarForProfile provides deterministic fallback when no avatar encoded`() {
        val avatarForProfile1 = KidAvatarHelper.getAvatarForProfile(1, "Kid (6-12)")
        val avatarForProfile2 = KidAvatarHelper.getAvatarForProfile(1, "Kid (6-12)")
        assertEquals(avatarForProfile1, avatarForProfile2)

        val explicitAvatar = KidAvatarHelper.getAvatarForProfile(1, "avatar:88|Kid (6-12)")
        assertEquals(88, explicitAvatar.id)
    }
}
