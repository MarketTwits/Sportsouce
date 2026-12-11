package com.markettwits.sportsouce.news.news_list.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup

@Composable
fun NewsFeedLoadingList() {
    SauceSkeletonGroup(
        modifier = Modifier.fillMaxSize(),
        contentDescription = "Загрузка новостей",
    ) {
        NewsFeedGrid {
            items(8) {
                NewsFeedItemShimmer()
            }
        }
    }
}
