package com.markettwits.core_ui.items.seasonal

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.graphicsLayer
import com.markettwits.core_ui.items.components.toolbar.CollapsingToolbarScaffoldState
import com.markettwits.core_ui.items.theme.*

// Only the isolated drawing layer observes time. Parked tabs and offscreen headers stop ticking.
@Composable
internal fun SeasonalCanvas(
    modifier: Modifier,
    draw: DrawScope.(Float) -> Unit,
) {
    val reader = rememberSeasonalReader()
    Canvas(modifier.then(reader.visibility).graphicsLayer { clip = true }) { draw(reader.seconds) }
}

@Composable
fun SeasonalSearchDecoration(modifier: Modifier = Modifier) {
    val event = LocalSeasonalEvent.current ?: return
    val colors = SauceTheme.colors
    val effects = LocalSauceEffects.current
    val lantern = if (event == SeasonalEvent.Halloween) rememberLantern() else null
    SeasonalCanvas(modifier.height(SauceSpacing.section)) { seconds ->
        if (size.width < SauceSizes.touchTarget.toPx()) return@SeasonalCanvas
        val factor = minOf(size.width / 96f, size.height / 32f)
        translate(size.width - 96f * factor, (size.height - 32f * factor) / 2) {
            scale(factor, factor, Offset.Zero) {
                when (event) {
                    SeasonalEvent.NewYear -> winterScene(colors, seconds, effects)
                    SeasonalEvent.Halloween -> halloweenScene(colors, seconds, checkNotNull(lantern))
                }
            }
        }
    }
}

@Composable
fun SeasonalProfileDecoration(modifier: Modifier = Modifier, scrolling: () -> Boolean = { false }) {
    val event = LocalSeasonalEvent.current ?: return
    val opacity = scrollOpacity(scrolling)
    val colors = SauceTheme.colors
    val effects = LocalSauceEffects.current
    val lantern = if (event == SeasonalEvent.Halloween) rememberLantern() else null
    SeasonalCanvas(modifier) { seconds ->
        val inset = (size.width - SauceSizes.authFormMaxWidth.toPx()).coerceAtLeast(0f) / 2
        val halfGap = size.width / 2 - inset - SauceSizes.touchTarget.toPx() * 2.45f
        if (event == SeasonalEvent.NewYear) snowfall(colors, seconds, effects, opacity.value)
        if (halfGap < SauceSpacing.section.toPx()) return@SeasonalCanvas
        val factor = minOf(halfGap / 70f, size.height / 100f)
        repeat(2) { side ->
            val right = side == 1
            val x = inset + SauceSizes.touchTarget.toPx() * 1.35f
            translate(if (right) size.width - x else x, 0f) {
                scale(if (right) -factor else factor, factor, Offset.Zero) {
                    when (event) {
                        SeasonalEvent.NewYear -> ornaments(colors, seconds, right)
                        SeasonalEvent.Halloween -> pumpkinPatch(colors, seconds, right, checkNotNull(lantern))
                    }
                }
            }
        }
    }
}

@Composable
private fun scrollOpacity(scrolling: () -> Boolean) = animateFloatAsState(
    if (scrolling()) .24f else 1f, SauceMotion.resize(), label = "Seasonal scroll fade",
)

// A non-interactive sibling of the feed. Fade with the toolbar and never cover a form or error.
@Composable
fun SeasonalAtmosphere(
    toolbar: CollapsingToolbarScaffoldState? = null,
    modifier: Modifier = Modifier,
    scrolling: () -> Boolean = { false },
) {
    fun visibility(): Float = if (toolbar == null) 1f else
        1f + toolbar.offsetY.toFloat() / toolbar.toolbarState.height.coerceAtLeast(1)
    val event = LocalSeasonalEvent.current ?: return
    val effects = LocalSauceEffects.current
    val scale = rememberCoroutineScope().coroutineContext[MotionDurationScale]
    if (effects == SauceEffects.Minimal || scale?.scaleFactor == 0f) return
    val visible by remember(toolbar) { derivedStateOf { visibility() > 0f } }
    if (!visible) return
    val colors = SauceTheme.colors
    val fade = scrollOpacity(scrolling)
    val layer = if (toolbar == null) modifier else modifier.heightIn(max = SauceSizes.seasonalAtmosphereHeight).fillMaxHeight(.85f)
    SeasonalCanvas(layer.fillMaxWidth()) { seconds ->
        val opacity = visibility().coerceIn(0f, 1f) * fade.value
        when (event) {
            SeasonalEvent.NewYear -> snowfall(colors, seconds, effects, opacity, edgesOnly = toolbar != null)
            SeasonalEvent.Halloween -> embers(colors, seconds, effects, opacity)
        }
    }
}

private val star = Path().apply {
    moveTo(0f, -1f)
    quadraticTo(.12f, -.12f, 1f, 0f)
    quadraticTo(.12f, .12f, 0f, 1f)
    quadraticTo(-.12f, .12f, -1f, 0f)
    quadraticTo(-.12f, -.12f, 0f, -1f)
    close()
}

internal fun DrawScope.spark(x: Float, y: Float, radius: Float, color: Color) {
    translate(x, y) { scale(radius, radius, Offset.Zero) { drawPath(star, color) } }
}
