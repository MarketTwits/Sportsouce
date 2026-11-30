package com.markettwits.core_ui.items.components.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.ExperimentalDecomposeApi
import com.arkivanov.decompose.extensions.compose.stack.animation.StackAnimation
import com.arkivanov.decompose.extensions.compose.stack.animation.StackAnimator
import com.arkivanov.decompose.extensions.compose.stack.animation.fade
import com.arkivanov.decompose.extensions.compose.stack.animation.predictiveback.PredictiveBackAnimatable
import com.arkivanov.decompose.extensions.compose.stack.animation.predictiveback.predictiveBackAnimation
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimation
import com.arkivanov.essenty.backhandler.BackCallback
import com.arkivanov.essenty.backhandler.BackEvent
import com.arkivanov.essenty.backhandler.BackHandler
import com.arkivanov.essenty.backhandler.BackHandlerOwner
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceTheme

/** Use the same interactive exit for nested stacks and keep their usual push/pop motion. */
@OptIn(ExperimentalDecomposeApi::class)
@Composable
fun <C : Any, T : Any> sauceStackAnimation(
    owner: BackHandlerOwner,
    onBack: () -> Unit,
    animator: StackAnimator = fade(),
    enabled: Boolean = true,
): StackAnimation<C, T> {
    val onBackState = rememberUpdatedState(onBack)
    val scrim = MaterialTheme.colorScheme.scrim
    val background = SauceTheme.colors.background
    val backHandler = remember(owner.backHandler) { StackAnimationBackHandler(owner.backHandler, enabled) }
    SideEffect { backHandler.setEnabled(enabled) }
    return predictiveBackAnimation(
        backHandler = backHandler,
        fallbackAnimation = stackAnimation(animator),
        selector = { event, _, _ -> SauceBackGesture(event, background, scrim) },
        onBack = { onBackState.value() },
    )
}

@OptIn(ExperimentalDecomposeApi::class)
private class SauceBackGesture(
    private val start: BackEvent,
    private val background: Color,
    private val scrim: Color,
) : PredictiveBackAnimatable {
    private val progress = Animatable(start.progress)
    private val committed = Animatable(0f)
    private var event by mutableStateOf(start)
    private val settleSpec = tween<Float>(SauceMotion.backGestureSettleMillis, easing = SauceMotion.feedbackEasing)

    override val exitModifier: Modifier = Modifier.composed {
        var width by remember { mutableStateOf(0) }
        val density = LocalDensity.current
        val completion = committed.value
        // Finish from the displayed position, including when the system commits at low progress.
        val amount = progress.value + (1f - progress.value) * completion * .35f
        val scale = 1f - SauceMotion.backGestureScaleReduction * amount
        val direction = when (event.swipeEdge) {
            BackEvent.SwipeEdge.LEFT -> 1f
            BackEvent.SwipeEdge.RIGHT -> -1f
            BackEvent.SwipeEdge.UNKNOWN -> 0f
        }
        val travel = with(density) { SauceMotion.backGestureTravel.toPx() }
        val verticalLimit = with(density) { 12.dp.toPx() }
        // Fade the foreground into its own surface before revealing the route below it.
        val contentFade = (completion / CONTENT_FADE_END).coerceIn(0f, 1f)
        val surfaceFade = ((completion - CONTENT_FADE_END) / (1f - CONTENT_FADE_END)).coerceIn(0f, 1f)
        // Use the same layer overload as Decompose to avoid a flash when the preview mounts.
        onSizeChanged { width = it.width }.graphicsLayer(
            scaleX = scale,
            scaleY = scale,
            translationX = minOf(travel, width * .09f) * direction * amount,
            translationY = ((event.touchY - start.touchY) * .12f).coerceIn(-verticalLimit, verticalLimit) * amount,
            shape = RoundedCornerShape(SauceShapes.cardCornerRadius * amount),
            clip = amount > 0f,
            shadowElevation = with(density) { 8.dp.toPx() } * amount,
            alpha = 1f - surfaceFade,
            compositingStrategy = CompositingStrategy.Offscreen,
        ).drawWithContent {
            // Paint inside the transformed layer, so transparent screens travel as a solid card.
            drawRect(background)
            if (contentFade < 1f) {
                drawContent()
                if (contentFade > 0f) drawRect(background.copy(alpha = contentFade))
            }
        }
    }

    override val enterModifier: Modifier = Modifier.drawWithContent {
        drawRect(background)
        drawContent()
        val dim = (.18f - progress.value * .12f) * (1f - committed.value)
        drawRect(scrim.copy(alpha = dim))
    }

    override suspend fun animate(event: BackEvent) {
        this.event = event
        progress.snapTo(event.progress)
    }

    override suspend fun finish() {
        committed.animateTo(1f, settleSpec)
    }

    override suspend fun cancel() {
        progress.animateTo(0f, settleSpec)
    }

    private companion object {
        const val CONTENT_FADE_END = .6f
    }
}

/** Keep the stack composed while a modal temporarily owns Back. */
private class StackAnimationBackHandler(
    private val delegate: BackHandler,
    private var enabled: Boolean,
) : BackHandler by delegate {
    private val callbacks = mutableSetOf<BackCallback>()

    override fun register(callback: BackCallback) {
        callbacks += callback
        callback.isEnabled = enabled
        delegate.register(callback)
    }

    override fun unregister(callback: BackCallback) {
        callbacks -= callback
        delegate.unregister(callback)
    }

    fun setEnabled(enabled: Boolean) {
        if (this.enabled == enabled) return
        this.enabled = enabled
        callbacks.forEach { it.isEnabled = enabled }
    }
}
