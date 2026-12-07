package com.markettwits.sportsouce.shop.catalog.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.core.errors.api.composable.rememberSauceError
import com.markettwits.core.paging.fold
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
            Box(modifier = Modifier.fillMaxSize()) {
                Text(
                    modifier = Modifier.align(Alignment.Center),
                    text = "По вашему запросу не были найдены данные",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        },
        keepLoadedItemsOnRefreshError = true,
    )
}
