package com.markettwits.core_ui.items.components.navigation

import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.staggeredgrid.*
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.buttons.ScrollToTopBabButton
import com.markettwits.core_ui.items.components.buttons.rememberScrollToTopVisibility
import com.markettwits.core_ui.items.components.list.SauceListScrollIndicator
import com.markettwits.core_ui.items.theme.SauceSpacing
import kotlinx.coroutines.launch

/** Foundation lazy layouts with the same state, keys, scrolling and content DSLs. */
@Composable
fun SauceLazyColumn(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    reverseLayout: Boolean = false,
    verticalArrangement: Arrangement.Vertical = if (!reverseLayout) Arrangement.Top else Arrangement.Bottom,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    flingBehavior: FlingBehavior = ScrollableDefaults.flingBehavior(),
    userScrollEnabled: Boolean = true,
    overscrollEffect: OverscrollEffect? = rememberOverscrollEffect(),
    scrollToTop: Boolean = false,
    content: LazyListScope.() -> Unit,
) {
    val viewport = rememberNavigationScrollViewport(state, reverseLayout)
    WithScrollToTop(
        modifier, scrollToTop && !reverseLayout, state, contentPadding, viewport.overlayBottomPadding,
        toTop = { state.animateScrollToItem(0) },
    ) { listModifier ->
        LazyColumn(
            modifier = listModifier.then(viewport.modifier),
            state = state,
            contentPadding = contentPadding.withNavigationPadding(viewport.bottomPadding, viewport.topPadding),
            reverseLayout = reverseLayout,
            verticalArrangement = verticalArrangement,
            horizontalAlignment = horizontalAlignment,
            flingBehavior = flingBehavior,
            userScrollEnabled = userScrollEnabled,
            overscrollEffect = overscrollEffect,
            content = content,
        )
    }
}

@Composable
fun SauceLazyVerticalGrid(
    columns: GridCells,
    modifier: Modifier = Modifier,
    state: LazyGridState = rememberLazyGridState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    reverseLayout: Boolean = false,
    verticalArrangement: Arrangement.Vertical = if (!reverseLayout) Arrangement.Top else Arrangement.Bottom,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    flingBehavior: FlingBehavior = ScrollableDefaults.flingBehavior(),
    userScrollEnabled: Boolean = true,
    overscrollEffect: OverscrollEffect? = rememberOverscrollEffect(),
    scrollToTop: Boolean = false,
    content: LazyGridScope.() -> Unit,
) {
    val viewport = rememberNavigationScrollViewport(state, reverseLayout)
    WithScrollToTop(
        modifier, scrollToTop && !reverseLayout, state, contentPadding, viewport.overlayBottomPadding,
        toTop = { state.animateScrollToItem(0) },
    ) { listModifier ->
        LazyVerticalGrid(
            columns = columns,
            modifier = listModifier.then(viewport.modifier),
            state = state,
            contentPadding = contentPadding.withNavigationPadding(viewport.bottomPadding, viewport.topPadding),
            reverseLayout = reverseLayout,
            verticalArrangement = verticalArrangement,
            horizontalArrangement = horizontalArrangement,
            flingBehavior = flingBehavior,
            userScrollEnabled = userScrollEnabled,
            overscrollEffect = overscrollEffect,
            content = content,
        )
    }
}

@Composable
fun SauceLazyVerticalStaggeredGrid(
    columns: StaggeredGridCells,
    modifier: Modifier = Modifier,
    state: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    reverseLayout: Boolean = false,
    verticalItemSpacing: Dp = 0.dp,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(0.dp),
    flingBehavior: FlingBehavior = ScrollableDefaults.flingBehavior(),
    userScrollEnabled: Boolean = true,
    overscrollEffect: OverscrollEffect? = rememberOverscrollEffect(),
    content: LazyStaggeredGridScope.() -> Unit,
) {
    val viewport = rememberNavigationScrollViewport(state, reverseLayout)
    LazyVerticalStaggeredGrid(
        columns = columns,
        modifier = modifier.then(viewport.modifier),
        state = state,
        contentPadding = contentPadding.withNavigationPadding(viewport.bottomPadding, viewport.topPadding),
        reverseLayout = reverseLayout,
        verticalItemSpacing = verticalItemSpacing,
        horizontalArrangement = horizontalArrangement,
        flingBehavior = flingBehavior,
        userScrollEnabled = userScrollEnabled,
        overscrollEffect = overscrollEffect,
        content = content,
    )
}

/** Keep the action in the safe viewport while only the list draws underneath navigation. */
@Composable
private fun WithScrollToTop(
    modifier: Modifier,
    enabled: Boolean,
    state: ScrollableState,
    contentPadding: PaddingValues,
    overlayBottomPadding: Dp,
    toTop: suspend () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    if (!enabled) {
        content(modifier)
        return
    }
    Box(modifier, propagateMinConstraints = true) {
        content(Modifier)
        Box(Modifier.matchParentSize().padding(bottom = overlayBottomPadding), contentAlignment = Alignment.BottomEnd) {
            ScrollToTopOverlay(state, contentPadding, toTop)
        }
    }
}

@Composable
private fun ScrollToTopOverlay(state: ScrollableState, contentPadding: PaddingValues, toTop: suspend () -> Unit) {
    val pastThreshold by remember(state) {
        derivedStateOf {
            val indicator = state.scrollIndicatorState ?: return@derivedStateOf false
            val viewport = indicator.viewportSize
            viewport > 0 && indicator.scrollOffset.toLong() >= 2L * viewport
        }
    }
    var focused by remember(state) { mutableStateOf(false) }
    val visible = rememberScrollToTopVisibility(pastThreshold, state.isScrollInProgress || focused)
    val scope = rememberCoroutineScope()
    val bottom = maxOf(SauceSpacing.large, contentPadding.calculateBottomPadding())
    val safeArea = Modifier.windowInsetsPadding(
        WindowInsets.navigationBars.excludeReservedBottomInset()
            .union(WindowInsets.ime).union(WindowInsets(bottom = bottom - SauceSpacing.large)),
    )
    SauceListScrollIndicator(
        state = state,
        modifier = safeArea.padding(
            top = maxOf(SauceSpacing.small, contentPadding.calculateTopPadding()),
            bottom = SauceSpacing.small,
            end = SauceSpacing.extraSmall / 2,
        ),
    )
    ScrollToTopBabButton(
        modifier = safeArea.onFocusChanged { focused = it.hasFocus }.focusGroup()
            .padding(end = SauceSpacing.large, bottom = SauceSpacing.large),
        visible = visible,
        onClick = { scope.launch { toTop() } },
    )
}
