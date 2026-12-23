package com.markettwits.core_ui.items.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings

/** Resolved rendering policy. Automatic selection belongs to the platform host. */
enum class SauceEffects { Full, Moderate, Minimal }

/** Browser-only rendering shortcuts. Independent of the selected visual effects level. */
val LocalWebRendering = staticCompositionLocalOf { false }

val LocalSauceEffects = compositionLocalOf { SauceEffects.Full }

@Composable
fun useLightweightWebEffects(): Boolean =
    LocalWebRendering.current && LocalSauceEffects.current == SauceEffects.Minimal

@Composable
expect fun automaticSauceEffects(): SauceEffects

@Composable
fun SauceEffectsProvider(effects: SauceEffects, content: @Composable () -> Unit) {
    val accessibility = LocalGlassAccessibilitySettings.current
    val resolved = if (accessibility.reduceTransparency) SauceEffects.Minimal else effects
    val minimal = resolved == SauceEffects.Minimal
    val opaque = remember(accessibility) { accessibility.copy(reduceTransparency = true) }
    val noBlur = remember { HazeBlurStyle { blurEnabled(false) } }
    // Keep the content at the same composition position when power saver changes.
    CompositionLocalProvider(
        LocalSauceEffects provides resolved,
        LocalGlassAccessibilitySettings provides if (minimal) opaque else accessibility,
        LocalHazeBlurStyle provides if (minimal) noBlur else LocalHazeBlurStyle.current,
        content = content,
    )
}

internal expect val useDirectSkeletonHighlight: Boolean
