package com.markettwits.core_ui.items.components.buttons

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import com.markettwits.core_ui.items.theme.LocalDarkOrLightTheme
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceMotion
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
    if (LocalSauceEffects.current == SauceEffects.Minimal) return null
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
    val interactions = remember { MutableInteractionSource() }
    val glassModifier = if (glass != null) {
        Modifier.shadow(6.dp * (1f - glass.amount), shape, clip = false)
            .sauceFloatingActionSurface(glass, shape)
    } else Modifier
    SmallFloatingActionButton(
        modifier = modifier.minimumInteractiveComponentSize().size(SauceFloatingActionSize)
            .floatingPress(interactions, shape).then(glassModifier),
        interactionSource = interactions,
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

/** Visual feedback observes Material presses without installing another gesture handler. */
@Composable
private fun Modifier.floatingPress(source: MutableInteractionSource, shape: Shape): Modifier {
    if (LocalSauceEffects.current == SauceEffects.Minimal) return this
    var active by remember { mutableStateOf<PressInteraction.Press?>(null) }
    var origin by remember { mutableStateOf(Offset.Unspecified) }
    LaunchedEffect(source) {
        source.interactions.collect { event ->
            when (event) {
                is PressInteraction.Press -> {
                    origin = event.pressPosition
                    active = event
                }
                is PressInteraction.Release -> if (active == event.press) active = null
                is PressInteraction.Cancel -> if (active == event.press) active = null
            }
        }
    }
    val amount = animateFloatAsState(if (active != null) 1f else 0f,
        if (active != null) SauceMotion.press() else SauceMotion.feedback(), label = "Floating action press")
    val light = if (LocalDarkOrLightTheme.current) SauceTheme.colors.textPrimary else SauceTheme.colors.surfaceRaised
    return graphicsLayer {
        scaleX = 1f - .028f * amount.value
        scaleY = scaleX
    }.drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val glow = Brush.radialGradient(listOf(light.copy(alpha = .24f), light.copy(alpha = 0f)),
            center = if (origin == Offset.Unspecified) Offset(size.width / 2, size.height / 2) else origin, radius = size.minDimension.coerceAtLeast(1f) * .65f)
        onDrawWithContent {
            drawContent()
            if (amount.value > 0f) drawOutline(outline, glow, alpha = amount.value)
        }
    }
}

@Composable
internal fun Modifier.sauceFloatingActionSurface(
    glass: SauceFloatingActionGlass?,
    shape: Shape,
): Modifier {
    val colors = SauceTheme.colors
    val effects = LocalSauceEffects.current
    if (glass == null || effects == SauceEffects.Minimal) return background(colors.surfaceRaised, shape)
    val style = remember(colors.background, glass.tint, effects) {
        HazeBlurStyle {
            backgroundColor(colors.background)
            colorEffects(listOf(HazeColorEffect.tint(glass.tint)))
            blurRadius(if (effects == SauceEffects.Full) 20.dp else 8.dp)
            noiseFactor(.01f)
            fallbackColorEffect(HazeColorEffect.tint(glass.tint.copy(alpha = glass.tint.alpha.coerceAtLeast(.58f))))
        }
    }
    return clip(shape)
        .hazeBlur(HazeInput.Sources(glass.backdrop), style)
        .background(colors.surfaceRaised.copy(alpha = 1f - glass.amount), shape)
}
