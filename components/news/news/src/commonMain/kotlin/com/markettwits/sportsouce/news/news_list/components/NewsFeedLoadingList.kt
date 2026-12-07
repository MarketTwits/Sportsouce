package com.markettwits.sportsouce.news.news_list.components

import androidx.compose.runtime.Composable

@Composable
fun NewsFeedLoadingList() {
    NewsFeedGrid {
        items(8) {
            NewsFeedItemShimmer()
        }
    }
}
