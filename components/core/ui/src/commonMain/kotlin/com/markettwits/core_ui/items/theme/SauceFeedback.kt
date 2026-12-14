package com.markettwits.core_ui.items.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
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
