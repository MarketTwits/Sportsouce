package com.markettwits.core_ui.items.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/** Animate changes after initial composition. Keep the hit area and surrounding layout fixed. */
@Composable
fun rememberSaucePulse(value: Int): Modifier {
    val scale = remember { Animatable(1f) }
    var previous by remember { mutableIntStateOf(value) }
    LaunchedEffect(value) {
        val increased = value > previous
        previous = value
        if (increased) {
            scale.animateTo(1.19f, tween(SauceMotion.feedbackMillis / 2, easing = SauceMotion.feedbackEasing))
            scale.animateTo(1f, spring(dampingRatio = .52f, stiffness = 520f))
        } else scale.snapTo(1f)
    }
    return Modifier.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** Apply to the visual layer inside the click target, keeping its hit area and focus outline fixed. */
@Composable
fun Modifier.saucePressFeedback(source: InteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) .98f else 1f,
        animationSpec = if (pressed) SauceMotion.press() else SauceMotion.feedback(),
    )
    return graphicsLayer { scaleX = scale; scaleY = scale }
}

/** A saved screen returning from the stack resumes with its content fully visible. */
@Composable
fun rememberSauceEntrance(key: Any = Unit, ready: Boolean = true): State<Float> {
    val played = rememberSaveable(key) { mutableStateOf(false) }
    val motion = rememberCoroutineScope().coroutineContext[MotionDurationScale]
    val disabled = motion?.scaleFactor == 0f
    val progress = remember(key) { Animatable(if (played.value || disabled) 1f else 0f) }
    LaunchedEffect(progress, ready, disabled) {
        if (!ready) return@LaunchedEffect
        val shouldAnimate = !played.value && !disabled
        played.value = true
        if (shouldAnimate) progress.animateTo(1f, SauceMotion.resize()) else progress.snapTo(1f)
    }
    return progress.asState()
}
