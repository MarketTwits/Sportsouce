package com.markettwits.sportsouce.shop.cart.presentation.cart.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.menu.SauceActionMenu
import com.markettwits.core_ui.items.components.menu.SauceActionMenuItem
import com.markettwits.core_ui.items.icons.SauceIcons

@Composable
internal fun ShopCartDropDownMenu(
    modifier: Modifier = Modifier,
    expanded: Boolean,
    onClickDismiss: () -> Unit,
    onClickDeleteItem: () -> Unit,
    onClickShare: (() -> Unit)?,
    onClickCopyArticul: () -> Unit,
) {
    SauceActionMenu(
        expanded = expanded,
        onDismissRequest = onClickDismiss,
        modifier = modifier,
        items = buildList {
            onClickShare?.let {
                add(SauceActionMenuItem("Поделиться", it, icon = SauceIcons.Share))
            }
            add(SauceActionMenuItem("Скопировать артикул", onClickCopyArticul, icon = SauceIcons.Copy))
            add(SauceActionMenuItem("Удалить", onClickDeleteItem, icon = SauceIcons.Delete, destructive = true))
        },
    )
}
