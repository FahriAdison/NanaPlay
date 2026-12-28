package com.opencloudgaming.opennow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamHdrTest {
    @Test
    fun validatesDisplayLuminanceAndRejectsUnknownOrInvalidValues() {
        assertNotNull(validateHdrDisplayProfile(max = 1000f, min = 0.05f, average = 400f))
        assertNull(validateHdrDisplayProfile(max = -1f, min = 0f, average = 400f))
        assertNull(validateHdrDisplayProfile(max = Float.NaN, min = 0f, average = 400f))
        assertNull(validateHdrDisplayProfile(max = 100f, min = 100f, average = 50f))
        assertNull(validateHdrDisplayProfile(max = 500f, min = 0f, average = 600f))
        assertNull(validateHdrDisplayProfile(max = 500f, min = -0.1f, average = 250f))
    }

    @Test
    fun hdrProfileRequiresApi26Hevc30To60FpsAnd4kCap() {
        val valid = StreamSettings(resolution = "3840x2160", fps = 60, codec = VideoCodec.H265, hdrEnabled = true)
        assertTrue(hdrAvailableForAndroidProfile(valid, sdkInt = 26))
        assertFalse(hdrAvailableForAndroidProfile(valid, sdkInt = 25))
        assertFalse(hdrAvailableForAndroidProfile(valid.copy(codec = VideoCodec.H264), sdkInt = 34))
        assertFalse(hdrAvailableForAndroidProfile(valid.copy(codec = VideoCodec.AV1), sdkInt = 34))
        assertFalse(hdrAvailableForAndroidProfile(valid.copy(fps = 120), sdkInt = 34))
        assertFalse(hdrAvailableForAndroidProfile(valid.copy(resolution = "5120x2880"), sdkInt = 34))
    }

    @Test
    fun outputColorValuesAcceptUnsetOrBt2020PqAndRejectSdr() {
        assertTrue(hdrOutputColorValuesSupported(null, null, bt2020Value = 6, st2084Value = 6))
        assertTrue(hdrOutputColorValuesSupported(6, 6, bt2020Value = 6, st2084Value = 6))
        assertFalse(hdrOutputColorValuesSupported(1, 6, bt2020Value = 6, st2084Value = 6))
        assertFalse(hdrOutputColorValuesSupported(6, 3, bt2020Value = 6, st2084Value = 6))
    }

    @Test
    fun forNegotiatedHdrDowngradesWhenServerReturnsSdrOrNonHevc() {
        val requested = StreamSettings(
            codec = VideoCodec.H265,
            colorQuality = ColorQuality.TenBit420,
            hdrEnabled = true,
            hdrDisplay = HdrDisplayProfile(1000f, 0.01f, 500f),
        )
        val downgradedSession = SessionInfo(
            sessionId = "s1",
            status = 2,
            serverIp = "1.2.3.4",
            signalingServer = "1.2.3.4",
            signalingUrl = "wss://1.2.3.4/nvst",
            finalizedStreamingFeatures = StreamingFeatures(bitDepth = 0, trueHdr = false),
        )
        val result = requested.forNegotiatedHdr(downgradedSession)
        assertFalse(result.hdrEnabled)
        assertNull(result.hdrDisplay)
        assertEquals(ColorQuality.EightBit420, result.colorQuality)
    }
}
