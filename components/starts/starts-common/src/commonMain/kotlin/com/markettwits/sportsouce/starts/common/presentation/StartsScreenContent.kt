package com.markettwits.sportsouce.starts.common.presentation

import com.markettwits.core_ui.items.theme.SauceMotion

import androidx.compose.animation.core.tween
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn as LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import com.markettwits.core_ui.items.components.navigation.SauceLazyVerticalGrid as LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.window.rememberScreenSizeInfo
import com.markettwits.sportsouce.starts.common.domain.StartsListItem

@Composable
fun StartsScreenContent(
    modifier: Modifier = Modifier,
    items: List<StartsListItem>,
    isMaxWith: Boolean = false,
    onClick: (StartsListItem) -> Unit,
) {
    if (isMaxWith) {
        val size = rememberScreenSizeInfo()
        LazyVerticalGrid(
            modifier = modifier,
            columns = GridCells.Fixed(if (size.isPortrait()) 1 else 2)
        ) {
            items(items, key = { it.id }) {
                StartCardV2(
                    modifier = Modifier.animateItem(
                        fadeInSpec = tween(SauceMotion.feedbackMillis),
                        placementSpec = tween(SauceMotion.feedbackMillis, easing = SauceMotion.feedbackEasing),
                        fadeOutSpec = tween(SauceMotion.feedbackMillis),
                    ),
                    start = it,
                    onItemClick = { startId: StartsListItem ->
                        onClick(startId)
                    }
                )
            }
        }
    } else {
        LazyColumn(modifier) {
            items(items, key = { it.id }) {
                StartCardV2(
                    modifier = Modifier.animateItem(
                        fadeInSpec = tween(SauceMotion.feedbackMillis),
                        placementSpec = tween(SauceMotion.feedbackMillis, easing = SauceMotion.feedbackEasing),
                        fadeOutSpec = tween(SauceMotion.feedbackMillis),
                    ),
                    start = it,
                    onItemClick = { startId: StartsListItem ->
                        onClick(startId)
                    }
                )
            }
        }
    }
}
