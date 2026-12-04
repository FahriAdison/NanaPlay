package com.opencloudgaming.opennow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MouseInputPrimerTest {
    @Test
    fun primesOnceWhenReliableChannelAndStreamingAreBothReady() {
        val primer = MouseInputPrimer()
        var sends = 0

        assertFalse(primer.tryPrime(reliableOpen = false, streamStreaming = true) { sends++; true })
        assertFalse(primer.tryPrime(reliableOpen = true, streamStreaming = false) { sends++; true })
        assertEquals(0, sends)

        assertTrue(primer.tryPrime(reliableOpen = true, streamStreaming = true) { sends++; true })
        assertTrue(primer.isPrimed())
        assertFalse(primer.tryPrime(reliableOpen = true, streamStreaming = true) { sends++; true })
        assertEquals(1, sends)
    }

    @Test
    fun retriesIfSendFailsAndResetsAcrossTransports() {
        val primer = MouseInputPrimer()
        var sends = 0

        assertFalse(primer.tryPrime(reliableOpen = true, streamStreaming = true) { sends++; false })
        assertFalse(primer.isPrimed())
        assertTrue(primer.tryPrime(reliableOpen = true, streamStreaming = true) { sends++; true })
        assertTrue(primer.isPrimed())

        primer.reset()
        assertFalse(primer.isPrimed())
        assertTrue(primer.tryPrime(reliableOpen = true, streamStreaming = true) { sends++; true })
        assertEquals(3, sends)
    }
}
