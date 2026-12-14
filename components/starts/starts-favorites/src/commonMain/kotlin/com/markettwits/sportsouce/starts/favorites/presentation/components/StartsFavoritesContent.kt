package com.markettwits.sportsouce.starts.favorites.presentation.components

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.navigation.SauceLazyVerticalGrid
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.core_ui.items.components.progress.SauceSkeletonLine
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.screens.PullToRefreshScreen
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.starts.common.domain.StartsListItem

@Composable
internal fun StartsFavoritesContent(
    modifier: Modifier = Modifier,
    items: List<StartsListItem>,
    deletingStartIds: Set<Int>,
    removedStartIds: Set<Int>,
    isEmpty: Boolean,
    isLoading: Boolean,
    isRefreshing: Boolean = false,
    onClick: (StartsListItem) -> Unit,
    onFavoriteClick: (StartsListItem) -> Unit,
    onAddToFavorites: (StartsListItem) -> Unit,
    onRefresh: () -> Unit,
) {
    AdaptivePane {
        PullToRefreshScreen(
            modifier = modifier,
            isRefreshing = isRefreshing,
            onRefresh = onRefresh
        ) {
            if (isEmpty && !isLoading) {
                Box(
                    modifier = Modifier
                        .sauceVerticalScroll(rememberScrollState())
                        .fillMaxSize()
                ) {
                    FavoritesEmptyCard(
                        onRefresh = onRefresh,
                    )
                }
            }
            val loading = isLoading && items.isEmpty() && !isRefreshing
            // The first real grid should appear immediately. Animate only subsequent changes to its items.
            if (loading || items.isNotEmpty()) key(loading) {
                SauceSkeletonGroup(active = loading, contentDescription = "Загрузка избранного") {
                    SauceLazyVerticalGrid(
                        modifier = Modifier.fillMaxSize(),
                        columns = GridCells.Adaptive(minSize = 320.dp * LocalDensity.current.fontScale),
                        contentPadding = PaddingValues(SauceSpacing.large),
                        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
                        verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
                        userScrollEnabled = !loading,
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            val header = Modifier.padding(bottom = SauceSpacing.extraSmall)
                            if (loading) {
                                Box(header) {
                                    SauceSkeletonLine(MaterialTheme.typography.bodyMedium, Modifier.fillMaxWidth(.35f))
                                }
                            } else Text(
                                modifier = header,
                                text = "В избранном: ${items.size}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SauceTheme.colors.textSecondary,
                            )
                        }
                        if (loading) {
                            items(12, key = { "favorite-placeholder-$it" }) { FavoriteStartSkeleton(Modifier.fillMaxWidth()) }
                        } else items(
                            items = items,
                            key = { it.id }
                        ) { item ->
                            FavoriteStartCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem(
                                        fadeInSpec = tween(SauceMotion.feedbackMillis, easing = SauceMotion.feedbackEasing),
                                        fadeOutSpec = tween(SauceMotion.feedbackMillis),
                                        placementSpec = tween(SauceMotion.feedbackMillis, easing = SauceMotion.feedbackEasing)
                                    ),
                                start = item,
                                isDeleting = deletingStartIds.contains(item.id),
                                isRemoved = removedStartIds.contains(item.id),
                                onItemClick = onClick,
                                onFavoriteClick = onFavoriteClick,
                                onAddToFavorites = onAddToFavorites
                            )
                        }

                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Spacer(modifier = Modifier.height(SauceSpacing.extraLarge))
                        }
                    }
                }
            }
        }
    }
}
