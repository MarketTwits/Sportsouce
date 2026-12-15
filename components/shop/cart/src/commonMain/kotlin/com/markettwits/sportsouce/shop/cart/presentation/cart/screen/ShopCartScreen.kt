package com.markettwits.sportsouce.shop.cart.presentation.cart.screen

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState
import com.markettwits.core_ui.items.components.list.SauceStateAction
import com.markettwits.core_ui.items.components.navigation.SauceActionFooter
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn as LazyColumn
import com.markettwits.core_ui.items.components.topbar.SauceScaffold as Scaffold
import com.markettwits.core_ui.items.components.topbar.TopBarBase
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.sportsouce.shop.cart.presentation.cart.component.ShopCartComponent
import com.markettwits.sportsouce.shop.cart.presentation.cart.components.CreateOrderButton
import com.markettwits.sportsouce.shop.cart.presentation.cart.components.ShopCartItems

@Composable
fun ShopCartScreen(
    modifier: Modifier = Modifier,
    component: ShopCartComponent
) {

    val state by component.state.collectAsState()

    Scaffold(
        modifier = modifier,
        topBar = {
            TopBarBase(title = "Корзина", goBack = component::onClickGoBack)
        },
        bottomBar = {
            if (state.items.isNotEmpty()) SauceActionFooter {
                AdaptivePane(fillHeight = false) {
                    CreateOrderButton(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        onClickCreateOrder = component::onClickCreateOrder,
                        onClickGoAuth = component::onClickGoAuth,
                        isAvailable = state.isAvailable,
                    )
                }
            }
        },
    ) { paddingValues ->
        AdaptivePane {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(paddingValues).consumeWindowInsets(paddingValues),
                contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ShopCartItems(
                    items = state.items,
                    onClickDecrease = component::onClickDecrease,
                    onClickIncrease = component::onClickIncrease,
                    onClickItem = component::onClickShopCartItem,
                    onClickDelete = component::onClickDelete
                )
                if (state.items.isEmpty()) item {
                    SauceEmptyState(
                        title = "Корзина пуста",
                        description = "Добавьте товары из каталога",
                        illustration = SauceEmptyIllustration.Orders,
                        primaryAction = SauceStateAction("Продолжить покупки", component::onClickGoBack, SauceButtonVariant.Primary),
                    )
                }
            }
        }
    }
}
