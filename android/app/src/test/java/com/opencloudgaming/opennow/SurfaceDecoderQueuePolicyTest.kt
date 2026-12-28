package com.opencloudgaming.opennow

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SurfaceDecoderQueuePolicyTest {
    @Test
    fun primingAllowsBurstUntilStartupTimeoutThenOneGraceWindow() {
        val policy = SurfaceDecoderQueuePolicy(60)
        assertNull(policy.failure(inFlightFrames = 8, queuedBytes = 100_000L, oldestAgeMs = 900L, nowMs = 900L))
        assertNotNull(policy.failure(inFlightFrames = 8, queuedBytes = 100_000L, oldestAgeMs = 1_001L, nowMs = 1_001L))

        policy.outputProduced(nowMs = 1_000L)
        assertNull(policy.failure(inFlightFrames = 8, queuedBytes = 100_000L, oldestAgeMs = 1_100L, nowMs = 1_100L))
        val activeStall = policy.failure(inFlightFrames = 8, queuedBytes = 100_000L, oldestAgeMs = 1_300L, nowMs = 1_300L)
        assertNotNull(activeStall)
        assertTrue(activeStall!!.contains("priming=false"))
    }

    @Test
    fun enforcesByteAndFrameLimitsAndResetClearsPriming() {
        val policy = SurfaceDecoderQueuePolicy(60)
        assertNotNull(
            policy.failure(
                inFlightFrames = 2,
                queuedBytes = SurfaceDecoderQueuePolicy.LOW_RAM_MAX_QUEUED_BYTES + 1L,
                oldestAgeMs = 10L,
                nowMs = 10L,
                maxQueuedBytes = SurfaceDecoderQueuePolicy.LOW_RAM_MAX_QUEUED_BYTES,
            ),
        )
        assertNotNull(policy.failure(inFlightFrames = 32, queuedBytes = 1_000L, oldestAgeMs = 10L, nowMs = 10L))

        policy.outputProduced(nowMs = 100L)
        policy.reset()
        assertNull(policy.failure(inFlightFrames = 4, queuedBytes = 1_000L, oldestAgeMs = 500L, nowMs = 500L))
    }
}
