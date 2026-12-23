package com.opencloudgaming.opennow

/**
 * Assigns audio presentation timestamps before enqueueing so evicting old PCM
 * blocks under load leaves a real gap in the recording instead of accumulating drift.
 */
internal class RecordingAudioCadence(
    private val originNs: Long,
    private val sampleRate: Int = DEFAULT_SAMPLE_RATE,
) {
    private var nextFrame = 0L
    private val toleranceFrames = sampleRate / 20L // 50 ms

    /** Returns presentation time in nanoseconds, or null to drop a catch-up burst block. */
    fun presentationTimeNs(receivedNs: Long, frames: Int): Long? {
        if (frames <= 0) return null
        val endFrame = (receivedNs - originNs).coerceAtLeast(0L) * sampleRate / 1_000_000_000L
        val arrivalFrame = (endFrame - frames).coerceAtLeast(0L)
        if (nextFrame > arrivalFrame + toleranceFrames) return null
        val first = if (nextFrame == 0L || arrivalFrame > nextFrame + toleranceFrames) {
            arrivalFrame
        } else {
            nextFrame
        }
        nextFrame = first + frames
        return originNs + durationNs(first, sampleRate)
    }

    companion object {
        const val DEFAULT_SAMPLE_RATE = 48_000

        fun durationNs(frames: Long, sampleRate: Int = DEFAULT_SAMPLE_RATE): Long =
            frames * 1_000_000_000L / sampleRate.coerceAtLeast(1)
    }
}
