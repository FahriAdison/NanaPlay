package com.opencloudgaming.opennow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V130UpgradeTest {

    // -- Batch 1: DLSS Free-tier guard --------------------------------------------------------

    @Test
    fun availableDlssOverrides_blocksFreeAndEmptyTier() {
        val entitlements = DlssOverrideEntitlements(
            superResolution = true,
            frameGeneration = true,
            rayReconstruction = false,
            frameGenerationMultipliers = listOf(3, 4),
        )
        val freeSub = SubscriptionInfo(membershipTier = "FREE", dlssOverrideEntitlements = entitlements)
        assertNull(freeSub.availableDlssOverrides("ULTIMATE"))

        val blankSub = SubscriptionInfo(membershipTier = "", dlssOverrideEntitlements = entitlements)
        assertNull(blankSub.availableDlssOverrides(""))
        assertNull(blankSub.availableDlssOverrides("FREE"))
        assertEquals(entitlements, blankSub.availableDlssOverrides("ULTIMATE"))

        val ultimateSub = SubscriptionInfo(membershipTier = "ULTIMATE", dlssOverrideEntitlements = entitlements)
        assertEquals(entitlements, ultimateSub.availableDlssOverrides("FREE"))
    }

    // -- Batch 1: Alliance region routing guard -----------------------------------------------

    @Test
    fun streamingBaseForLaunch_restrictsRegionOverrideToNvidia() {
        val nvidia = LoginProvider(
            idpId = "nv",
            code = "NVIDIA",
            displayName = "NVIDIA",
            streamingServiceUrl = "https://prod.cloudmatchbeta.nvidiagrid.net/",
        )
        val alliance = LoginProvider(
            idpId = "starhub",
            code = "STARHUB",
            displayName = "StarHub",
            streamingServiceUrl = "https://starhub.example.invalid/",
        )

        assertTrue(nvidia.supportsRegionSelection())
        assertFalse(alliance.supportsRegionSelection())

        assertEquals(
            "https://eu-west.cloudmatchbeta.nvidiagrid.net/",
            streamingBaseForLaunch(nvidia, "https://eu-west.cloudmatchbeta.nvidiagrid.net/"),
        )
        assertEquals(
            "https://prod.cloudmatchbeta.nvidiagrid.net/",
            streamingBaseForLaunch(nvidia, "  "),
        )
        assertEquals(
            "https://starhub.example.invalid/",
            streamingBaseForLaunch(alliance, "https://eu-west.cloudmatchbeta.nvidiagrid.net/"),
        )
    }

    // -- Batch 1: RecordingAudioCadence -------------------------------------------------------

    @Test
    fun recordingAudioCadence_smoothsJitterDropsBurstAndReanchorsGap() {
        val origin = 1_000_000_000L
        val cadence = RecordingAudioCadence(originNs = origin, sampleRate = 48_000)
        val tenMsNs = 10_000_000L
        val frames10ms = 480

        val first = cadence.presentationTimeNs(receivedNs = origin + tenMsNs, frames = frames10ms)
        assertNotNull(first)
        assertEquals(origin, first)

        // Slight jitter (+2 ms) keeps contiguous cadence.
        val second = cadence.presentationTimeNs(receivedNs = origin + 2 * tenMsNs + 2_000_000L, frames = frames10ms)
        assertEquals(origin + tenMsNs, second)

        // Advance ahead first so nextFrame is far beyond a late burst arrival + 50 ms.
        val ahead = cadence.presentationTimeNs(receivedNs = origin + 10 * tenMsNs, frames = frames10ms)
        assertEquals(origin + 9 * tenMsNs, ahead)

        // Catch-up burst arriving > 50 ms behind scheduled next frame must be dropped.
        assertNull(cadence.presentationTimeNs(receivedNs = origin + 2 * tenMsNs, frames = frames10ms))

        // Long gap (> 50 ms) re-anchors forward.
        val gap = cadence.presentationTimeNs(receivedNs = origin + 30 * tenMsNs, frames = frames10ms)
        assertEquals(origin + 29 * tenMsNs, gap)
    }

    // -- Batch 2: API < 28 image format & audio low-latency guard -----------------------------

    @Test
    fun nvidiaImageFormatForSdk_usesJpegBelowApi28AndWebpOn28Plus() {
        assertEquals("jpg", nvidiaImageFormatForSdk(23))
        assertEquals("jpg", nvidiaImageFormatForSdk(27))
        assertEquals("webp", nvidiaImageFormatForSdk(28))
        assertEquals("webp", nvidiaImageFormatForSdk(36))
    }

    @Test
    fun shouldUseLowLatencyStreamAudio_requiresApi26AndNonTv() {
        assertFalse(shouldUseLowLatencyStreamAudio(androidTvProfile = false, lowLatencyGameAudio = true, sdkInt = 23))
        assertFalse(shouldUseLowLatencyStreamAudio(androidTvProfile = false, lowLatencyGameAudio = true, sdkInt = 25))
        assertTrue(shouldUseLowLatencyStreamAudio(androidTvProfile = false, lowLatencyGameAudio = true, sdkInt = 26))
        assertFalse(shouldUseLowLatencyStreamAudio(androidTvProfile = true, lowLatencyGameAudio = true, sdkInt = 34))
        assertFalse(shouldUseLowLatencyStreamAudio(androidTvProfile = false, lowLatencyGameAudio = false, sdkInt = 34))
    }

    // -- Batch 3: Shortcuts metadata, monogram, artwork priority & override state -------------

    @Test
    fun shortcutMetadata_roundTripsGameInfoAndVariants() {
        val game = GameInfo(
            id = "game-1",
            uuid = "uuid-1",
            launchAppId = "101234",
            title = "Cyberpunk 2077",
            imageUrl = "https://img.nvidiagrid.net/apps/1/GAME_BOX_ART_1.jpg",
            tvCardImageUrl = "https://img.nvidiagrid.net/apps/1/KEY_ART_1.jpg",
            tvBannerUrl = "https://img.nvidiagrid.net/apps/1/TV_BANNER_1.jpg",
            selectedVariantIndex = 1,
            variants = listOf(
                GameVariant(id = "v1", store = "Steam"),
                GameVariant(id = "v2", store = "Epic"),
            ),
        )
        val meta = game.toShortcutMetadata(quickLaunchMode = true)
        assertTrue(meta.quickLaunchMode)
        val restored = meta.toGameInfo()
        assertEquals(game.id, restored.id)
        assertEquals(game.uuid, restored.uuid)
        assertEquals(game.launchAppId, restored.launchAppId)
        assertEquals(game.title, restored.title)
        assertEquals(game.imageUrl, restored.imageUrl)
        assertEquals(1, restored.selectedVariantIndex)
        assertEquals(2, restored.variants.size)
    }

    @Test
    fun shortcutMonogramAndArtworkCandidates_behavePredictably() {
        assertEquals("C2", shortcutMonogramInitials("Cyberpunk 2077"))
        assertEquals("FO", shortcutMonogramInitials("Fortnite"))
        assertEquals("NP", shortcutMonogramInitials("   "))
        assertEquals(shortcutMonogramColorHex("abc"), shortcutMonogramColorHex("abc"))

        val game = GameInfo(
            id = "g1",
            title = "Test",
            imageUrl = "https://img.nvidiagrid.net/apps/1/GAME_BOX_ART_1",
            tvBannerUrl = "https://img.nvidiagrid.net/apps/1/TV_BANNER_1",
        )
        val api23Urls = shortcutArtworkCandidateUrls(game, sdkInt = 23)
        assertEquals(
            listOf(
                "https://img.nvidiagrid.net/apps/1/GAME_BOX_ART_1;f=jpg;w=512",
                "https://img.nvidiagrid.net/apps/1/TV_BANNER_1;f=jpg;w=512",
            ),
            api23Urls,
        )
        val api34Urls = shortcutArtworkCandidateUrls(game, sdkInt = 34)
        assertTrue(api34Urls.first().endsWith(";f=webp;w=512"))
    }

    @Test
    fun quickLaunchUiState_preservesOneSessionOverrideAndPerGameScope() {
        val override = StreamSettings(resolution = "1920x1080", fps = 120, maxBitrateMbps = 50)
        val state = OpenNowUiState(
            quickLaunchMode = true,
            pendingOneSessionOverride = override,
        )
        assertTrue(state.quickLaunchMode)
        assertEquals(override, state.pendingOneSessionOverride)

        val settings = AppSettings(
            stream = StreamSettings(resolution = "1280x720", fps = 60, maxBitrateMbps = 25),
            perGameSettings = mapOf("game-1" to StreamSettings(resolution = "1920x1080", fps = 60, maxBitrateMbps = 45)),
        )
        assertEquals("1920x1080", settings.streamSettingsFor("game-1").resolution)
        assertEquals("1280x720", settings.streamSettingsFor("other-game").resolution)
        assertEquals("1280x720", settings.copy(perGameSettings = settings.perGameSettings - "game-1").streamSettingsFor("game-1").resolution)
    }
}
