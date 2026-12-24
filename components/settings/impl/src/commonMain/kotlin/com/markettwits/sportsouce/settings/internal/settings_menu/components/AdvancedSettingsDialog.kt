package com.markettwits.sportsouce.settings.internal.settings_menu.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.dialog.SauceDialog
import com.markettwits.core_ui.items.components.dialog.SauceDialogContent
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.components.selection.SauceRadioRow
import com.markettwits.core_ui.items.components.selection.SauceSwitchRow
import com.markettwits.core_ui.items.haptics.rememberSauceHaptics
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.settings.api.api.params.VisualEffectsMode

@Composable
internal fun AdvancedSettingsDialog(
    showHaptics: Boolean,
    seasonalDecorations: Boolean,
    seasonalSaveFailed: Boolean,
    onSeasonalChanged: (Boolean) -> Unit,
    effects: VisualEffectsMode,
    effectsSaveFailed: Boolean,
    onEffectsChanged: (VisualEffectsMode) -> Unit,
    hapticFeedbackEnabled: Boolean?,
    hapticFeedbackSaveFailed: Boolean,
    onHapticFeedbackChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val haptics = rememberSauceHaptics()
    val previous = remember { mutableStateOf(hapticFeedbackEnabled) }
    LaunchedEffect(hapticFeedbackEnabled) {
        if (showHaptics && previous.value == false && hapticFeedbackEnabled == true) haptics.selection()
        previous.value = hapticFeedbackEnabled
    }
    val close = { if (choosing) choosing = false else onDismiss() }
    SauceDialog(onDismissRequest = close) {
        key(choosing) {
            SauceDialogContent(
                title = if (choosing) "Визуальные эффекты" else "Дополнительно",
                actions = { SauceButton("Готово", onClick = close) },
            ) {
                if (choosing) {
                    EffectsPreview()
                    Column(Modifier.selectableGroup()) {
                        for (mode in VisualEffectsMode.entries) {
                            SauceRadioRow(
                                label = mode.title,
                                selected = effects == mode,
                                onClick = {
                                    if (effects != mode) {
                                        haptics.selection()
                                        onEffectsChanged(mode)
                                    }
                                },
                            )
                        }
                    }
                    Text(effects.description(), style = MaterialTheme.typography.bodyMedium,
                        color = SauceTheme.colors.textSecondary)
                } else {
                    if (showHaptics) {
                        SauceSwitchRow(
                            label = "Виброотклик",
                            checked = hapticFeedbackEnabled == true,
                            enabled = hapticFeedbackEnabled != null,
                            onCheckedChange = onHapticFeedbackChanged,
                            supportingText = "Лёгкая вибрация при выборе вкладок, фильтров и обновлении списков.",
                        )
                    }
                    SauceSwitchRow(
                        label = "Праздничное оформление",
                        checked = seasonalDecorations,
                        onCheckedChange = onSeasonalChanged,
                        supportingText = "Снег и праздничные огни на Новый год и Хэллоуин.",
                    )
                    SauceActionRow(
                        title = "Визуальные эффекты",
                        subtitle = effects.title,
                        icon = SauceIcons.Sparkles,
                        onClick = { choosing = true },
                    )
                }
                if (if (choosing) effectsSaveFailed else hapticFeedbackSaveFailed || seasonalSaveFailed) {
                    Text("Не удалось сохранить настройку", style = MaterialTheme.typography.bodyMedium,
                        color = SauceTheme.colors.danger.content)
                }
            }
        }
    }
}

private val VisualEffectsMode.title: String get() = when (this) {
    VisualEffectsMode.Automatic -> "Автоматически"
    VisualEffectsMode.Maximum -> "Максимальные"
    VisualEffectsMode.Moderate -> "Умеренные"
    VisualEffectsMode.Minimum -> "Минимальные"
}

@Composable
private fun VisualEffectsMode.description(): String = when (this) {
    VisualEffectsMode.Automatic -> when (LocalSauceEffects.current) {
        SauceEffects.Full -> "Сейчас включены максимальные эффекты. Режим подбирается для устройства."
        SauceEffects.Moderate -> "Сейчас включены умеренные эффекты. Режим подбирается для устройства."
        SauceEffects.Minimal -> "Сейчас эффекты минимальны для экономии ресурсов устройства."
    }
    VisualEffectsMode.Maximum -> "Размытие, блики и преломление света там, где их поддерживает устройство."
    VisualEffectsMode.Moderate -> "Лёгкое размытие без преломления света. Меньше нагрузка на графику."
    VisualEffectsMode.Minimum -> "Непрозрачные панели без размытия и бликов. Самый экономный режим."
}
