package com.opencloudgaming.opennow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamSurfaceDecoderPolicyTest {
    @Test
    fun defaultOutputStaysOnTextureDuringRollout() {
        val settings = StreamSettings(
            codec = VideoCodec.H264,
            colorQuality = ColorQuality.EightBit420,
            hdrEnabled = false,
            streamSharpeningEnabled = false,
            videoOutput = StreamVideoOutput.Default,
        )
        assertFalse(shouldPreferDirectSdrSurface(settings, sdkInt = 34, needsTextureOutput = false))
    }

    @Test
    fun explicitMediaCodecSurfaceEnablesDirectSdrOnApi26Plus() {
        val settings = StreamSettings(
            codec = VideoCodec.H264,
            colorQuality = ColorQuality.EightBit420,
            hdrEnabled = false,
            streamSharpeningEnabled = false,
            videoOutput = StreamVideoOutput.MediaCodecSurface,
        )
        assertFalse(shouldPreferDirectSdrSurface(settings, sdkInt = 25, needsTextureOutput = false))
        assertTrue(shouldPreferDirectSdrSurface(settings, sdkInt = 26, needsTextureOutput = false))
    }

    @Test
    fun sharpeningTenBitHdrAndQuirkDeviceForceTextureOutput() {
        val base = StreamSettings(
            codec = VideoCodec.H265,
            colorQuality = ColorQuality.EightBit420,
            hdrEnabled = false,
            streamSharpeningEnabled = false,
            videoOutput = StreamVideoOutput.MediaCodecSurface,
        )
        assertFalse(
            shouldPreferDirectSdrSurface(
                base.copy(streamSharpeningEnabled = true, streamSharpeningAmount = 0.25f),
                sdkInt = 34,
                needsTextureOutput = false,
            ),
        )
        assertFalse(
            shouldPreferDirectSdrSurface(
                base.copy(colorQuality = ColorQuality.TenBit420),
                sdkInt = 34,
                needsTextureOutput = false,
            ),
        )
        assertFalse(
            shouldPreferDirectSdrSurface(
                base.copy(hdrEnabled = true),
                sdkInt = 34,
                needsTextureOutput = false,
            ),
        )
        assertFalse(shouldPreferDirectSdrSurface(base, sdkInt = 34, needsTextureOutput = true))
    }

    @Test
    fun vivoY56Android15Excludes1080pAndHevc720pOnly() {
        val h264_1080 = StreamSettings(resolution = "1920x1080", codec = VideoCodec.H264)
        val hevc_720 = StreamSettings(resolution = "1280x720", codec = VideoCodec.H265)
        val h264_720 = StreamSettings(resolution = "1280x720", codec = VideoCodec.H264)
        assertTrue(needsVivoY56TextureOutput(h264_1080, manufacturer = "vivo", model = "V2311", device = "V2225", sdk = 35))
        assertTrue(needsVivoY56TextureOutput(hevc_720, manufacturer = "vivo", model = "V2311", device = "V2225", sdk = 35))
        assertFalse(needsVivoY56TextureOutput(h264_720, manufacturer = "vivo", model = "V2311", device = "V2225", sdk = 35))
        assertFalse(needsVivoY56TextureOutput(h264_1080, manufacturer = "vivo", model = "V2311", device = "V2225", sdk = 34))
    }

    @Test
    fun supportedSurfaceDecoderPrefersSiblingThenBaseThenNull() {
        assertEquals("c2.mtk.avc.decoder.lowlatency", supportedSurfaceDecoder("c2.mtk.avc.decoder", "c2.mtk.avc.decoder.lowlatency") { true })
        assertEquals("c2.mtk.avc.decoder", supportedSurfaceDecoder("c2.mtk.avc.decoder", "c2.mtk.avc.decoder.lowlatency") { it == "c2.mtk.avc.decoder" })
        assertNull(supportedSurfaceDecoder("c2.mtk.avc.decoder", "c2.mtk.avc.decoder.lowlatency") { false })
    }
}
