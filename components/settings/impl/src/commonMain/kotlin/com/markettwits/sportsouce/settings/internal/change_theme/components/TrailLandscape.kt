package com.markettwits.sportsouce.settings.internal.change_theme.components

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import com.markettwits.core_ui.items.theme.*

/** A single continuous race course, including across the two halves of the system preview. */
internal fun DrawScope.trailLandscape(palette: SauceColors, progress: Float, travel: Float) {
    val day = palette == LightSauceColors
    val black = palette == DeepBlackSauceColors
    val w = size.width
    val h = size.height
    val light = LightSauceColors.surface
    val ink = DeepBlackSauceColors.background
    val blue = LightSauceColors.action
    val ice = DarkSauceColors.action
    val sky = when {
        day -> lerp(blue, ice, .57f)
        black -> ink
        else -> DarkSauceColors.brandContainer
    }
    val horizon = when {
        day -> lerp(DarkSauceColors.warning.content, light, .46f)
        black -> DeepBlackSauceColors.brandContainer
        else -> lerp(blue, ice, .42f)
    }
    val peak = when {
        day -> lerp(blue, LightSauceColors.brand, .45f)
        black -> DeepBlackSauceColors.actionSoft
        else -> DarkSauceColors.actionSoft
    }
    val snow = if (day) light else lerp(ice, sky, .4f)
    val ground = if (day) LightSauceColors.brandContainer else palette.background
    val frame = Path().apply { addRoundRect(RoundRect(size.toRect(), CornerRadius(size.minDimension * .14f))) }
    clipPath(frame) {
        drawRect(Brush.verticalGradient(listOf(sky, horizon), endY = h * .65f))
        val orb = Offset(w * if (day) .25f else .77f, h * (.25f + .16f * (1f - progress)))
        val radius = size.minDimension * .106f
        drawCircle(Brush.radialGradient(listOf(light.copy(alpha = .46f), light.copy(alpha = 0f)), orb, radius * 2.45f),
            radius * 2.45f, orb)
        if (day) {
            drawCircle(light, radius, orb)
        } else {
            val disc = Path().apply { addOval(Rect(orb, radius)) }
            val shade = Path().apply { addOval(Rect(orb + Offset(radius * .46f, -radius * .36f), radius * .92f)) }
            drawPath(disc - shade, light)
            repeat(13) { i ->
                val x = ((i * 43 + 8) % 93) * .01f
                val y = ((i * 23 + 3) % 34 + 5) * .01f
                if (x < .6f || x > .91f) drawCircle(light.copy(alpha = .8f), radius * if (i % 3 == 0) .08f else .05f, Offset(w * x, h * y))
            }
        }
        // Coordinates in a 100 × 100 view box keep the ridges aligned across aspect ratios.
        scale(w / 100f, h / 100f, Offset.Zero) {
            fun polygon(color: Color, vararg points: Int) {
                val path = Path().apply {
                    moveTo(points[0].toFloat(), points[1].toFloat())
                    for (i in 2 until points.size step 2) lineTo(points[i].toFloat(), points[i + 1].toFloat())
                    close()
                }
                drawPath(path, color)
            }
            polygon(lerp(horizon, peak, .36f), 0,32, 19,53, 32,40, 51,61, 82,39, 93,48, 100,38, 100,100, 0,100)
            polygon(lerp(peak, ice, .38f), 0,76, 26,49, 33,52, 53,23, 81,54, 100,46, 100,100, 0,100)
            polygon(peak, 53,23, 81,54, 100,46, 100,79, 45,76, 56,48, 49,49)
            polygon(snow, 38,45, 53,23, 68,40, 57,34, 60,41, 52,36, 44,44, 46,39)
            polygon(lerp(ground, peak, .55f), 0,49, 18,55, 42,71, 65,63, 85,53, 100,58, 100,100, 0,100)
            polygon(ground, 0,63, 25,70, 47,76, 75,69, 100,61, 100,100, 0,100)
            for (i in 0..6) {
                val x = if (i < 4) i * 6 + 2 else 96 - (i - 4) * 7
                val y = 68 + minOf(x, 100 - x) / 3
                val top = y - 10 - (i * 7 % 13)
                polygon(ground, x-4,y, x,top, x+4,y)
            }
            val trail = Path().apply {
                moveTo(52f, 73f)
                cubicTo(22f, 80f, 81f, 80f, 51f, 88f)
                cubicTo(34f, 92f, 28f, 96f, 26f, 100f)
                lineTo(49f, 100f)
                cubicTo(49f, 92f, 71f, 90f, 68f, 84f)
                cubicTo(66f, 78f, 37f, 80f, 52f, 73f)
            }
            drawPath(trail, if (day) DarkSauceColors.warning.content else palette.action)
            drawLine(light, Offset(52f, 73f), Offset(52f, 55f), strokeWidth = 1.2f)
            polygon(if (day) DarkSauceColors.warning.content else light, 52,55, 64,59, 52,63)
        }
        if (travel > 0f && travel < 1f) {
            val course = Path().apply {
                moveTo(w * .37f, h)
                cubicTo(w * .44f, h * .92f, w * .65f, h * .9f, w * .63f, h * .84f)
                cubicTo(w * .6f, h * .79f, w * .38f, h * .81f, w * .52f, h * .73f)
            }
            val path = PathMeasure().apply { setPath(course, false) }
            val point = path.getPosition(travel * path.length)
            val pulse = radius * .42f * minOf(1f, (1f - travel) * 6f, travel * 6f)
            drawCircle(light, pulse, point)
            drawCircle(blue, pulse * .6f, point)
        }
    }
}
