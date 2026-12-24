package com.markettwits.sportsouce.root

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.zIndex
import com.arkivanov.decompose.Child
import com.arkivanov.decompose.ExperimentalDecomposeApi
import com.arkivanov.decompose.extensions.compose.stack.animation.StackAnimation
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.arkivanov.essenty.backhandler.BackCallback
import com.arkivanov.essenty.backhandler.BackEvent
import com.markettwits.core_ui.items.components.navigation.sauceTabBackGesture
import com.arkivanov.decompose.extensions.compose.stack.animation.predictiveback.PredictiveBackAnimatable
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.review.root.RootReviewComponent
import com.markettwits.sportsouce.starts.root.canRetainFeed
import com.markettwits.core_ui.items.components.progress.LocalShimmerEnabled
import com.markettwits.core_ui.items.image.LocalImageTabActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val FeedRetentionMillis = 30_000L
private typealias Tab = Child.Created<RootComponent.Configuration, RootComponent.Child>

// Only park an already visited feed. Never keep a detail stack, sheet or profile alive.
@Composable
private fun Tab.isFeed(): Boolean = when (val tab = instance) {
    is RootComponent.Child.Review ->
        tab.component.childStack.subscribeAsState().value.active.instance is RootReviewComponent.Child.Review
    is RootComponent.Child.Starts -> tab.component.canRetainFeed()
    else -> false
}

@OptIn(ExperimentalDecomposeApi::class)
internal fun retainedTabAnimation(
    owner: RootComponent,
    order: List<RootComponent.Configuration>,
) = StackAnimation<RootComponent.Configuration, RootComponent.Child> { stack, modifier, content ->
    val active = stack.active
    val back = stack.backStack.lastOrNull()
    val background = SauceTheme.colors.background
    val scrim = MaterialTheme.colorScheme.scrim
    // Decompose's default predictive handler only accepts a gesture with one composed child.
    // Bind the gesture to the active stack instead, reusing the normal interactive modifiers.
    val scope = key(stack) { rememberCoroutineScope() }
    var gesture by remember { mutableStateOf<PredictiveBackAnimatable?>(null) }
    var last by remember { mutableStateOf(active) }
    var previous by remember(active) { mutableStateOf(last.takeUnless { it == active }) }
    val progress = remember(active) { Animatable(if (previous == null || gesture != null) 1f else 0f) }
    SideEffect {
        if (last != active) {
            last = active
            gesture = null
        }
    }
    var moving by remember(active) { mutableStateOf(progress.value == 0f) }
    LaunchedEffect(progress) {
        if (moving) {
            progress.animateTo(1f, tween(TabSlideMillis, easing = FastOutSlowInEasing))
            moving = false
        }
    }
    val preview = gesture.takeIf { last == active }
    val other = if (preview != null) back else previous
    val keep = previous?.let { it in stack.backStack && active.isFeed() && it.isFeed() } == true
    if (!moving && previous != null) {
        // Once evicted, do not silently remount a second feed when a detail screen closes.
        LaunchedEffect(active, keep) {
            if (keep) delay(FeedRetentionMillis)
            previous = null
        }
    }
    val towardsEnd = order.indexOf(active.configuration) > (other?.let { order.indexOf(it.configuration) } ?: -1)
    val sign = if (towardsEnd == (LocalLayoutDirection.current == LayoutDirection.Ltr)) 1 else -1
    Box(modifier) {
        for (page in listOfNotNull(other?.takeIf { moving || preview != null || keep }, active)) {
            key(page.key) {
                val front = page == active
                val visible = front || moving || preview != null
                val layer = when {
                    preview != null -> if (front) preview.exitModifier else preview.enterModifier
                    moving -> Modifier.graphicsLayer {
                        val offset = if (front) 1f - progress.value else -progress.value
                        translationX = (size.width * sign * offset).roundToInt().toFloat()
                    }.background(background)
                    else -> Modifier
                }
                TabSlot(visible, Modifier.zIndex(if (front) 1f else 0f).then(layer)) { content(page) }
            }
        }
        if (moving || preview != null) {
            Box(Modifier.matchParentSize().zIndex(2f).pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            })
        }
    }
    if (back != null && active.instance !is RootComponent.Child.Review) {
        DisposableEffect(stack, owner, background, scrim) {
            val callback = object : BackCallback() {
                private var start: BackEvent? = null
                private var finishing = false
                override fun onBackStarted(backEvent: BackEvent) {
                    if (!finishing) start = backEvent
                }
                override fun onBackProgressed(backEvent: BackEvent) {
                    if (moving || finishing) return
                    val animation = gesture ?: sauceTabBackGesture(start ?: return, background, scrim)
                    gesture = animation
                    scope.launch { animation.animate(backEvent) }
                }
                override fun onBackCancelled() {
                    start = null
                    val animation = gesture ?: return
                    scope.launch {
                        try {
                            animation.cancel()
                        } finally {
                            if (gesture === animation) gesture = null
                        }
                    }
                }
                override fun onBack() {
                    if (finishing) return
                    val animation = gesture
                    if (animation == null) {
                        owner.popBackStack()
                    } else {
                        finishing = true
                        scope.launch {
                            animation.finish()
                            owner.popBackStack()
                        }
                    }
                }
            }
            owner.backHandler.register(callback)
            onDispose { owner.backHandler.unregister(callback) }
        }
    }
}

// A parked slot retains its text layouts and Coil painters without placing a second
// glass source, accepting input or exposing off-screen semantics.
@Composable
private fun TabSlot(visible: Boolean, modifier: Modifier, content: @Composable () -> Unit) {
    val inactive = if (visible) Modifier else Modifier.focusProperties { canFocus = false }.clearAndSetSemantics {}
    Layout(
        modifier = modifier.fillMaxSize().then(inactive),
        content = {
            CompositionLocalProvider(LocalShimmerEnabled provides visible, LocalImageTabActive provides rememberUpdatedState(visible)) {
                Box(Modifier.fillMaxSize()) { content() }
            }
        },
    ) { children, constraints ->
        val page = if (visible) children.single().measure(constraints) else null
        layout(constraints.maxWidth, constraints.maxHeight) { page?.place(0, 0) }
    }
}
