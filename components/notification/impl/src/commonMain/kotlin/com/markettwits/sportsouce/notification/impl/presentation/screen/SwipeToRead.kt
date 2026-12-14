package com.markettwits.sportsouce.notification.impl.presentation.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import com.markettwits.core_ui.items.theme.*

@Composable
internal fun SwipeToRead(
    id: Int,
    enabled: Boolean,
    onRead: () -> Unit,
    content: @Composable () -> Unit,
) {
    val read by rememberUpdatedState(onRead)
    val threshold = with(LocalDensity.current) { (SauceSizes.touchTarget + SauceSpacing.extraLarge).toPx() }
    var drag by remember(id, enabled) { mutableFloatStateOf(0f) }
    val offset by animateFloatAsState(drag, tween(if (drag > 0) 0 else SauceMotion.feedbackMillis))
    Box(Modifier.padding(horizontal = SauceSpacing.large).clip(SauceShapes.card)
        .pointerInput(id, enabled, threshold) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                // Reserve rightward swipes from the icon side. Leave other gestures to the pager.
                if (down.position.x > size.width / 3f) return@awaitEachGesture
                val start = awaitHorizontalTouchSlopOrCancellation(down.id) { change, dx ->
                    if (dx > 0) {
                        drag = dx
                        change.consume()
                    }
                } ?: return@awaitEachGesture
                val completed = horizontalDrag(start.id) { change ->
                    drag = (drag + change.positionChange().x).coerceIn(0f, threshold * 1.4f)
                    change.consume()
                }
                val accepted = completed && drag >= threshold
                drag = 0f
                if (accepted) read()
            }
        }) {
        if (offset > 0f) {
            val success = SauceTheme.colors.success
            Box(Modifier.matchParentSize().background(success.container), contentAlignment = Alignment.CenterStart) {
                Icon(Icons.Outlined.Done, null, Modifier.padding(start = SauceSpacing.large),
                    tint = if (drag >= threshold) success.content else SauceTheme.colors.textMuted)
            }
        }
        Box(Modifier.graphicsLayer { translationX = offset }) { content() }
    }
}
