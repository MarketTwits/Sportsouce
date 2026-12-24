package com.markettwits.sportsouce.settings.api.internal

import com.markettwits.sportsouce.settings.api.api.params.ApplicationSettings
import com.markettwits.sportsouce.settings.api.api.params.VisualEffectsMode
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class VisualEffectsSettingsTest {
    @Test
    fun automaticIsTheDefaultAndChangingEffectsPreservesOldPreferences() {
        val existing = Json.decodeFromString<ApplicationSettings>("""{"hapticFeedbackEnabled":false}""")
        assertEquals(VisualEffectsMode.Automatic, existing.visualEffects)
        assertEquals(true, existing.seasonalDecorations)
        val optedOut = existing.copy(seasonalDecorations = false)
        assertEquals(optedOut, Json.decodeFromString<ApplicationSettings>(Json.encodeToString(optedOut)))
        for (mode in VisualEffectsMode.entries) {
            val updated = existing.copy(visualEffects = mode)
            assertEquals(updated, Json.decodeFromString<ApplicationSettings>(Json.encodeToString(updated)))
        }
    }
}
