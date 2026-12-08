package com.opencloudgaming.opennow

import org.junit.Assert.assertEquals
import org.junit.Test

class GameLanguagePresetTest {
    @Test
    fun savedGameLanguageSurvivesStreamPresetsAndSerialization() {
        for (language in listOf("pt_BR", "pt_PT", "en_US", "id_ID")) {
            val saved = AppSettings(stream = StreamSettings(gameLanguage = language))
            val loaded = OpenNowJson.decodeFromString<AppSettings>(OpenNowJson.encodeToString(saved))
                .normalizedForAndroid()
            val recommended = StreamSettings(gameLanguage = "en_GB")
                .withUserStreamOptionsFrom(loaded.stream)
            val lowLatency = loaded.stream
                .applyingStreamPreset(StreamPreset.LowLatency)
                .withUserStreamOptionsFrom(loaded.stream)

            assertEquals(language, recommended.gameLanguage)
            assertEquals(language, lowLatency.gameLanguage)
        }
    }
}
