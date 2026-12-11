package com.markettwits.sportsouce.settings.internal.change_theme.components

import androidx.compose.runtime.Immutable
import com.markettwits.sportsouce.settings.api.api.params.ColorTheme

@Immutable
data class ColorThemeUi(
    val theme: ColorTheme,
    val title: String,
    val checked: Boolean,
)

internal const val DEEP_BLACK_TITLE = "Глубокий чёрный"

internal fun themeOptions(selected: ColorTheme): List<ColorThemeUi> = listOf(
    ColorTheme.LightTheme to "Светлая тема",
    ColorTheme.DarkTheme to "Тёмная тема",
    ColorTheme.DeepBlack to DEEP_BLACK_TITLE,
    ColorTheme.System to "Как в системе",
).map { (theme, title) ->
    ColorThemeUi(theme, title, checked = theme == selected)
}
