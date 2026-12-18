package com.markettwits.sportsouce.settings.internal.change_theme.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import kotlinx.browser.window as browser

@Composable
internal actual fun currentPreviewDevice(window: DpSize): PreviewDevice =
    if (browser.matchMedia("(pointer: coarse)").matches) touchDevice(window) else desktopDevice(window)
