package com.markettwits.sportsouce.start.search.search.presentation.components.inner

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.markettwits.core.errors.api.composable.SauceErrorNotice
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core.errors.api.throwable.mapToString
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.list.SauceListStateCard
import com.markettwits.core_ui.items.components.list.SauceStateAction
import com.markettwits.core_ui.items.components.navigation.SauceLazyVerticalGrid
import com.markettwits.core_ui.items.components.progress.SauceLinearProgressIndicator
import com.markettwits.core_ui.items.components.topbar.SauceTopBarSection
import com.markettwits.core_ui.items.screens.PullToRefreshScreen
import com.markettwits.core_ui.items.theme.FontNunito
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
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
            fadeIn(animationSpec = tween(300)) togetherWith
                fadeOut(animationSpec = tween(300))
        },
        label = "search_results",
    ) { hasResults ->
        if (hasResults) {
            Column(modifier = Modifier.fillMaxSize()) {
                SauceTopBarSection {
                    Text(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        text = "РЕЗУЛЬТАТЫ ПОИСКА",
                        color = MaterialTheme.colorScheme.outline,
                        fontFamily = FontNunito.bold(),
                        fontSize = 14.sp,
                        overflow = TextOverflow.Visible,
                    )
                    if (isRefreshing) {
                        SauceLinearProgressIndicator(
                            label = "Обновление результатов",
                            progress = null,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }
                }
                PullToRefreshScreen(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    showIndicatorWhileRefreshing = false,
                ) {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val columns = if (maxWidth >= 680.dp) 2 else 1
                        SauceLazyVerticalGrid(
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
                            items(starts, key = { it.id }) { startItem ->
                                StartCardV2(
                                    modifier = Modifier.animateItem(fadeInSpec = tween(600)),
                                    start = startItem,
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
            Box(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                SauceListStateCard(
                    title = title,
                    description = description,
                    icon = Icons.Outlined.SearchOff,
                    iconTint = SauceTheme.colors.textMuted,
                    iconContainerColor = SauceTheme.colors.surfaceSubtle,
                    primaryAction = primary,
                    secondaryAction = secondary,
                )
            }
        }
    }
}

private data class EmptySearchState(
    val title: String,
    val description: String,
    val primary: SauceStateAction,
    val secondary: SauceStateAction?,
)
