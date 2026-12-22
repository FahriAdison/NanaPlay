package com.opencloudgaming.opennow

import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException

class V121BugHuntRegressionTest {

    // -- C-3 / H-4 / M-8: runCatchingCancellable & refresh classification ---------------------

    @Test(expected = CancellationException::class)
    fun runCatchingCancellable_rethrowsCancellationException() {
        runCatchingCancellable<Unit> {
            throw CancellationException("job cancelled")
        }
    }

    @Test
    fun runCatchingCancellable_capturesRegularFailure() {
        val error = IOException("network down")
        val result = runCatchingCancellable<String> { throw error }
        assertTrue(result.isFailure)
        assertEquals(error, result.exceptionOrNull())
    }

    @Test
    fun isPermanentAuthRefreshFailure_treats408And429AndTransientAsRetryable() {
        assertFalse(isPermanentAuthRefreshFailure(TransientAuthRefreshException("temporary failure")))
        assertFalse(isPermanentAuthRefreshFailure(AuthRefreshHttpException(408, "", "Token refresh failed (408): timeout")))
        assertFalse(isPermanentAuthRefreshFailure(AuthRefreshHttpException(429, "", "Token refresh failed (429): rate limit")))
        assertFalse(isPermanentAuthRefreshFailure(AuthRefreshHttpException(503, "", "Token refresh failed (503): unavailable")))
        assertFalse(isPermanentAuthRefreshFailure(IllegalStateException("Client-token refresh failed (408): timeout")))
        assertFalse(isPermanentAuthRefreshFailure(IllegalStateException("Token refresh failed (429): too many requests")))
        assertFalse(isPermanentAuthRefreshFailure(IOException("dns lookup failed")))
    }

    @Test
    fun isPermanentAuthRefreshFailure_treatsInvalidGrantAnd400To403AsPermanent() {
        assertTrue(isPermanentAuthRefreshFailure(AuthRefreshHttpException(400, """{"error":"invalid_grant"}""", "Token refresh failed (400): invalid_grant")))
        assertTrue(isPermanentAuthRefreshFailure(AuthRefreshHttpException(401, "", "Token refresh failed (401): unauthorized")))
        assertTrue(isPermanentAuthRefreshFailure(AuthRefreshHttpException(403, "", "Token refresh failed (403): forbidden")))
        assertTrue(isPermanentAuthRefreshFailure(IllegalStateException("Client-token refresh failed (401): unauthorized")))
        assertTrue(isPermanentAuthRefreshFailure(IllegalStateException("invalid_grant")))
    }

    // -- M-12 / L-6: FormattedReleaseNotes parser ---------------------------------------------

    @Test
    fun parseReleaseNoteBlocks_parsesH4HeadingsFencedCodeAndNestedBullets() {
        val markdown = """
            #### Detail Perubahan
            - Item utama
              - Sub item
            ```kotlin
            val ok = true
            ```
            Teks biasa
        """.trimIndent()

        val blocks = parseReleaseNoteBlocks(markdown)
        assertEquals(
            listOf(
                ReleaseNoteBlock.Heading(level = 4, text = "Detail Perubahan"),
                ReleaseNoteBlock.Bullet(indentLevel = 0, text = "Item utama"),
                ReleaseNoteBlock.Bullet(indentLevel = 1, text = "Sub item"),
                ReleaseNoteBlock.CodeLine("val ok = true"),
                ReleaseNoteBlock.Paragraph("Teks biasa"),
            ),
            blocks,
        )
    }

    @Test
    fun parseMarkdownInline_parsesNestedBoldCodeLinksItalicAndStrikethrough() {
        val input = "Fix **bold `code`**, *italic*, ~~old~~, and [notes](https://example.com)."
        assertEquals("Fix bold code, italic, old, and notes.", parseMarkdownInline(input).text)
    }

    @Test
    fun selectLocalizedReleaseNotes_preservesSharedIntroBeforeLanguageMarkers() {
        val notes = """
            Release v1.2.1
            <!-- lang:id -->
            - Perbaikan ID
            <!-- lang:en -->
            - Fix EN
        """.trimIndent()

        assertEquals("Release v1.2.1\n- Perbaikan ID", selectLocalizedReleaseNotes(notes, "id"))
        assertEquals("Release v1.2.1\n- Fix EN", selectLocalizedReleaseNotes(notes, "en"))
    }

    // -- H-15: QueueReadyAlertTracker ---------------------------------------------------------

    @Test
    fun queueReadyAlertTracker_ignoresDirectLaunchWithoutQueue() {
        val tracker = QueueReadyAlertTracker()
        val directLaunch = OpenNowUiState(
            streamStatus = "launching",
            launchPhase = "Connecting stream",
            queuePosition = null,
        )
        assertFalse(tracker.shouldFire(directLaunch))
    }

    @Test
    fun queueReadyAlertTracker_firesOnceAfterRealQueueCompletes() {
        val tracker = QueueReadyAlertTracker()
        val queuing = OpenNowUiState(
            streamStatus = "queueing",
            launchPhase = "Waiting in queue",
            queuePosition = 12,
        )
        val connecting = OpenNowUiState(
            streamStatus = "launching",
            launchPhase = "Connecting stream",
            queuePosition = null,
        )

        assertFalse(tracker.shouldFire(queuing))
        assertTrue(tracker.shouldFire(connecting))
        tracker.markSent()
        assertFalse(tracker.shouldFire(connecting))

        tracker.reset()
        assertFalse(tracker.shouldFire(connecting))
    }

    // -- L-1 / L-2: NativeTouchMoveLimiter & GamepadStateBurstLimiter -------------------------

    @Test
    fun nativeTouchMoveLimiter_clearLastSentAllowsSameCoordOnNewGesture() {
        val limiter = NativeTouchMoveLimiter()
        val move = listOf(TouchRecord(slot = 0, phase = TouchPhase.MOVE, x = 1000, y = 2000))

        assertNotNull(limiter.offer(move, nowMs = 0L, minimumIntervalMs = 4L))
        // Duplicate within same gesture is suppressed.
        assertNull(limiter.offer(move, nowMs = 10L, minimumIntervalMs = 4L))

        limiter.clearLastSent()
        // Same coordinate on a new gesture must pass through.
        assertNotNull(limiter.offer(move, nowMs = 20L, minimumIntervalMs = 4L))
    }

    @Test
    fun gamepadStateBurstLimiter_preservesPendingStateAcrossMultipleControllers() {
        val limiter = GamepadStateBurstLimiter(minimumIntervalMs = 10L)

        // Lead updates sent immediately per controller.
        assertEquals(0, limiter.offer(controllerId = 0, nowMs = 0L))
        assertEquals(1, limiter.offer(controllerId = 1, nowMs = 1L))

        // Coalesced updates inside the burst window must NOT overwrite each other.
        assertNull(limiter.offer(controllerId = 0, nowMs = 2L))
        assertNull(limiter.offer(controllerId = 1, nowMs = 3L))

        val flushed = listOfNotNull(limiter.flush(nowMs = 10L), limiter.flush(nowMs = 11L))
        assertEquals(listOf(0, 1), flushed)
        assertNull(limiter.flush(nowMs = 12L))
    }

    // -- M-6: SettingsBackup redaction & coerceInputValues ------------------------------------

    @Test
    fun settingsBackup_redactsSessionProxyUrlByDefault() {
        val original = AppSettings(
            stream = StreamSettings(
                sessionProxyEnabled = true,
                sessionProxyUrl = "http://user:secret@127.0.0.1:8080",
            ),
        )

        val redactedJson = encodeSettingsBackup(original).toString(Charsets.UTF_8)
        assertFalse(redactedJson.contains("secret"))
        val restored = decodeSettingsBackup(ByteArrayInputStream(redactedJson.toByteArray()))
        assertEquals("", restored.stream.sessionProxyUrl)

        val withProxyJson = encodeSettingsBackup(original, includeProxyCredentials = true).toString(Charsets.UTF_8)
        assertTrue(withProxyJson.contains("http://user:secret@127.0.0.1:8080"))
    }

    @Test
    fun settingsBackup_coercesUnknownEnumAndNullFieldsToDefaults() {
        val json = """
            {
              "format": "nanaplay-settings",
              "version": 1,
              "settings": {
                "uiAccent": "FUTURE_UNKNOWN_ACCENT",
                "dynamicColor": null
              }
            }
        """.trimIndent()

        val restored = decodeSettingsBackup(ByteArrayInputStream(json.toByteArray()))
        assertEquals(AppSettings().uiAccent, restored.uiAccent)
        assertEquals(AppSettings().dynamicColor, restored.dynamicColor)
    }

    // -- L-3: Numeric ID check & speed test clamp ---------------------------------------------

    @Test
    fun isNumeric_rejectsEmptyAndNonDigitStrings() {
        assertFalse("".isNumeric())
        assertFalse("123a".isNumeric())
        assertFalse(" 123".isNumeric())
        assertTrue("101789411".isNumeric())
    }

    @Test
    fun calculateSpeedKbps_clampsOverflowAboveIntMax() {
        assertNull(calculateSpeedKbps(bytes = 100L, elapsedNanos = 0L))
        assertNull(calculateSpeedKbps(bytes = -1L, elapsedNanos = 1_000L))
        // 1 GB in 1 second = 8,000,000 kbps (> Int.MAX_VALUE? No, 8e6 fits; 1 GB in 1 ms overflows Int).
        assertEquals(Int.MAX_VALUE, calculateSpeedKbps(bytes = 1_000_000_000L, elapsedNanos = 1_000_000L))
    }
}
