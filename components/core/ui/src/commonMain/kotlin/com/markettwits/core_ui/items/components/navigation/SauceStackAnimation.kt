package com.markettwits.core_ui.items.components.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.arkivanov.decompose.ExperimentalDecomposeApi
import com.arkivanov.decompose.extensions.compose.stack.animation.Direction
import com.arkivanov.decompose.extensions.compose.stack.animation.StackAnimation
import com.arkivanov.decompose.extensions.compose.stack.animation.StackAnimator
import com.arkivanov.decompose.extensions.compose.stack.animation.fade
import com.arkivanov.decompose.extensions.compose.stack.animation.predictiveback.PredictiveBackAnimatable
import com.arkivanov.decompose.extensions.compose.stack.animation.predictiveback.predictiveBackAnimation
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimation
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimator
import com.arkivanov.essenty.backhandler.BackCallback
import com.arkivanov.essenty.backhandler.BackEvent
import com.arkivanov.essenty.backhandler.BackHandler
import com.arkivanov.essenty.backhandler.BackHandlerOwner
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceTheme

/** Use the default screen opening and predictive back, with optional stack-specific transitions. */
@OptIn(ExperimentalDecomposeApi::class)
@Composable
fun <C : Any, T : Any> sauceStackAnimation(
    owner: BackHandlerOwner,
    onBack: () -> Unit,
    animator: StackAnimator = screenAnimator,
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

private val screenOpenAnimator = stackAnimator(
    tween(SauceMotion.screenOpenMillis, easing = LinearEasing),
) { factor, direction, content ->
    val fadeOutFraction = SauceMotion.screenOpenFadeOutFraction
    val modifier = when {
        direction == Direction.EXIT_BACK -> {
            val fadeOut = (-factor / fadeOutFraction).coerceIn(0f, 1f)
            Modifier.fadeScreenContent(SauceTheme.colors.background, 1f - FastOutLinearInEasing.transform(fadeOut))
        }

        factor > 0f -> {
            val fadeIn = ((1f - factor - fadeOutFraction) / (1f - fadeOutFraction)).coerceIn(0f, 1f)
            // Reveal the destination only after the previous screen has faded into the background.
            if (fadeIn == 0f) Modifier.drawWithContent { }
            else Modifier.fadeScreenContent(SauceTheme.colors.background, LinearOutSlowInEasing.transform(fadeIn))
        }

        else -> Modifier
    }
    content(modifier)
}

private fun Modifier.fadeScreenContent(background: Color, opacity: Float): Modifier =
    fillMaxSize().background(background).graphicsLayer { alpha = opacity }

private val screenPopAnimator = fade()

private val screenAnimator = StackAnimator { direction, isInitial, onFinished, content ->
    val animator = when (direction) {
        Direction.ENTER_FRONT, Direction.EXIT_BACK -> screenOpenAnimator
        Direction.ENTER_BACK, Direction.EXIT_FRONT -> screenPopAnimator
    }
    animator(direction, isInitial, onFinished, content)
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

    override val exitModifier: Modifier = Modifier.composed {
        var width by remember { mutableStateOf(0) }
        val density = LocalDensity.current
        val completion = committed.value
        val amount = progress.value
        val scale = 1f - SauceMotion.backGestureScaleReduction * amount
        val direction = when (event.swipeEdge) {
            BackEvent.SwipeEdge.LEFT -> 1f
            BackEvent.SwipeEdge.RIGHT -> -1f
            BackEvent.SwipeEdge.UNKNOWN -> 0f
        }
        val travel = with(density) { SauceMotion.backGestureTravel.toPx() }
        val draggedDistance = minOf(travel, width * .09f) * amount
        val verticalLimit = with(density) { 12.dp.toPx() }
        // Use the same layer overload as Decompose to avoid a flash when the preview mounts.
        clipToBounds().onSizeChanged { width = it.width }.graphicsLayer(
            scaleX = scale,
            scaleY = scale,
            translationX = lerp(draggedDistance, width.toFloat(), completion) * direction,
            translationY = ((event.touchY - start.touchY) * .12f).coerceIn(-verticalLimit, verticalLimit) * amount,
            shape = RoundedCornerShape(SauceShapes.cardCornerRadius * amount),
            clip = amount > 0f,
            shadowElevation = with(density) { 8.dp.toPx() } * amount * (1f - completion),
            alpha = if (direction == 0f) 1f - completion else 1f,
            compositingStrategy = CompositingStrategy.Offscreen,
        ).drawWithContent {
            // Keep transparent content on a solid surface during the slide.
            drawRect(background)
            drawContent()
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
        committed.animateTo(1f, tween(SauceMotion.backGestureFinishMillis, easing = SauceMotion.backGestureFinishEasing))
    }

    override suspend fun cancel() {
        progress.animateTo(0f, tween(SauceMotion.backGestureSettleMillis, easing = SauceMotion.feedbackEasing))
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
