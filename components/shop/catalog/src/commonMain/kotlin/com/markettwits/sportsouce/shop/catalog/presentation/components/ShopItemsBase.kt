package com.markettwits.sportsouce.shop.catalog.presentation.components

import com.markettwits.core_ui.items.theme.useLightweightWebEffects
import com.markettwits.core_ui.items.theme.SauceMotion
import androidx.compose.animation.core.tween

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.markettwits.core.errors.api.composable.SauceErrorSimpleContent
import com.markettwits.core.errors.api.composable.rememberSauceError
import com.markettwits.core_ui.items.screens.PullToRefreshScreen
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.shop.domain.model.ShopItem
import com.markettwits.core_ui.items.components.navigation.SauceLazyVerticalGrid

@Composable
fun ShopItemsBase(
    modifier: Modifier = Modifier,
    isRefreshing: Boolean,
    items: LazyPagingItems<ShopItem>,
    onClickItem: (ShopItem) -> Unit,
) {
    val refreshError = (items.loadState.refresh as? LoadState.Error)?.error?.rememberSauceError()
    val append = items.loadState.append
    val appendError = (append as? LoadState.Error)?.error?.rememberSauceError()

    PullToRefreshScreen(
        isRefreshing = isRefreshing,
        onRefresh = items::refresh
    ) {
        ShopItemsGrid(modifier) {
            if (refreshError != null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    refreshError.SauceErrorSimpleContent(Modifier, onClickRetry = items::retry)
                }
            }
            items(
                items.itemCount,
                key = items.itemKey { it.id },
                contentType = { "product" },
            ) { index ->
                items[index]?.let { shopItem ->
                    ShopItemCard(
                        modifier = if (useLightweightWebEffects()) Modifier else Modifier.animateItem(
                            fadeInSpec = tween(SauceMotion.feedbackMillis),
                            placementSpec = tween(SauceMotion.feedbackMillis, easing = SauceMotion.feedbackEasing),
                            fadeOutSpec = tween(SauceMotion.feedbackMillis),
                        ),
                        shopItem = shopItem,
                        onItemClick = onClickItem,
                    )
                }
            }
            if (refreshError == null && appendError != null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    appendError.SauceErrorSimpleContent(Modifier, onClickRetry = items::retry)
                }
            }
        }
    }
}

@Composable
internal fun ShopItemsGrid(
    modifier: Modifier,
    content: LazyGridScope.() -> Unit,
) {
    val backgroundColor = SauceTheme.colors.background
    BoxWithConstraints(modifier) {
        val minimumWidth = 160.dp * LocalDensity.current.fontScale.coerceAtMost(1.5f)
        val columns = ((maxWidth - SauceSpacing.large * 2) / minimumWidth).toInt().coerceIn(1, 5)
        SauceLazyVerticalGrid(
            modifier = Modifier.fillMaxSize().background(backgroundColor),
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(SauceSpacing.large),
            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
            content = content,
        )
    }
}
