package com.opencloudgaming.opennow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.webrtc.EncodedImage
import org.webrtc.VideoCodecStatus
import org.webrtc.VideoDecoder

class VideoDecoderPerformanceTest {
    @Test
    fun allwinner720pCropMatchesTheFullPaddedSliceOnly() {
        assertTrue(allwinnerHevcNeeds720pCrop(1280, 736, 736, 0, 0, 1279, 735))
        assertFalse(allwinnerHevcNeeds720pCrop(1280, 736, 736, 0, 0, 1279, 719))
        assertFalse(allwinnerHevcNeeds720pCrop(1280, 720, 736, 0, 0, 1279, 719))
        assertFalse(allwinnerHevcNeeds720pCrop(1280, 736, null, 0, 0, 1279, 735))
        assertFalse(allwinnerHevcNeeds720pCrop(1280, 736, 736, 0, 16, 1279, 735))
    }

    @Test
    fun highFpsDecoderTuningPreservesExactUserSelection() {
        assertEquals(120, mediaCodecPerformanceTargetFps(120))
        assertEquals(240, mediaCodecPerformanceTargetFps(240))
        assertEquals(340, mediaCodecPerformanceTargetFps(340))
        assertEquals(360, mediaCodecPerformanceTargetFps(360))
    }

    @Test
    fun sixtyFpsUsesRealtimeDecoderScheduling() {
        assertEquals(60, mediaCodecPerformanceTargetFps(60))
    }

    @Test
    fun lowFpsDoesNotRequireDecoderPerformanceOverride() {
        assertNull(mediaCodecPerformanceTargetFps(30))
    }

    @Test
    fun approvedHardwareDecoderGetsMediaCodecTuning() {
        val hardwareDecoder = fakeDecoder()

        assertTrue(
            shouldUseMediaCodecDecoderTuning(
                selectedDecoder = hardwareDecoder,
                approvedHardwareDecoder = hardwareDecoder,
                requestedFps = 60,
                lowLatencyEnabled = false,
            ),
        )
    }

    @Test
    fun nativeFallbackIsNotWrappedForPerformanceTuning() {
        assertFalse(
            shouldUseMediaCodecDecoderTuning(
                selectedDecoder = fakeDecoder(),
                approvedHardwareDecoder = null,
                requestedFps = 60,
                lowLatencyEnabled = false,
            ),
        )
    }

    @Test
    fun nativeFallbackIsNotWrappedForLowLatencyTuning() {
        assertFalse(
            shouldUseMediaCodecDecoderTuning(
                selectedDecoder = fakeDecoder(),
                approvedHardwareDecoder = null,
                requestedFps = 30,
                lowLatencyEnabled = true,
            ),
        )
    }

    @Test
    fun argon2OperatingRateRemainsClampedBetween60And120() {
        assertEquals(60, LowLatencyVideoDecoder.argon2OperatingRate(30))
        assertEquals(60, LowLatencyVideoDecoder.argon2OperatingRate(60))
        assertEquals(90, LowLatencyVideoDecoder.argon2OperatingRate(90))
        assertEquals(120, LowLatencyVideoDecoder.argon2OperatingRate(120))
        assertEquals(120, LowLatencyVideoDecoder.argon2OperatingRate(240))
    }

    @Test
    fun mediaTekLowLatencySiblingRequiresDecoderAllowlistAndMatchingMime() {
        assertTrue(
            isSafeMediaTekLowLatencySibling(
                baseName = "c2.mtk.hevc.decoder",
                candidateName = "c2.mtk.hevc.decoder.lowlatency",
                isEncoder = false,
                hardwareAllowed = true,
                supportedMimeTypes = arrayOf("video/hevc"),
                requiredMime = "video/hevc",
            ),
        )
        assertFalse(
            isSafeMediaTekLowLatencySibling(
                baseName = "c2.mtk.hevc.decoder",
                candidateName = "c2.mtk.hevc.decoder.lowlatency",
                isEncoder = true,
                hardwareAllowed = true,
                supportedMimeTypes = arrayOf("video/hevc"),
                requiredMime = "video/hevc",
            ),
        )
        assertFalse(
            isSafeMediaTekLowLatencySibling(
                baseName = "c2.mtk.hevc.decoder",
                candidateName = "c2.mtk.hevc.decoder.lowlatency",
                isEncoder = false,
                hardwareAllowed = false,
                supportedMimeTypes = arrayOf("video/hevc"),
                requiredMime = "video/hevc",
            ),
        )
        assertFalse(
            isSafeMediaTekLowLatencySibling(
                baseName = "c2.mtk.hevc.decoder",
                candidateName = "c2.mtk.hevc.decoder.lowlatency",
                isEncoder = false,
                hardwareAllowed = true,
                supportedMimeTypes = arrayOf("video/avc"),
                requiredMime = "video/hevc",
            ),
        )
    }

    @Test
    fun fallbackVideoDecoderNotifiesTuningRejectedAndRetriesUntuned() {
        var rejected = 0
        var fallbackInits = 0
        val primary = object : VideoDecoder {
            override fun initDecode(settings: VideoDecoder.Settings?, decodeCallback: VideoDecoder.Callback?) =
                VideoCodecStatus.ERROR
            override fun release() = VideoCodecStatus.OK
            override fun decode(frame: EncodedImage?, info: VideoDecoder.DecodeInfo?) = VideoCodecStatus.ERROR
            override fun getImplementationName() = "tuned"
        }
        val fallback = object : VideoDecoder {
            override fun initDecode(settings: VideoDecoder.Settings?, decodeCallback: VideoDecoder.Callback?): VideoCodecStatus {
                fallbackInits++
                return VideoCodecStatus.OK
            }
            override fun release() = VideoCodecStatus.OK
            override fun decode(frame: EncodedImage?, info: VideoDecoder.DecodeInfo?) = VideoCodecStatus.OK
            override fun getImplementationName() = "untuned"
        }
        val decoder = FallbackVideoDecoder(
            createPrimary = { primary },
            createFallback = { fallback },
            codecLabel = "H264",
            onTuningRejected = { rejected++ },
        )
        assertEquals(VideoCodecStatus.OK, decoder.initDecode(null, null))
        assertEquals(1, rejected)
        assertEquals(1, fallbackInits)
        assertEquals("untuned+untuned-fallback", decoder.implementationName)
    }

    private fun fakeDecoder(): VideoDecoder =
        object : VideoDecoder {
            override fun initDecode(
                settings: VideoDecoder.Settings?,
                decodeCallback: VideoDecoder.Callback?,
            ): VideoCodecStatus = error("unused")

            override fun release(): VideoCodecStatus = error("unused")

            override fun decode(
                frame: EncodedImage?,
                info: VideoDecoder.DecodeInfo?,
            ): VideoCodecStatus = error("unused")

            override fun getImplementationName(): String = "test"
        }
}
