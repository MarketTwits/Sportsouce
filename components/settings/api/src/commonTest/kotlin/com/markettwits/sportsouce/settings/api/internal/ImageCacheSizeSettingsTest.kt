package com.markettwits.sportsouce.settings.api.internal

import com.markettwits.sportsouce.settings.api.api.params.ApplicationSettings
import com.markettwits.sportsouce.settings.api.api.params.ImageCacheSize
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ImageCacheSizeSettingsTest {
    @Test
    fun oldSettingsGetADefaultLimitAndAnExplicitLimitSurvivesReload() {
        val legacy = Json.decodeFromString<ApplicationSettings>("""{"hapticFeedbackEnabled":false}""")
        assertEquals(256L * 1024 * 1024, legacy.imageCacheSize.bytes)

        val edited = legacy.copy(imageCacheSize = ImageCacheSize.Gb1)
        val restored = Json.decodeFromString<ApplicationSettings>(Json.encodeToString(edited))
        assertEquals(edited, restored)
        assertFalse(restored.hapticFeedbackEnabled)
    }
}
