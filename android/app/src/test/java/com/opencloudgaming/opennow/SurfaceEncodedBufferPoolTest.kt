package com.opencloudgaming.opennow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import java.nio.ByteBuffer

class SurfaceEncodedBufferPoolTest {
    @Test
    fun reusesSufficientCapacityAndRespectsCaps() {
        val pool = SurfaceEncodedBufferPool(maxBuffers = 2, maxTotalBytes = 1024)
        val first = pool.copy(ByteBuffer.wrap(ByteArray(200)))
        assertEquals(200, first.remaining())
        pool.recycle(first)
        assertEquals(1, pool.cachedCount)

        val reused = pool.copy(ByteBuffer.wrap(ByteArray(120)))
        assertSame(first, reused)
        assertEquals(120, reused.remaining())
        assertEquals(0, pool.cachedCount)

        pool.recycle(ByteBuffer.allocate(600))
        pool.recycle(ByteBuffer.allocate(600))
        assertEquals(1, pool.cachedCount)
        assertEquals(600, pool.cachedBytes)

        pool.clear()
        assertEquals(0, pool.cachedCount)
        assertEquals(0, pool.cachedBytes)
    }
}
