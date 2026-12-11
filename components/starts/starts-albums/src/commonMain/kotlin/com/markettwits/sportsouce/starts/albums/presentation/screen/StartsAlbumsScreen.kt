package com.markettwits.sportsouce.starts.albums.presentation.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.paging.*
import androidx.paging.compose.*
import com.markettwits.core.errors.api.composable.SauceErrorNotice
import com.markettwits.core.errors.api.composable.rememberSauceError
import com.markettwits.core.errors.api.throwable.mapToString
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.buttons.ScrollToTopBabButton
import com.markettwits.core_ui.items.components.buttons.rememberScrollToTopVisibility
import com.markettwits.core_ui.items.components.filter.SauceFilterSummaryBar
import com.markettwits.core_ui.items.components.list.SauceListStateCard
import com.markettwits.core_ui.items.components.list.SauceStateAction
import com.markettwits.core_ui.items.components.navigation.ObserveTabReselect
import com.markettwits.core_ui.items.components.navigation.SauceLazyVerticalGrid
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.core_ui.items.components.topbar.SauceScaffold
import com.markettwits.core_ui.items.screens.PullToRefreshScreen
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.starts.albums.domain.StartAlbumsItem
import com.markettwits.sportsouce.starts.albums.presentation.component.StartsAlbumsComponent
import com.markettwits.sportsouce.starts.albums.presentation.components.*
import com.markettwits.sportsouce.starts.albums.presentation.store.StartsAlbumsStore
import kotlinx.coroutines.launch

@Composable
fun StartsAlbumsScreen(component: StartsAlbumsComponent) {
    val state by component.state.collectAsState()
    val focus = LocalFocusManager.current
    val items = state.items.collectAsLazyPagingItems()
    SauceScaffold(topBar = {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            AlbumsSearchBar(
                query = state.filterText,
                withFilter = state.year != null,
                filterCount = if (state.year != null) 1 else 0,
                onQueryChanged = { component.obtainEvent(StartsAlbumsStore.Intent.Search(it)) },
                onFilters = { component.obtainEvent(StartsAlbumsStore.Intent.OpenFilters) },
                onBack = { component.obtainEvent(StartsAlbumsStore.Intent.Back) },
            )
            AnimatedVisibility(
                visible = state.year != null,
                enter = expandVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                    fadeIn(animationSpec = tween(220)),
                exit = shrinkVertically(animationSpec = tween(200, easing = FastOutSlowInEasing)) +
                    fadeOut(animationSpec = tween(200)),
            ) {
                state.year?.let { year ->
                    SauceFilterSummaryBar(
                        summary = "Год: $year",
                        activeCount = 1,
                        onOpenFilters = {
                            focus.clearFocus()
                            component.obtainEvent(StartsAlbumsStore.Intent.OpenFilters)
                        },
                        onReset = { component.obtainEvent(StartsAlbumsStore.Intent.SelectYear(null)) },
                        modifier = Modifier.widthIn(max = 1350.dp),
                    )
                }
            }
        }
    }) { padding ->
        Box(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(Modifier.widthIn(max = 1350.dp).fillMaxSize()) {
                key(state.items) {
                    StartsAlbumsContent(
                        items = items,
                        query = state.filterText,
                        year = state.year,
                        onResetFilter = { component.obtainEvent(StartsAlbumsStore.Intent.SelectYear(null)) },
                        onClearQuery = { component.obtainEvent(StartsAlbumsStore.Intent.Search("")) },
                        onOpenFilters = {
                            focus.clearFocus()
                            component.obtainEvent(StartsAlbumsStore.Intent.OpenFilters)
                        },
                    ) {
                        focus.clearFocus()
                        component.obtainEvent(StartsAlbumsStore.Intent.OpenAlbum(it))
                    }
                }
            }
        }
    }
}

@Composable
internal fun StartsAlbumsContent(
    items: LazyPagingItems<StartAlbumsItem>,
    query: String = "",
    year: Int? = null,
    onResetFilter: () -> Unit = {},
    onClearQuery: () -> Unit = {},
    onOpenFilters: () -> Unit = {},
    onAlbum: (StartAlbumsItem.Album) -> Unit,
) {
    val refreshState = items.loadState.refresh
    val appendState = items.loadState.append
    val refreshing = refreshState is LoadState.Loading
    val skeletonActive = (refreshing && items.itemCount == 0) || appendState is LoadState.Loading
    Column(Modifier.fillMaxSize()) {
        PullToRefreshScreen(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            isRefreshing = refreshing && items.itemCount > 0,
            onRefresh = items::refresh,
        ) {
            SauceSkeletonGroup(
                modifier = Modifier.fillMaxSize(),
                contentDescription = "Загрузка фотоархива",
                active = skeletonActive,
            ) {
                val gridState = rememberLazyGridState()
                val scope = rememberCoroutineScope()
                ObserveTabReselect {
                    if (gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0) {
                        gridState.animateScrollToItem(0)
                    }
                }
                val showScrollToTop = rememberScrollToTopVisibility(
                    scrolledPastThreshold = gridState.firstVisibleItemIndex >= 4,
                    isScrollInProgress = gridState.isScrollInProgress,
                )
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val gutter = 16.dp
                    val gap = 12.dp
                    val columns = ((maxWidth - gutter * 2 + gap) / (280.dp + gap)).toInt().coerceAtLeast(1)
                    val showStartInCard = columns > 1
                    SauceLazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(gutter),
                        verticalArrangement = Arrangement.spacedBy(gap),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        when {
                            refreshing && items.itemCount == 0 -> items(maxOf(3, columns * 2), contentType = { "shimmer" }) {
                                StartAlbumShimmer(showStartInCard)
                            }
                            refreshState is LoadState.Error && items.itemCount == 0 -> item(span = { GridItemSpan(maxLineSpan) }) {
                                val error = refreshState.error.rememberSauceError()
                                error.SauceErrorNotice(
                                    title = "Не удалось загрузить фотоархив",
                                    onClickRetry = items::retry,
                                    showSupportAction = true,
                                )
                            }
                            !refreshing && items.itemCount == 0 -> item(span = { GridItemSpan(maxLineSpan) }) {
                                AlbumsEmptyCard(
                                    query = query,
                                    year = year,
                                    onResetFilter = onResetFilter,
                                    onClearQuery = onClearQuery,
                                    onOpenFilters = onOpenFilters,
                                    onRefresh = items::refresh,
                                )
                            }
                        }
                        if (refreshState is LoadState.Error && items.itemCount > 0) {
                            item(key = "refresh-error", span = { GridItemSpan(maxLineSpan) }) {
                                val error = refreshState.error.rememberSauceError()
                                error.SauceErrorNotice(
                                    title = "Не удалось обновить фотоархив",
                                    description = "Загруженные альбомы сохранены. ${error.mapToString()}",
                                    onClickRetry = items::retry,
                                    compact = true,
                                )
                            }
                        }
                        for (index in 0 until items.itemCount) {
                            val start = items.peek(index) ?: continue
                            if (!showStartInCard) {
                                item(key = "start-${start.id}", contentType = "header", span = { GridItemSpan(maxLineSpan) }) {
                                    items[index]?.let { StartAlbumGroupHeading(it, first = index == 0) }
                                }
                            }
                            items(start.albums.size, key = { "album-${start.id}-${start.albums[it].id}" }, contentType = { "album" }) { albumIndex ->
                                val current = items[index]
                                current?.albums?.getOrNull(albumIndex)?.let { album ->
                                    StartAlbumCard(album, start = current.takeIf { showStartInCard }) { onAlbum(album) }
                                }
                            }
                        }
                        if (appendState is LoadState.Loading) items(maxOf(2, columns), contentType = { "shimmer" }) {
                            StartAlbumShimmer(showStartInCard)
                        }
                        if (appendState is LoadState.Error) item(span = { GridItemSpan(maxLineSpan) }) {
                            val error = appendState.error.rememberSauceError()
                            error.SauceErrorNotice(
                                title = "Не удалось загрузить следующие альбомы",
                                onClickRetry = items::retry,
                                compact = true,
                            )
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
}

@Composable
private fun AlbumsEmptyCard(
    query: String,
    year: Int?,
    onResetFilter: () -> Unit,
    onClearQuery: () -> Unit,
    onOpenFilters: () -> Unit,
    onRefresh: () -> Unit,
) {
    val trimmedQuery = query.trim()
    val (title, description, primary, secondary) = when {
        year != null && trimmedQuery.isNotEmpty() -> AlbumsEmptySpec(
            "Альбомов не найдено",
            "По запросу «$trimmedQuery» за $year год альбомы не найдены.",
            SauceStateAction("Сбросить фильтры", onResetFilter, SauceButtonVariant.Soft),
            SauceStateAction("Очистить поиск", onClearQuery, SauceButtonVariant.Outlined),
        )
        year != null -> AlbumsEmptySpec(
            "Альбомов за $year год не найдено",
            "Сбросьте фильтр по году или выберите другой год.",
            SauceStateAction("Сбросить фильтры", onResetFilter, SauceButtonVariant.Soft),
            SauceStateAction("Выбрать год", onOpenFilters, SauceButtonVariant.Outlined),
        )
        trimmedQuery.isNotEmpty() -> AlbumsEmptySpec(
            "Альбомов не найдено",
            "Попробуйте другое название старта или выберите год в фильтрах.",
            SauceStateAction("Очистить поиск", onClearQuery, SauceButtonVariant.Soft),
            SauceStateAction("Выбрать год", onOpenFilters, SauceButtonVariant.Outlined),
        )
        else -> AlbumsEmptySpec(
            "Фотоархив пока пуст",
            "Обновите список, чтобы проверить новые альбомы.",
            SauceStateAction("Обновить", onRefresh, SauceButtonVariant.Soft),
            null,
        )
    }
    SauceListStateCard(
        title = title,
        description = description,
        icon = Icons.Outlined.PhotoLibrary,
        iconTint = SauceTheme.colors.textMuted,
        iconContainerColor = SauceTheme.colors.surfaceSubtle,
        primaryAction = primary,
        secondaryAction = secondary,
    )
}

private data class AlbumsEmptySpec(
    val title: String,
    val description: String,
    val primary: SauceStateAction,
    val secondary: SauceStateAction?,
)

@Composable
private fun StartAlbumGroupHeading(start: StartAlbumsItem, first: Boolean) {
    Column(
        Modifier.fillMaxWidth().padding(top = if (first) 0.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(start.name, style = MaterialTheme.typography.titleLarge, color = SauceTheme.colors.textPrimary)
        Text(
            listOf(start.date, "${start.albums.sumOf { it.photosCount }} фото").filter { it.isNotBlank() }.joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = SauceTheme.colors.textMuted,
        )
    }
}
