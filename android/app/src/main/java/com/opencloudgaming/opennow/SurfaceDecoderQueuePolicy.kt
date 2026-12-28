package com.opencloudgaming.opennow

/**
 * Memory and stall bounds for the direct MediaCodec surface decoder.
 *
 * WebRTC delivers frames in bursts during priming and catch-up, so the queue allows a short
 * startup window before enforcing the tighter active-stream stall budget.
 */
internal class SurfaceDecoderQueuePolicy(fps: Int) {
    private val maximumFrames = maxOf(32, (fps.coerceAtLeast(1) + 1) / 2)
    private var firstOutputAtMs: Long? = null

    fun outputProduced(nowMs: Long) {
        if (firstOutputAtMs == null) firstOutputAtMs = nowMs
    }

    fun reset() {
        firstOutputAtMs = null
    }

    fun failure(
        inFlightFrames: Int,
        queuedBytes: Long,
        oldestAgeMs: Long,
        nowMs: Long,
        maxQueuedBytes: Long = MAX_QUEUED_BYTES,
    ): String? {
        val firstOutput = firstOutputAtMs
        val priming = firstOutput == null
        val stalledAgeMs = if (firstOutput == null) {
            oldestAgeMs
        } else {
            minOf(oldestAgeMs, (nowMs - firstOutput).coerceAtLeast(0L))
        }
        return when {
            queuedBytes > maxQueuedBytes -> "surface queue memory limit bytes=$queuedBytes"
            inFlightFrames >= maximumFrames -> "surface queue frame limit frames=$inFlightFrames limit=$maximumFrames"
            inFlightFrames > 0 && stalledAgeMs > if (priming) STARTUP_TIMEOUT_MS else ACTIVE_TIMEOUT_MS ->
                "surface queue stalled ageMs=$oldestAgeMs priming=$priming frames=$inFlightFrames"
            else -> null
        }
    }

    companion object {
        const val MAX_QUEUED_BYTES = 16L * 1024L * 1024L
        const val LOW_RAM_MAX_QUEUED_BYTES = 8L * 1024L * 1024L
        const val STARTUP_TIMEOUT_MS = 1_000L
        const val ACTIVE_TIMEOUT_MS = 250L
    }
}
