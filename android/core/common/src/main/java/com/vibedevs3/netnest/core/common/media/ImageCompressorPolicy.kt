package com.vibedevs3.netnest.core.common.media

data class CropRegion(
    val x: Int,
    val y: Int,
    val size: Int
)

object ImageCompressorPolicy {
    const val MAX_AVATAR_DIMENSION = 256
    const val TARGET_MAX_BYTES = 102400 // 100 KB
    const val HARD_CEILING_BYTES = 153600 // 150 KB

    val QUALITY_STEPS = listOf(85, 75, 65, 50, 35)

    fun calculateCenterCrop(width: Int, height: Int): CropRegion {
        require(width > 0 && height > 0) { "Image dimensions must be positive (got ${width}x${height})." }
        val size = minOf(width, height)
        val x = (width - size) / 2
        val y = (height - size) / 2
        return CropRegion(x = x, y = y, size = size)
    }

    fun calculateSampleSize(srcWidth: Int, srcHeight: Int, targetSize: Int = MAX_AVATAR_DIMENSION): Int {
        var sampleSize = 1
        val minDimension = minOf(srcWidth, srcHeight)
        while (minDimension / (sampleSize * 2) >= targetSize) {
            sampleSize *= 2
        }
        return sampleSize
    }
}
