package com.markettwits.sportsouce.settings.internal.settings_menu.components

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf

import com.markettwits.core_ui.items.haptics.rememberSauceHaptics

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.dialog.SauceDialog
import com.markettwits.core_ui.items.components.dialog.SauceDialogContent
import com.markettwits.core_ui.items.components.selection.SauceSwitchRow
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
internal fun AdvancedSettingsDialog(
    hapticFeedbackEnabled: Boolean?,
    hapticFeedbackSaveFailed: Boolean,
    onHapticFeedbackChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberSauceHaptics()
    val previous = remember { mutableStateOf(hapticFeedbackEnabled) }
    LaunchedEffect(hapticFeedbackEnabled) {
        if (previous.value == false && hapticFeedbackEnabled == true) haptics.selection()
        previous.value = hapticFeedbackEnabled
    }
    SauceDialog(onDismissRequest = onDismiss) {
        SauceDialogContent(
            title = "Дополнительно",
            actions = { SauceButton("Готово", onClick = onDismiss) },
        ) {
            SauceSwitchRow(
                label = "Виброотклик",
                checked = hapticFeedbackEnabled == true,
                enabled = hapticFeedbackEnabled != null,
                onCheckedChange = onHapticFeedbackChanged,
                supportingText = "Лёгкая вибрация при выборе вкладок, фильтров и обновлении списков.",
            )
            if (hapticFeedbackSaveFailed) {
                Text(
                    text = "Не удалось сохранить настройку",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SauceTheme.colors.danger.content,
                )
            }
        }
    }
}
