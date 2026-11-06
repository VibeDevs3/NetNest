package com.vibedevs3.netnest.core.ui.components

import androidx.compose.ui.unit.dp
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NetNestModalBottomSheetTokensTest {

    @Test
    fun `verify bottom sheet tokens match universal design specifications`() {
        assertEquals(8.dp, NetNestBottomSheetDefaultPadding)
        assertEquals(40.dp, NetNestBottomSheetCornerRadius)
        assertEquals(40.dp, NetNestBottomSheetDragHandleWidth)
        assertEquals(4.dp, NetNestBottomSheetDragHandleHeight)
        assertEquals(12.dp, NetNestBottomSheetDragHandleVerticalPadding)
        assertEquals(2.dp, NetNestBottomSheetDragHandleCornerRadius)
    }
}
