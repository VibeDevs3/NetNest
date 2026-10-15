package com.vibedevs3.netnest.core.common.media

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.InputStream

class ImageCompressorTest {

    private val testDispatcher = StandardTestDispatcher()

    @Test
    fun `calculateCenterCrop calculates centered square for landscape image`() {
        val crop = ImageCompressorPolicy.calculateCenterCrop(1920, 1080)
        assertEquals(1080, crop.size)
        assertEquals(420, crop.x)
        assertEquals(0, crop.y)
    }

    @Test
    fun `calculateCenterCrop calculates centered square for portrait image`() {
        val crop = ImageCompressorPolicy.calculateCenterCrop(1080, 1920)
        assertEquals(1080, crop.size)
        assertEquals(0, crop.x)
        assertEquals(420, crop.y)
    }

    @Test
    fun `calculateCenterCrop keeps original coordinates for square image`() {
        val crop = ImageCompressorPolicy.calculateCenterCrop(500, 500)
        assertEquals(500, crop.size)
        assertEquals(0, crop.x)
        assertEquals(0, crop.y)
    }

    @Test
    fun `calculateCenterCrop throws IllegalArgumentException for non-positive dimensions`() {
        assertThrows(IllegalArgumentException::class.java) {
            ImageCompressorPolicy.calculateCenterCrop(0, 100)
        }
        assertThrows(IllegalArgumentException::class.java) {
            ImageCompressorPolicy.calculateCenterCrop(100, -5)
        }
    }

    @Test
    fun `calculateSampleSize returns 1 when smallest dimension is less than or equal to target`() {
        assertEquals(1, ImageCompressorPolicy.calculateSampleSize(200, 300, targetSize = 256))
        assertEquals(1, ImageCompressorPolicy.calculateSampleSize(256, 256, targetSize = 256))
    }

    @Test
    fun `calculateSampleSize returns power of two downsampling for large dimensions`() {
        // min dimension 768: 768 / (1 * 2) = 384 >= 256 -> sampleSize becomes 2
        // 768 / (2 * 2) = 192 < 256 -> loop stops, returns 2
        assertEquals(2, ImageCompressorPolicy.calculateSampleSize(1024, 768, targetSize = 256))

        // min dimension 3000: 3000 / (1 * 2) = 1500 (2) -> / 4 = 750 (4) -> / 8 = 375 (8) -> / 16 = 187 < 256 -> returns 8
        assertEquals(8, ImageCompressorPolicy.calculateSampleSize(4000, 3000, targetSize = 256))
    }

    @Test
    fun `compress returns failure when stream provider returns null`() = runTest(testDispatcher) {
        val fakeEngine = FakeBitmapCompressorEngine()
        val compressor = ImageCompressor(fakeEngine, testDispatcher)

        val result = compressor.compress(inputStreamProvider = { null })

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `compress returns failure when image bounds cannot be decoded`() = runTest(testDispatcher) {
        val fakeEngine = FakeBitmapCompressorEngine(bounds = null)
        val compressor = ImageCompressor(fakeEngine, testDispatcher)

        val result = compressor.compress(inputStreamProvider = { ByteArrayInputStream(byteArrayOf(1, 2, 3)) })

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `compress successfully crops, scales, and compresses landscape image with subsampling`() = runTest(testDispatcher) {
        val expectedBytes = ByteArray(50 * 1024) { 1 } // 50 KB
        val fakeEngine = FakeBitmapCompressorEngine(
            bounds = 1200 to 800,
            simulatedCompressedBytes = { _ -> expectedBytes }
        )
        val compressor = ImageCompressor(fakeEngine, testDispatcher)

        val result = compressor.compress(inputStreamProvider = { ByteArrayInputStream(byteArrayOf(1, 2, 3)) })

        assertTrue(result.isSuccess)
        assertArrayEquals(expectedBytes, result.getOrThrow())
        // Sample size is 2, decoded bitmap is 600x400
        assertEquals(400, fakeEngine.lastCrop?.size)
        assertEquals(100, fakeEngine.lastCrop?.x)
        assertEquals(0, fakeEngine.lastCrop?.y)
        assertEquals(256, fakeEngine.lastTargetDimension)
    }

    @Test
    fun `compress successfully crops, scales, and compresses portrait image with subsampling`() = runTest(testDispatcher) {
        val expectedBytes = ByteArray(45 * 1024) { 1 }
        val fakeEngine = FakeBitmapCompressorEngine(
            bounds = 800 to 1200,
            simulatedCompressedBytes = { _ -> expectedBytes }
        )
        val compressor = ImageCompressor(fakeEngine, testDispatcher)

        val result = compressor.compress(inputStreamProvider = { ByteArrayInputStream(byteArrayOf(1, 2, 3)) })

        assertTrue(result.isSuccess)
        assertArrayEquals(expectedBytes, result.getOrThrow())
        // Sample size is 2, decoded bitmap is 400x600
        assertEquals(400, fakeEngine.lastCrop?.size)
        assertEquals(0, fakeEngine.lastCrop?.x)
        assertEquals(100, fakeEngine.lastCrop?.y)
        assertEquals(256, fakeEngine.lastTargetDimension)
    }

    @Test
    fun `compress successfully handles large high-res camera photo (regression for out-of-bounds crop)`() = runTest(testDispatcher) {
        val expectedBytes = ByteArray(60 * 1024) { 1 }
        // 4032x3024 camera photo: sampleSize = 8, decoded bitmap is 504x378
        val fakeEngine = FakeBitmapCompressorEngine(
            bounds = 4032 to 3024,
            simulatedCompressedBytes = { _ -> expectedBytes }
        )
        val compressor = ImageCompressor(fakeEngine, testDispatcher)

        val result = compressor.compress(inputStreamProvider = { ByteArrayInputStream(byteArrayOf(1, 2, 3)) })

        assertTrue(result.isSuccess)
        val crop = fakeEngine.lastCrop!!
        // With previous bug, crop.size was 3024 which exceeded 504 (bitmap.width())
        // With fix, crop is based on decoded 504x378
        assertEquals(378, crop.size)
        assertEquals(63, crop.x)
        assertEquals(0, crop.y)
        assertTrue(crop.x + crop.size <= 504, "x + width must be <= bitmap.width()")
        assertTrue(crop.y + crop.size <= 378, "y + height must be <= bitmap.height()")
    }

    @Test
    fun `compress successfully crops square image without shifts`() = runTest(testDispatcher) {
        val fakeEngine = FakeBitmapCompressorEngine(bounds = 1000 to 1000)
        val compressor = ImageCompressor(fakeEngine, testDispatcher)

        val result = compressor.compress(inputStreamProvider = { ByteArrayInputStream(byteArrayOf(1, 2, 3)) })

        assertTrue(result.isSuccess)
        // Sample size is 2, decoded bitmap is 500x500
        assertEquals(500, fakeEngine.lastCrop?.size)
        assertEquals(0, fakeEngine.lastCrop?.x)
        assertEquals(0, fakeEngine.lastCrop?.y)
    }

    @Test
    fun `compress handles very small image below target dimension`() = runTest(testDispatcher) {
        val fakeEngine = FakeBitmapCompressorEngine(bounds = 120 to 80)
        val compressor = ImageCompressor(fakeEngine, testDispatcher)

        val result = compressor.compress(inputStreamProvider = { ByteArrayInputStream(byteArrayOf(1, 2, 3)) })

        assertTrue(result.isSuccess)
        // Sample size is 1, decoded bitmap is 120x80
        assertEquals(80, fakeEngine.lastCrop?.size)
        assertEquals(20, fakeEngine.lastCrop?.x)
        assertEquals(0, fakeEngine.lastCrop?.y)
    }

    @Test
    fun `compress handles 1x1 minimal image without zero-size crop`() = runTest(testDispatcher) {
        val fakeEngine = FakeBitmapCompressorEngine(bounds = 1 to 1)
        val compressor = ImageCompressor(fakeEngine, testDispatcher)

        val result = compressor.compress(inputStreamProvider = { ByteArrayInputStream(byteArrayOf(1, 2, 3)) })

        assertTrue(result.isSuccess)
        assertEquals(1, fakeEngine.lastCrop?.size)
        assertEquals(0, fakeEngine.lastCrop?.x)
        assertEquals(0, fakeEngine.lastCrop?.y)
    }

    @Test
    fun `compress returns failure when decoded bitmap has invalid dimensions`() = runTest(testDispatcher) {
        val fakeEngine = FakeBitmapCompressorEngine(
            bounds = 500 to 500,
            sampledDimensionsOverride = 0 to 0
        )
        val compressor = ImageCompressor(fakeEngine, testDispatcher)

        val result = compressor.compress(inputStreamProvider = { ByteArrayInputStream(byteArrayOf(1, 2, 3)) })

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun `compress returns failure when output exceeds 150 KB limit after all quality steps`() = runTest(testDispatcher) {
        val oversizedBytes = ByteArray(160 * 1024) { 1 } // 160 KB > 150 KB
        val fakeEngine = FakeBitmapCompressorEngine(
            bounds = 500 to 500,
            simulatedCompressedBytes = { _ -> oversizedBytes }
        )
        val compressor = ImageCompressor(fakeEngine, testDispatcher)

        val result = compressor.compress(inputStreamProvider = { ByteArrayInputStream(byteArrayOf(1, 2, 3)) })

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalStateException)
        assertTrue(result.exceptionOrNull()?.message?.contains("exceeds 150 KB") == true)
    }
}

/**
 * Fake test engine for [BitmapCompressorEngine] ensuring 100% deterministic JVM tests
 * while enforcing real Android Bitmap creation contracts (x + width <= bitmap.width).
 */
class FakeBitmapCompressorEngine(
    private val bounds: Pair<Int, Int>? = 500 to 500,
    private val sampledDimensionsOverride: Pair<Int, Int>? = null,
    private val simulatedCompressedBytes: (quality: Int) -> ByteArray = { ByteArray(40 * 1024) }
) : BitmapCompressorEngine {

    var lastCrop: CropRegion? = null
    var lastTargetDimension: Int? = null
    var recycledCount = 0
    private var currentSampledDimensions: Pair<Int, Int> = 500 to 500

    override fun decodeBounds(inputStream: InputStream): Pair<Int, Int>? = bounds

    override fun decodeSampled(inputStream: InputStream, sampleSize: Int): Any? {
        if (bounds == null) return null
        currentSampledDimensions = sampledDimensionsOverride ?: (
            maxOf(1, bounds.first / sampleSize) to maxOf(1, bounds.second / sampleSize)
        )
        return "fake_bitmap_${currentSampledDimensions.first}x${currentSampledDimensions.second}"
    }

    override fun getDimensions(bitmap: Any): Pair<Int, Int> = currentSampledDimensions

    override fun centerCropAndScale(bitmap: Any, crop: CropRegion, targetDimension: Int): Any {
        val (width, height) = currentSampledDimensions

        // Enforce Android Bitmap.createBitmap contract:
        if (crop.x < 0) throw IllegalArgumentException("x must be >= 0")
        if (crop.y < 0) throw IllegalArgumentException("y must be >= 0")
        if (crop.size <= 0) throw IllegalArgumentException("width must be > 0")
        if (crop.x + crop.size > width) {
            throw IllegalArgumentException("x + width must be <= bitmap.width()")
        }
        if (crop.y + crop.size > height) {
            throw IllegalArgumentException("y + height must be <= bitmap.height()")
        }

        lastCrop = crop
        lastTargetDimension = targetDimension
        return "fake_cropped_bitmap"
    }

    override fun compressToWebp(bitmap: Any, quality: Int): ByteArray = simulatedCompressedBytes(quality)

    override fun recycle(bitmap: Any) {
        recycledCount++
    }
}
