package com.markettwits.sportsouce.settings.internal.settings_menu.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceListGroup

@Composable
fun SettingsMenuList(
    modifier: Modifier = Modifier,
    title: String? = null,
    menuItems: List<SettingsMenuElement>,
    themeRowModifier: Modifier = Modifier,
    onClick: (SettingsMenuElement) -> Unit,
) {
    SauceListGroup(
        modifier = modifier,
        title = title,
    ) {
        menuItems.forEach { element ->
            item {
                SettingsMenuItem(
                    modifier = if (element.id == THEME_SETTINGS_ITEM_ID) themeRowModifier else Modifier,
                    item = element,
                    onClick = { onClick(element) },
                )
            }
        }
    }
}
