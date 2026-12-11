package com.markettwits.sportsouce.shop.cart.presentation.cart.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.menu.SauceActionMenu
import com.markettwits.core_ui.items.components.menu.SauceActionMenuItem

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
                add(SauceActionMenuItem("Поделиться", it, icon = Icons.Outlined.Share))
            }
            add(SauceActionMenuItem("Скопировать артикул", onClickCopyArticul, icon = Icons.Outlined.ContentCopy))
            add(SauceActionMenuItem("Удалить", onClickDeleteItem, icon = Icons.Outlined.DeleteOutline, destructive = true))
        },
    )
}
