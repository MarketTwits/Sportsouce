package com.markettwits.sportsouce.settings.internal.change_theme.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.platform.LocalConfiguration

@Composable
internal actual fun currentPreviewDevice(window: DpSize): PreviewDevice =
    touchDevice(window, tablet = LocalConfiguration.current.smallestScreenWidthDp >= 600)
