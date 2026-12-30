package com.markettwits.sportsouce.settings.api.internal


import com.markettwits.cahce.ObservableCache
import com.markettwits.sportsouce.settings.api.api.MutableSettingsRepository
import com.markettwits.sportsouce.settings.api.api.params.ApplicationSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retry
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException

internal class SettingsRepositoryBase(
    private val settingsCache: ObservableCache<ApplicationSettings>
) : MutableSettingsRepository {
    private val updateLock = Mutex()

    override suspend fun updateSettings(transform: (ApplicationSettings) -> ApplicationSettings) {
        updateLock.withLock {
            settingsCache.set(value = transform(readSettings()))
        }
    }

    override fun observeSettings(): Flow<ApplicationSettings> =
        settingsCache.observe()
            .retry(1) { error ->
                if (error !is SerializationException) return@retry false
                // KStore reads the file again for each collector. Recheck under the write lock
                // so a concurrent user edit or a valid in-memory value wins over the defaults.
                updateLock.withLock { settingsCache.set(value = readSettings()) }
                true
            }
            .map { it ?: ApplicationSettings() }

    override suspend fun fetchSettings(): ApplicationSettings =
        updateLock.withLock { readSettings() }

    private suspend fun readSettings(): ApplicationSettings = try {
        settingsCache.get() ?: ApplicationSettings()
    } catch (_: SerializationException) {
        ApplicationSettings()
    }
}
