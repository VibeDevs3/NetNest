package com.vibedevs3.netnest.feature.dashboard.model

import com.vibedevs3.netnest.feature.dashboard.R
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FamilySegmentTest {

    @Test
    fun `family tab exposes children and devices segments in order`() {
        assertEquals(
            listOf(FamilySegment.CHILDREN, FamilySegment.DEVICES),
            FamilySegment.entries.toList()
        )
    }

    @Test
    fun `family segments reuse the established children and devices labels`() {
        assertEquals(R.string.dashboard_tab_children, FamilySegment.CHILDREN.labelResId)
        assertEquals(R.string.dashboard_tab_devices, FamilySegment.DEVICES.labelResId)
    }
}
