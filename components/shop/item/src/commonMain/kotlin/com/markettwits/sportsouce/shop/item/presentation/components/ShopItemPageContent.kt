package com.markettwits.sportsouce.shop.item.presentation.components

import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import com.markettwits.core_ui.items.components.progress.SauceSkeletonLine
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.window.currentWindowSizeClass
import com.markettwits.core_ui.items.window.isLarge
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.components.buttons.BackFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.shop.item.presentation.store.ShopItemPageStore

@Composable
internal fun ShopItemPageContent(
    state: ShopItemPageStore.State,
    onClickOption: (String) -> Unit,
    onClickRetry: () -> Unit,
    onClickGoBack: () -> Unit,
    onClickAddToFavorite: () -> Unit,
    onClickShare: () -> Unit,
    onClickItem: (com.markettwits.sportsouce.shop.domain.model.ShopItem) -> Unit,
    cartContent: @Composable (Modifier) -> Unit,
) {
    val error = state.error
    if (error != null && state.shopItem == null) {
        error.SauceErrorScreen(
            onClickRetry = onClickRetry,
            onClickGoBack = onClickGoBack,
        )
    }
    if (state.isLoading && state.shopItem == null && error == null) {
        ShopProductSkeleton(onClickGoBack)
    }
    if (state.shopItem != null) {
        ShopItemProductScreen(
            item = state.shopItem,
            options = state.shopItemOptions,
            isLoading = state.isLoading,
            error = error,
            similarProducts = state.similarProducts,
            onClickOption = onClickOption,
            onClickGoBack = onClickGoBack,
            onRefresh = onClickRetry,
            onClickAddToFavorite = onClickAddToFavorite,
            onClickShare = onClickShare,
            onClickItem = onClickItem,
            cartContent = cartContent
        )
    }
}


@Composable
private fun ShopProductSkeleton(back: () -> Unit) {
    val wide = currentWindowSizeClass().isLarge
    val safeTop = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()
    AdaptivePane {
        Box(Modifier.fillMaxSize()) {
            SauceSkeletonGroup(contentDescription = "Загрузка товара") {
                if (wide) {
                    Row(Modifier.fillMaxWidth().padding(top = safeTop + SauceSpacing.extraLarge)) {
                        SauceSkeleton(Modifier.weight(1.5f).aspectRatio(1f), SauceShapes.card)
                        ProductDetailsSkeleton(Modifier.weight(2f))
                    }
                } else {
                    Column {
                        SauceSkeleton(
                            Modifier.fillMaxWidth().height(ShopItemPhotoHeight + safeTop + SauceSpacing.small)
                                .background(SauceTheme.colors.surfaceSubtle),
                            shape = RectangleShape,
                        )
                        ProductDetailsSkeleton(Modifier.fillMaxWidth())
                    }
                }
            }
            BackFloatingActionButton(back = back)
        }
    }
}

@Composable
private fun ProductDetailsSkeleton(modifier: Modifier) {
    val type = MaterialTheme.typography
    Column(modifier.padding(horizontal = SauceSpacing.large).padding(top = SauceSpacing.medium)) {
        SauceSkeletonLine(type.titleMedium, Modifier.fillMaxWidth(.9f))
        SauceSkeletonLine(type.titleMedium, Modifier.fillMaxWidth(.56f))
        Spacer(Modifier.height(SauceSpacing.small))
        SauceSkeletonLine(type.titleMedium, Modifier.fillMaxWidth(.3f))
        Spacer(Modifier.height(SauceSpacing.medium))
        SauceSkeletonLine(type.titleSmall, Modifier.fillMaxWidth(.4f))
        Spacer(Modifier.height(SauceSpacing.large))
        Row(horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
            repeat(3) { SauceSkeleton(Modifier.weight(1f).height(SauceSpacing.section), SauceShapes.button) }
        }
    }
}
