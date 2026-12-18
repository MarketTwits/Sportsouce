package com.markettwits.sportsouce.shop.orders.presentation.components.states

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.markettwits.core.errors.api.composable.SauceErrorNotice
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.sportsouce.shop.orders.domain.models.ShopUserOrder

@Composable
internal fun ShopUserOrdersItemsContent(
    modifier: Modifier = Modifier,
    paddingValues: PaddingValues,
    isSuccess : Boolean,
    items : List<ShopUserOrder>,
    refreshError: SauceError? = null,
    onClickRetry: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize().padding(paddingValues).consumeWindowInsets(paddingValues)
            .sauceVerticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        if (refreshError != null && items.isNotEmpty()) {
            refreshError.SauceErrorNotice(
                title = "Не удалось обновить заказы",
                retryLabel = "Повторить попытку",
                onClickRetry = onClickRetry,
                compact = true,
            )
        }
        if (isSuccess) {
            if (items.isNotEmpty()) {
                ShopUserOrdersWithItemsContent(items = items)
            } else {
                ShopUserOrdersWithoutItemsContent()
            }
        }
    }
}
