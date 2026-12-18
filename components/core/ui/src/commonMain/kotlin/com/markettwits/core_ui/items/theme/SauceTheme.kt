package com.markettwits.core_ui.items.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.LocalAutofillHighlightBrush
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import com.markettwits.core_ui.items.image.CoverFailures
import com.markettwits.core_ui.items.image.LocalCoverFailures

private val LocalSauceColors = staticCompositionLocalOf { LightSauceColors }

object SauceTheme {
    val colors: SauceColors
        @Composable @ReadOnlyComposable get() = LocalSauceColors.current
}

/** Use directly for previews and new screens; the app root supplies a legacy Material adapter. */
@Composable
fun SauceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    materialColors: ColorScheme = sauceColors(darkTheme).material,
    content: @Composable () -> Unit,
) = SauceTheme(colors = sauceColors(darkTheme), darkTheme = darkTheme, materialColors = materialColors, content = content)

@Composable
fun SauceTheme(
    colors: SauceColors,
    darkTheme: Boolean,
    materialColors: ColorScheme = colors.material,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalSauceColors provides colors,
        LocalCoverFailures provides remember { CoverFailures() },
        LocalDarkOrLightTheme provides darkTheme,
        // Only framed form editors opt into a tint. Search and comment editors have no field surface.
        LocalAutofillHighlightBrush provides remember { SolidColor(Color.Transparent) },
    ) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = AppTypography(),
            shapes = Shapes,
        ) {
            // Material derives handles from primary, which is a surface in the legacy palette.
            val selection = remember(colors) { TextSelectionColors(colors.action, colors.actionSoft) }
            CompositionLocalProvider(LocalTextSelectionColors provides selection, content = content)
        }
    }
}
