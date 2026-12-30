package com.markettwits.sportsouce.settings.api.internal

import com.markettwits.cahce.InStorageSingleCache
import com.markettwits.cahce.store_wrapper.storeOfWrapper
import com.markettwits.sportsouce.settings.api.api.params.ApplicationSettings
import com.markettwits.sportsouce.settings.api.api.params.ColorTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.writeString
import kotlinx.serialization.json.Json
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsRecoveryTest {
    @Test
    fun interruptedWriteDoesNotBreakStartupOrSubsequentEdits() = runBlocking {
        val root = NSTemporaryDirectory()
        val name = "settings-test-" + NSUUID().UUIDString
        val path = Path(root, name)
        fun repository() = SettingsRepositoryBase(
            object : InStorageSingleCache<ApplicationSettings>(storeOfWrapper(root, name)) {}
        )
        try {
            for (bad in listOf("", """{"theme":""", """{"theme":"removed-value"}""")) {
                SystemFileSystem.sink(path).buffered().use { it.writeString(bad) }
                val current = repository()
                assertEquals(ApplicationSettings(), current.fetchSettings())
                assertEquals(ApplicationSettings(), current.observeSettings().first())
                current.updateSettings { it.copy(theme = ColorTheme.DarkTheme) }
                assertEquals(ColorTheme.DarkTheme, current.observeSettings().first().theme)
                assertEquals(ColorTheme.DarkTheme, repository().fetchSettings().theme)
            }
            val old = Json.encodeToString(ApplicationSettings(theme = ColorTheme.LightTheme)).dropLast(1)
            SystemFileSystem.sink(path).buffered().use { it.writeString(old + ""","removedField":true}""") }
            assertEquals(ColorTheme.LightTheme, repository().observeSettings().first().theme)
        } finally {
            SystemFileSystem.delete(path, mustExist = false)
        }
    }
}
