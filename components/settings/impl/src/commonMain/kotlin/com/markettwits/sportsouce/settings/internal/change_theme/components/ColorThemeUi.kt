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

internal fun ColorTheme.themeTitle(): String = when (this) {
    ColorTheme.LightTheme -> "Светлая"
    ColorTheme.DarkTheme -> "Тёмная"
    ColorTheme.DeepBlack -> DEEP_BLACK_TITLE
    ColorTheme.System -> "Как в системе"
}

internal fun themeOptions(selected: ColorTheme): List<ColorThemeUi> = listOf(
    ColorTheme.LightTheme, ColorTheme.DarkTheme, ColorTheme.DeepBlack, ColorTheme.System,
).map { ColorThemeUi(it, it.themeTitle(), checked = it == selected) }
