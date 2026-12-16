package com.markettwits.sportsouce.starts.common.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceTheme
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val rays = List(8) { i ->
    val angle = i * PI / 4
    Offset(cos(angle).toFloat(), sin(angle).toFloat())
}

/** Use the confirmed addition count so reading an existing favorite never plays the effect. */
@Composable
fun rememberFavoriteFeedback(additions: Int): Modifier {
    val effects = LocalSauceEffects.current
    val accent = SauceTheme.colors.danger.content
    val zoom = remember { Animatable(1f) }
    val burst = remember { Animatable(1f) }
    var previous by remember { mutableIntStateOf(additions) }
    LaunchedEffect(additions, effects) {
        val added = additions > previous
        previous = additions
        zoom.snapTo(1f)
        burst.snapTo(1f)
        if (!added || effects == SauceEffects.Minimal) return@LaunchedEffect
        if (effects == SauceEffects.Full) launch {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(SauceMotion.progressMillis, easing = LinearEasing))
        }
        zoom.snapTo(.86f)
        zoom.animateTo(1.2f, SauceMotion.press())
        zoom.animateTo(1f, spring(dampingRatio = .54f, stiffness = 510f))
    }
    if (effects == SauceEffects.Minimal) return Modifier
    return Modifier.drawWithContent {
        if (zoom.value == 1f) drawContent() else scale(zoom.value) { this@drawWithContent.drawContent() }
        val phase = burst.value
        if (phase >= 1f || effects != SauceEffects.Full) return@drawWithContent
        val reach = SauceMotion.feedbackEasing.transform(phase)
        val radius = 1.65.dp.toPx() * sin(PI * phase).toFloat()
        rays.forEachIndexed { index, ray ->
            val major = index % 2 == 0
            val distance = size.minDimension * .52f + (if (major) 8.dp else 5.dp).toPx() * reach
            drawCircle(accent, if (major) radius else radius * .75f, center + ray * distance, alpha = 1f - phase)
        }
    }
}
