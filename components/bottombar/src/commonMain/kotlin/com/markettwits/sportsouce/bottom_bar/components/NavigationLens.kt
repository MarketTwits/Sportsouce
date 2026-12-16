package com.markettwits.sportsouce.bottom_bar.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.haptics.rememberSauceHaptics
import com.markettwits.core_ui.items.theme.LocalDarkOrLightTheme
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

/** Position is measured in logical tabs, including in RTL. Only release commits navigation. */
@Stable
internal class NavigationLens(selected: Int) {
    val position = Animatable(selected.toFloat())
    val lift = Animatable(0f)
    var finger by mutableStateOf<Float?>(null)
    var releasedAt by mutableStateOf<Float?>(null)
    private var trailingCenter by mutableFloatStateOf(selected.toFloat())

    // The center tracks the finger exactly. Only the rim trails the gesture.
    val lean: Float get() = finger?.let { ((it - trailingCenter) * 2f).coerceIn(-1f, 1f) } ?: 0f

    suspend fun followFinger() {
        snapshotFlow { finger }.collect { target ->
            if (target == null) {
                trailingCenter = center
                return@collect
            }
            var last = withFrameNanos { it }
            while (finger != null && abs(center - trailingCenter) > .002f) {
                val now = withFrameNanos { it }
                val decay = exp(-(now - last) / 55_000_000f)
                trailingCenter = center + (trailingCenter - center) * decay
                last = now
            }
            trailingCenter = center
        }
    }

    fun resetTrail(index: Int) { trailingCenter = index.toFloat() }

    val center: Float get() = finger ?: releasedAt ?: position.value

    fun magnification(index: Int): Float {
        val proximity = (1f - abs(center - index)).coerceIn(0f, 1f)
        return 1f + .14f * lift.value * proximity * proximity * (3f - 2f * proximity)
    }
}

@Composable
internal fun Modifier.navigationLens(
    lens: NavigationLens,
    count: Int,
    selected: Int,
    replay: () -> Float,
    onCommit: (Int) -> Unit,
): Modifier {
    val colors = SauceTheme.colors
    val dark = LocalDarkOrLightTheme.current
    val minimal = LocalSauceEffects.current == SauceEffects.Minimal
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val haptics = rememberSauceHaptics()
    val commit by rememberUpdatedState(onCommit)
    val held by remember(lens) { derivedStateOf { lens.finger != null } }
    LaunchedEffect(lens, minimal) {
        if (!minimal) lens.followFinger()
    }
    LaunchedEffect(lens, held, minimal) {
        when {
            minimal -> lens.lift.snapTo(0f)
            held -> lens.lift.animateTo(1f, SauceMotion.press())
            lens.lift.value > 0f -> lens.lift.animateTo(0f, SauceMotion.feedback())
        }
    }
    // Pointer moves only invalidate drawing and icon layers. Animate once on release or selection.
    val release = lens.releasedAt
    LaunchedEffect(lens, held, selected, release, minimal) {
        if (!held) {
            if (release != null) {
                lens.position.snapTo(release)
                lens.releasedAt = null
            } else {
                lens.resetTrail(selected)
                if (minimal) lens.position.animateTo(selected.toFloat(), SauceMotion.press())
                else lens.position.animateTo(selected.toFloat(), spring(dampingRatio = .79f, stiffness = 560f))
            }
        }
    }
    return pointerInput(count, selected, rtl, haptics) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val slop = viewConfiguration.touchSlop
            val slot = size.width.toFloat() / count
            fun positionOf(x: Float): Float {
                val logical = if (rtl) size.width - x else x
                return (logical / slot - .5f).coerceIn(0f, count - 1f)
            }
            var last = selected
            var lastTick = selected
            fun preview(x: Float) {
                val value = positionOf(x)
                lens.finger = value
                last = value.roundToInt()
                // A small dead band stops the motor chattering on a tab boundary.
                if (last != lastTick && abs(value - lastTick) >= .54f) {
                    lastTick = last
                    haptics.selection()
                }
            }
            try {
                // Short taps, reselects and keyboard activation belong to the selectable child.
                val drag = withTimeoutOrNull(SauceMotion.feedbackMillis.toLong()) {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.singleOrNull() ?: return@withTimeoutOrNull false
                        if (!change.pressed || change.isConsumed) return@withTimeoutOrNull false
                        val delta = change.position - down.position
                        if (abs(delta.y) > slop && abs(delta.y) > abs(delta.x)) return@withTimeoutOrNull false
                        if (abs(delta.x) > slop) {
                            change.consume()
                            preview(change.position.x)
                            break
                        }
                    }
                    true
                }
                if (drag == false) return@awaitEachGesture
                if (drag == null) preview(down.position.x)
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.singleOrNull() ?: break
                    if (change.id != down.id || change.isConsumed) break
                    val point = change.position
                    change.consume()
                    if (point.y !in -slop..(size.height + slop) || point.x !in -slop..(size.width + slop)) break
                    preview(point.x)
                    if (!change.pressed) {
                        if (last != selected) commit(last)
                        break
                    }
                }
            } finally {
                lens.releasedAt = lens.finger
                lens.finger = null
            }
        }
    }.drawWithCache {
        val slot = size.width / count
        val inset = SauceSpacing.extraSmall.toPx()
        if (minimal) return@drawWithCache onDrawBehind {
            if (selected < 0) return@onDrawBehind
            val x = lens.center.coerceIn(0f, count - 1f)
            val offset = if (rtl) count - 1f - x else x
            val width = (slot - inset).coerceAtLeast(0f) * replay()
            drawRoundRect(colors.actionSoft, topLeft = Offset((offset + .5f) * slot - width / 2, 0f),
                size = Size(width, size.height), cornerRadius = CornerRadius(size.height / 2))
        }
        val stroke = Stroke(.8.dp.toPx())
        val light = if (dark) colors.textPrimary else colors.surfaceRaised
        // Both gradients move with the lens and reuse the dock's single blurred backdrop.
        val diagonal = Offset(slot * .78f, size.height)
        val glass = Brush.linearGradient(
            0f to light.copy(alpha = if (dark) .20f else .78f),
            .43f to colors.action.copy(alpha = .025f),
            .8f to colors.action.copy(alpha = .13f),
            1f to light.copy(alpha = if (dark) .08f else .48f),
            end = diagonal,
        )
        val rim = Brush.linearGradient(
            0f to light.copy(alpha = .88f),
            .25f to colors.action.copy(alpha = .35f),
            .57f to colors.action.copy(alpha = .11f),
            .85f to light.copy(alpha = .65f),
            1f to colors.action.copy(alpha = .36f),
            end = diagonal,
        )
        val highlight = Brush.radialGradient(
            listOf(light.copy(alpha = if (dark) .32f else .85f), light.copy(alpha = 0f)),
            center = Offset.Zero, radius = (slot * .42f).coerceAtLeast(1f),
        )
        onDrawBehind {
            if (selected < 0) return@onDrawBehind
            val x = lens.center.coerceIn(0f, count - 1f)
            val offset = if (rtl) count - 1f - x else x
            val lift = lens.lift.value
            // A single stretch through the whole jump, even when skipping several tabs.
            val motion = when {
                lens.finger != null -> lens.lean * lift
                else -> (lens.position.velocity / 18f).coerceIn(-1f, 1f)
            } * (if (rtl) -1f else 1f)
            val speed = abs(motion)
            val width = (slot - inset).coerceAtLeast(0f) * (1f + .15f * speed + .07f * lift) * replay()
            val height = size.height + inset * (lift - .55f * speed)
            val bounds = Size(width, height)
            val radius = CornerRadius(height / 2)
            val left = ((offset + .5f) * slot - width / 2 - motion * slot * .035f)
                .coerceIn(-inset, (size.width - width + inset).coerceAtLeast(-inset))
            translate(left, (size.height - height) / 2) {
                drawRoundRect(colors.actionSoft, size = bounds, cornerRadius = radius, alpha = .89f - .28f * lift)
                drawRoundRect(glass, size = bounds, cornerRadius = radius, alpha = .58f + .42f * lift)
                drawRoundRect(rim, size = bounds, cornerRadius = radius, alpha = .44f + .56f * lift, style = stroke)
                if (speed > .01f) {
                    val glint = width * (.5f + .31f * motion)
                    translate(glint, 0f) {
                        drawRoundRect(highlight, topLeft = Offset(-glint, 0f), size = bounds,
                            cornerRadius = radius, alpha = speed * .74f, style = stroke)
                    }
                }
            }
        }
    }
}
