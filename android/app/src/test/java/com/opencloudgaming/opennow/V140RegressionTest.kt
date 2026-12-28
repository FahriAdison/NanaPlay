package com.opencloudgaming.opennow

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V140RegressionTest {
    @Test
    fun streamFrameRateExposesZeroFpsStallAndIgnoresResets() {
        assertEquals(0, StreamFrameRate.derivedFps(previousCount = 100L, currentCount = 100L, elapsedSeconds = 1.0))
        assertEquals(0, StreamFrameRate.selectDisplayedFps(derivedDecodedFps = 0, explicitFps = 60.0))
        assertNull(StreamFrameRate.derivedFps(previousCount = 100L, currentCount = 5L, elapsedSeconds = 1.0))
        assertNull(StreamFrameRate.derivedFps(previousCount = null, currentCount = 10L, elapsedSeconds = 1.0))
        assertEquals(58, StreamFrameRate.selectDisplayedFps(derivedDecodedFps = null, explicitFps = 57.6))
    }

    @Test
    fun nativeTouchMoveLimiterTakePendingBeforeEdgeResetsThrottleWindow() {
        val limiter = NativeTouchMoveLimiter()
        val firstMove = listOf(TouchRecord(slot = 0, phase = TouchPhase.MOVE, x = 100, y = 100))
        val secondMove = listOf(TouchRecord(slot = 0, phase = TouchPhase.MOVE, x = 200, y = 200))
        assertEquals(firstMove, limiter.offer(firstMove, nowMs = 100L, minimumIntervalMs = 4L))
        assertNull(limiter.offer(secondMove, nowMs = 101L, minimumIntervalMs = 4L))
        assertTrue(limiter.hasPendingMove)
        assertEquals(secondMove, limiter.takePendingBeforeEdge())
        assertFalse(limiter.hasPendingMove)
        // Reused slot immediately sends its first MOVE without waiting 4 ms.
        assertEquals(firstMove, limiter.offer(firstMove, nowMs = 102L, minimumIntervalMs = 4L))
    }

    @Test
    fun shortcutSampleSizeDownsamplesPanoramicAndRejectsHugePixelCounts() {
        val panoramic = shortcutSampleSizeForBounds(outWidth = 100_000, outHeight = 100, targetSizePx = 512)
        assertNotNull(panoramic)
        assertTrue(panoramic!! >= 64)
        assertNull(shortcutSampleSizeForBounds(outWidth = 10_000, outHeight = 10_000, targetSizePx = 512))
        assertNull(shortcutSampleSizeForBounds(outWidth = 0, outHeight = 512, targetSizePx = 512))
    }

    @Test
    fun shortcutNonceValidationRejectsMissingOrMismatchedValues() {
        assertFalse(isValidShortcutNonce("abc123", null))
        assertFalse(isValidShortcutNonce("abc123", ""))
        assertFalse(isValidShortcutNonce("abc123", "abc124"))
        assertTrue(isValidShortcutNonce("abc123", "abc123"))
    }

    @Test
    fun streamSettingsJsonBackwardCompatAndTransientHdrDisplay() {
        val legacy = OpenNowJson.decodeFromString<StreamSettings>("""{"resolution":"1920x1080","fps":60}""")
        assertEquals(StreamVideoOutput.Default, legacy.videoOutput)
        assertNull(legacy.hdrDisplay)

        val encoded = OpenNowJson.encodeToString(
            StreamSettings(
                hdrEnabled = true,
                hdrDisplay = HdrDisplayProfile(1000f, 0.05f, 400f),
                videoOutput = StreamVideoOutput.MediaCodecSurface,
            ),
        )
        assertFalse(encoded.contains("hdrDisplay"))
        assertTrue(encoded.contains("MediaCodecSurface"))
    }

    @Test
    fun inputEncoderTouchBatchHeaderIsUnchanged() {
        val encoder = InputEncoder()
        val packet = encoder.encodeTouchBatch(
            listOf(TouchRecord(slot = 1, phase = TouchPhase.DOWN, x = 500, y = 600, radiusX = 4, radiusY = 5)),
            nowUs = 123_456L,
        )
        assertNotNull(packet)
        assertEquals(0x23.toByte(), packet!![0])
        assertEquals(0x22.toByte(), packet[9])
    }
}
