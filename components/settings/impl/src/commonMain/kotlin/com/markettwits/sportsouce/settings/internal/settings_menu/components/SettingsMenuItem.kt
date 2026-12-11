package com.markettwits.sportsouce.settings.internal.settings_menu.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceActionRow

@Composable
fun SettingsMenuItem(
    modifier: Modifier = Modifier,
    item: SettingsMenuElement,
    onClick: () -> Unit = {},
) {
    SauceActionRow(
        title = item.title,
        onClick = onClick,
        modifier = modifier,
        icon = item.icon,
        value = (item as? SettingsMenuElement.WithDescription)?.description,
    )
}