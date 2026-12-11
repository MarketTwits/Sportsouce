package com.markettwits.sportsouce.starts.starts.presentation.components

import com.markettwits.core_ui.items.components.navigation.SauceLazyVerticalGrid as LazyVerticalGrid

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markettwits.core.errors.api.composable.SauceErrorNotice
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.core_ui.items.components.buttons.ScrollToTopBabButton
import com.markettwits.core_ui.items.components.buttons.rememberScrollToTopVisibility
import com.markettwits.core_ui.items.components.navigation.ObserveTabReselect
import com.markettwits.core_ui.items.components.progress.SauceListPlaceholder
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.core_ui.items.components.progress.SauceSkeletonVariant
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.starts.common.presentation.StartCardV2
import com.markettwits.sportsouce.starts.starts.presentation.component.StartsTabUiState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@Composable
internal fun StartsScreenList(
    modifier: Modifier = Modifier,
    page: Int,
    topContentPadding: Dp = 0.dp,
    isActiveTab: Boolean = true,
    state: StartsTabUiState,
    onClickItem: (StartsListItem) -> Unit,
    onClickRetry: () -> Unit,
    onLoadNext: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    ObserveTabReselect(enabled = isActiveTab) {
        if (gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0) {
            gridState.animateScrollToItem(0)
        }
    }

    val showScrollToTop = rememberScrollToTopVisibility(
        scrolledPastThreshold = gridState.firstVisibleItemIndex >= 4,
        isScrollInProgress = gridState.isScrollInProgress,
    )

    ObservePagination(
        state = gridState,
        itemCount = state.items.size,
        enabled = state.items.isNotEmpty() && !state.isLoading && !state.isAppending && !state.endReached,
        onLoadNext = onLoadNext,
    )

    when {
        state.isLoading && state.items.isEmpty() -> {
            SauceSkeletonGroup(
                modifier = modifier
                    .fillMaxSize()
                    .padding(top = topContentPadding),
                contentDescription = "Загрузка стартов",
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = SauceSpacing.medium, vertical = SauceSpacing.small),
                    verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
                ) {
                    repeat(4) {
                        SauceListPlaceholder(
                            variant = SauceSkeletonVariant.HorizontalItem,
                            showSecondaryLine = true,
                        )
                    }
                }
            }
        }

        state.error != null && state.items.isEmpty() -> {
            Box(Modifier.fillMaxSize().padding(top = topContentPadding)) {
                state.error.SauceErrorScreen(
                    onClickRetry = onClickRetry
                )
            }
        }

        state.items.isEmpty() -> {
            val emptyTitle = when (page) {
                0 -> "Здесь пока пусто"
                1 -> "Ближайших стартов пока нет"
                2 -> "Прошедших стартов пока нет"
                3 -> "Анонсов пока нет"
                else -> "Здесь пока пусто"
            }
            val emptyDescription = when (page) {
                0 -> "В данный момент в этой категории нет доступных стартов. Следите за обновлениями — новые мероприятия появятся совсем скоро!"
                1 -> "Сейчас нет запланированных стартов. Как только появятся новые мероприятия, мы сразу покажем их здесь. Следите за обновлениями!"
                2 -> "История стартов пока не содержит записей. Завершённые мероприятия будут отображаться в этом разделе"
                3 -> "В данный момент нет новых анонсов. Как только появится информация о предстоящих стартах, вы увидите её здесь"
                else -> "В данный момент нет доступных стартов. Следите за обновлениями!"
            }

            StartsEmptyCard(
                modifier = modifier.padding(top = topContentPadding),
                title = emptyTitle,
                description = emptyDescription,
                onRefresh = onClickRetry,
            )
        }

        else -> {
            BoxWithConstraints(modifier = modifier.fillMaxSize()) {
                val columns = (maxWidth / 380.dp).toInt().coerceIn(1, 3)
                LazyVerticalGrid(
                    modifier = Modifier.fillMaxSize(),
                    state = gridState,
                    contentPadding = PaddingValues(top = topContentPadding),
                    columns = GridCells.Fixed(columns),
                    horizontalArrangement = Arrangement.Center,
                    verticalArrangement = Arrangement.Top
                ) {
                    if (page == 1) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            StartsChatCard(
                                onClick = {
                                    uriHandler.openUri("https://t.me/sportsaucechat")
                                }
                            )
                        }
                    }

                    state.error?.let { refreshError ->
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            refreshError.SauceErrorNotice(
                                modifier = Modifier.padding(
                                    horizontal = SauceSpacing.medium,
                                    vertical = SauceSpacing.small,
                                ),
                                title = "Не удалось обновить список стартов",
                                onClickRetry = onClickRetry,
                                compact = true,
                            )
                        }
                    }

                    items(state.items, key = { it.id }) {
                        StartCardV2(
                            start = it,
                            onItemClick = onClickItem
                        )
                    }

                    if (state.isAppending) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            SauceSkeletonGroup(
                                modifier = Modifier.padding(
                                    horizontal = SauceSpacing.medium,
                                    vertical = SauceSpacing.small,
                                ),
                                contentDescription = "Загрузка следующих стартов",
                            ) {
                                SauceListPlaceholder(
                                    variant = SauceSkeletonVariant.HorizontalItem,
                                    showSecondaryLine = true,
                                )
                            }
                        }
                    }
                }
                ScrollToTopBabButton(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(SauceSpacing.large),
                    visible = showScrollToTop,
                    onClick = { scope.launch { gridState.animateScrollToItem(0) } },
                )
            }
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
