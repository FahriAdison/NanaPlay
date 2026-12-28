package com.opencloudgaming.opennow

import java.nio.ByteBuffer
import java.util.ArrayDeque

/**
 * Bounded reuse pool for copied encoded frames when the async surface decoder cannot queue
 * WebRTC's borrowed native ByteBuffer immediately.
 */
internal class SurfaceEncodedBufferPool(
    private val maxBuffers: Int = DEFAULT_MAX_BUFFERS,
    private val maxTotalBytes: Int = DEFAULT_MAX_TOTAL_BYTES,
) {
    private val available = ArrayDeque<ByteBuffer>()
    private var availableBytes = 0

    val cachedCount: Int get() = available.size
    val cachedBytes: Int get() = availableBytes

    fun copy(source: ByteBuffer): ByteBuffer {
        val needed = source.remaining()
        val iterator = available.iterator()
        var buffer: ByteBuffer? = null
        while (iterator.hasNext()) {
            val candidate = iterator.next()
            if (candidate.capacity() >= needed) {
                iterator.remove()
                availableBytes -= candidate.capacity()
                buffer = candidate
                break
            }
        }
        return (buffer ?: ByteBuffer.allocate(needed)).apply {
            clear()
            put(source.duplicate())
            flip()
        }
    }

    fun recycle(buffer: ByteBuffer) {
        if (available.size < maxBuffers && availableBytes + buffer.capacity() <= maxTotalBytes) {
            available.addLast(buffer)
            availableBytes += buffer.capacity()
        }
    }

    fun clear() {
        available.clear()
        availableBytes = 0
    }

    companion object {
        const val DEFAULT_MAX_BUFFERS = 8
        const val DEFAULT_MAX_TOTAL_BYTES = 4 * 1024 * 1024
    }
}
