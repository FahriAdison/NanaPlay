package com.opencloudgaming.opennow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamScreenshotSizeTest {
    @Test
    fun selectsLowRamBudgetFor4GbDevices() {
        assertEquals(
            StreamScreenshotSize.LOW_RAM_MAX_PIXELS,
            StreamScreenshotSize.maxPixelsForTotalMemory(isLowRamDevice = true, totalMemoryBytes = 8L * 1024 * 1024 * 1024),
        )
        assertEquals(
            StreamScreenshotSize.LOW_RAM_MAX_PIXELS,
            StreamScreenshotSize.maxPixelsForTotalMemory(isLowRamDevice = false, totalMemoryBytes = 4L * 1024 * 1024 * 1024),
        )
        assertEquals(
            StreamScreenshotSize.STANDARD_MAX_PIXELS,
            StreamScreenshotSize.maxPixelsForTotalMemory(isLowRamDevice = false, totalMemoryBytes = 8L * 1024 * 1024 * 1024),
        )
    }

    @Test
    fun capsLargeDimensionsPreservingAspectRatioAndRejectsDegenerateSizes() {
        assertNull(StreamScreenshotSize.cappedDimensions(0, 1080))
        assertNull(StreamScreenshotSize.cappedDimensions(1920, -1))
        assertEquals(1920 to 1080, StreamScreenshotSize.cappedDimensions(1920, 1080, StreamScreenshotSize.LOW_RAM_MAX_PIXELS))

        val capped = StreamScreenshotSize.cappedDimensions(3840, 2160, StreamScreenshotSize.LOW_RAM_MAX_PIXELS)!!
        assertTrue(capped.first.toLong() * capped.second.toLong() <= StreamScreenshotSize.LOW_RAM_MAX_PIXELS)
        assertEquals(16.0 / 9.0, capped.first.toDouble() / capped.second.toDouble(), 0.02)
    }
}
