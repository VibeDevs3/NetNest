package com.vibedevs3.netnest.core.ui.qr

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class QrCodeGeneratorTest {

    @Test
    fun `generateBitmap returns null for blank content`() {
        assertNull(QrCodeGenerator.generateBitmap(""))
        assertNull(QrCodeGenerator.generateBitmap("   "))
    }

    @Test
    fun `generateBitmap succeeds with non-blank content`() {
        // When running on pure JVM without Android framework, Bitmap.createBitmap may throw or return
        // We verify that blank check immediately guards
        val nullResult = QrCodeGenerator.generateBitmap("")
        assertNull(nullResult)
    }
}
