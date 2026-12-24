package com.markettwits.sportsouce.starts.starts.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.toolbar.CollapsingToolbarScaffoldState
import com.markettwits.core_ui.items.seasonal.SeasonalAtmosphere
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markettwits.core.errors.api.composable.SauceErrorNotice
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.navigation.ObserveTabReselect
import com.markettwits.core_ui.items.components.navigation.SauceLazyVerticalGrid
import com.markettwits.core_ui.items.components.progress.SauceSkeletonRegion
import com.markettwits.core_ui.items.image.rememberPosterViewport
import com.markettwits.core_ui.items.theme.LocalWebRendering
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.starts.common.presentation.StartCardSkeleton
import com.markettwits.sportsouce.starts.common.presentation.StartCardPadding
import com.markettwits.sportsouce.starts.common.presentation.StartCardV2
import com.markettwits.sportsouce.starts.starts.domain.StartsRepository
import com.markettwits.sportsouce.starts.starts.presentation.component.StartsTabUiState
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
internal fun StartsScreenList(
    modifier: Modifier = Modifier,
    page: Int,
    topContentPadding: Dp = 0.dp,
    isActiveTab: Boolean = true,
    toolbar: CollapsingToolbarScaffoldState? = null,
    state: StartsTabUiState,
    onClickItem: (StartsListItem) -> Unit,
    onClickRetry: () -> Unit,
    onLoadNext: () -> Unit,
    onConfigure: () -> Unit = {},
) {
    val personal = page == StartsRepository.PERSONAL_PAGE
    val filter = state.personalFilter
    // The pager can compose adjacent tabs before their first request starts.
    if (!state.isInitialized && state.items.isEmpty() && state.error == null && !state.isLoading) return

    val uriHandler = LocalUriHandler.current
    val gridState = key(filter) { rememberLazyGridState() }
    val posters = rememberPosterViewport(gridState, isActiveTab, itemVerticalPadding = StartCardPadding)

    ObserveTabReselect(enabled = isActiveTab) {
        if (gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0) {
            gridState.animateScrollToItem(0)
        }
    }


    ObservePagination(
        state = gridState,
        itemCount = state.items.size,
        enabled = isActiveTab && state.items.isNotEmpty() && state.error == null && state.appendError == null &&
            !state.isLoading && !state.isAppending && !state.endReached,
        onLoadNext = onLoadNext,
    )

    val initialError = state.error?.takeIf { state.items.isEmpty() }
    val loading = state.isLoading && state.items.isEmpty() && initialError == null && !state.endReached
    val showMessage = state.items.isEmpty() && !loading
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = (maxWidth / 380.dp).toInt().coerceIn(1, 3)
        val emptyHeight = if (showMessage) {
            // Center the whole message in the window, balancing the toolbar, tabs and filter above it.
            // This is a minimum only, so large text and short viewports can still scroll.
            val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
            val summaryHeight = if (filter == null) 0.dp else SauceSizes.touchTarget + SauceSpacing.extraSmall * 2
            val available = (maxHeight - topContentPadding - summaryHeight).coerceAtLeast(0.dp)
            (available * 2 - windowHeight).coerceIn(0.dp, available)
        } else 0.dp
        SauceSkeletonRegion(active = loading, contentDescription = "Загрузка стартов", requestKey = page) { reveal ->
            // On web the empty grid competes with the first frame of the tab slide.
            // Keep the filter interactive and show results or errors on their very first frame.
            if (loading && reveal == null && filter == null && LocalWebRendering.current) {
                return@SauceSkeletonRegion
            }
            SauceLazyVerticalGrid(
                scrollToTop = true,
                modifier = Modifier.fillMaxSize(),
                state = gridState,
                userScrollEnabled = !loading,
                contentPadding = PaddingValues(top = topContentPadding),
                columns = GridCells.Fixed(columns),
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.Top
            ) {
                if (filter != null) {
                    item(key = "personal-filter", span = { GridItemSpan(maxLineSpan) }) {
                        Box { PersonalFilterSummary(filter, onConfigure) }
                    }
                }
                if (showMessage) {
                    item(key = "empty-$page", span = { GridItemSpan(maxLineSpan) }) {
                        val content = Modifier.fillMaxWidth().heightIn(min = emptyHeight)
                        if (initialError != null) {
                            initialError.SauceErrorNotice(
                                modifier = content,
                                onClickRetry = onClickRetry,
                                retryEnabled = !state.isLoading,
                                showSupportAction = true,
                                retryVariant = SauceButtonVariant.Primary,
                            )
                        } else if (personal) {
                            PersonalStartsEmpty(filter != null, onConfigure, content)
                        } else {
                            StartsEmptyCard(page, onClickRetry, content)
                        }
                    }
                }
                if (!showMessage && page == StartsRepository.DEFAULT_STARTS_PAGE) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        StartsChatCard(
                            onClick = {
                                uriHandler.openUri("https://t.me/sportsaucechat")
                            }
                        )
                    }
                }

                if (reveal != null) {
                    items(columns * 8, key = { "placeholder-$it" }, contentType = { "placeholder" }) { StartCardSkeleton(reveal) }
                }
                state.error?.takeUnless { showMessage }?.let { refreshError ->
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        refreshError.SauceErrorNotice(
                            modifier = Modifier.padding(
                                horizontal = SauceSpacing.medium,
                                vertical = SauceSpacing.small,
                            ),
                            title = "Не удалось обновить список стартов",
                            retryEnabled = !state.isLoading,
                            onClickRetry = onClickRetry,
                            compact = true,
                        )
                    }
                }

                itemsIndexed(state.items, key = { _, item -> item.id }, contentType = { _, _ -> "start" }) { index, start ->
                    posters.Item(state.items, index, key = { it.id }) {
                        StartCardV2(
                            start = start,
                            posterList = "starts-$page",
                            onItemClick = onClickItem
                        )
                    }
                }
                state.appendError?.let { error ->
                    item(key = "append-error", span = { GridItemSpan(maxLineSpan) }) {
                        error.SauceErrorNotice(
                            title = "Не удалось загрузить следующие старты",
                            compact = true,
                            retryEnabled = !state.isAppending && !state.isLoading,
                            onClickRetry = onLoadNext,
                        )
                    }
                }
            }
        }
        if (isActiveTab && toolbar != null && state.items.isNotEmpty()) {
            SeasonalAtmosphere(toolbar, Modifier.padding(top = topContentPadding)) { gridState.isScrollInProgress }
        }
    }
}

@Composable
private fun ObservePagination(
    state: LazyGridState,
    itemCount: Int,
    enabled: Boolean,
    onLoadNext: () -> Unit,
) {
    LaunchedEffect(state, itemCount, enabled) {
        if (!enabled) return@LaunchedEffect

        snapshotFlow { state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .distinctUntilChanged()
            .collect { lastVisibleIndex ->
                if (lastVisibleIndex >= itemCount - 4) {
                    onLoadNext()
                }
            }
    }
}
