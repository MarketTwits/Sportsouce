package com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.screens.PhotoTransitionAnchor
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal val ProfileCoverBreakpoint = 600.dp
private val AvatarGrowth = ProfileAvatarSize * (42f / 96f)
private const val RevealThreshold = .33f
private val RevealEase = CubicBezierEasing(.42f, 0f, .58f, 1f)

@Composable
internal fun rememberProfilePhotoPull(imageUrl: String): ProfilePhotoPull {
    val scope = rememberCoroutineScope()
    val feedback = rememberUpdatedState(LocalHapticFeedback.current)
    val state = remember(imageUrl) {
        ProfilePhotoPull(scope, imageUrl.isNotBlank()) { open ->
            feedback.value.performHapticFeedback(
                if (open) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
            )
        }
    }
    DisposableEffect(state) { onDispose { state.cancel() } }
    return state
}

// Finger travel drives the initial stretch, independently of the timed circle-to-cover transition.
@Stable
internal class ProfilePhotoPull(
    private val scope: CoroutineScope,
    hasAvatar: Boolean,
    private val feedback: (Boolean) -> Unit,
) : NestedScrollConnection {
    val avatarAnchor = PhotoTransitionAnchor()
    private var avatarAvailable = hasAvatar
    private var needsCover by mutableStateOf(hasAvatar)
    private var startedOpen = false
    private val fullyOpen get() = expanded && stretch == 1f && reveal == 1f
    val canRefresh get() = !needsCover || (startedOpen && fullyOpen)
    fun showRefreshIndicator(atTop: Boolean) = atTop && (!needsCover || fullyOpen)

    fun updateAvatar(image: Painter?) {
        avatarAvailable = image != null
        avatarAnchor.updatePainter(image)
    }

    // One drag can either unfold the photo or refresh, even if the animation ends mid-drag.
    fun beginGesture(portraitPhone: Boolean) {
        needsCover = portraitPhone && avatarAvailable
        startedOpen = fullyOpen
    }

    // Consume overscroll when the list reaches the top from the compact header.
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (available.y > 0f && !canRefresh) Offset(0f, available.y) else Offset.Zero

    var painter by mutableStateOf<Painter?>(null)
        private set
    var stretch by mutableFloatStateOf(0f)
        private set
    var reveal by mutableFloatStateOf(0f)
        private set
    var expanded by mutableStateOf(false)
        private set
    private var dragging = false
    private var morph: Job? = null
    private var settle: Job? = null
    val coverAnchor = PhotoTransitionAnchor()
    val growth get() = (stretch / RevealThreshold).coerceIn(reveal, 1f)
    val extraHeight get() = AvatarGrowth * growth + (coverTravel - AvatarGrowth) * reveal * (.25f + .75f * stretch)
    private var coverTravel by mutableStateOf(0.dp)

    fun start(image: Painter, travelDp: Float) {
        settle?.cancel()
        dragging = true
        painter = image
        coverTravel = travelDp.dp
    }

    fun drag(fraction: Float, speed: Float) {
        if (!dragging) return
        stretch = fraction.coerceIn(0f, 1f)
        // A little hysteresis prevents repeated haptics when hovering at the threshold.
        val open = stretch >= if (expanded) RevealThreshold - .03f else RevealThreshold
        if (open == expanded) return
        expanded = open
        feedback(open)
        morph?.cancel()
        val target = if (open) 1f else 0f
        val duration = 250f * abs(target - reveal) / (abs(speed).coerceIn(1100f, 2000f) / 1100f)
        morph = scope.launch {
            animate(reveal, target, animationSpec = tween(duration.roundToInt(), easing = RevealEase)) { value, _ ->
                reveal = value
            }
            clearIfClosed()
        }
    }

    fun finish() {
        if (!dragging) return
        dragging = false
        settle = scope.launch {
            animate(stretch, if (expanded) 1f else 0f, animationSpec = tween(210, easing = RevealEase)) { value, _ ->
                stretch = value
            }
            clearIfClosed()
        }
    }

    private fun clearIfClosed() {
        // The finger can reverse again after the closing animation has reached zero.
        if (!dragging && !expanded && reveal == 0f && stretch == 0f) painter = null
    }

    fun cancel() {
        dragging = false
        morph?.cancel()
        settle?.cancel()
        painter = null
        stretch = 0f
        reveal = 0f
        expanded = false
    }
}

internal fun Modifier.profilePhotoPull(
    state: ProfilePhotoPull,
    atTop: () -> Boolean,
) = nestedScroll(state).pointerInput(state) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val portraitPhone = size.width < size.height && size.width < ProfileCoverBreakpoint.toPx()
        state.beginGesture(portraitPhone)
        if (!portraitPhone || !atTop()) return@awaitEachGesture
        val photo = state.painter ?: state.avatarAnchor.snapshot()?.painter ?: return@awaitEachGesture
        val travel = (size.width * .45f).coerceAtMost(size.height * .26f)
        val velocity = VelocityTracker()
        velocity.addPosition(down.uptimeMillis, down.position)
        var dragging = false
        var distance = 0f
        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.singleOrNull() ?: break
                if (change.id != down.id || change.isConsumed || !change.pressed) break
                velocity.addPosition(change.uptimeMillis, change.position)
                if (!dragging) {
                    val delta = change.position - down.position
                    if (abs(delta.x) > maxOf(abs(delta.y), viewConfiguration.touchSlop)) break
                    if (abs(delta.y) <= viewConfiguration.touchSlop) continue
                    if (!state.expanded && delta.y < 0f) break
                    if (state.canRefresh && delta.y > 0f) break
                    dragging = true
                    state.start(photo, travel / density)
                    distance = state.stretch * travel
                }
                change.consume()
                distance = (distance + change.position.y - change.previousPosition.y).coerceIn(0f, travel)
                state.drag(distance / travel, velocity.calculateVelocity().y / density)
            }
        } finally {
            if (dragging) state.finish()
        }
    }
}

@Composable
internal fun ProfilePhotoBackdrop(
    state: ProfilePhotoPull,
    painter: Painter,
    onOpen: () -> Unit,
    modifier: Modifier,
) {
    val colors = SauceTheme.colors
    val reveal = state.reveal
    val diameter = ProfileAvatarSize + AvatarGrowth * state.growth
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + SauceSpacing.medium
    BoxWithConstraints(modifier, contentAlignment = Alignment.TopCenter) {
        val radius = lerp(diameter / 2, 0.dp, reveal)
        val shape = RoundedCornerShape(radius)
        val rim = SauceSpacing.extraSmall * (1f - reveal)
        val height = lerp(diameter, maxHeight, reveal)
        val width = lerp(diameter, maxWidth, reveal)
        val scrim = colors.material.scrim
        SauceClickTarget(
            onClick = onOpen, shape = shape, onClickLabel = "Открыть фото профиля",
            modifier = Modifier.padding(top = top * (1f - reveal)).size(width, height)
                .semantics { contentDescription = "Фото профиля" },
        ) {
            Image(
                painter, null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(shape).background(colors.surface).padding(rim)
                    .clip(RoundedCornerShape((radius - rim).coerceAtLeast(0.dp)))
                    .then(state.coverAnchor.modifier(shape)).drawWithCache {
                        val nameY = ((top + ProfileAvatarSize + state.extraHeight).toPx() / size.height)
                            .coerceIn(.35f, .8f)
                        val shade = Brush.verticalGradient(
                            0f to scrim.copy(alpha = .58f), .18f to scrim.copy(alpha = 0f),
                            nameY * .64f to scrim.copy(alpha = .08f), nameY to scrim.copy(alpha = .76f),
                            1f to scrim.copy(alpha = .94f),
                        )
                        onDrawWithContent {
                            drawContent()
                            drawRect(shade, alpha = reveal)
                        }
                    },
            )
        }
    }
}
