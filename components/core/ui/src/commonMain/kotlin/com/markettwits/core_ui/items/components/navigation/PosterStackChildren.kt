package com.markettwits.core_ui.items.components.navigation

import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.flow.drop
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.alpha
import com.arkivanov.decompose.Child
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.stack.animation.*
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.backhandler.BackHandlerOwner
import com.markettwits.core_ui.items.screens.LocalPosterDetail
import com.markettwits.core_ui.items.screens.LocalPosterList
import com.markettwits.core_ui.items.screens.PosterTransition
import com.markettwits.core_ui.items.theme.SauceMotion
import kotlin.math.abs

/** The outer stack owns both posters. Nested screens keep their own navigation and back priority. */
@Composable
fun <C : Any, T : Any> PosterStackChildren(
    stack: Value<ChildStack<C, T>>,
    owner: BackHandlerOwner,
    onBack: () -> Unit,
    isList: (T) -> Boolean,
    isDetail: (T) -> Boolean,
    enabled: Boolean = true,
    content: @Composable (Child.Created<C, T>) -> Unit,
) {
    val transition = remember(owner) { PosterTransition() }
    val motion = rememberCoroutineScope().coroutineContext[MotionDurationScale]
    val animate = motion?.scaleFactor != 0f
    DisposableEffect(transition, animate) { onDispose { transition.reset() } }
    val window = LocalWindowInfo.current
    LaunchedEffect(window, transition) {
        snapshotFlow { window.isWindowFocused }.drop(1).collect { if (!it) transition.release() }
    }
    val animation = remember(transition) {
        stackAnimation<C, T> { child ->
            when {
                isList(child.instance) -> posterAnimator(transition, list = true)
                isDetail(child.instance) -> posterAnimator(transition, list = false)
                else -> fade()
            }
        }
    }
    val interactive = interactiveStackAnimation(owner, onBack, animation, enabled) { exit, enter ->
        transition.takeIf { isDetail(exit) && isList(enter) && motion?.scaleFactor != 0f }
    }
    Box(remember(transition) {
        var measured = false
        transition.layer().onSizeChanged {
            if (measured) transition.release()
            measured = true
        }
    }) {
        Children(stack = stack, animation = interactive) { child ->
            CompositionLocalProvider(
                LocalRestoreDockPadding provides isList(child.instance),
                LocalPosterList provides transition.takeIf { animate && isList(child.instance) },
                LocalPosterDetail provides transition.takeIf { animate && isDetail(child.instance) },
            ) { content(child) }
        }
    }
}

private fun posterAnimator(transition: PosterTransition, list: Boolean): StackAnimator {
    val animator = stackAnimator(SauceMotion.resize()) { factor, direction, content ->
        val alpha = (1f - abs(factor)).coerceIn(0f, 1f)
        if (!list && direction.isFront) SideEffect { transition.frame(alpha) }
        content(Modifier.alpha(alpha))
    }
    return StackAnimator { direction, initial, finished, content ->
        // The returning list is composed before the exiting detail in Decompose.
        val current = remember(direction, initial) {
            if (list && direction == Direction.ENTER_BACK) transition.beginReturn()
            if (!list && !initial && direction == Direction.ENTER_FRONT) transition.startLayout()
            if (transition.pending && !initial) animator else fade()
        }
        current(direction, initial, {
            if (!initial && !list) {
                when (direction) {
                    Direction.ENTER_FRONT -> transition.release()
                    Direction.EXIT_FRONT -> transition.reset()
                    else -> Unit
                }
            }
            finished()
        }, content)
    }
}
