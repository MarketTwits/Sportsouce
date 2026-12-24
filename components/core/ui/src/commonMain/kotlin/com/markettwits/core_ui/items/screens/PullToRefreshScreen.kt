package com.markettwits.core_ui.items.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.buttons.SauceFloatingActionGlass
import com.markettwits.core_ui.items.components.buttons.SauceFloatingActionSize
import com.markettwits.core_ui.items.components.buttons.sauceFloatingActionSurface
import com.markettwits.core_ui.items.components.topbar.sauceLiquidGlassSurface
import com.markettwits.core_ui.items.haptics.rememberSauceHaptics
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.seasonal.SeasonalRefreshDecoration
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceTheme

/**
 * Supply [indicatorCenterY] and [floatingGlass] when the indicator sits beside floating header actions.
 * When [floatingGlass] returns null, the indicator uses the solid surface of those actions.
 * [showIndicator] controls only the visual overlay, including its exit animation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PullToRefreshScreen(
    modifier: Modifier = Modifier,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    indicatorCenterY: Dp? = null,
    floatingGlass: (() -> SauceFloatingActionGlass?)? = null,
    showIndicator: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (isUsingPullToRefreshAvailable) {
        val state = rememberPullToRefreshState()
        PullToRefreshThresholdFeedback(state, isRefreshing)
        PullToRefreshBox(
            modifier = modifier,
            isRefreshing = isRefreshing,
            state = state,
            onRefresh = onRefresh,
            indicator = {
                if (showIndicator) {
                    SauceRefreshIndicator(
                        state = state,
                        isRefreshing = isRefreshing,
                        modifier = Modifier.align(Alignment.TopCenter),
                        centerY = indicatorCenterY,
                        floatingGlass = floatingGlass,
                    )
                }
            },
        ) { content() }
    } else {
        Column(modifier = modifier) { content() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PullToRefreshThresholdFeedback(state: PullToRefreshState, isRefreshing: Boolean) {
    val haptics = rememberSauceHaptics()
    val refreshing by rememberUpdatedState(isRefreshing)
    LaunchedEffect(state, haptics) {
        snapshotFlow { !refreshing && !state.isAnimating && state.distanceFraction >= 1f }
            .collect { reached -> if (reached) haptics.selection() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SauceRefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
    centerY: Dp? = null,
    floatingGlass: (() -> SauceFloatingActionGlass?)? = null,
) {
    if (!isRefreshing && state.distanceFraction <= 0f) return

    val shape = FloatingActionButtonDefaults.smallShape
    val position = if (centerY == null) modifier else modifier
        .padding(top = (centerY - SauceFloatingActionSize / 2).coerceAtLeast(0.dp))
    val glass = floatingGlass?.invoke()
    val glyphColor = SauceTheme.colors.action
    PullToRefreshDefaults.IndicatorBox(
        state = state,
        isRefreshing = isRefreshing,
        modifier = position.size(SauceFloatingActionSize),
        maxDistance = if (centerY == null) PullToRefreshDefaults.IndicatorMaxDistance else SauceFloatingActionSize,
        shape = shape,
        containerColor = Color.Transparent,
        elevation = 2.dp * (1f - (glass?.amount ?: 0f)),
    ) {
        Box(
            if (floatingGlass == null) Modifier.matchParentSize().sauceLiquidGlassSurface(shape = shape, shadowElevation = 0.dp)
            else Modifier.matchParentSize().sauceFloatingActionSurface(glass, shape),
        )
        Box(
            modifier = Modifier.matchParentSize().clearAndSetSemantics {
                progressBarRangeInfo = if (isRefreshing) ProgressBarRangeInfo.Indeterminate
                else ProgressBarRangeInfo(state.distanceFraction.coerceIn(0f, 1f), 0f..1f)
                contentDescription = "Обновление"
            },
            contentAlignment = Alignment.Center,
        ) {
            SeasonalRefreshDecoration(Modifier.matchParentSize()) {
                if (isRefreshing) 1f else state.distanceFraction
            }
            Crossfade(targetState = isRefreshing, animationSpec = SauceMotion.feedback()) { refreshing ->
                if (refreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = glyphColor,
                        trackColor = glyphColor.copy(alpha = .14f),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        imageVector = SauceIcons.Refresh,
                        contentDescription = null,
                        tint = glyphColor,
                        modifier = Modifier.size(20.dp).graphicsLayer {
                            val progress = state.distanceFraction.coerceIn(0f, 1f)
                            scaleX = .84f + .16f * progress
                            scaleY = scaleX
                            rotationZ = 180f * progress
                            alpha = 0.6f + 0.4f * progress
                        },
                    )
                }
            }
        }
    }
}

expect val isUsingPullToRefreshAvailable: Boolean
