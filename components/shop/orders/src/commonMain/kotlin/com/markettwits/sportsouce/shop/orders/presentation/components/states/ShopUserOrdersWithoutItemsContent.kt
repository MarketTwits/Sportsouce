package com.markettwits.sportsouce.shop.orders.presentation.components.states

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState

@Composable
internal fun ShopUserOrdersWithoutItemsContent(modifier: Modifier = Modifier) {
    SauceEmptyState(
        modifier = modifier,
        title = "У вас пока нет заказов",
        description = "Здесь появятся ваши покупки в магазине",
        illustration = SauceEmptyIllustration.Orders,
    )
}
