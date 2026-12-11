package com.markettwits.sportsouce.news.news_list.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.progress.SauceListPlaceholder
import com.markettwits.core_ui.items.components.progress.SauceSkeletonVariant

@Composable
fun NewsFeedItemShimmer(modifier: Modifier = Modifier) {
    SauceListPlaceholder(
        variant = SauceSkeletonVariant.MediaCard,
        modifier = modifier,
        showSecondaryLine = true,
    )
}
