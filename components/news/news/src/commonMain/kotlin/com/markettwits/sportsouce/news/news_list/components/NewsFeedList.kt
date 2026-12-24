package com.markettwits.sportsouce.news.news_list.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import com.markettwits.core_ui.items.image.rememberPosterViewport
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import com.markettwits.core_ui.items.components.navigation.ObserveTabReselect
import com.markettwits.core_ui.items.components.navigation.SauceLazyVerticalGrid as LazyVerticalGrid
import com.markettwits.sportsouce.news.common.model.NewsItem

@Composable
fun NewsFeedList(
    items: LazyPagingItems<NewsItem>,
    categoryName: (NewsItem) -> String,
    onClickItem: (NewsItem) -> Unit,
    headerContent: @Composable (() -> Unit)? = null,
) {
    val gridState = rememberLazyGridState()
    val posters = rememberPosterViewport(gridState)
    NewsFeedGrid(gridState) {
        if (headerContent != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                headerContent()
            }
        }

        items(count = items.itemCount, key = { index -> items.peek(index)?.id ?: index }) { index ->
            val news = items[index]
            if (news != null) {
                val snapshot = items.itemSnapshotList
                posters.Item(news.id, snapshot.getOrNull(index - 1)?.id, snapshot.getOrNull(index + 1)?.id) {
                    NewsFeedItemCard(
                        modifier = Modifier.fillMaxWidth(),
                        newsInfo = news,
                        badgeText = categoryName(news),
                        onClick = { onClickItem(it.copy(categoryName = categoryName(it))) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun NewsFeedGrid(
    gridState: LazyGridState = rememberLazyGridState(),
    content: LazyGridScope.() -> Unit,
) {
    ObserveTabReselect {
        if (gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0) {
            gridState.animateScrollToItem(0)
        }
    }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = maxWidth < 380.dp
        val horizontalPadding = if (compact) 12.dp else 16.dp
        val spacing = if (compact) 10.dp else 12.dp
        val columns = if (maxWidth >= 680.dp) 2 else 1

        LazyVerticalGrid(
            scrollToTop = true,
            modifier = Modifier.fillMaxSize(),
            state = gridState,
            columns = GridCells.Fixed(columns),
            verticalArrangement = Arrangement.spacedBy(spacing),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 12.dp),
        ) {
            content()
            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .height(2.dp)
                )
            }
        }
    }
}
