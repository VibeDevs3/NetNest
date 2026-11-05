package com.vibedevs3.netnest.core.ui.components

import androidx.compose.ui.unit.dp
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NetNestTopAppBarTokensTest {

    @Test
    fun `verify top app bar dimensions match standardized compact specification`() {
        assertEquals(45.dp, CompactTopAppBarHeight)
        assertEquals(40.dp, TopBarActionButtonSize)
        assertEquals(24.dp, TopBarActionIconSize)
    }
}
