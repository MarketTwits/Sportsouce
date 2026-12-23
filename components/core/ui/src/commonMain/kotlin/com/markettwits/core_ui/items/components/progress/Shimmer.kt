package com.markettwits.core_ui.items.components.progress

import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.Size
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.markettwits.core_ui.items.theme.SauceTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// A retained, unplaced page should not keep requesting frames while loading.
val LocalShimmerEnabled = compositionLocalOf { true }

internal val LocalSauceShimmerProgress = compositionLocalOf<State<Float>?> { null }

/**
 * Custom modifier for flickering animation
 *
 * @param gradientColors list of colors for the shimmer effect
 * @param showShimmer whether to show shimmer
 * @param tiltAngle angle of the flicker relative to the vertical axis from 0 to 360
 * @param durationMillis duration of one animation procedure in milliseconds
 */
@Composable
fun Modifier.shimmer(
    gradientColors: List<Color> = listOf(
        Color.Transparent,
        SauceTheme.colors.textMuted.copy(alpha = 0.15f),
        Color.Transparent,
    ),
    showShimmer: Boolean = true,
    tiltAngle: Int = 0,
    durationMillis: Int = 1000,
): Modifier {
    if (!showShimmer) return this

    val translateAnimation by shimmerProgress(durationMillis)
    var offsetX by remember { mutableFloatStateOf(0f) }
    var rootWidth by remember { mutableFloatStateOf(0f) }
    val radians = (tiltAngle * PI / 180).toFloat()
    val positioned = if (tiltAngle == 0) {
        this.onGloballyPositioned { coords ->
            offsetX = coords.positionInRoot().x
            rootWidth = coords.findRootCoordinates().size.width.toFloat()
        }
    } else {
        this
    }
    return positioned.drawWithContent {
        with(drawContext.canvas) {
            val brush = if (tiltAngle == 0 && rootWidth > 0f) {
                val extent = rootWidth / 2f
                val band = maxOf(extent * 0.7f, 1f)
                val position = -extent - band + (2f * extent + 2f * band) * translateAnimation
                val centerX = rootWidth / 2f + position - offsetX
                Brush.linearGradient(
                    colors = gradientColors,
                    start = Offset(centerX - band, 0f),
                    end = Offset(centerX + band, 0f),
                )
            } else {
                val axis = Offset(cos(radians), sin(radians))
                val extent = (size.width * abs(axis.x) + size.height * abs(axis.y)) / 2f
                val band = maxOf(extent * 0.7f, 1f)
                val position = -extent - band + (2f * extent + 2f * band) * translateAnimation
                val center = Offset(size.width / 2f, size.height / 2f) + axis * position
                Brush.linearGradient(
                    colors = gradientColors,
                    start = center - axis * band,
                    end = center + axis * band,
                )
            }
            withSaveLayer(
                bounds = size.toRect(),
                paint = Paint()
            ) {
                drawContent()
                drawRect(
                    brush = brush,
                    blendMode = BlendMode.SrcAtop
                )
            }
        }
    }
}

@Composable
private fun shimmerProgress(durationMillis: Int): State<Float> =
    if (!LocalShimmerEnabled.current) remember { mutableFloatStateOf(0f) }
    else LocalSauceShimmerProgress.current ?: run {
        val transition = rememberInfiniteTransition(label = "shimmer animation transition")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = durationMillis,
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "shimmer translate animation",
        )
    }

/** The skeleton is already clipped by its shape. Move one cached brush without a mask layer. */
@Composable
internal fun Modifier.skeletonHighlight(): Modifier {
    val progress = shimmerProgress(1000)
    val color = SauceTheme.colors.textMuted
    var offsetX by remember { mutableFloatStateOf(0f) }
    var rootWidth by remember { mutableFloatStateOf(0f) }
    return onGloballyPositioned {
        offsetX = it.positionInRoot().x
        rootWidth = it.findRootCoordinates().size.width.toFloat()
    }.drawWithCache {
        val width = rootWidth.coerceAtLeast(1f)
        val band = width * .7f
        val transparent = color.copy(alpha = 0f)
        val brush = Brush.horizontalGradient(
            listOf(transparent, color.copy(alpha = .07f), transparent),
            startX = 0f, endX = band,
        )
        val stripe = Size(band, size.height)
        onDrawBehind {
            val x = (width + band) * progress.value - band - offsetX
            if (x < size.width && x + band > 0f) {
                translate(left = x) { drawRect(brush, size = stripe) }
            }
        }
    }
}
