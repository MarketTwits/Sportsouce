package com.markettwits.sportsouce.news.news_list.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import com.markettwits.core_ui.items.components.buttons.ScrollToTopBabButton
import com.markettwits.core_ui.items.components.buttons.rememberScrollToTopVisibility
import com.markettwits.core_ui.items.components.navigation.ObserveTabReselect
import com.markettwits.core_ui.items.components.navigation.SauceLazyVerticalGrid as LazyVerticalGrid
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.sportsouce.news.common.model.NewsItem
import kotlinx.coroutines.launch

@Composable
fun NewsFeedList(
    items: LazyPagingItems<NewsItem>,
    badgeText: String,
    onClickItem: (NewsItem) -> Unit,
    headerContent: @Composable (() -> Unit)? = null,
) {
    NewsFeedGrid {
        if (headerContent != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                headerContent()
            }
        }

        items(count = items.itemCount, key = { index -> items[index]?.id ?: index }) { index ->
            val news = items[index]
            if (news != null) {
                NewsFeedItemCard(
                    modifier = Modifier.fillMaxWidth(),
                    newsInfo = news,
                    badgeText = badgeText,
                    onClick = onClickItem
                )
            }
        }

        if (items.loadState.append is LoadState.Loading) {
            items(4) {
                NewsFeedItemShimmer()
            }
        }
    }
}

@Composable
internal fun NewsFeedGrid(content: LazyGridScope.() -> Unit) {
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    ObserveTabReselect {
        if (gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0) {
            gridState.animateScrollToItem(0)
        }
    }
    val showScrollToTop = rememberScrollToTopVisibility(
        scrolledPastThreshold = gridState.firstVisibleItemIndex >= 3,
        isScrollInProgress = gridState.isScrollInProgress,
    )
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = maxWidth < 380.dp
        val horizontalPadding = if (compact) 12.dp else 16.dp
        val spacing = if (compact) 10.dp else 12.dp
        val columns = if (maxWidth >= 680.dp) 2 else 1

        LazyVerticalGrid(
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
