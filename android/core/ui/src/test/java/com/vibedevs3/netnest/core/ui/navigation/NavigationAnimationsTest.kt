package com.vibedevs3.netnest.core.ui.navigation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

class NavigationAnimationsTest {

    @Test
    fun `navigation animation durations conform to material design specifications`() {
        assertEquals(350, NavigationAnimations.SLIDE_DURATION_MS)
        assertEquals(250, NavigationAnimations.FADE_IN_DURATION_MS)
        assertEquals(200, NavigationAnimations.FADE_OUT_DURATION_MS)
        assertEquals(220, NavigationAnimations.TAB_FADE_IN_MS)
        assertEquals(90, NavigationAnimations.TAB_FADE_OUT_MS)
        assertEquals(60, NavigationAnimations.TAB_DELAY_MS)
    }

    @Test
    fun `tabFadeThroughTransition returns non-null ContentTransform`() {
        val transform = NavigationAnimations.tabFadeThroughTransition()
        assertNotNull(transform)
    }
}
