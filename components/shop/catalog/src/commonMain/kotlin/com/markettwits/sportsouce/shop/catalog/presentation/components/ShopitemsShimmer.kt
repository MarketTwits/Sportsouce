package com.markettwits.sportsouce.shop.catalog.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup

@Composable
fun ShopItemsShimmer(modifier: Modifier = Modifier) {
    SauceSkeletonGroup(modifier = modifier, contentDescription = "Загрузка товаров") {
        ShopItemsGrid(Modifier) {
            items(30) { ShopItemShimmer() }
        }
    }
}
