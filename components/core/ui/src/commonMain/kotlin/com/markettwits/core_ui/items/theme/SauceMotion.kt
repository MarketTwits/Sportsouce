package com.markettwits.core_ui.items.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.unit.dp

/** For transitions owned by our components; Material keeps its native motion specs. */
object SauceMotion {
    const val feedbackMillis = 180
    const val progressMillis = 400
    val feedbackEasing = CubicBezierEasing(0.2f, 0.7f, 0.3f, 1f)
    val progressEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

    internal const val screenOpenMillis = 240
    internal const val screenOpenFadeOutFraction = .35f

    internal val backGestureTravel = 36.dp
    internal const val backGestureScaleReduction = .12f
    internal const val backGestureFinishMillis = 380
    internal val backGestureFinishEasing = CubicBezierEasing(.23f, 1f, .32f, 1f)
    internal const val backGestureSettleMillis = 240
}
