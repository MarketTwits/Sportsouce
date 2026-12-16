package com.markettwits.sportsouce.settings.internal.change_theme.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.dialog.SauceDialog
import com.markettwits.core_ui.items.components.dialog.SauceDialogContent
import com.markettwits.core_ui.items.components.selection.SauceRadioRow
import com.markettwits.core_ui.items.haptics.rememberSauceHaptics
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing

@Composable
fun ChangeThemeDialog(
    onDismissRequest: () -> Unit,
    items: List<ColorThemeUi>,
    onOrigin: (Offset?) -> Unit = {},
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
                val inset = with(LocalDensity.current) { (SauceSpacing.small + SauceSizes.icon / 2).toPx() }
                val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                for (item in items) {
                    val coordinates = remember(item.theme) { mutableStateOf<LayoutCoordinates?>(null) }
                    SauceRadioRow(
                        modifier = Modifier.onGloballyPositioned { coordinates.value = it },
                        label = item.title,
                        selected = item.checked,
                        onClick = {
                            if (!item.checked) haptics.selection()
                            // The dialog can be in its own window. Resolve the marker on screen at click time.
                            onOrigin(coordinates.value?.takeIf { it.isAttached }?.let { row ->
                                val x = if (rtl) row.size.width - inset else inset
                                row.localToScreen(Offset(x, row.size.height / 2f)).takeIf { it.isSpecified }
                            })
                            onClick(item)
                        },
                    )
                }
            }
        }
    }
}
