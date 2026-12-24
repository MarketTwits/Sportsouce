package com.markettwits.core_ui.items.seasonal

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import com.markettwits.core_ui.items.theme.*
import kotlin.math.*

private val iceCrystal = Path().apply {
    repeat(6) { arm ->
        val angle = arm * PI / 3
        val x = cos(angle).toFloat()
        val y = sin(angle).toFloat()
        moveTo(0f, 0f)
        lineTo(x, y)
        moveTo(x * .74f - y * .21f, y * .74f + x * .21f)
        lineTo(x * .52f, y * .52f)
        lineTo(x * .74f + y * .21f, y * .74f - x * .21f)
    }
}
private val crystalStroke = Stroke(.15f, cap = StrokeCap.Round)

internal fun DrawScope.crystal(x: Float, y: Float, radius: Float, angle: Float, color: Color, opacity: Float) {
    translate(x, y) {
        rotate(angle, Offset.Zero) {
            scale(radius, radius, Offset.Zero) { drawPath(iceCrystal, color, opacity, crystalStroke) }
        }
    }
}

// All three depths share the same slow wind front, with greater parallax in the foreground.
private enum class SnowLayer(val speed: Float, val radius: Float, val opacity: Float, val drift: Float) {
    Far(15f, .8f, .46f, .42f),
    Middle(27f, 1.35f, .69f, .72f),
    Near(41f, 1.95f, .92f, 1f),
}

// Stable positions across resizes. Near flakes fall faster, drift further and catch more light.
internal fun DrawScope.snowfall(
    colors: SauceColors, seconds: Float, effects: SauceEffects, opacity: Float = 1f, edgesOnly: Boolean = false,
) {
    val width = size.width / density
    val height = size.height / density
    if (width <= 0f || height <= 0f) return
    val count = (width * height / 1450f).toInt().coerceIn(18, 110)
    val ice = colors.frost
    val snow = colors.snow
    val wind = winterWind(seconds)
    scale(density, density, Offset.Zero) {
        repeat(if (effects == SauceEffects.Full) count else count / 2) { i ->
            val layer = when (i % 7) {
                0 -> SnowLayer.Near
                2, 4, 6 -> SnowLayer.Middle
                else -> SnowLayer.Far
            }
            val speed = layer.speed + (i * 13 % 9)
            val fall = ((i * .414214f) + seconds * speed / height) % 1f
            val y = fall * height
            val x = width * ((i * .618034f + .07f) % 1f) +
                layer.drift * (wind + 10f * sin(seconds * .86f + i))
            val edge = min(x, width - x) / width
            val fade = minOf(1f, fall * 9f, (1f - fall) * 2.4f)
            // Keep the text column and tab labels clear on screens without a dedicated cover.
            val contrast = if (edgesOnly) (.95f - edge * 5f).coerceIn(0f, .8f) else 1f
            if (contrast == 0f) return@repeat
            val alpha = opacity * fade * contrast * layer.opacity
            if (layer == SnowLayer.Near && edge < .24f) {
                val r = if (i % 21 == 0) 8.5f else 5.2f
                val rotation = i * 18f + seconds * (if (i % 2 == 0) 11f else -9f)
                crystal(x, y, r, rotation, ice, alpha)
                crystal(x, y - .7f, r, rotation, snow, alpha)
            } else {
                val radius = layer.radius
                drawCircle(ice, radius + .55f, Offset(x, y), alpha = alpha * .55f)
                drawCircle(snow, radius, Offset(x, y - .45f), alpha = alpha)
            }
        }
    }
}

internal val pine = Path().apply {
    moveTo(0f, 0f)
    lineTo(5.5f, 9f); lineTo(3f, 9f); lineTo(8f, 16f); lineTo(5f, 16f)
    lineTo(10f, 23f); lineTo(-10f, 23f); lineTo(-5f, 16f); lineTo(-8f, 16f)
    lineTo(-3f, 9f); lineTo(-5.5f, 9f)
    close()
}

private val drift = Path().apply {
    moveTo(4f, 29f)
    cubicTo(30f, 23f, 48f, 29f, 62f, 26f)
    quadraticTo(77f, 24f, 96f, 29f)
    quadraticTo(64f, 35f, 4f, 29f)
    close()
}

internal fun DrawScope.winterScene(colors: SauceColors, seconds: Float, effects: SauceEffects) {
    val ice = colors.frost
    val snow = colors.snow
    fun tree(x: Float, y: Float, factor: Float, color: Color) {
        translate(x, y) {
            scale(factor, factor, Offset.Zero) {
                drawPath(pine, color)
                scale(.53f, .34f, Offset.Zero) { drawPath(pine, snow) }
            }
        }
    }
    drawPath(drift, ice, .45f)
    drawOval(snow, Offset(28f, 27f), Size(61f, 4f))
    tree(41f, 11f, .74f, colors.action.copy(alpha = .7f))
    tree(79f, 9f, .84f, colors.action)
    tree(60f, 4f, 1.08f, colors.success.content)
    drawCircle(colors.candle, 1.1f, Offset(60f, 15f))
    drawCircle(colors.candle, 1.1f, Offset(56f, 23f))
    drawCircle(colors.candle, 1.1f, Offset(63f, 20f))
    spark(60f, 4f, 3.3f + .6f * sin(4f * seconds), colors.pumpkinHighlight)
    crystal(18f, 14f + sin(seconds) * 2f, 7.5f, seconds * 13f, ice, .95f)
    repeat(if (effects == SauceEffects.Full) 24 else 12) { i ->
        val fall = (i * .4142f + seconds * (.24f + i % 3 * .08f)) % 1f
        val x = 4f + i * 31 % 87 + 2f * sin(fall * 6.28f + i)
        drawCircle(if (i % 3 == 0) ice else snow, if (i % 3 == 0) 1.33f else .91f,
            Offset(x, 32f * fall), alpha = sin(PI.toFloat() * fall))
    }
}

internal fun DrawScope.ornaments(colors: SauceColors, seconds: Float, right: Boolean) {
    val blue = colors.action
    val gold = colors.warning.content
    fun ball(x: Float, end: Float, radius: Float, color: Color) {
        rotate(sin(seconds * 1.8f + x) * 4f, Offset(x, 0f)) {
            drawLine(color, Offset(x, 0f), Offset(x, end), 1f, alpha = .48f)
            drawCircle(color, radius, Offset(x, end))
            drawCircle(colors.snow, radius * .22f, Offset(x - radius * .29f, end - radius * .34f), alpha = .9f)
        }
    }
    ball(19f, if (right) 32f else 50f, 8f, blue)
    ball(43f, if (right) 59f else 28f, 5.5f, gold)
    crystal(29f, if (right) 80f else 75f, 10f, seconds * 10f, colors.frost, .94f)
    spark(56f, if (right) 22f else 44f, 3.5f, gold)
}
