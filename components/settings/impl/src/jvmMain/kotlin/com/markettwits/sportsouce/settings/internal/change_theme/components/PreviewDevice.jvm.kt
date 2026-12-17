package com.markettwits.sportsouce.settings.internal.change_theme.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize

@Composable
internal actual fun currentPreviewDevice(window: DpSize): PreviewDevice = desktopDevice(window)
