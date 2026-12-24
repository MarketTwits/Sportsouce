package com.markettwits.core_ui.items.seasonal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import com.markettwits.core_ui.items.theme.*
import kotlin.math.*

// Brushes use local lantern coordinates and are reused while the candle flickers.
internal class Lantern(colors: SauceColors) {
    val halo = Brush.radialGradient(
        0f to colors.candle, .56f to colors.pumpkinHighlight.copy(alpha = .86f),
        .78f to colors.pumpkin.copy(alpha = .43f),
        1f to colors.pumpkin.copy(alpha = 0f), center = Offset.Zero, radius = 23f,
    )
    val flame = Brush.radialGradient(
        0f to colors.candle, .48f to colors.pumpkinHighlight.copy(alpha = .65f),
        1f to colors.pumpkinHighlight.copy(alpha = 0f), center = Offset.Zero, radius = 6f,
    )
    val rind = Brush.verticalGradient(
        0f to colors.pumpkinHighlight, .38f to colors.pumpkin,
        1f to colors.pumpkinShade, startY = -10f, endY = 10f,
    )
    val core = Brush.verticalGradient(
        listOf(colors.pumpkinHighlight, colors.candle, colors.pumpkinHighlight), -5f, 7f,
    )
}

@Composable
internal fun rememberLantern(): Lantern {
    val colors = SauceTheme.colors
    return remember(colors) { Lantern(colors) }
}

private val face = Path().apply {
    moveTo(-8f, -4.5f)
    quadraticTo(-5f, -3.4f, -1.6f, -1.2f)
    quadraticTo(-7.4f, 1.3f, -8f, -4.5f)
    close()
    moveTo(8f, -4.5f)
    quadraticTo(5f, -3.4f, 1.6f, -1.2f)
    quadraticTo(7.4f, 1.3f, 8f, -4.5f)
    close()
    moveTo(-8f, 1.2f)
    lineTo(-4.2f, 2.7f)
    lineTo(-4.2f, 4.1f)
    lineTo(-2.2f, 4.3f)
    lineTo(-2.2f, 3f)
    lineTo(2.2f, 3f)
    lineTo(2.2f, 4.3f)
    lineTo(4.2f, 4.1f)
    lineTo(4.2f, 2.7f)
    lineTo(8f, 1.2f)
    quadraticTo(5.5f, 6.7f, 1.1f, 6.9f)
    lineTo(1f, 5.5f)
    lineTo(-1f, 5.5f)
    lineTo(-1.1f, 6.9f)
    quadraticTo(-5.5f, 6.7f, -8f, 1.2f)
    close()
}
private val stem = Path().apply {
    moveTo(-2f, -8f)
    quadraticTo(-2f, -13f, 4f, -14f)
    lineTo(5f, -12f)
    quadraticTo(2f, -11f, 2f, -8f)
    close()
}
private val faceEdge = Stroke(1.7f, join = StrokeJoin.Round)
private val rim = Stroke(.67f)

internal fun DrawScope.jackOLantern(
    colors: SauceColors, light: Lantern, x: Float, y: Float, zoom: Float, seconds: Float, tilt: Float, compact: Boolean = false,
) {
    val flame = candleLight(seconds)
    translate(x, y) {
        scale(zoom, zoom, Offset.Zero) {
            val haloWidth = if (compact) .78f else 1f
            val haloHeight = if (compact) .54f else 1f
            translate(if (compact) -1.5f else 0f, if (compact) -1.2f else 0f) {
                scale(haloWidth, haloHeight, Offset.Zero) {
                    drawCircle(light.halo, 23f, Offset.Zero, alpha = flame)
                }
            }
            drawOval(colors.pumpkinCut, Offset(-12f, 8f), Size(24f, 3f), alpha = .32f)
            rotate(tilt, Offset.Zero) {
                drawPath(stem, colors.pumpkinCut)
                for (i in 2 downTo 0) {
                    val h = 10f - i * .72f
                    val w = 6.4f - i * .38f
                    fun lobe(cx: Float) {
                        val origin = Offset(cx - w, -h)
                        val bounds = Size(2 * w, 2 * h)
                        drawOval(light.rind, origin, bounds)
                        drawOval(colors.pumpkinShade, origin, bounds, .64f, rim)
                    }
                    lobe(i * 3.95f)
                    if (i != 0) lobe(-i * 3.95f)
                }
                drawPath(face, colors.pumpkinCut, style = faceEdge)
                drawPath(face, light.core)
                drawPath(face, colors.snow, alpha = (flame - .4f) * .72f)
                // Cast light onto the edges of each cut without blurring the silhouette.
                fun glow(x: Float, y: Float, width: Float) {
                    translate(x, y) {
                        scale(width, .68f, Offset.Zero) {
                            drawCircle(light.flame, 6f, Offset.Zero, alpha = flame * .62f)
                        }
                    }
                }
                glow(-5f, -2f, .98f)
                glow(5f, -2f, .98f)
                glow(0f, 4f, 1.53f)
            }
        }
    }
}

internal val moon = Path().apply {
    moveTo(0f, 0f)
    cubicTo(-16f, 3f, -7f, 25f, 6f, 15f)
    cubicTo(-2f, 16f, -6f, 6f, 0f, 0f)
    close()
}

private val bat = Path().apply {
    moveTo(-11f, -6f)
    quadraticTo(-5f, -6f, -2f, -2f)
    lineTo(-1.6f, -4f); lineTo(0f, -2.6f); lineTo(1.6f, -4f); lineTo(2f, -2f)
    quadraticTo(5f, -6f, 11f, -6f)
    quadraticTo(8f, -3f, 9f, 1f)
    quadraticTo(5f, -1f, 4f, 3f)
    quadraticTo(1f, 2f, 0f, 6f)
    quadraticTo(-1f, 2f, -4f, 3f)
    quadraticTo(-5f, -1f, -9f, 1f)
    quadraticTo(-8f, -3f, -11f, -6f)
    close()
}

internal fun DrawScope.bat(x: Float, y: Float, factor: Float, phase: Float, color: Color) {
    translate(x, y + sin(phase) * 1.8f) {
        rotate(-14f, Offset.Zero) {
            scale(factor, factor * (.85f + .15f * sin(phase * 3)), Offset.Zero) { drawPath(bat, color) }
        }
    }
}

internal val web = Path().apply {
    for (i in 0..3) {
        moveTo(0f, 0f)
        lineTo(60f - 20f * i, i * 22f)
    }
    for (i in 1..3) {
        val r = i * 18f
        moveTo(r, 0f)
        quadraticTo(.72f * r, .12f * r, .67f * r, .37f * r)
        quadraticTo(.42f * r, .48f * r, .33f * r, .73f * r)
        quadraticTo(.12f * r, .8f * r, 0f, 1.1f * r)
    }
}

private val webStroke = Stroke(1.25f)

internal fun DrawScope.halloweenScene(colors: SauceColors, seconds: Float, light: Lantern) {
    translate(13f, 3f) { drawPath(moon, colors.warning.content) }
    val flight = (seconds + 8f) % 12f
    if (flight < 2.5f) {
        val x = flight * 46f - 10f
        bat(x, 12f - 6f * sin(flight * 1.26f), .59f, flight * 4f, colors.brand)
    }
    bat(27f, 19f, .8f, seconds * 2f, colors.brand)
    bat(37f, 7f, .5f, seconds * 2f + 2f, colors.brand)
    jackOLantern(colors, light, 51f, 21f, .79f, seconds + 2f, -9f, compact = true)
    jackOLantern(colors, light, 75f, 17.5f, 1.21f, seconds, 6f, compact = true)
    spark(58f, 5f, 2.5f, colors.pumpkinHighlight)
}

internal fun DrawScope.pumpkinPatch(colors: SauceColors, seconds: Float, right: Boolean, light: Lantern) {
    if (right) {
        translate(26f, 6f) { drawPath(moon, colors.warning.content) }
        bat(41f, 34f, 1.04f, seconds * 2f, colors.brand)
        jackOLantern(colors, light, 33f, 70f, 2.13f, seconds, -6f)
    } else {
        drawPath(web, colors.textSecondary, alpha = .36f, style = webStroke)
        bat(47f, 29f, .8f, seconds * 2f + 2f, colors.brand)
        jackOLantern(colors, light, 47f, 55f, 1.21f, seconds + 1f, 9f)
        jackOLantern(colors, light, 21f, 72f, 1.76f, seconds + 2f, -7f)
    }
    repeat(8) { i ->
        val fraction = (i * .618f + seconds * .21f) % 1f
        val x = 5f + i * 19 % 57 + 3f * sin(i + seconds * 1.4f)
        spark(x, 54f - 47f * fraction, 2.15f * sin(fraction * PI.toFloat()), colors.pumpkinHighlight)
    }
}

internal fun DrawScope.embers(
    colors: SauceColors, seconds: Float, effects: SauceEffects, opacity: Float, edgeSpread: Float = .11f,
) {
    val count = if (effects == SauceEffects.Full) 22 else 12
    repeat(count) { i ->
        val fraction = (i * .414214f + seconds * (.14f + i % 3 * .03f)) % 1f
        val edge = size.width * (.018f + edgeSpread * ((i * .618034f) % 1f))
        val x = if (i % 2 == 0) edge else size.width - edge
        val center = Offset(x + density * 5f * sin(i + seconds), size.height * (1f - fraction))
        val alpha = opacity * sin(fraction * PI.toFloat())
        val radius = density * (.86f + (i % 4) * .31f)
        drawCircle(colors.pumpkin, radius * 2f, center, alpha = .21f * alpha)
        drawCircle(colors.pumpkinHighlight, radius, center, alpha = alpha)
        drawCircle(colors.candle, radius * .55f, center, alpha = alpha)
    }
}
