package com.markettwits.sportsouce.shop.cart.presentation.page.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import com.markettwits.sportsouce.shop.cart.presentation.page.component.ShopCartPageComponent

@Composable
fun ShopCartItemWidget(
    modifier: Modifier = Modifier,
    component: ShopCartPageComponent,
    enabled: Boolean = true,
    available: Boolean = true,
) {
    when (val state = component.state.collectAsState().value) {
        ShopCartPageComponent.State.Empty ->
            ShopCartItemEmpty(
                modifier = modifier,
                onClickAddToCart = component::onClickAddToCart,
                enabled = enabled && available,
                available = available
            )
        is ShopCartPageComponent.State.InCart ->
            ShopCartItemExpanded(
                modifier = modifier,
                countInCart = state.count.toInt(),
                quantity = if (available) state.quantity else 0,
                isIncreaseAvailable = state.isIncreaseAvailable,
                enabled = enabled,
                onClickCart = component::onClickCart,
                onClickRemoveFromCart = component::onClickRemove,
                onClickAddToCart = component::onClickAddToCart
            )
    }
}
