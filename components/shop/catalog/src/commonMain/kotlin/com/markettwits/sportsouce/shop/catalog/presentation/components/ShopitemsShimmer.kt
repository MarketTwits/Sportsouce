package com.markettwits.sportsouce.shop.catalog.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun ShopItemsShimmer(modifier: Modifier = Modifier) {
    ShopItemsGrid(modifier) {
        items(30) {
            ShopItemShimmer()
        }
    }
}
