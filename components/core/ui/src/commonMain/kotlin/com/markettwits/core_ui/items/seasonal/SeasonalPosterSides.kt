package com.markettwits.core_ui.items.seasonal

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import com.markettwits.core_ui.items.theme.*
import kotlin.math.sin

/** Two narrow layers leave both the shared poster and the glass controls clear. */
@Composable
internal fun SeasonalPosterSides(modifier: Modifier, sideWidth: Dp, scrollOffset: () -> Int) {
    val event = LocalSeasonalEvent.current ?: return
    if (sideWidth < SauceSpacing.large) return
    val colors = SauceTheme.colors
    val effects = LocalSauceEffects.current
    val particles = effects != SauceEffects.Minimal &&
        rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor != 0f
    val narrow = sideWidth < SauceSizes.touchTarget
    if (narrow && !particles) return
    val lantern = if (event == SeasonalEvent.Halloween) rememberLantern() else null
    val halo = remember(colors) {
        Brush.radialGradient(
            listOf(colors.candle, colors.pumpkinHighlight.copy(alpha = 0f)),
            center = Offset.Zero, radius = 18f,
        )
    }
    Row(modifier, horizontalArrangement = Arrangement.SpaceBetween) {
        repeat(2) { side ->
            val left = side == 0
            SeasonalCanvas(Modifier.width(sideWidth).fillMaxHeight().graphicsLayer {
                alpha = 1f - (scrollOffset() / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
            }) { seconds ->
                val time = if (left) seconds else seconds + 5.3f
                if (particles) when (event) {
                    SeasonalEvent.NewYear -> snowfall(colors, time, effects, .92f)
                    SeasonalEvent.Halloween -> embers(colors, time, effects, .83f, edgeSpread = .45f)
                }
                if (narrow) return@SeasonalCanvas
                val unit = minOf(size.width / 88f, size.height / 175f, density * 1.25f)
                val x = if (left) size.width - 88f * unit else 0f
                translate(x, size.height) {
                    scale(unit, unit, Offset.Zero) {
                        when (event) {
                            SeasonalEvent.NewYear -> snowySlope(colors, halo, time, left)
                            SeasonalEvent.Halloween -> lanterns(colors, checkNotNull(lantern), halo, time, left, size.height / unit)
                        }
                    }
                }
            }
        }
    }
}

private val snowBank = Path().apply {
    moveTo(1f, -14f)
    cubicTo(15f, -30f, 50f, -8f, 85f, -9f)
    cubicTo(70f, -2f, 9f, -1f, 1f, -14f)
    close()
}

private val branchSnow = Path().apply {
    moveTo(0f, 0f)
    lineTo(3.8f, 6.3f)
    quadraticTo(0f, 4f, -3.8f, 6.3f)
    close()
    moveTo(-3f, 9f)
    lineTo(3f, 9f)
    lineTo(5.5f, 12.5f)
    quadraticTo(2f, 12f, 0f, 10.8f)
    quadraticTo(-3f, 12.6f, -5.5f, 12.5f)
    close()
    moveTo(-5f, 16f)
    lineTo(5f, 16f)
    lineTo(7.5f, 19.5f)
    quadraticTo(1f, 19f, 0f, 17.5f)
    quadraticTo(-2f, 19f, -7.5f, 19.5f)
    close()
}

private fun DrawScope.snowySlope(colors: SauceColors, halo: Brush, time: Float, left: Boolean) {
    val blue = colors.frost
    val white = lerp(colors.snow, blue, .12f)
    fun spruce(x: Float, base: Float, zoom: Float, lit: Boolean = false) {
        translate(x, base - zoom * 23f) {
            scale(zoom, zoom, Offset.Zero) {
                drawPath(pine, if (lit) colors.success.content else blue, alpha = if (lit) 1f else .78f)
                drawPath(branchSnow, white)
                if (lit) {
                    val shine = .8f + .18f * sin(time * 2f)
                    scale(.55f, .55f, Offset.Zero) { drawCircle(halo, 18f, Offset.Zero, alpha = shine * .52f) }
                    spark(0f, 0f, 3.2f * shine, colors.pumpkinHighlight)
                    repeat(6) { i ->
                        val point = Offset((if (i % 2 == 0) -1f else 1f) * (1f + i * .65f), 6f + i * 2.9f)
                        drawCircle(colors.pumpkinHighlight, 1.1f, point, .8f + .18f * sin(time * 2f + i))
                        drawCircle(colors.candle, .58f, point)
                    }
                }
            }
        }
    }
    if (left) {
        spruce(20f, -16f, 1.56f)
        spruce(62f, -10f, 1.18f)
        spruce(37f, -12f, 2.32f, lit = true)
    } else {
        spruce(57f, -15f, 1.7f)
        spruce(30f, -11f, 1.22f)
    }
    scale(if (left) 1f else -1f, 1f, Offset(44f, 0f)) {
        drawPath(snowBank, blue, .65f)
        translate(top = -2f) { drawPath(snowBank, white) }
    }
}

private val moonRim = Stroke(1.05f)

private fun DrawScope.lanterns(
    colors: SauceColors, light: Lantern, halo: Brush, time: Float, left: Boolean, height: Float,
) {
    if (left) {
        translate(36f, 48f - height) {
            scale(1.7f, 1.7f, Offset.Zero) {
                drawCircle(halo, 18f, Offset.Zero, .36f)
                translate(2f, -9f) {
                    drawPath(moon, colors.pumpkinHighlight, .86f, moonRim)
                    drawPath(moon, colors.candle)
                }
            }
        }
        bat(56f, 72f - height, .82f, time * 1.8f, colors.textPrimary)
        jackOLantern(colors, light, 36f, -29f, 1.8f, time, -7f, compact = true)
        jackOLantern(colors, light, 63f, -19f, .92f, time + 1.2f, 8f, compact = true)
    } else {
        bat(31f, 62f - height, 1.15f, time * 1.6f, colors.textPrimary)
        bat(56f, 42f - height, .68f, time * 2f, colors.textPrimary)
        jackOLantern(colors, light, 46f, -24f, 1.35f, time, 9f, compact = true)
    }
}
