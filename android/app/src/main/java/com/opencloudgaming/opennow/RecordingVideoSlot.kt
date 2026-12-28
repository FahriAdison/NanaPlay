package com.opencloudgaming.opennow

/**
 * Single-slot handoff between the WebRTC video callback and the recorder worker.
 *
 * Keeping at most one decoded frame outside the decoder avoids holding a multi-frame
 * texture queue on 4 GB RAM devices and prevents decoder stalls under encoder backpressure.
 */
internal class RecordingVideoSlot<T : Any> {
    private val lock = Any()
    private var accepting = false
    private var waiting = false
    private var pending: T? = null

    fun start() = synchronized(lock) {
        accepting = true
        waiting = false
    }

    fun stopAccepting() = synchronized(lock) {
        accepting = false
        waiting = false
    }

    fun accept(itemFactory: () -> T): Boolean = synchronized(lock) {
        if (!accepting || !waiting || pending != null) return false
        val item = itemFactory()
        waiting = false
        pending = item
        true
    }

    fun requestFrame() = synchronized(lock) {
        if (accepting && pending == null) {
            waiting = true
        }
    }

    fun poll(): T? = synchronized(lock) {
        val item = pending
        pending = null
        item
    }

    fun drain(): T? = synchronized(lock) {
        accepting = false
        waiting = false
        val item = pending
        pending = null
        item
    }

    fun isEmpty(): Boolean = synchronized(lock) { pending == null }
}
