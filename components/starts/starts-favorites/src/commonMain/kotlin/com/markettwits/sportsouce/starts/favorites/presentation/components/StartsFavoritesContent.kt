package com.markettwits.sportsouce.starts.favorites.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import com.markettwits.core_ui.items.image.rememberPosterViewport
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.status.SauceAnimatedCount
import com.markettwits.core_ui.items.components.navigation.SauceLazyVerticalGrid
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
                FavoritesEmptyCard(onRefresh = onRefresh)
            }
            val loading = isLoading && items.isEmpty() && !isRefreshing
            // The first real grid should appear immediately. Animate only subsequent changes to its items.
            if (loading || items.isNotEmpty()) key(loading) {
                SauceSkeletonGroup(active = loading, contentDescription = "Загрузка избранного") {
                    val posterState = rememberLazyGridState()
                    val posters = rememberPosterViewport(posterState)
                    SauceLazyVerticalGrid(
                        state = posterState,
                        scrollToTop = true,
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
                            } else SauceAnimatedCount(
                                modifier = header,
                                count = items.size,
                                prefix = "В избранном: ",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SauceTheme.colors.textSecondary,
                            )
                        }
                        if (loading) {
                            items(12, key = { "favorite-placeholder-$it" }) { FavoriteStartSkeleton(Modifier.fillMaxWidth()) }
                        } else itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
                            posters.Item(items, index, key = { it.id }) {
                                FavoriteStartCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(
                                            fadeInSpec = SauceMotion.feedback(),
                                            fadeOutSpec = SauceMotion.exit(),
                                            placementSpec = SauceMotion.resize()
                                        ),
                                    start = item,
                                    isDeleting = deletingStartIds.contains(item.id),
                                    isRemoved = removedStartIds.contains(item.id),
                                    onItemClick = onClick,
                                    onFavoriteClick = onFavoriteClick,
                                    onAddToFavorites = onAddToFavorites
                                )
                            }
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
