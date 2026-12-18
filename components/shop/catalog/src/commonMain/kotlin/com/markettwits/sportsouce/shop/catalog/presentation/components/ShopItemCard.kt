package com.markettwits.sportsouce.shop.catalog.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.sportsouce.shop.item.presentation.components.ShopProductCard
import com.markettwits.sportsouce.shop.domain.model.ShopItem

@Composable
fun ShopItemCard(modifier: Modifier = Modifier, shopItem: ShopItem, onItemClick: (ShopItem) -> Unit) {
    ShopProductCard(modifier, shopItem, onItemClick)
}
