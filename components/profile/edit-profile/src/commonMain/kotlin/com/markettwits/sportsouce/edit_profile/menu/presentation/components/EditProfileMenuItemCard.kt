package com.markettwits.sportsouce.edit_profile.menu.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceListGroup
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.sportsouce.edit_profile.menu.presentation.component.EditProfileMenuComponentComponent.OutPut

private data class MenuSection(
    val title: String? = null,
    val items: List<MenuItem.Base>,
)

@Composable
fun EditProfileMenu(modifier: Modifier = Modifier, menu: List<MenuItem>, onClickItem: (OutPut) -> Unit) {
    val sections = buildList {
        var currentTitle: String? = null
        var currentItems = mutableListOf<MenuItem.Base>()
        for (entry in menu) {
            when (entry) {
                is MenuItem.Header -> {
                    if (currentItems.isNotEmpty()) {
                        add(MenuSection(currentTitle, currentItems))
                        currentItems = mutableListOf()
                    }
                    currentTitle = entry.title
                }
                is MenuItem.Base -> currentItems += entry
            }
        }
        if (currentItems.isNotEmpty()) add(MenuSection(currentTitle, currentItems))
    }
    when (sections.size) {
        0 -> Unit
        1 -> {
            val section = sections.single()
            SauceListGroup(modifier = modifier, title = section.title) {
                section.items.forEach { item ->
                    item { EditProfileMenuItemCard(item, onClickItem) }
                }
            }
        }
        else -> Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraLarge),
        ) {
            sections.forEach { section ->
                SauceListGroup(title = section.title) {
                    section.items.forEach { item ->
                        item { EditProfileMenuItemCard(item, onClickItem) }
                    }
                }
            }
        }
    }
}
