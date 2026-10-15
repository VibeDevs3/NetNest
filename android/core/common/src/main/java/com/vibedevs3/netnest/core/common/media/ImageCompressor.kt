package com.vibedevs3.netnest.core.common.media

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImageCompressor(
    private val engine: BitmapCompressorEngine,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    @Inject
    constructor() : this(AndroidBitmapCompressorEngine(), Dispatchers.IO)

    suspend fun compress(
        inputStreamProvider: () -> InputStream?
    ): Result<ByteArray> = withContext(ioDispatcher) {
        try {
            // 1. Pass 1: Decode image dimensions for memory-safe subsampling
            val bounds = inputStreamProvider()?.use { stream ->
                engine.decodeBounds(stream)
            } ?: return@withContext Result.failure(
                IllegalArgumentException("Unable to open image stream or decode image bounds.")
            )

            val (width, height) = bounds
            if (width <= 0 || height <= 0) {
                return@withContext Result.failure(
                    IllegalArgumentException("Invalid image dimensions (${width}x${height}).")
                )
            }

            // 2. Compute sample size and decode subsampled bitmap (OOM prevention)
            val sampleSize = ImageCompressorPolicy.calculateSampleSize(
                srcWidth = width,
                srcHeight = height,
                targetSize = ImageCompressorPolicy.MAX_AVATAR_DIMENSION
            )

            val sampledBitmap = inputStreamProvider()?.use { stream ->
                engine.decodeSampled(stream, sampleSize)
            } ?: return@withContext Result.failure(
                IllegalStateException("Failed to decode subsampled image bitmap.")
            )

            val (sampledWidth, sampledHeight) = engine.getDimensions(sampledBitmap)
            if (sampledWidth <= 0 || sampledHeight <= 0) {
                engine.recycle(sampledBitmap)
                return@withContext Result.failure(
                    IllegalStateException("Decoded bitmap has invalid dimensions (${sampledWidth}x${sampledHeight}).")
                )
            }

            // 3. Center crop to 1:1 square aspect ratio based on actual decoded dimensions & scale to max 256x256
            val cropRegion = ImageCompressorPolicy.calculateCenterCrop(sampledWidth, sampledHeight)
            val croppedAndScaledBitmap = engine.centerCropAndScale(
                bitmap = sampledBitmap,
                crop = cropRegion,
                targetDimension = ImageCompressorPolicy.MAX_AVATAR_DIMENSION
            )

            // 4. Progressive lossy WebP compression loop (targeting 50-100 KB, ceiling 150 KB)
            var compressedBytes = ByteArray(0)
            for (quality in ImageCompressorPolicy.QUALITY_STEPS) {
                compressedBytes = engine.compressToWebp(croppedAndScaledBitmap, quality)
                if (compressedBytes.size <= ImageCompressorPolicy.TARGET_MAX_BYTES) {
                    break
                }
            }

            // 5. Clean up bitmap memory
            engine.recycle(croppedAndScaledBitmap)

            // 6. Hard limit enforcement
            if (compressedBytes.size > ImageCompressorPolicy.HARD_CEILING_BYTES) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "Compressed image size (${compressedBytes.size} bytes) exceeds 150 KB limit."
                    )
                )
            }

            Result.success(compressedBytes)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }
}
