package com.markettwits.core_ui.items.font

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import com.markettwits.core_ui.items.screens.SauceLoadingScreen
import org.jetbrains.compose.resources.preloadFont
import sportsouce.components.core.ui.generated.resources.Res
import sportsouce.components.core.ui.generated.resources.roboto_regular

@Composable
fun PreloadFontResources(onFontReady: @Composable () -> Unit) {
    // Keep Cyrillic body text available at startup. Other weights load through the theme.
    val regular by preloadFont(Res.font.roboto_regular)
    if (regular == null) {
        SauceLoadingScreen()
    } else {
        onFontReady()
    }
}
