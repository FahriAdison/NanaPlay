package com.opencloudgaming.opennow

/**
 * Coalesces high-rate analog snapshots while keeping the leading state change immediate.
 *
 * Gamepad packets contain the complete current state, so intermediate stick positions can be
 * replaced by the newest position. Motion events also carry D-pad hats and analog triggers;
 * changes to those controls must be sent immediately so a quick tap cannot be coalesced away.
 */
internal class GamepadStateBurstLimiter(
    private val minimumIntervalMs: Long,
) {
    init {
        require(minimumIntervalMs > 0L)
    }

    private val lastSentAtByController = mutableMapOf<Int, Long>()
    private val pendingControllerIds = linkedSetOf<Int>()
    private val motionControlsByController = mutableMapOf<Int, Long>()
    private val neutralSticksByController = mutableMapOf<Int, Int>()

    fun offer(
        controllerId: Int,
        nowMs: Long,
        hatButtons: Int = 0,
        leftTrigger: Int = 0,
        rightTrigger: Int = 0,
        neutralSticks: Int? = null,
    ): Int? {
        val controls = (hatButtons.toLong() shl 16) or
            ((leftTrigger.toLong() and 0xff) shl 8) or (rightTrigger.toLong() and 0xff)
        val controlsChanged = controls != (motionControlsByController.put(controllerId, controls) ?: 0L)
        val previousNeutralSticks = neutralSticks?.let { neutralSticksByController.put(controllerId, it) }
        val stickReleased = neutralSticks != null && previousNeutralSticks != null &&
            (neutralSticks and previousNeutralSticks.inv()) != 0
        val lastSent = lastSentAtByController[controllerId]
        if (controlsChanged || stickReleased || lastSent == null || nowMs - lastSent >= minimumIntervalMs) {
            pendingControllerIds.remove(controllerId)
            lastSentAtByController[controllerId] = nowMs
            return controllerId
        }
        pendingControllerIds.add(controllerId)
        return null
    }

    fun delayUntilFlushMs(nowMs: Long): Long? {
        if (pendingControllerIds.isEmpty()) return null
        return pendingControllerIds.minOf { controllerId ->
            val lastSent = lastSentAtByController[controllerId] ?: return@minOf 0L
            (minimumIntervalMs - (nowMs - lastSent)).coerceAtLeast(0L)
        }
    }

    fun flush(nowMs: Long): Int? {
        val iterator = pendingControllerIds.iterator()
        if (!iterator.hasNext()) return null
        val controllerId = iterator.next()
        iterator.remove()
        lastSentAtByController[controllerId] = nowMs
        return controllerId
    }

    fun reset() {
        lastSentAtByController.clear()
        pendingControllerIds.clear()
        motionControlsByController.clear()
        neutralSticksByController.clear()
    }
}
