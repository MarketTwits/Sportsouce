package com.markettwits.core_ui.items.seasonal

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import com.markettwits.core_ui.items.image.DefaultImages
import com.markettwits.core_ui.items.theme.*
import kotlin.math.sin

/** Keep the same artwork, crop and measured size as the sign-in screen. */
@Composable
fun SauceWelcomeLogo(modifier: Modifier, onPhoto: Boolean = false) {
    val event = LocalSeasonalEvent.current
    val colors = SauceTheme.colors
    val lantern = if (event == SeasonalEvent.Halloween) rememberLantern() else null
    Box(modifier) {
        Image(
            painter = if (onPhoto || LocalDarkOrLightTheme.current) DefaultImages.SportSauceDarkLogo()
                else DefaultImages.SportSauceLightLogo(),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
        )
        if (event != null) {
            val reader = rememberSeasonalReader()
            Box(Modifier.matchParentSize().then(reader.visibility).graphicsLayer().drawWithCache {
                val cloth = Brush.verticalGradient(
                    listOf(colors.santaHighlight, colors.santaShade), -19f, 0f,
                )
                val edge = Stroke(1.05f)
                onDrawBehind {
                    val time = reader.seconds
                    val factor = size.width / 160f
                    translate(size.width / 2f, size.height / 2f) {
                        scale(factor, factor, Offset.Zero) {
                            when (event) {
                                SeasonalEvent.NewYear -> translate(-32f, -17f) {
                                    rotate(-14f, Offset.Zero) {
                                        drawPath(hat, cloth)
                                        drawPath(fur, colors.frost, .78f, edge)
                                        drawPath(fur, colors.snow)
                                        drawCircle(colors.frost, 4.5f, Offset(17f, -9f))
                                        drawCircle(colors.snow, 4f, Offset(17f, -9.5f))
                                    }
                                    spark(81f, 1f, 3.3f + .7f * sin(time * 2f), colors.frost)
                                    spark(85f, 9f, 1.9f, colors.pumpkinHighlight)
                                }
                                SeasonalEvent.Halloween -> {
                                    jackOLantern(colors, checkNotNull(lantern), 51f, 15f, .98f, time, 9f)
                                    bat(-48f, -18f, .91f, time * 2f, if (onPhoto) colors.snow else colors.brand)
                                }
                            }
                        }
                    }
                }
            })
        }
    }
}

private val hat = Path().apply {
    moveTo(-12f, 0f)
    cubicTo(-8f, -15f, -4f, -19f, 4f, -19f)
    quadraticTo(15f, -19f, 17f, -9f)
    quadraticTo(11f, -13f, 9f, -12f)
    lineTo(12f, 0f)
    close()
}
private val fur = Path().apply {
    moveTo(-12f, -4f)
    quadraticTo(0f, -7f, 12f, -4f)
    cubicTo(16f, -4f, 16f, 3f, 12f, 3f)
    quadraticTo(0f, 1f, -12f, 3f)
    cubicTo(-16f, 3f, -16f, -4f, -12f, -4f)
    close()
}

/** Draw in the unused annulus around the existing 20 dp refresh glyph. */
@Composable
internal fun SeasonalRefreshDecoration(modifier: Modifier, reveal: () -> Float) {
    val event = LocalSeasonalEvent.current ?: return
    val colors = SauceTheme.colors
    SeasonalCanvas(modifier) { time ->
        val fraction = reveal().coerceIn(0f, 1f)
        if (fraction <= 0f) return@SeasonalCanvas
        translate(center.x, center.y) {
            val factor = size.minDimension / 40f
            scale(factor, factor, Offset.Zero) {
                when (event) {
                    SeasonalEvent.NewYear -> {
                        rotate(time * 62f + fraction * 100f, Offset.Zero) {
                            crystal(0f, -15f, 4.1f, time * 32f, colors.frost, fraction)
                            drawCircle(colors.frost, 1.25f, Offset(0f, 15f), alpha = .78f * fraction)
                        }
                    }
                    SeasonalEvent.Halloween -> repeat(5) { i ->
                        rotate(i * 72f + time * 35f, Offset.Zero) {
                            val power = fraction * (.7f + .28f * sin(time * 3f + i))
                            drawCircle(colors.pumpkin, 3.5f, Offset(0f, -15f), alpha = power * .24f)
                            spark(0f, -15f, power * 3f, colors.pumpkinHighlight.copy(alpha = fraction))
                        }
                    }
                }
            }
        }
    }
}
