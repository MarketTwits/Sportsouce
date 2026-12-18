package com.markettwits.sportsouce.start.presentation.common.components

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.paging.compose.LazyPagingItems
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.core.errors.api.composable.rememberSauceError
import com.markettwits.core.paging.fold
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.rememberSauceEntrance

@Composable
internal fun StartSearchListContent(
    modifier: Modifier,
    items: LazyPagingItems<*>,
    totalCount: Int,
    retry: () -> Unit,
    loading: @Composable () -> Unit,
    empty: @Composable () -> Unit,
    content: @Composable (Modifier, LazyListState, MutableTransitionState<Int>) -> Unit,
) {
    // Both stores replace the paging flow on a new search/filter. Keep the viewport through
    // transient loading, details, and additional pages of this flow only.
    val state = rememberSaveable(items, saver = LazyListState.Saver) { LazyListState() }
    val count = remember(totalCount > 0) { MutableTransitionState(totalCount) }
    val minimal = LocalSauceEffects.current == SauceEffects.Minimal
    val entrance = rememberSauceEntrance(key = items, ready = items.itemCount > 0 && !minimal)
    AdaptivePane {
        items.fold(
            onLoading = { loading() },
            onException = { error ->
                error.rememberSauceError().SauceErrorScreen(modifier.fillMaxSize(), onClickRetry = retry)
            },
            onEmpty = { empty() },
            onSuccess = {
                // Animate only the incoming viewport. No outgoing rows remain visible or clickable.
                val reveal = if (minimal) modifier else modifier.graphicsLayer {
                    val remaining = 1f - entrance.value
                    translationY = SauceSpacing.small.toPx() * remaining
                    alpha = 1f - .25f * remaining
                }
                key(items) { content(reveal, state, count) }
            },
        )
    }
}
