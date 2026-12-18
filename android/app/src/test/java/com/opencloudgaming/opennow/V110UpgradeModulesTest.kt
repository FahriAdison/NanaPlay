package com.opencloudgaming.opennow

import android.view.Surface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class V110UpgradeModulesTest {
    @Test
    fun mouseMoveBurstLimiter_sendsLeadingImmediateAndCoalescesBurst() {
        val limiter = MouseMoveBurstLimiter(minimumIntervalMs = 4L)
        val first = limiter.offer(dx = 3, dy = -2, partiallyReliable = true, nowMs = 100L)
        assertEquals(MouseMoveBatch(3, -2, true), first)

        assertNull(limiter.offer(dx = 4, dy = 1, partiallyReliable = true, nowMs = 101L))
        assertNull(limiter.offer(dx = -1, dy = 5, partiallyReliable = false, nowMs = 102L))
        assertEquals(2L, limiter.delayUntilFlushMs(102L))

        val flushed = limiter.flush(104L)
        assertEquals(MouseMoveBatch(3, 6, false), flushed)
        assertFalse(limiter.hasPendingMovement)
    }

    @Test
    fun queueTrendEstimator_estimatesWaitRangeAndHolding() {
        val estimator = QueueTrendEstimator("session-1")
        assertNull(estimator.observe(100, 0L))
        assertNull(estimator.observe(90, 20_000L))
        val estimate = estimator.observe(80, 50_000L)
        assertNotNull(estimate)
        assertTrue(estimate?.status is QueueWaitStatus.Estimate)
        val status = estimate!!.status as QueueWaitStatus.Estimate
        assertTrue(status.lowMinutes >= 1)
        assertTrue(status.highMinutes >= status.lowMinutes)

        estimator.observe(80, 80_000L)
        estimator.observe(80, 110_000L)
        val holding = estimator.observe(80, 145_000L)
        assertEquals(QueueWaitStatus.Holding, holding?.status)
    }

    @Test
    fun settingsBackup_roundTripsNanaPlayAndOpenNowFormats() {
        val original = AppSettings(
            androidTouch = AndroidTouchSettings(
                gyroscopeEnabled = true,
                gyroscopeSensitivity = 1.75f,
            ),
        )
        val encoded = encodeSettingsBackup(original)
        val restored = decodeSettingsBackup(ByteArrayInputStream(encoded), androidTvProfile = false)
        assertTrue(restored.androidTouch.gyroscopeEnabled)
        assertEquals(1.75f, restored.androidTouch.gyroscopeSensitivity, 0.001f)

        val legacyJson = encoded.toString(Charsets.UTF_8).replace("nanaplay-settings", "opennow-settings")
        val legacyRestored = decodeSettingsBackup(ByteArrayInputStream(legacyJson.toByteArray()), androidTvProfile = false)
        assertTrue(legacyRestored.androidTouch.gyroscopeEnabled)
    }

    @Test
    fun externalLaunchSettings_appliesValidOverridesOnly() {
        val base = StreamSettings(resolution = "1920x1080", fps = 60, maxBitrateMbps = 35, codec = VideoCodec.H265, hdrEnabled = false)
        assertNull(ExternalLaunchSettings.apply(base, null, null, null, null, null))

        val overridden = ExternalLaunchSettings.apply(
            base = base,
            resolution = "2560x1440",
            fps = "120",
            bitrateMbps = "75",
            codec = "av1",
            hdr = "true",
        )
        assertNotNull(overridden)
        assertEquals("2560x1440", overridden!!.resolution)
        assertEquals(120, overridden.fps)
        assertEquals(75, overridden.maxBitrateMbps)
        assertEquals(VideoCodec.AV1, overridden.codec)
        assertTrue(overridden.hdrEnabled)
    }

    @Test
    fun gyroscopeAim_respectsDeadZoneAndInversion() {
        val dead = gyroscopeAimForScreen(
            rotation = Surface.ROTATION_0,
            angularVelocityX = 0.01f,
            angularVelocityY = 0.01f,
            sensitivity = 1f,
            deadZone = 0.1f,
            invertHorizontal = false,
            invertVertical = false,
        )
        assertEquals(0f, dead.x, 0.0001f)
        assertEquals(0f, dead.y, 0.0001f)

        val normal = gyroscopeAimForScreen(
            rotation = Surface.ROTATION_90,
            angularVelocityX = 1.0f,
            angularVelocityY = 0.5f,
            sensitivity = 1f,
            deadZone = 0f,
            invertHorizontal = false,
            invertVertical = false,
        )
        val inverted = gyroscopeAimForScreen(
            rotation = Surface.ROTATION_90,
            angularVelocityX = 1.0f,
            angularVelocityY = 0.5f,
            sensitivity = 1f,
            deadZone = 0f,
            invertHorizontal = true,
            invertVertical = true,
        )
        assertEquals(-normal.x, inverted.x, 0.0001f)
        assertEquals(-normal.y, inverted.y, 0.0001f)
    }

    @Test
    fun gfnDlssStats_parsesValidControlMessage() {
        val stats = GfnDlssStats()
        stats.receive(
            """{"customMessage":{"messageType":"DlssState","data":{"fgOverrideActive":true,"srOverrideActive":true,"rrOverrideActive":false,"fgCurrentMultiplier":3,"overrides":{"fgModel":2,"fgMode":1,"srModel":4,"srMode":2,"srScale":67,"rrModel":0}}}}""",
        )
        val parsed = stats.latest
        assertNotNull(parsed)
        assertTrue(parsed!!.frameGenerationActive)
        assertTrue(parsed.superResolutionActive)
        assertFalse(parsed.rayReconstructionActive)
        assertEquals(3, parsed.currentMultiplier)
        assertEquals(67, parsed.srScale)
    }
}
