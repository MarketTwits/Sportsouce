package com.markettwits.sportsouce.news.news_list.components

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.theme.SauceShapes

@Composable
fun NewsHashtagShimmerItem(
    modifier: Modifier = Modifier,
) {
    SauceSkeleton(
        modifier = modifier.height(38.dp),
        shape = SauceShapes.badge,
    )
}
