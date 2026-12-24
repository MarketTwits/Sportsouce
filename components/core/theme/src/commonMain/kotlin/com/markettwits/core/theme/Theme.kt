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
import com.markettwits.core_ui.items.seasonal.SeasonalEventProvider
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceEffectsProvider
import com.markettwits.core_ui.items.theme.automaticSauceEffects
import com.markettwits.sportsouce.settings.api.api.params.VisualEffectsMode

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
        val effects = when (settings.visualEffects) {
            VisualEffectsMode.Automatic -> automaticSauceEffects()
            VisualEffectsMode.Maximum -> SauceEffects.Full
            VisualEffectsMode.Moderate -> SauceEffects.Moderate
            VisualEffectsMode.Minimum -> SauceEffects.Minimal
        }
        SauceEffectsProvider(effects) {
            ThemeChangeAnimationHost(theme = settings.theme, systemIsDark = systemIsDark) {
                SeasonalEventProvider(enabled = settings.seasonalDecorations) {
                    SauceHapticFeedbackProvider(enabled = settings.hapticFeedbackEnabled) { content(isDark) }
                }
            }
        }
    }
}

