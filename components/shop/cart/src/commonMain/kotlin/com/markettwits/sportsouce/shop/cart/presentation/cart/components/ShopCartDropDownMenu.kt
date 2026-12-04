package com.markettwits.sportsouce.shop.cart.presentation.cart.components

import com.markettwits.core_ui.items.theme.SauceTheme

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun ShopCartDropDownMenu(
    modifier: Modifier = Modifier,
    expanded : Boolean,
    onClickDismiss : () -> Unit,
    onClickDeleteItem : () -> Unit,
    onClickShare: (() -> Unit)?,
    onClickCopyArticul : () -> Unit,
) {
    ShopItemsOptionMenu(
        modifier = modifier,
        isShow = expanded,
        items = buildList {
            onClickShare?.let { add(ShopCartDropDownMenuItem(it, "Поделиться", true)) }
            add(ShopCartDropDownMenuItem(onClickCopyArticul, "Скопировать артикул", true))
            add(ShopCartDropDownMenuItem(onClickDeleteItem, "Удалить", false))
        },
        onDismiss = onClickDismiss
    )
}


@Composable
private fun ShopItemsOptionMenu(
    modifier: Modifier = Modifier,
    isShow : Boolean,
    items: List<ShopCartDropDownMenuItem>,
    onDismiss : () -> Unit
){
    DropdownMenu(
        modifier = modifier,
        expanded = isShow,
        onDismissRequest = onDismiss,
        containerColor = SauceTheme.colors.background,
        content = {
            items.forEach {
                DropdownMenuItem(text = {
                    Text(
                        modifier = Modifier
                            .padding(2.dp)
                            .animateContentSize(),
                        text = it.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (it.isBase) SauceTheme.colors.textPrimary else SauceTheme.colors.danger.content
                    )
                }, onClick = {
                    it.action()
                    onDismiss()
                })
            }
        }
    )
}



@Immutable
private data class ShopCartDropDownMenuItem(
    val action : () -> Unit,
    val title : String,
    val isBase : Boolean
)
