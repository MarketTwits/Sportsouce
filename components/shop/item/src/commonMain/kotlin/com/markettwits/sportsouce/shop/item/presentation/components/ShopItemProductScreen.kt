package com.markettwits.sportsouce.shop.item.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import com.markettwits.core_ui.items.components.topbar.SauceScaffold as Scaffold
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn as LazyColumn
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import androidx.compose.ui.unit.dp
import androidx.paging.PagingData
import androidx.paging.filter
import androidx.paging.compose.collectAsLazyPagingItems
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core.errors.api.throwable.mapToString
import com.markettwits.core_ui.items.components.buttons.rememberSauceFloatingActionGlass
import com.markettwits.core_ui.items.components.buttons.sauceFloatingActionCenterY
import com.markettwits.core_ui.items.components.snackbar.SauceSnackbarHost
import com.markettwits.core_ui.items.components.snackbar.SauceSnackbarTone
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.screens.PullToRefreshScreen
import com.markettwits.core_ui.items.window.currentWindowSizeClass
import com.markettwits.core_ui.items.window.isLarge
import com.markettwits.sportsouce.shop.domain.model.ShopItem
import com.markettwits.sportsouce.shop.item.domain.models.ShopExtraOptions
import com.markettwits.sportsouce.shop.item.presentation.components.panes.ShopItemCompactPane
import com.markettwits.sportsouce.shop.item.presentation.components.panes.ShopItemLargePane
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import com.markettwits.core_ui.items.extensions.showSauceSnackbar

@Composable
internal fun ShopItemProductScreen(
    item: ShopItem,
    options: List<ShopExtraOptions>,
    isLoading: Boolean,
    error: SauceError?,
    similarProducts: Flow<PagingData<ShopItem>>,
    onClickOption: (String) -> Unit,
    onClickGoBack: () -> Unit,
    onRefresh: () -> Unit,
    onClickAddToFavorite: () -> Unit,
    onClickShare: () -> Unit,
    onClickItem: (ShopItem) -> Unit,
    cartContent: @Composable (Modifier) -> Unit,
) {

    val isLarge = currentWindowSizeClass().isLarge
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(error) {
        if (error != null) {
            val result = snackbar.showSauceSnackbar(
                message = error.mapToString(),
                tone = SauceSnackbarTone.Error,
                duration = SnackbarDuration.Indefinite,
                actionLabel = "Повторить",
            )
            if (result == SnackbarResult.ActionPerformed) onRefresh()
        }
    }

    AdaptivePane {
        val safeTopPadding = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()
        val background = SauceTheme.colors.background
        val galleryTopPadding = safeTopPadding + SauceSpacing.small
        val actionCenter = sauceFloatingActionCenterY()
        val listState = rememberLazyListState()
        val galleryBackdrop = rememberHazeState()
        val galleryHeightPx = with(LocalDensity.current) { (ShopItemPhotoHeight + galleryTopPadding).roundToPx() }
        val galleryBottom = remember(listState, galleryHeightPx, isLarge) {
            {
                if (!isLarge && listState.firstVisibleItemIndex == 0) {
                    galleryHeightPx - listState.firstVisibleItemScrollOffset
                } else {
                    0
                }
            }
        }
        val galleryAtStatusBar by remember(galleryBottom) { derivedStateOf { galleryBottom() > 0 } }
        val glass = rememberSauceFloatingActionGlass(
            backdrop = galleryBackdrop,
            tint = SauceTheme.colors.surfaceSubtle.copy(alpha = .66f),
            backdropBottom = galleryBottom,
        )
        PullToRefreshScreen(
            isRefreshing = isLoading,
            onRefresh = onRefresh,
            indicatorCenterY = actionCenter,
            floatingGlass = { glass },
        ) {
            Scaffold(
                snackbarHost = { SauceSnackbarHost(snackbar) },
                bottomBar = {
                    if (!isLarge)
                        cartContent(Modifier.fillMaxWidth())
                },
                containerColor = background
            ) { paddingValues ->
                val productId = item.id
                val similarItems = remember(similarProducts, productId) {
                    similarProducts.map { page -> page.filter { it.id != productId } }
                }.collectAsLazyPagingItems()
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val columns = shopProductColumns(maxWidth, LocalDensity.current.fontScale, maxColumns = 4)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = paddingValues.calculateBottomPadding()),
                        state = listState,
                        contentPadding = PaddingValues(top = if (isLarge) actionCenter * 2 - safeTopPadding else 0.dp),
                    ) {
                        item {
                            if (isLarge) {
                                ShopItemLargePane(
                                    item = item,
                                    options = options,
                                    cartContent = cartContent,
                                    onClickOption = onClickOption
                                )
                            } else {
                                ShopItemCompactPane(
                                    item = item,
                                    options = options,
                                    galleryTopPadding = galleryTopPadding,
                                    galleryAtStatusBar = galleryAtStatusBar,
                                    galleryModifier = Modifier.hazeSource(galleryBackdrop),
                                    onClickOption = onClickOption
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        similarProductsItems(
                            items = similarItems,
                            columns = columns,
                            onClickItem = onClickItem
                        )

                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
                ShopItemActionRow(
                    modifier = Modifier.fillMaxWidth().drawBehind {
                        // Only the photo may extend behind the system bar and floating controls.
                        val top = galleryBottom().toFloat().coerceIn(0f, size.height)
                        if (top < size.height) {
                            drawRect(background, Offset(0f, top), Size(size.width, size.height - top))
                        }
                    },
                    glass = glass,
                    onClickGoBack = onClickGoBack,
                    onClickShare = onClickShare.takeIf { item.fullPathUrl.isNotBlank() }
                )
            }
        }
    }
}
