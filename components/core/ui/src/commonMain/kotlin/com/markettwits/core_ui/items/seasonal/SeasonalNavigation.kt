package com.markettwits.core_ui.items.seasonal

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.markettwits.core_ui.items.theme.*
import kotlin.math.abs
import kotlin.math.sin

/** Artwork sits in the existing top margin. Only the moving lens can invalidate the drawing. */
@Composable
fun Modifier.seasonalNavigationRim(count: Int, inset: Dp, position: () -> Float): Modifier {
    val event = LocalSeasonalEvent.current ?: return this
    if (count < 3) return this
    val colors = SauceTheme.colors
    val minimal = LocalSauceEffects.current == SauceEffects.Minimal
    val reader = rememberSeasonalReader()
    val lantern = if (event == SeasonalEvent.Halloween) rememberLantern() else null
    return then(reader.visibility).drawWithCache {
        val width = size.width / density
        val slot = (width - 2 * inset.value) / count
        if (slot < SauceSizes.touchTarget.value) return@drawWithCache onDrawWithContent { drawContent() }

        // Place the taller silhouettes between icons, clear of the notification badges.
        val left = inset.value + slot
        val right = width - left
        val snow = event == SeasonalEvent.NewYear
        val tint = if (snow) colors.frost else colors.pumpkin
        val light = if (snow) colors.snow else colors.candle
        val halo = Brush.radialGradient(
            listOf(tint.copy(alpha = .8f), tint.copy(alpha = 0f)), center = Offset.Zero, radius = 8f,
        )
        val warmHalo = Brush.radialGradient(
            listOf(colors.pumpkinHighlight.copy(alpha = .8f), colors.pumpkinHighlight.copy(alpha = 0f)),
            center = Offset.Zero, radius = 8f,
        )
        val snowEdge = Stroke(.72f)
        val silk = Stroke(2.2f)
        val reflection = Brush.radialGradient(
            listOf(tint.copy(alpha = .46f), tint.copy(alpha = 0f)), center = Offset.Zero, radius = 18f,
        )
        val ice = Brush.verticalGradient(
            listOf(colors.snow, lerp(colors.snow, colors.frost, .42f), colors.frost),
            startY = -4f, endY = 5f,
        )
        val sparks = floatArrayOf(left - 17f, left + minOf(31f, slot * .36f), right - 18f, right + 16f)
        val wire = Path().apply {
            moveTo(left, 0f)
            quadraticTo(width / 2f, 7f, right, 0f)
        }
        val rtl = layoutDirection == LayoutDirection.Rtl
        onDrawWithContent {
            drawContent()
            val time = reader.seconds
            val active = if (minimal) -1f else position()
            val center = inset.value + (active + .5f) * slot
            val focus = if (rtl) width - center else center
            fun intensity(x: Float) = if (active < 0f) 0f else (1f - abs(x - focus) / slot).coerceIn(0f, 1f)

            scale(density, density, Offset.Zero) {
                translate(top = 1.5f) {
                    if (snow) {
                        drawPath(wire, colors.action, alpha = .42f, style = snowEdge)
                        repeat(7) { i ->
                            val t = (i + 1f) / 8f
                            val x = left + (right - left) * t
                            val y = 14f * t * (1f - t)
                            val wave = if (minimal) 0f else .5f + .5f * sin(time * 2.4f - i * .9f)
                            val power = (.7f * intensity(x) + .3f * wave).coerceIn(0f, 1f)
                            val bulb = if (i % 2 == 0) colors.pumpkinHighlight else tint
                            translate(x, y) {
                                val glow = if (i % 2 == 0) warmHalo else halo
                                if (!minimal) translate(top = 3f) {
                                    scale(1.7f, .74f, Offset.Zero) {
                                        drawCircle(glow, 8f, Offset.Zero, alpha = .32f * power)
                                    }
                                }
                                drawCircle(glow, 8f, Offset.Zero, alpha = .24f + .76f * power)
                                drawCircle(bulb, 1.8f + .65f * power, Offset.Zero)
                                drawCircle(light, .9f + .35f * power, Offset.Zero)
                            }
                        }
                        repeat(2) { side ->
                            val x = if (side == 0) left else right
                            val power = intensity(x)
                            translate(x, 0f) {
                                val length = ((left - size.height / density * .5f) / 48f).coerceIn(.3f, 1f)
                                scale(if (side == 0) length else -length, 1f, Offset.Zero) {
                                    drawPath(snowCap, tint, alpha = .72f, style = snowEdge)
                                    drawPath(snowCap, ice)
                                    drawPath(frostLine, colors.snow, alpha = .8f, style = snowEdge)
                                }
                                val radius = 6.3f + 1.2f * power
                                crystal(0f, .8f, radius, 12f + power * 30f, colors.action, .9f)
                                crystal(0f, 0f, radius, 12f + power * 30f, lerp(light, tint, .32f), 1f)
                            }
                        }
                    } else {
                        val power = intensity(right)
                        translate(right, 7f) {
                            scale(1.52f, .63f, Offset.Zero) {
                                drawCircle(reflection, 18f, Offset.Zero, alpha = .78f * candleLight(time))
                            }
                        }
                        // Follow the curved end of the dock. Stay outside the profile icon and badge.
                        translate(width - 4f, 19f) {
                            scale(-.29f, .29f, Offset.Zero) {
                                drawPath(web, colors.textSecondary, alpha = .44f, style = silk)
                            }
                        }
                        jackOLantern(colors, checkNotNull(lantern), right, 3f, .78f, time + power * .46f, 7f, compact = true)
                        bat(left, 2f, .94f, intensity(left) * 1.5f, colors.brand)
                        bat(left + minOf(18f, slot * .24f), 0f, .55f, intensity(left) + .5f, colors.brand)
                        for (x in sparks) {
                            translate(x, 2f) {
                                drawCircle(halo, 8f, Offset.Zero, alpha = .45f + .55f * intensity(x))
                                spark(0f, 0f, 2.4f + intensity(x), colors.pumpkinHighlight)
                            }
                        }
                    }
                }
            }
        }
    }.graphicsLayer() // Retain the glass and labels while only the lights change.
}

private val frostLine = Path().apply {
    moveTo(-43f, .1f)
    quadraticTo(-37f, -.3f, -33f, -2f)
    quadraticTo(-28f, -4.5f, -21f, -2f)
}

private val snowCap = Path().apply {
    moveTo(-48f, 1f)
    cubicTo(-44f, -3f, -39f, -1f, -35f, -3f)
    cubicTo(-30f, -6f, -23f, -5f, -20f, -3f)
    cubicTo(-13f, -4f, -12f, -1f, -4f, -1f)
    quadraticTo(-1f, 2f, -12f, 2f)
    cubicTo(-16f, 2f, -14f, 6f, -17f, 6f)
    cubicTo(-20f, 6f, -18f, 2f, -22f, 2f)
    cubicTo(-33f, 1f, -41f, 5f, -48f, 1f)
    close()
}
