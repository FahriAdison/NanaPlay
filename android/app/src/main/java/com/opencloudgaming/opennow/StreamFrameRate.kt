package com.opencloudgaming.opennow

import kotlin.math.roundToInt

/**
 * Frame-rate delta helper that preserves genuine 0 FPS stalls and ignores counter resets
 * or missing WebRTC stats instead of masking stalls behind target FPS.
 */
internal object StreamFrameRate {
    fun derivedFps(previousCount: Long?, currentCount: Long?, elapsedSeconds: Double?): Int? {
        if (previousCount == null || currentCount == null || elapsedSeconds == null || elapsedSeconds <= 0.0) {
            return null
        }
        val delta = currentCount - previousCount
        if (delta < 0L) return null
        return (delta / elapsedSeconds).roundToInt().coerceAtLeast(0)
    }

    fun selectDisplayedFps(derivedDecodedFps: Int?, explicitFps: Double?): Int? {
        if (derivedDecodedFps != null) return derivedDecodedFps.coerceAtLeast(0)
        return explicitFps?.takeIf { it.isFinite() && it >= 0.0 }?.roundToInt()
    }
}
