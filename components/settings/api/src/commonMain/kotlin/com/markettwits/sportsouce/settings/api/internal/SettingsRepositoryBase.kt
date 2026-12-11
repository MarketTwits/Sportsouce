package com.markettwits.sportsouce.settings.api.internal


import com.markettwits.cahce.ObservableCache
import com.markettwits.sportsouce.settings.api.api.MutableSettingsRepository
import com.markettwits.sportsouce.settings.api.api.params.ApplicationSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class SettingsRepositoryBase(
    private val settingsCache: ObservableCache<ApplicationSettings>
) : MutableSettingsRepository {
    private val updateLock = Mutex()

    override suspend fun updateSettings(transform: (ApplicationSettings) -> ApplicationSettings) {
        updateLock.withLock {
            settingsCache.set(value = transform(fetchSettings()))
        }
    }

    override fun observeSettings(): Flow<ApplicationSettings> =
        settingsCache.observe().map {
            it ?: ApplicationSettings()
        }

    override suspend fun fetchSettings(): ApplicationSettings =
        settingsCache.get() ?: ApplicationSettings()
}
