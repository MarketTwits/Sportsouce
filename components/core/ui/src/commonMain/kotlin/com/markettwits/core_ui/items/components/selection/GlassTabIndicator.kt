package com.markettwits.core_ui.items.components.selection

import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp as mix
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.theme.*
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings
import kotlin.math.abs
import kotlin.math.roundToInt

/** Coordinates belong to the inner row, so scroll, RTL and variable label widths share one path. */
@Stable
internal class GlassTabIndicator(val bounds: MutableList<Rect?>, private val position: State<Float>) {
    var finger by mutableStateOf<Float?>(null)
    class Release(val from: Float, val target: Int)
    var release by mutableStateOf<Release?>(null)
    var settling by mutableStateOf<Float?>(null)
    val value: Float get() = finger ?: settling ?: position.value

    fun indexAt(x: Float): Float? {
        val first = bounds.first()?.center?.x ?: return null
        val last = bounds.last()?.center?.x ?: return null
        if (first == last) return 0f
        val point = x.coerceIn(minOf(first, last), maxOf(first, last))
        for (i in 1..bounds.lastIndex) {
            val a = bounds[i - 1]?.center?.x ?: return null
            val b = bounds[i]?.center?.x ?: return null
            if (point in minOf(a, b)..maxOf(a, b) && a != b) return i - 1f + (point - a) / (b - a)
        }
        return null
    }
}

@Composable
internal fun rememberGlassTabIndicator(count: Int, position: State<Float>): GlassTabIndicator {
    val lens = remember(count, position) { GlassTabIndicator(List<Rect?>(count) { null }.toMutableStateList(), position) }
    LaunchedEffect(lens, lens.release) {
        val drag = lens.release ?: return@LaunchedEffect
        // The pager starts its own animation at the previous tab. Never pull the lens back there.
        animate(drag.from, drag.target.toFloat(), animationSpec = SauceMotion.resize()) { value, _ ->
            lens.settling = value
        }
        if (abs(position.value - drag.target) > .01f) {
            animate(0f, 1f, animationSpec = SauceMotion.press()) { fraction, _ ->
                lens.settling = drag.target + (position.value - drag.target) * fraction
            }
        }
        lens.settling = null
        lens.release = null
    }
    return lens
}

internal fun Modifier.tabBounds(bounds: MutableList<Rect?>, index: Int) = onPlaced {
    bounds[index] = Rect(it.positionInParent(), Size(it.size.width.toFloat(), it.size.height.toFloat()))
}

/** Drawing and label contrast must follow the same stretched edge, even in a scrolled RTL strip. */
private fun GlassTabIndicator.frame(stretch: Boolean): Rect? {
    val x = value.coerceIn(0f, bounds.lastIndex.toFloat())
    val index = x.toInt()
    val a = bounds[index] ?: return null
    val b = bounds.getOrNull(index + 1) ?: a
    val t = x - index
    if (t == 0f) return a
    val rect = lerp(a, b, t)
    if (!stretch) return rect
    val dx = minOf(rect.width * .10f, rect.height * .32f) * 4f * t * (1f - t)
    val dy = dx * .08f
    return Rect(rect.left - dx, rect.top + dy, rect.right + dx, rect.bottom - dy)
}

/** Recolour just the part of the glyphs inside the moving lens. No offscreen layer at rest. */
@Composable
internal fun Modifier.glassLabelContrast(lens: GlassTabIndicator, index: Int, selected: Int): Modifier {
    val colors = SauceTheme.colors
    val stretch = LocalSauceEffects.current != SauceEffects.Minimal && !LocalGlassAccessibilitySettings.current.reduceTransparency
    return drawWithCache {
        val paint = Paint()
        val label = size.toRect()
        onDrawWithContent {
            val tab = lens.bounds.getOrNull(index)
            val frame = if (lens.value == selected.toFloat()) null else lens.frame(stretch)
            if (tab == null || frame == null || (index != selected && !frame.overlaps(tab))) {
                drawContent()
            } else {
                drawContext.canvas.withSaveLayer(label, paint) {
                    drawContent()
                    if (index == selected) drawRect(colors.textPrimary, blendMode = BlendMode.SrcAtop)
                    drawRoundRect(
                        colors.onAction, frame.topLeft - tab.center + center, frame.size,
                        CornerRadius(frame.height / 2), blendMode = BlendMode.SrcAtop,
                    )
                }
            }
        }
    }
}

@Composable
internal fun Modifier.glassIndicator(
    lens: GlassTabIndicator,
    selected: Int,
    select: (Int) -> Unit,
    enabled: Boolean = true,
    outlined: Boolean = false,
    filled: Boolean = false,
): Modifier {
    val colors = SauceTheme.colors
    val dark = LocalDarkOrLightTheme.current
    val effects = LocalSauceEffects.current
    val optical = enabled && effects != SauceEffects.Minimal &&
        (!filled || !LocalGlassAccessibilitySettings.current.reduceTransparency)
    val commit by rememberUpdatedState(select)
    val gestures = if (!enabled) Modifier else Modifier.pointerInput(lens, selected) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val anchor = lens.bounds.getOrNull(selected) ?: return@awaitEachGesture
            if (!anchor.contains(down.position)) return@awaitEachGesture
            val slop = viewConfiguration.touchSlop
            var target = selected
            try {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull() ?: break
                    if (change.id != down.id || change.isConsumed) break
                    val delta = change.position - down.position
                    if (lens.finger == null) {
                        if (!change.pressed || abs(delta.y) > slop && abs(delta.y) >= abs(delta.x)) break
                        if (abs(delta.x) <= slop) continue
                        // A swipe towards the outside of an end tab still scrolls the strip.
                        val adjacent = if (selected == 0) 1 else selected - 1
                        if (selected == 0 || selected == lens.bounds.lastIndex) {
                            val other = lens.bounds.getOrNull(adjacent) ?: break
                            if ((other.center.x - anchor.center.x) * delta.x < 0f) break
                        }
                    }
                    change.consume()
                    if (change.position.y !in -slop..(size.height + slop) ||
                        change.position.x !in -slop..(size.width + slop)) break
                    val next = lens.indexAt(change.position.x) ?: break
                    lens.release = null
                    lens.finger = next
                    if (!change.pressed) {
                        target = next.roundToInt()
                        if (target != selected) commit(target)
                        break
                    }
                }
            } finally {
                lens.finger?.let {
                    lens.settling = it
                    lens.release = GlassTabIndicator.Release(it, target)
                    lens.finger = null
                }
            }
        }
    }
    return then(gestures).drawWithCache {
        val stroke = 1.dp.toPx()
        val edge = Stroke(stroke)
        val light = if (dark) colors.textPrimary else colors.surfaceRaised
        val sheen = if (!optical || filled) null else Brush.verticalGradient(
            0f to light.copy(alpha = if (dark) .20f else .62f),
            .47f to light.copy(alpha = .015f),
            1f to colors.action.copy(alpha = .11f),
        )
        val accent = if (filled && optical) Brush.verticalGradient(
            0f to mix(colors.action, light, .10f).copy(alpha = .70f),
            .30f to mix(colors.action, if (dark) light else colors.material.scrim, .14f).copy(alpha = .87f),
            .72f to mix(colors.action, if (dark) light else colors.material.scrim, .19f).copy(alpha = .84f),
            1f to colors.action.copy(alpha = .67f),
        ) else null
        val rim = if (accent != null) Brush.verticalGradient(
            0f to light.copy(alpha = .70f),
            .35f to light.copy(alpha = .10f),
            .72f to colors.action.copy(alpha = .30f),
            1f to light.copy(alpha = .42f),
        ) else null
        onDrawBehind {
            val rect = lens.frame(optical) ?: return@onDrawBehind
            if (rect.width <= stroke || rect.height <= stroke) return@onDrawBehind
            val left = rect.left.coerceAtLeast(0f)
            val width = rect.right.coerceAtMost(size.width) - left
            if (width <= stroke) return@onDrawBehind
            val height = rect.height
            val radius = CornerRadius(height / 2)
            val extent = Size(width, height)
            translate(left, rect.top) {
                if (accent != null && rim != null) {
                    drawRoundRect(accent, size = extent, cornerRadius = radius)
                    drawRoundRect(rim, Offset(stroke / 2, stroke / 2), Size(width - stroke, height - stroke),
                        radius, style = edge)
                    return@translate
                }
                if (enabled) drawRoundRect(if (filled) colors.action else colors.actionSoft, size = extent, cornerRadius = radius)
                if (sheen != null) drawRoundRect(sheen, size = extent, cornerRadius = radius)
                val border = when {
                    !enabled -> colors.border
                    outlined -> colors.action
                    else -> colors.action.copy(alpha = if (lens.finger == null) .32f else .65f)
                }
                drawRoundRect(border, Offset(stroke / 2, stroke / 2), Size(width - stroke, height - stroke),
                    radius, style = edge)
            }
        }
    }
}
