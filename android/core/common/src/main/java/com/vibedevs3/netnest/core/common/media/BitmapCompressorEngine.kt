package com.vibedevs3.netnest.core.common.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * Abstraction over Android's Bitmap operations.
 * Allows pure unit testing on JVM without brittle static bytecode mocking,
 * while executing real hardware-accelerated BitmapFactory/Bitmap APIs in production.
 */
interface BitmapCompressorEngine {
    fun decodeBounds(inputStream: InputStream): Pair<Int, Int>?
    fun decodeSampled(inputStream: InputStream, sampleSize: Int): Any?
    fun getDimensions(bitmap: Any): Pair<Int, Int>
    fun centerCropAndScale(bitmap: Any, crop: CropRegion, targetDimension: Int): Any
    fun compressToWebp(bitmap: Any, quality: Int): ByteArray
    fun recycle(bitmap: Any)
}

class AndroidBitmapCompressorEngine : BitmapCompressorEngine {

    override fun decodeBounds(inputStream: InputStream): Pair<Int, Int>? {
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeStream(inputStream, null, options)
        return if (options.outWidth > 0 && options.outHeight > 0) {
            options.outWidth to options.outHeight
        } else {
            null
        }
    }

    override fun decodeSampled(inputStream: InputStream, sampleSize: Int): Any? {
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeStream(inputStream, null, options)
    }

    override fun getDimensions(bitmap: Any): Pair<Int, Int> {
        val sourceBitmap = bitmap as Bitmap
        return sourceBitmap.width to sourceBitmap.height
    }

    override fun centerCropAndScale(bitmap: Any, crop: CropRegion, targetDimension: Int): Any {
        val sourceBitmap = bitmap as Bitmap
        val srcW = sourceBitmap.width
        val srcH = sourceBitmap.height

        // Defensively sanitize crop bounds against actual source bitmap dimensions
        val safeCrop = if (
            crop.size <= 0 ||
            crop.x < 0 ||
            crop.y < 0 ||
            crop.x + crop.size > srcW ||
            crop.y + crop.size > srcH
        ) {
            ImageCompressorPolicy.calculateCenterCrop(srcW, srcH)
        } else {
            crop
        }

        // Avoid re-allocation if source bitmap is already an exact square matching the crop
        val cropped = if (safeCrop.x == 0 && safeCrop.y == 0 && safeCrop.size == srcW && safeCrop.size == srcH) {
            sourceBitmap
        } else {
            Bitmap.createBitmap(sourceBitmap, safeCrop.x, safeCrop.y, safeCrop.size, safeCrop.size)
        }

        if (cropped != sourceBitmap) {
            sourceBitmap.recycle()
        }

        return if (cropped.width > targetDimension || cropped.height > targetDimension) {
            val scaled = Bitmap.createScaledBitmap(cropped, targetDimension, targetDimension, true)
            if (scaled != cropped) {
                cropped.recycle()
            }
            scaled
        } else {
            cropped
        }
    }

    override fun compressToWebp(bitmap: Any, quality: Int): ByteArray {
        val src = bitmap as Bitmap
        val outputStream = ByteArrayOutputStream()
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        src.compress(format, quality, outputStream)
        return outputStream.toByteArray()
    }

    override fun recycle(bitmap: Any) {
        if (bitmap is Bitmap && !bitmap.isRecycled) {
            bitmap.recycle()
        }
    }
}
