package com.markettwits.sportsouce.settings.internal.settings_menu.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.markettwits.sportsouce.settings.internal.settings_menu.store.SettingsStore.Message
import com.markettwits.sportsouce.settings.internal.settings_menu.store.SettingsStore.State

object SettingsReducer : Reducer<State, Message> {
    override fun State.reduce(msg: Message): State {
        return when (msg) {
            is Message.SeasonalDecorationsChanged -> copy(seasonalDecorations = msg.enabled)
            is Message.SeasonalSaveFailed -> copy(seasonalSaveFailed = msg.failed)
            is Message.VisualEffectsChanged -> copy(visualEffects = msg.mode)
            is Message.EffectsSaveFailed -> copy(effectsSaveFailed = msg.failed)
            is Message.CurrentVersion -> copy(version = msg.version)
            is Message.ThemeChanged -> copy(theme = msg.theme)
            is Message.HapticFeedbackChanged -> copy(hapticFeedbackEnabled = msg.enabled)
            is Message.HapticFeedbackSaveFailed -> copy(hapticFeedbackSaveFailed = msg.failed)
        }
    }
}
