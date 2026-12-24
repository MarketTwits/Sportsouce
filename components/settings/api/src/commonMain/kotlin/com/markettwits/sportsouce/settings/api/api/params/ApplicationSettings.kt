package com.markettwits.sportsouce.settings.api.api.params

import kotlinx.serialization.Serializable

@Serializable
data class ApplicationSettings(
    val theme: ColorTheme = ColorTheme.System,
    val bottomPanel: BottomPanel = BottomPanel(false),
    val hapticFeedbackEnabled: Boolean = true,
    val imageCacheSize: ImageCacheSize = ImageCacheSize.Mb256,
    val visualEffects: VisualEffectsMode = VisualEffectsMode.Automatic,
    val seasonalDecorations: Boolean = true,
)
