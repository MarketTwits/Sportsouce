package com.markettwits.sportsouce.settings.internal.data_cache

import com.markettwits.core_ui.items.haptics.rememberSauceHaptics

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.dialog.SauceDialog
import com.markettwits.core_ui.items.components.dialog.SauceDialogContent
import com.markettwits.core_ui.items.components.selection.SauceRadioRow
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.settings.api.api.params.ImageCacheSize

@Composable
internal fun ImageCacheSizeDialog(
    current: ImageCacheSize,
    onDismiss: () -> Unit,
    onSave: (ImageCacheSize) -> Unit,
) {
    var selection by rememberSaveable(current) { mutableStateOf(current) }
    val haptics = rememberSauceHaptics()
    SauceDialog(onDismissRequest = onDismiss) {
        SauceDialogContent(
            title = "Лимит кэша изображений",
            actions = {
                SauceButton("Сохранить", onClick = { haptics.selection(); onSave(selection) }, enabled = selection != current)
                SauceButton("Отмена", onDismiss, variant = SauceButtonVariant.Text)
            },
        ) {
            Text(
                text = "Когда кэш достигнет лимита, приложение будет удалять изображения, которые дольше всего не открывали.",
                style = MaterialTheme.typography.bodyMedium,
                color = SauceTheme.colors.textSecondary,
            )
            Column(Modifier.selectableGroup()) {
                for (option in ImageCacheSize.entries) {
                    SauceRadioRow(
                        label = formatCacheBytes(option.bytes),
                        selected = selection == option,
                        onClick = { selection = option },
                    )
                }
            }
        }
    }
}

@Composable
internal fun ClearCacheDialog(onDismiss: () -> Unit, onClear: () -> Unit) {
    SauceDialog(onDismissRequest = onDismiss) {
        SauceDialogContent(
            title = "Очистить кэш?",
            actions = {
                SauceButton("Очистить", onClear, variant = SauceButtonVariant.Destructive)
                SauceButton("Отмена", onDismiss, variant = SauceButtonVariant.Text)
            },
        ) {
            Text(
                text = "Изображения и временные данные загрузятся снова при следующем открытии.",
                style = MaterialTheme.typography.bodyMedium,
                color = SauceTheme.colors.textSecondary,
            )
        }
    }
}
