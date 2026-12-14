package com.markettwits.sportsouce.settings.internal.change_theme.components


import com.markettwits.core_ui.items.haptics.rememberSauceHaptics

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.dialog.SauceDialog
import com.markettwits.core_ui.items.components.dialog.SauceDialogContent
import com.markettwits.core_ui.items.components.selection.SauceRadioRow

@Composable
fun ChangeThemeDialog(
    onDismissRequest: () -> Unit,
    items: List<ColorThemeUi>,
    onClick: (ColorThemeUi) -> Unit,
) {
    val haptics = rememberSauceHaptics()
    SauceDialog(onDismissRequest) {
        SauceDialogContent(
            title = "Выбор темы",
            actions = {
                SauceButton("Отмена", onDismissRequest, variant = SauceButtonVariant.Text)
            },
        ) {
            Column(Modifier.selectableGroup()) {
                for (item in items) {
                    SauceRadioRow(
                        label = item.title,
                        selected = item.checked,
                        onClick = {
                            if (!item.checked) haptics.selection()
                            onClick(item)
                        },
                    )
                }
            }
        }
    }
}
