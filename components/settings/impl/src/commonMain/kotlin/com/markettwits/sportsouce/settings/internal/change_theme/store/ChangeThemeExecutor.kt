package com.markettwits.sportsouce.settings.internal.change_theme.store

import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.markettwits.sportsouce.settings.api.api.MutableSettingsRepository
import com.markettwits.sportsouce.settings.internal.change_theme.components.ColorThemeUi
import com.markettwits.sportsouce.settings.internal.change_theme.components.themeOptions
import com.markettwits.sportsouce.settings.internal.change_theme.store.ChangeThemeStore.Intent
import com.markettwits.sportsouce.settings.internal.change_theme.store.ChangeThemeStore.Label
import com.markettwits.sportsouce.settings.internal.change_theme.store.ChangeThemeStore.Message
import com.markettwits.sportsouce.settings.internal.change_theme.store.ChangeThemeStore.State
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class ChangeThemeExecutor(
    private val settingsRepository: MutableSettingsRepository
) : CoroutineExecutor<Intent, Unit, State, Message, Label>() {
    override fun executeIntent(intent: Intent) {
        when (intent) {
            is Intent.Dismiss -> publish(Label.Dismiss)
            is Intent.OnClickTheme -> changeSettings(intent.themeUi)
        }
    }

    override fun executeAction(action: Unit) {
        scope.launch {
            settingsRepository.observeSettings().collect { settings ->
                dispatch(Message.ThemeMenu(themeOptions(settings.theme)))
            }
        }
    }

    private fun changeSettings(colorThemeUi: ColorThemeUi) {
        if (state().items.any { it.checked && it.theme == colorThemeUi.theme }) return
        scope.launch {
            try {
                settingsRepository.updateSettings { it.copy(theme = colorThemeUi.theme) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                dispatch(Message.SaveFailed)
            }
        }
    }
}
