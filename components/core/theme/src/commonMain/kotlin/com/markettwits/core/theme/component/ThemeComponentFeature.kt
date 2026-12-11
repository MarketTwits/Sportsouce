package com.markettwits.core.theme.component

import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import com.markettwits.sportsouce.settings.api.api.SettingsRepository
import com.markettwits.sportsouce.settings.api.api.params.ApplicationSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

class ThemeComponentFeature(
    settingsRepository: SettingsRepository
) : InstanceKeeper.Instance, ThemeComponent {

    private val scope = CoroutineScope(Dispatchers.Main)

    override val settings = settingsRepository.observeSettings()
        .stateIn(scope, SharingStarted.Eagerly, ApplicationSettings())

    override fun onDestroy() {
        scope.cancel()
    }
}
