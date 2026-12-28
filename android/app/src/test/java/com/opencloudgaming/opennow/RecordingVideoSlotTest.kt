package com.opencloudgaming.opennow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingVideoSlotTest {
    @Test
    fun acceptsAtMostOneFramePerRequestAndDrainsCleanly() {
        val slot = RecordingVideoSlot<String>()
        assertFalse(slot.accept { "before-start" })

        slot.start()
        assertFalse(slot.accept { "not-requested" })

        slot.requestFrame()
        assertTrue(slot.accept { "frame-1" })
        assertFalse(slot.accept { "frame-2" })
        assertFalse(slot.isEmpty())

        assertEquals("frame-1", slot.poll())
        assertTrue(slot.isEmpty())
        assertNull(slot.poll())

        slot.requestFrame()
        assertTrue(slot.accept { "frame-3" })
        slot.stopAccepting()
        assertFalse(slot.accept { "frame-4" })
        assertEquals("frame-3", slot.drain())
        assertTrue(slot.isEmpty())
    }
}
