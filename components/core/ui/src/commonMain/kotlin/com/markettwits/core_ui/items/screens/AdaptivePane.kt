package com.markettwits.core_ui.items.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_EXPANDED_LOWER_BOUND
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_MEDIUM_LOWER_BOUND
import com.markettwits.core_ui.items.window.currentWindowSizeClass

@Composable
fun AdaptivePane(
    modifier: Modifier = Modifier,
    windowSizeClass: WindowSizeClass = currentWindowSizeClass(),
    backgroundColor: Color = Color.Transparent,
    fillHeight: Boolean = true,
    content: @Composable (BoxScope) -> Unit
) {
    val screenWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    val maxWidth = when {
        windowSizeClass.isWidthAtLeastBreakpoint(WIDTH_DP_EXPANDED_LOWER_BOUND) ->
            (screenWidth * 0.7f).coerceAtMost(1350.dp)
        windowSizeClass.isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND) ->
            (screenWidth * 0.8f).coerceAtMost(800.dp)
        else -> Dp.Unspecified
    }

    Box(
        modifier = (if (fillHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
            .background(backgroundColor),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = modifier
                .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier)
                .widthIn(max = maxWidth)
        ) {
            content(this)
        }
    }
}

enum class AdaptivePaneMode {
    COLUMN, BOX
}