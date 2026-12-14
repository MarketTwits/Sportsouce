package com.markettwits.core_ui.items.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.dp

/** For transitions owned by our components; Material keeps its native motion specs. */
object SauceMotion {
    const val pressMillis = 110
    const val feedbackMillis = 180
    const val resizeMillis = 240
    const val exitMillis = 150
    const val progressMillis = 400
    const val darkThemeRevealMillis = 500
    val feedbackEasing = CubicBezierEasing(0.2f, 0.7f, 0.3f, 1f)
    val progressEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

    // Compose applies the system duration scale, including zero, to these finite specs.
    fun <T> press() = tween<T>(pressMillis, easing = feedbackEasing)
    fun <T> feedback() = tween<T>(feedbackMillis, easing = feedbackEasing)
    fun <T> resize() = tween<T>(resizeMillis, easing = feedbackEasing)
    fun <T> exit() = tween<T>(exitMillis, easing = feedbackEasing)

    internal val backGestureTravel = 36.dp
    internal const val backGestureScaleReduction = .12f
    internal const val backGestureFinishMillis = 380
    internal val backGestureFinishEasing = CubicBezierEasing(.23f, 1f, .32f, 1f)
    internal const val backGestureSettleMillis = 240
}
