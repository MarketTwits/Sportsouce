package com.markettwits.sportsouce.shop.catalog.presentation.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.core.errors.api.composable.rememberSauceError
import com.markettwits.core.paging.fold
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.sportsouce.shop.domain.model.ShopItem


@Composable
fun ShopItemsContent(
    modifier: Modifier = Modifier,
    items: LazyPagingItems<ShopItem>,
    onClickItem: (ShopItem) -> Unit
) {
    items.fold(
        onLoading = { ShopItemsShimmer(modifier = modifier) },
        onException = {
            it.rememberSauceError().SauceErrorScreen(modifier = modifier.fillMaxSize(), onClickRetry = items::retry)
        },
        onSuccess = { isRefreshing ->
            ShopItemsBase(
                modifier = modifier,
                isRefreshing = isRefreshing,
                items = items,
                onClickItem = onClickItem,
            )
        },
        onEmpty = {
            SauceEmptyState(
                modifier = modifier.fillMaxSize().sauceVerticalScroll(rememberScrollState()),
                title = "Товары не найдены",
                description = "Попробуйте другой запрос или измените фильтры.",
                illustration = SauceEmptyIllustration.Search,
            )
        },
        keepLoadedItemsOnRefreshError = true,
    )
}
