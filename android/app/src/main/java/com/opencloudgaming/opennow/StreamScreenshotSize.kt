package com.opencloudgaming.opennow

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Pure sizing policy for PixelCopy stream screenshots and OCR frame captures.
 * Low-RAM / 4 GB devices cap captures at 16 MiB (4 MP ARGB_8888) to avoid LMK/OOM.
 */
internal object StreamScreenshotSize {
    const val LOW_RAM_MAX_PIXELS = 4_194_304L // 16 MiB @ ARGB_8888
    const val STANDARD_MAX_PIXELS = 8_388_608L // 32 MiB @ ARGB_8888
    private const val FOUR_POINT_FIVE_GB_BYTES = 4_831_838_208L

    fun maxPixelsForTotalMemory(isLowRamDevice: Boolean, totalMemoryBytes: Long?): Long =
        if (isLowRamDevice || (totalMemoryBytes != null && totalMemoryBytes <= FOUR_POINT_FIVE_GB_BYTES)) {
            LOW_RAM_MAX_PIXELS
        } else {
            STANDARD_MAX_PIXELS
        }

    fun cappedDimensions(
        width: Int,
        height: Int,
        maxPixels: Long = LOW_RAM_MAX_PIXELS,
    ): Pair<Int, Int>? {
        if (width <= 0 || height <= 0 || maxPixels <= 0L) return null
        val pixels = width.toLong() * height.toLong()
        if (pixels <= maxPixels) return width to height
        val scale = sqrt(maxPixels.toDouble() / pixels.toDouble())
        val cappedWidth = max(1, floor(width * scale).toInt())
        val cappedHeight = max(1, floor(height * scale).toInt())
        return cappedWidth to cappedHeight
    }
}
