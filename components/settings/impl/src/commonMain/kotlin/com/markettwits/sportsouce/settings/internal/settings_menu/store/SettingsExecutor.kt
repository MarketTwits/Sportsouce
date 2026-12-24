package com.markettwits.sportsouce.settings.internal.settings_menu.store

import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.markettwits.IntentAction
import com.markettwits.sportsouce.settings.api.api.MutableSettingsRepository
import com.markettwits.sportsouce.settings.internal.settings_menu.component.SettingsOutput
import com.markettwits.sportsouce.settings.internal.settings_menu.components.DATA_AND_CACHE_ITEM_ID
import com.markettwits.sportsouce.settings.internal.settings_menu.components.THEME_SETTINGS_ITEM_ID
import com.markettwits.sportsouce.settings.internal.settings_menu.components.isHapticFeedbackSettingAvailable
import com.markettwits.sportsouce.settings.internal.settings_menu.store.SettingsStore.*
import com.markettwits.version.ApplicationVersionManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class SettingsExecutor(
    private val intentAction: IntentAction,
    private val versionManager: ApplicationVersionManager,
    private val settingsRepository: MutableSettingsRepository,
) : CoroutineExecutor<Intent, Unit, State, Message, Label>() {
    override fun executeIntent(intent: Intent) {
        when (intent) {
            is Intent.SetSeasonalDecorations -> scope.launch {
                dispatch(Message.SeasonalSaveFailed(false))
                try {
                    settingsRepository.updateSettings { it.copy(seasonalDecorations = intent.enabled) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    dispatch(Message.SeasonalSaveFailed(true))
                }
            }
            is Intent.SetVisualEffects -> {
                scope.launch {
                    dispatch(Message.EffectsSaveFailed(false))
                    try {
                        settingsRepository.updateSettings { it.copy(visualEffects = intent.mode) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        dispatch(Message.EffectsSaveFailed(true))
                    }
                }
            }
            is Intent.GoBack -> publish(Label.GoBack)
            is Intent.OnClickItemMenu -> obtainMenu(intent.itemId)
            is Intent.SetHapticFeedbackEnabled -> setHapticFeedback(intent.enabled)
        }
    }

    override fun executeAction(action: Unit) {
        dispatch(Message.CurrentVersion(versionManager.currentDistribution()))
        scope.launch {
            settingsRepository.observeSettings().collect { settings ->
                dispatch(Message.ThemeChanged(settings.theme))
                dispatch(Message.SeasonalDecorationsChanged(settings.seasonalDecorations))
                dispatch(Message.VisualEffectsChanged(settings.visualEffects))
                if (isHapticFeedbackSettingAvailable) {
                    dispatch(Message.HapticFeedbackChanged(settings.hapticFeedbackEnabled))
                }
            }
        }
    }

    private fun setHapticFeedback(enabled: Boolean) {
        if (!isHapticFeedbackSettingAvailable) return
        scope.launch {
            dispatch(Message.HapticFeedbackSaveFailed(false))
            try {
                settingsRepository.updateSettings { it.copy(hapticFeedbackEnabled = enabled) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                dispatch(Message.HapticFeedbackSaveFailed(true))
            }
        }
    }

    private fun obtainMenu(itemId: Int) {
        when (itemId) {
            THEME_SETTINGS_ITEM_ID -> publish(Label.OutPut(SettingsOutput.ChangeTheme))
            DATA_AND_CACHE_ITEM_ID -> publish(Label.OutPut(SettingsOutput.DataAndCache))
            4 -> intentAction.openWebPage(SPORT_SAUCE_GROUP)
            5 -> intentAction.openWebPage(GIT_HUB_WEB_PAGE)
            7 -> publish(Label.OutPut(SettingsOutput.CheckUpdates))
        }
    }
}

private const val GIT_HUB_WEB_PAGE = "https://github.com/MarketTwits"
private const val SPORT_SAUCE_GROUP = "https://t.me/sportsauce"
