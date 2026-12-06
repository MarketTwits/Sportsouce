package com.markettwits.core_ui.items.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val RefreshIndicatorSize = 40.dp


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PullToRefreshScreen(
    modifier: Modifier = Modifier,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    indicatorCenterY: Dp? = null,
    content: @Composable () -> Unit,
) {
    if (isUsingPullToRefreshAvailable) {
        val state = rememberPullToRefreshState()
        PullToRefreshBox(
            modifier = modifier,
            isRefreshing = isRefreshing,
            state = state,
            onRefresh = onRefresh,
            indicator = {
                val position = Modifier.align(Alignment.TopCenter)
                // Material translates the indicator by its travel minus its size at rest.
                val anchoredPosition = if (indicatorCenterY == null) position else position
                    .padding(top = (indicatorCenterY - RefreshIndicatorSize / 2).coerceAtLeast(0.dp))
                    .size(RefreshIndicatorSize)
                Indicator(
                    state = state,
                    modifier = anchoredPosition,
                    isRefreshing = isRefreshing,
                    containerColor = MaterialTheme.colorScheme.primary,
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxDistance = if (indicatorCenterY == null) PullToRefreshDefaults.IndicatorMaxDistance
                        else RefreshIndicatorSize,
                )
            },
            content = {
                content()
            }
        )
    } else {
        Column(
            modifier = modifier,
        ) {
            content()
        }
    }
}

expect val isUsingPullToRefreshAvailable: Boolean
