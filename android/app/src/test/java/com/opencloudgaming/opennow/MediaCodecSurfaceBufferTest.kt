package com.opencloudgaming.opennow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaCodecSurfaceBufferTest {
    @Test
    fun toI420AlwaysReturnsNull() {
        val buffer = MediaCodecSurfaceBuffer(1280, 720) { true }
        assertNull(buffer.toI420())
    }

    @Test
    fun releaseFinishesOnceWhenRefcountHitsZero() {
        val results = mutableListOf<Boolean>()
        val buffer = MediaCodecSurfaceBuffer(1280, 720) { render ->
            results += render
            true
        }
        buffer.retain()
        buffer.release()
        assertTrue(results.isEmpty())
        buffer.release()
        assertEquals(listOf(false), results)
        buffer.release()
        assertEquals(listOf(false), results)
    }

    @Test
    fun presentRendersOnceAndPreventsReleaseCallback() {
        val results = mutableListOf<Boolean>()
        val buffer = MediaCodecSurfaceBuffer(1280, 720) { render ->
            results += render
            true
        }
        assertTrue(buffer.present())
        assertFalse(buffer.present())
        buffer.release()
        assertEquals(listOf(true), results)
    }

    @Test
    fun fullFrameCropRetainsAndReturnsSelf() {
        val results = mutableListOf<Boolean>()
        val buffer = MediaCodecSurfaceBuffer(1280, 720) { render ->
            results += render
            true
        }
        val cropped = buffer.cropAndScale(0, 0, 1280, 720, 1280, 720)
        assertSame(buffer, cropped)
        cropped.release()
        assertTrue(results.isEmpty())
        buffer.release()
        assertEquals(listOf(false), results)
    }

    @Test(expected = IllegalArgumentException::class)
    fun partialCropIsRejected() {
        val buffer = MediaCodecSurfaceBuffer(1280, 720) { true }
        buffer.cropAndScale(10, 0, 1260, 720, 1260, 720)
    }
}
