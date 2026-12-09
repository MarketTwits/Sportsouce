package com.markettwits.core_ui.items.components.buttons

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import com.markettwits.core_ui.items.theme.SauceTheme
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

internal val SauceFloatingActionSize = 40.dp

@ConsistentCopyVisibility
data class SauceFloatingActionGlass internal constructor(
    internal val backdrop: HazeState,
    internal val amount: Float,
    internal val tint: Color,
)

@Composable
fun sauceFloatingActionTopPadding() = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 10.dp

@Composable
fun sauceFloatingActionCenterY() =
    sauceFloatingActionTopPadding() +
        maxOf(LocalMinimumInteractiveComponentSize.current.takeOrElse { SauceFloatingActionSize }, SauceFloatingActionSize) / 2

/** The material changes as the bottom edge of the backdrop moves across the visible button. */
@Composable
fun rememberSauceFloatingActionGlass(
    backdrop: HazeState,
    tint: Color = SauceTheme.colors.surfaceRaised.copy(alpha = .32f),
    backdropBottom: () -> Int,
): SauceFloatingActionGlass? {
    val actionTop = sauceFloatingActionCenterY() - SauceFloatingActionSize / 2
    val density = LocalDensity.current
    val glass by remember(backdrop, tint, density, actionTop, backdropBottom) {
        val top = with(density) { actionTop.roundToPx() }
        val height = with(density) { SauceFloatingActionSize.roundToPx() }
        derivedStateOf {
            val amount = ((backdropBottom() - top).toFloat() / height).coerceIn(0f, 1f)
            if (amount > 0f) SauceFloatingActionGlass(backdrop, amount, tint) else null
        }
    }
    return glass
}

@Composable
fun SauceFloatingActionButton(
    modifier: Modifier = Modifier,
    glass: SauceFloatingActionGlass? = null,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = SauceTheme.colors
    val shape = FloatingActionButtonDefaults.smallShape
    val glassModifier = if (glass != null) {
        Modifier.shadow(6.dp * (1f - glass.amount), shape, clip = false)
            .sauceFloatingActionSurface(glass, shape)
    } else Modifier
    SmallFloatingActionButton(
        modifier = modifier.minimumInteractiveComponentSize().size(SauceFloatingActionSize).then(glassModifier),
        shape = shape,
        containerColor = if (glass == null) colors.surfaceRaised else Color.Transparent,
        contentColor = colors.textPrimary,
        elevation = if (glass != null) {
            FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
        } else {
            FloatingActionButtonDefaults.elevation()
        },
        onClick = onClick,
        content = content,
    )
}

@Composable
internal fun Modifier.sauceFloatingActionSurface(
    glass: SauceFloatingActionGlass?,
    shape: Shape,
): Modifier {
    val colors = SauceTheme.colors
    if (glass == null) return background(colors.surfaceRaised, shape)
    val style = remember(colors.background, glass.tint) {
        HazeBlurStyle {
            backgroundColor(colors.background)
            colorEffects(listOf(HazeColorEffect.tint(glass.tint)))
            blurRadius(20.dp)
            noiseFactor(.01f)
            fallbackColorEffect(HazeColorEffect.tint(glass.tint.copy(alpha = glass.tint.alpha.coerceAtLeast(.58f))))
        }
    }
    return clip(shape)
        .hazeBlur(HazeInput.Sources(glass.backdrop), style)
        .background(colors.surfaceRaised.copy(alpha = 1f - glass.amount), shape)
}
