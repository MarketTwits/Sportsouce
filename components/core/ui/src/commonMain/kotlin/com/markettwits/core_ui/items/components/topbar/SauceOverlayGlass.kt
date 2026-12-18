package com.markettwits.core_ui.items.components.topbar

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.theme.LocalDarkOrLightTheme
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceTheme
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeSourceRetention
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings

/** Only separate windows may read this source. In-tree consumers would capture themselves. */
val LocalOverlayBackdrop = staticCompositionLocalOf<HazeState?> { null }

@Composable
internal fun overlayBackdrop(): HazeState? {
    if (LocalSauceEffects.current == SauceEffects.Minimal ||
        LocalGlassAccessibilitySettings.current.reduceTransparency) return null
    return LocalOverlayBackdrop.current ?: LocalSauceTopBar.current?.takeIf { it.hasRecordedBackdrop }?.haze
}

/** Draw over an opaque themed surface. Fade a sheet's header into the regular body material. */
@Composable
internal fun Modifier.overlayGlass(
    source: HazeState?,
    surface: Color,
    header: Boolean = false,
    reveal: () -> Float = { 1f },
): Modifier {
    if (LocalSauceEffects.current == SauceEffects.Minimal) return this
    val full = LocalSauceEffects.current == SauceEffects.Full
    val dark = LocalDarkOrLightTheme.current
    val colors = SauceTheme.colors
    val backdrop = if (source == null) Modifier else {
        val style = remember(surface, full, dark, reveal) {
            HazeBlurStyle {
                backgroundColor(surface)
                blurRadius(if (full) 18.dp else 7.dp)
                noiseFactor(0f)
                colorEffects(listOf(HazeColorEffect.tint(surface.copy(alpha = if (dark) .91f else .87f))))
                fallbackColorEffect(HazeColorEffect.tint(surface))
                alpha(reveal())
            }
        }
        Modifier.hazeBlur(HazeInput.Sources(source, retention = HazeSourceRetention.ClearWhenUnavailable), style)
    }
    return then(backdrop).drawWithCache {
        val glint = if (dark) colors.textPrimary else colors.surfaceRaised
        val gradient = Brush.verticalGradient(
            0f to glint.copy(alpha = if (dark) .055f else .28f),
            .4f to surface.copy(alpha = 0f),
            1f to surface.copy(alpha = if (header) 1f else .28f),
        )
        onDrawBehind {
            drawRect(gradient)
            if (header) drawRect(glint, size = size.copy(height = 1.dp.toPx()), alpha = if (dark) .22f else .76f)
        }
    }
}
