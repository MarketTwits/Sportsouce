package com.markettwits.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import coil3.compose.setSingletonImageLoaderFactory
import com.markettwits.core.theme.component.ThemeComponent
import com.markettwits.core.theme.components.ThemeChangeAnimationHost
import com.markettwits.core.theme.components.forLegacyScreens
import com.markettwits.core.theme.components.isDark
import com.markettwits.core.theme.components.resolveSauceColors
import com.markettwits.core_ui.items.haptics.SauceHapticFeedbackProvider
import com.markettwits.core_ui.items.image.asyncImageLoader
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
fun SportSauceTheme(
    component: ThemeComponent,
    content: @Composable (Boolean) -> Unit
) {
    val settings = component.settings.collectAsState().value
    val systemIsDark = isSystemInDarkTheme()
    val isDark = isDark(settings.theme, systemIsDark)
    val palette = resolveSauceColors(settings.theme, systemIsDark)
    val legacyColors = remember(palette) { palette.forLegacyScreens() }
    setSingletonImageLoaderFactory { context ->
        context.asyncImageLoader()
    }
    SauceTheme(colors = palette, darkTheme = isDark, materialColors = legacyColors) {
        ThemeChangeAnimationHost(theme = settings.theme, systemIsDark = systemIsDark) {
            SauceHapticFeedbackProvider(enabled = settings.hapticFeedbackEnabled) { content(isDark) }
        }
    }
}

