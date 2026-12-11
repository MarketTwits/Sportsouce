package com.markettwits.core.theme.components

import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.SauceColors
import com.markettwits.core_ui.items.theme.sauceColors
import com.markettwits.sportsouce.settings.api.api.params.ColorTheme

internal fun resolveSauceColors(
    theme: ColorTheme,
    systemIsDark: Boolean,
): SauceColors =
    if (theme == ColorTheme.DeepBlack) DeepBlackSauceColors else sauceColors(isDark(theme, systemIsDark))

internal fun isDark(
    theme: ColorTheme,
    systemIsDark: Boolean,
): Boolean {
    return when (theme) {
        ColorTheme.DarkTheme, ColorTheme.DeepBlack -> true
        ColorTheme.LightTheme -> false
        ColorTheme.System -> systemIsDark
    }
}
