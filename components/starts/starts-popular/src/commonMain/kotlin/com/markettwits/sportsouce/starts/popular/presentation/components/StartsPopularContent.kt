package com.markettwits.sportsouce.starts.popular.presentation.components

import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.components.progress.SauceSkeletonRegion
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import com.markettwits.core_ui.items.image.rememberPosterViewport
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn
import com.markettwits.core_ui.items.components.progress.SauceSkeletonLine
import com.markettwits.core_ui.items.screens.PullToRefreshScreen
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.starts.common.presentation.StartCardSkeleton
import com.markettwits.sportsouce.starts.common.presentation.StartCardPadding
import com.markettwits.sportsouce.starts.common.presentation.StartCardV2


@Composable
internal fun StartsPopularContent(
    modifier: Modifier = Modifier,
    items: List<StartsListItem>,
    isRefreshing: Boolean = false,
    onClick: (StartsListItem) -> Unit,
    onRefresh: () -> Unit = {},
) {
    PullToRefreshScreen(
        modifier = modifier,
        isRefreshing = isRefreshing,
        onRefresh = onRefresh
    ) {
        val posterState = rememberLazyListState()
        val posters = rememberPosterViewport(posterState, itemVerticalPadding = StartCardPadding)
        SauceLazyColumn(
            state = posterState,
            scrollToTop = true,
            verticalArrangement = Arrangement.Center,
            modifier = modifier
        ) {
            item {
                StartsPopularInfo(Modifier.padding(10.dp))
            }
            itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
                Row(
                    modifier = Modifier.animateItem(fadeInSpec = SauceMotion.feedback(), placementSpec = SauceMotion.resize(), fadeOutSpec = SauceMotion.exit()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            text = (index + 1).toString(),
                            color = MaterialTheme.colorScheme.tertiary,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = MaterialTheme.typography.headlineSmall.fontWeight),
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                    Column {
                        Text(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            text = "Просмотры : ${item.views}",
                            color = MaterialTheme.colorScheme.tertiary,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = MaterialTheme.typography.headlineSmall.fontWeight),
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        posters.Item(items, index, key = { it.id }) {
                            StartCardV2(
                                start = item,
                                posterList = "popular",
                                onItemClick = { startId ->
                                    onClick(startId)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
internal fun PopularStartsSkeleton() {
    SauceSkeletonRegion(active = true, contentDescription = "Загрузка популярных стартов") { reveal ->
        SauceLazyColumn(userScrollEnabled = false) {
            item { StartsPopularInfo(Modifier.padding(10.dp)) }
            if (reveal != null) items(8) {
                Row(reveal, verticalAlignment = Alignment.CenterVertically) {
                    SauceSkeletonLine(MaterialTheme.typography.bodyMedium, Modifier.padding(horizontal = 10.dp).width(10.dp))
                    Column {
                        SauceSkeletonLine(MaterialTheme.typography.bodyMedium, Modifier.padding(horizontal = 10.dp).fillMaxWidth(.36f))
                        StartCardSkeleton()
                    }
                }
            }
        }
    }
}
