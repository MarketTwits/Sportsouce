package com.markettwits.sportsouce.settings.internal.settings_menu.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.markettwits.core_ui.items.components.selection.SauceGlassTabs
import com.markettwits.core_ui.items.components.topbar.LocalSauceTopBar
import com.markettwits.core_ui.items.components.topbar.SauceTopBarBackdrop
import com.markettwits.core_ui.items.components.topbar.rememberSauceTopBarState
import com.markettwits.core_ui.items.theme.*

/** A local sample: the tabs use the app's actual glass renderer and never change a start filter. */
@Composable
internal fun EffectsPreview() {
    val host = rememberSauceTopBarState(floating = true)
    var selected by remember { mutableIntStateOf(1) }
    val distance by animateFloatAsState(
        selected - 1f, tween(SauceMotion.progressMillis, easing = SauceMotion.feedbackEasing), label = "Trail panorama",
    )
    CompositionLocalProvider(LocalSauceTopBar provides host) {
        Box(
            Modifier.fillMaxWidth().clip(SauceShapes.card)
                .semantics { contentDescription = "Пример стеклянных вкладок. Выберите дистанцию" },
            contentAlignment = Alignment.BottomCenter,
        ) {
            SauceTopBarBackdrop(Modifier.matchParentSize()) {
                Box(Modifier.matchParentSize().trailPanorama { distance })
            }
            SauceGlassTabs(
                labels = listOf("5 км", "10 км", "21 км"),
                selectedIndex = selected,
                onSelected = { selected = it },
                compact = true,
                modifier = Modifier.padding(top = SauceSizes.touchTarget + SauceSpacing.large, bottom = SauceSpacing.small),
            )
        }
    }
}

/** Cache the scenery. Only layer offsets change during a selection, with no idle animation. */
@Composable
private fun Modifier.trailPanorama(position: () -> Float): Modifier {
    val colors = SauceTheme.colors
    val dark = LocalDarkOrLightTheme.current
    val sky = lerp(colors.background, colors.action, if (dark) .32f else .50f)
    val horizon = if (dark) lerp(colors.actionSoft, colors.warning.content, .44f) else colors.warning.container
    val sun = if (dark) colors.warning.content else lerp(horizon, colors.warning.content, .28f)
    val snow = if (dark) colors.textPrimary else colors.surfaceRaised
    val rock = if (dark) colors.actionSoft else colors.brand
    val ridge = lerp(rock, sky, .40f)
    val forest = lerp(rock, colors.material.scrim, .48f)
    return drawWithCache {
        val w = size.width
        val h = size.height
        val skyBrush = Brush.verticalGradient(listOf(sky, horizon), endY = h * .65f)
        fun Path.point(x: Float, y: Float) = lineTo(w * x, h * y)
        val mountains = Path().apply {
            moveTo(-.2f * w, .54f * h)
            point(.02f, .29f); point(.12f, .41f); point(.29f, .13f); point(.39f, .34f)
            point(.45f, .28f); point(.62f, .55f); point(.87f, .26f); point(1.2f, .56f)
            point(1.2f, 1f); point(-.2f, 1f); close()
        }
        val facets = Path().apply {
            moveTo(.29f * w, .13f * h)
            point(.24f, .36f); point(.30f, .32f); point(.38f, .56f); point(.54f, .62f)
            point(.39f, .34f); close()
            moveTo(.87f * w, .26f * h)
            point(.79f, .51f); point(.94f, .58f); close()
        }
        val summit = Path().apply {
            moveTo(.29f * w, .13f * h)
            point(.21f, .26f); point(.26f, .23f); point(.28f, .27f); point(.30f, .22f)
            point(.35f, .26f); close()
        }
        val valley = Path().apply {
            moveTo(-.2f * w, .34f * h)
            cubicTo(.26f * w, .39f * h, .34f * w, .83f * h, .84f * w, .97f * h)
            point(1.2f, 1f); point(-.2f, 1f); close()
        }
        val trees = Path().apply {
            moveTo(-.2f * w, h)
            for (i in -10..60) {
                val x = i / 50f
                val y = .90f - x * x * .49f
                val height = .04f + (i * i % 7) * .022f
                point(x - .018f, y); point(x, y - height); point(x + .018f, y)
            }
            point(1.2f, 1f); close()
        }
        onDrawBehind {
            val shift = position() * w
            drawRect(skyBrush)
            val center = Offset(w * .70f - shift * .04f, h * .29f)
            drawCircle(sun, h * .24f, center, alpha = .20f)
            drawCircle(sun, h * .16f, center, alpha = .34f)
            drawCircle(sun, h * .11f, center)
            translate(left = -shift * .08f) {
                drawPath(mountains, ridge)
                drawPath(facets, horizon, alpha = .34f)
                drawPath(summit, snow, alpha = .92f)
            }
            translate(left = -shift * .12f) { drawPath(valley, rock) }
            translate(left = -shift * .18f) { drawPath(trees, forest) }
        }
    }
}
