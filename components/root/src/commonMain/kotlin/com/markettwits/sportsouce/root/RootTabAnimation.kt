package com.markettwits.sportsouce.root

import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.markettwits.core_ui.items.theme.LocalWebRendering
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.arkivanov.decompose.FaultyDecomposeApi
import com.arkivanov.decompose.extensions.compose.stack.animation.Direction
import com.arkivanov.decompose.extensions.compose.stack.animation.StackAnimation
import com.arkivanov.decompose.extensions.compose.stack.animation.fade
import com.arkivanov.decompose.extensions.compose.stack.animation.plus
import com.arkivanov.decompose.extensions.compose.stack.animation.scale
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimation
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimator
import com.markettwits.core_ui.items.theme.SauceTheme
import kotlin.math.roundToInt

private val historyAnimation = fade() + scale()
private val slideFromEnd = tabSlide(fromEnd = true)
private val slideFromStart = tabSlide(fromEnd = false)

@OptIn(FaultyDecomposeApi::class)
internal fun <T : Any> rootTabAnimation(
    tabOrder: List<RootComponent.Configuration>,
): StackAnimation<RootComponent.Configuration, T> = stackAnimation { child, otherChild, direction ->
    val childIndex = tabOrder.indexOf(child.configuration)
    val otherIndex = tabOrder.indexOf(otherChild.configuration)
    if (childIndex < 0 || otherIndex < 0 || direction == Direction.ENTER_BACK || direction == Direction.EXIT_FRONT) {
        historyAnimation
    } else {
        // A tab's position is fixed even when navigation brings it to the front of the stack.
        val nextIsTowardsEnd = if (direction == Direction.ENTER_FRONT) childIndex > otherIndex else otherIndex > childIndex
        if (nextIsTowardsEnd) slideFromEnd else slideFromStart
    }
}

private fun tabSlide(fromEnd: Boolean) = stackAnimator(
    tween(durationMillis = 260, easing = FastOutSlowInEasing),
) { factor, _, content ->
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val sign = if (fromEnd == isLtr) 1 else -1
    // Keep both moving pages opaque and adjacent throughout the slide.
    val background = SauceTheme.colors.background
    val page = if (LocalWebRendering.current) {
        // Keep the modifier passed to the screen stable while Decompose advances each frame.
        val offset = rememberUpdatedState(factor * sign)
        remember(background) {
            Modifier.fillMaxSize()
                .graphicsLayer { translationX = (size.width * offset.value).roundToInt().toFloat() }
                .background(background)
        }
    } else {
        Modifier.fillMaxSize()
            .graphicsLayer { translationX = (size.width * factor * sign).roundToInt().toFloat() }
            .background(background)
    }
    content(page)
}
