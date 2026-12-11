package com.markettwits.sportsouce.settings.api.internal

import com.markettwits.cahce.ObservableCache
import com.markettwits.sportsouce.settings.api.api.params.ApplicationSettings
import com.markettwits.sportsouce.settings.api.api.params.BottomPanel
import com.markettwits.sportsouce.settings.api.api.params.ColorTheme
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HapticFeedbackSettingsTest {
    @Test
    fun existingSettingsKeepHapticsEnabledAndStoreAnExplicitOptOut() {
        val existing = Json.decodeFromString<ApplicationSettings>("""{"bottomPanel":{"isCompact":true}}""")
        assertTrue(existing.hapticFeedbackEnabled)
        val optedOut = existing.copy(hapticFeedbackEnabled = false)
        assertEquals(optedOut, Json.decodeFromString<ApplicationSettings>(Json.encodeToString(optedOut)))
    }

    @Test
    fun concurrentThemeAndHapticChangesPreserveBothChoices() = runTest {
        val cache = SettingsCache(ApplicationSettings(bottomPanel = BottomPanel(isCompact = true)))
        val repository = SettingsRepositoryBase(cache)
        val haptics = async { repository.updateSettings { it.copy(hapticFeedbackEnabled = false) } }
        val theme = async { repository.updateSettings { it.copy(theme = ColorTheme.DarkTheme) } }
        haptics.await()
        theme.await()

        assertEquals(
            ApplicationSettings(ColorTheme.DarkTheme, BottomPanel(isCompact = true), hapticFeedbackEnabled = false),
            SettingsRepositoryBase(cache).fetchSettings(),
        )
    }

    private class SettingsCache(initial: ApplicationSettings) : ObservableCache<ApplicationSettings> {
        private val settings = MutableStateFlow<ApplicationSettings?>(initial)

        override suspend fun get(key: Any) = settings.value
        override suspend fun getList(key: Any) = emptyList<ApplicationSettings>()
        override suspend fun clear() { settings.value = null }
        override fun observe() = settings

        override suspend fun set(key: Any, value: ApplicationSettings) {
            yield()
            settings.value = value
        }
    }
}
