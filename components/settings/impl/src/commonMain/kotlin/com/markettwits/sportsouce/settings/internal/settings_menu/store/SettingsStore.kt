package com.markettwits.sportsouce.settings.internal.settings_menu.store

import com.markettwits.sportsouce.settings.api.api.params.VisualEffectsMode
import com.arkivanov.mvikotlin.core.store.Store
import com.markettwits.sportsouce.settings.api.api.params.ColorTheme
import com.markettwits.sportsouce.settings.internal.settings_menu.component.SettingsOutput
import com.markettwits.sportsouce.settings.internal.settings_menu.store.SettingsStore.*
import com.markettwits.version.ApplicationVersion

interface SettingsStore : Store<Intent, State, Label> {
    data class State(
        val version: ApplicationVersion?,
        val theme: ColorTheme = ColorTheme.System,
        val hapticFeedbackEnabled: Boolean? = null,
        val hapticFeedbackSaveFailed: Boolean = false,
        val visualEffects: VisualEffectsMode = VisualEffectsMode.Automatic,
        val seasonalDecorations: Boolean = true,
        val seasonalSaveFailed: Boolean = false,
        val effectsSaveFailed: Boolean = false,
    )

    sealed interface Intent {
        data class SetSeasonalDecorations(val enabled: Boolean) : Intent
        data class SetVisualEffects(val mode: VisualEffectsMode) : Intent
        data object GoBack : Intent
        data class OnClickItemMenu(val itemId: Int) : Intent
        data class SetHapticFeedbackEnabled(val enabled: Boolean) : Intent
    }

    sealed interface Message {
        data class SeasonalDecorationsChanged(val enabled: Boolean) : Message
        data class SeasonalSaveFailed(val failed: Boolean) : Message
        data class VisualEffectsChanged(val mode: VisualEffectsMode) : Message
        data class EffectsSaveFailed(val failed: Boolean) : Message
        data class CurrentVersion(val version: ApplicationVersion) : Message
        data class ThemeChanged(val theme: ColorTheme) : Message
        data class HapticFeedbackChanged(val enabled: Boolean) : Message
        data class HapticFeedbackSaveFailed(val failed: Boolean) : Message
    }

    sealed interface Label {
        data object GoBack : Label
        data class OutPut(val outPut: SettingsOutput) : Label
    }

}
