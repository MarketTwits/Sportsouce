package com.markettwits.sportsouce.start.search.search.presentation.components.inner

import com.markettwits.core_ui.items.theme.useLightweightWebEffects
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import com.markettwits.core_ui.items.image.rememberPosterViewport
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.markettwits.core.errors.api.composable.SauceErrorNotice
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core.errors.api.throwable.mapToString
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState
import com.markettwits.core_ui.items.components.list.SauceStateAction
import com.markettwits.core_ui.items.components.navigation.SauceLazyVerticalGrid
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.screens.PullToRefreshScreen
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.starts.common.presentation.StartCardPadding
import com.markettwits.sportsouce.starts.common.presentation.StartCardV2

@Composable
fun SearchResultColumn(
    starts: List<StartsListItem>,
    isRefreshing: Boolean = false,
    refreshError: SauceError? = null,
    query: String = "",
    hasFilters: Boolean = false,
    onRefresh: () -> Unit = {},
    onResetFilters: () -> Unit = {},
    onOpenFilters: () -> Unit = {},
    onClearQuery: () -> Unit = {},
    onClickStart: (StartsListItem, String) -> Unit,
) {
    AnimatedContent(
        targetState = starts.isNotEmpty(),
        transitionSpec = {
            fadeIn(SauceMotion.feedback()) togetherWith
                fadeOut(SauceMotion.exit())
        },
        label = "search_results",
    ) { hasResults ->
        if (hasResults) {
            PullToRefreshScreen(
                modifier = Modifier.fillMaxSize(),
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
            ) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val columns = if (maxWidth >= 680.dp) 2 else 1
                    val posterState = rememberLazyGridState()
                    val posters = rememberPosterViewport(posterState, itemVerticalPadding = StartCardPadding)
                    SauceLazyVerticalGrid(
                        state = posterState,
                        scrollToTop = true,
                        modifier = Modifier.fillMaxSize(),
                        columns = GridCells.Fixed(columns),
                    ) {
                        if (refreshError != null) {
                            item(key = "refresh-error", span = { GridItemSpan(maxLineSpan) }) {
                                refreshError.SauceErrorNotice(
                                    title = "Не удалось обновить результаты",
                                    description = "Показаны предыдущие результаты. ${refreshError.mapToString()}",
                                    onClickRetry = onRefresh,
                                    compact = true,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                        itemsIndexed(starts, key = { _, item -> item.id }, contentType = { _, _ -> "start" }) { index, startItem ->
                            posters.Item(starts, index, key = { it.id }) {
                                StartCardV2(
                                    modifier = if (useLightweightWebEffects()) Modifier else Modifier.animateItem(
                                        fadeInSpec = SauceMotion.feedback(),
                                        placementSpec = SauceMotion.resize(),
                                        fadeOutSpec = SauceMotion.exit(),
                                    ),
                                    start = startItem,
                                    posterList = "search",
                                    onItemClick = { onClickStart(it, startItem.name) },
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val trimmedQuery = query.trim()
            val (title, description, primary, secondary) = when {
                hasFilters && trimmedQuery.isEmpty() -> EmptySearchState(
                    "По выбранным фильтрам ничего не найдено",
                    "Попробуйте изменить или сбросить фильтры.",
                    SauceStateAction("Сбросить фильтры", onResetFilters, SauceButtonVariant.Soft),
                    SauceStateAction("Изменить фильтры", onOpenFilters, SauceButtonVariant.Outlined),
                )
                hasFilters && trimmedQuery.isNotEmpty() -> EmptySearchState(
                    "Ничего не найдено",
                    "По запросу «$trimmedQuery» с выбранными фильтрами стартов не найдено.",
                    SauceStateAction("Сбросить фильтры", onResetFilters, SauceButtonVariant.Soft),
                    SauceStateAction("Очистить поиск", onClearQuery, SauceButtonVariant.Outlined),
                )
                trimmedQuery.isNotEmpty() -> EmptySearchState(
                    "По вашему запросу ничего не найдено",
                    "Попробуйте изменить запрос или откройте фильтры.",
                    SauceStateAction("Очистить поиск", onClearQuery, SauceButtonVariant.Soft),
                    SauceStateAction("Открыть фильтры", onOpenFilters, SauceButtonVariant.Outlined),
                )
                else -> EmptySearchState(
                    "Ничего не найдено",
                    "Выберите фильтры или введите название старта.",
                    SauceStateAction("Открыть фильтры", onOpenFilters, SauceButtonVariant.Soft),
                    null,
                )
            }
            SauceEmptyState(
                modifier = Modifier.fillMaxSize().sauceVerticalScroll(rememberScrollState()),
                title = title,
                description = description,
                illustration = SauceEmptyIllustration.Search,
                primaryAction = primary,
                secondaryAction = secondary,
            )
        }
    }
}

private data class EmptySearchState(
    val title: String,
    val description: String,
    val primary: SauceStateAction,
    val secondary: SauceStateAction?,
)
