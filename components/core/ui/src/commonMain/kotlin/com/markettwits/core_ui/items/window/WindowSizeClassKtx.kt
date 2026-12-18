package com.markettwits.core_ui.items.window

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_EXPANDED_LOWER_BOUND

@Composable
fun currentWindowSizeClass(): WindowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass

val WindowSizeClass.isLarge: Boolean
    @Composable get() = isWidthAtLeastBreakpoint(WIDTH_DP_EXPANDED_LOWER_BOUND) &&
        with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } >= 600.dp
