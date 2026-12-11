package com.markettwits.sportsouce.settings.api.internal

import com.markettwits.sportsouce.settings.api.api.params.ApplicationSettings
import com.markettwits.sportsouce.settings.api.api.params.ColorTheme
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class ColorThemeSettingsTest {
    @Test
    fun deepBlackIsOptInAndSurvivesSaving() {
        assertEquals(ColorTheme.System, Json.decodeFromString<ApplicationSettings>("{}").theme)
        for (theme in listOf(ColorTheme.System, ColorTheme.LightTheme, ColorTheme.DarkTheme, ColorTheme.DeepBlack)) {
            val settings = ApplicationSettings(theme = theme)
            assertEquals(settings, Json.decodeFromString<ApplicationSettings>(Json.encodeToString(settings)))
        }
    }
}
