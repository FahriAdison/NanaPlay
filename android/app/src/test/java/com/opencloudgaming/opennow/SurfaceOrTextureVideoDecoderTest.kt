package com.opencloudgaming.opennow

import org.junit.Assert.assertEquals
import org.junit.Test
import org.webrtc.EncodedImage
import org.webrtc.VideoCodecStatus
import org.webrtc.VideoDecoder

class SurfaceOrTextureVideoDecoderTest {
    private class FakeDecoder(
        private val name: String,
        private val initStatus: VideoCodecStatus = VideoCodecStatus.OK,
        private val releaseStatus: VideoCodecStatus = VideoCodecStatus.OK,
        private val onDecode: () -> VideoCodecStatus = { VideoCodecStatus.OK },
    ) : VideoDecoder {
        var initCalls = 0
        var decodeCalls = 0
        var releaseCalls = 0
        override fun initDecode(settings: VideoDecoder.Settings?, decodeCallback: VideoDecoder.Callback?): VideoCodecStatus {
            initCalls++
            return initStatus
        }
        override fun release(): VideoCodecStatus {
            releaseCalls++
            return releaseStatus
        }
        override fun decode(frame: EncodedImage?, info: VideoDecoder.DecodeInfo?): VideoCodecStatus {
            decodeCalls++
            return onDecode()
        }
        override fun getImplementationName(): String = name
    }

    private fun testSettings() = VideoDecoder.Settings(1, 1280, 720)
    private fun testCallback() = VideoDecoder.Callback { _, _, _ -> }

    @Test
    fun surfaceInitFailureSwitchesOneWayToTextureAfterReleasingSurface() {
        val events = mutableListOf<String>()
        val surface = FakeDecoder("surface", initStatus = VideoCodecStatus.ERROR)
        val texture = FakeDecoder("texture")
        val switcher = SurfaceOrTextureVideoDecoder(
            surfaceDecoder = surface,
            textureDecoder = texture,
            useSurface = { true },
            surfaceFailure = { null },
            requestTexture = { reason -> events += reason },
        )

        assertEquals(VideoCodecStatus.OK, switcher.initDecode(testSettings(), testCallback()))
        assertEquals(1, surface.releaseCalls)
        assertEquals(1, texture.initCalls)
        assertEquals(1, events.size)
        assertEquals("texture", switcher.implementationName)
    }

    @Test
    fun decodeFailureSwitchesToTextureAndRetriesFrameOnce() {
        var failure: String? = null
        val surface = FakeDecoder("surface", onDecode = {
            failure = "surface queue stalled"
            VideoCodecStatus.ERROR
        })
        val texture = FakeDecoder("texture")
        val reasons = mutableListOf<String>()
        val switcher = SurfaceOrTextureVideoDecoder(
            surfaceDecoder = surface,
            textureDecoder = texture,
            useSurface = { true },
            surfaceFailure = { failure },
            requestTexture = { reasons += it },
        )

        assertEquals(VideoCodecStatus.OK, switcher.initDecode(testSettings(), testCallback()))
        assertEquals(VideoCodecStatus.OK, switcher.decode(null, null))
        assertEquals(1, surface.releaseCalls)
        assertEquals(1, texture.initCalls)
        assertEquals(1, texture.decodeCalls)
        assertEquals(listOf("surface queue stalled"), reasons)
    }

    @Test
    fun doesNotOpenTextureIfSurfaceReleaseFails() {
        val surface = FakeDecoder("surface", initStatus = VideoCodecStatus.ERROR, releaseStatus = VideoCodecStatus.TIMEOUT)
        val texture = FakeDecoder("texture")
        val switcher = SurfaceOrTextureVideoDecoder(
            surfaceDecoder = surface,
            textureDecoder = texture,
            useSurface = { true },
            surfaceFailure = { null },
            requestTexture = {},
        )

        assertEquals(VideoCodecStatus.TIMEOUT, switcher.initDecode(testSettings(), testCallback()))
        assertEquals(0, texture.initCalls)
    }

    @Test
    fun staysOnTextureEvenIfUseSurfaceFlipsTrueAgain() {
        var preferSurface = false
        val surface = FakeDecoder("surface")
        val texture = FakeDecoder("texture")
        val switcher = SurfaceOrTextureVideoDecoder(
            surfaceDecoder = surface,
            textureDecoder = texture,
            useSurface = { preferSurface },
            surfaceFailure = { null },
            requestTexture = {},
        )

        assertEquals(VideoCodecStatus.OK, switcher.initDecode(testSettings(), testCallback()))
        preferSurface = true
        assertEquals(VideoCodecStatus.OK, switcher.decode(null, null))
        assertEquals(0, surface.initCalls)
        assertEquals(1, texture.decodeCalls)
    }
}
