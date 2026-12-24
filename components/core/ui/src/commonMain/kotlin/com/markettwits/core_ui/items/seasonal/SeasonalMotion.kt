package com.markettwits.core_ui.items.seasonal

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import com.markettwits.core_ui.items.image.LocalImageTabActive
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import kotlinx.coroutines.delay
import kotlin.math.sin

@Stable
internal class SeasonalClock {
    var seconds by mutableFloatStateOf(0f)
        private set
    var readers by mutableIntStateOf(0)
    var overlays by mutableIntStateOf(0)
    var touching by mutableStateOf(false)
    var dragged = false
    var activity by mutableIntStateOf(0)
        private set
    val running get() = readers > 0 && overlays == 0 && !touching

    fun wake() { activity++ }

    fun advance(deltaNanos: Long, scale: Float) {
        if (running && scale > 0f) seconds += deltaNanos.coerceIn(0L, 100_000_000L) / 1e9f / scale
    }
}

private val LocalClock = staticCompositionLocalOf<SeasonalClock?> { null }

@Composable
internal fun SeasonalMotionProvider(content: @Composable () -> Unit) {
    val inherited = LocalClock.current
    val clock = inherited ?: remember { SeasonalClock() }
    if (inherited == null) RunClock(clock)
    CompositionLocalProvider(LocalClock provides clock, content = content)
}

// Keep all frame reads out of composition. The clock sleeps when there is no visible artwork.
@Composable
private fun RunClock(clock: SeasonalClock) {
    if (!clock.running || !LocalWindowInfo.current.isWindowFocused) return
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    val keyboard by remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }
    val effects = LocalSauceEffects.current
    val scale = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
    if (keyboard || effects == SauceEffects.Minimal || scale <= 0f) return
    LaunchedEffect(effects, scale, clock.activity) {
        // Avoid competing with the fling and repeated swipes. A tap resumes immediately.
        if (clock.dragged) {
            delay(700)
            clock.dragged = false
        }
        val wait = if (effects == SauceEffects.Full) 27L else 45L
        val start = withFrameNanos { it }
        var last = start
        // Ease to rest after one complete scene instead of permanently waking the GPU.
        while (last - start < 15_000_000_000L) {
            delay(wait)
            val now = withFrameNanos { it }
            val speed = ((15_000_000_000L - now + start) / 1e9f).coerceIn(0f, 1f)
            clock.advance(((now - last) * speed).toLong(), scale)
            last = now
        }
    }
}

/** Observe input without consuming it. Leave gesture frames to the list and the glass lens. */
@Composable
fun Modifier.seasonalMotionInput(): Modifier {
    if (LocalSeasonalEvent.current == null || LocalSauceEffects.current == SauceEffects.Minimal) return this
    val clock = LocalClock.current ?: return this
    return onPreviewKeyEvent {
        clock.wake()
        false
    }.pointerInput(clock) {
        try {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    when (event.type) {
                        PointerEventType.Press -> {
                            clock.dragged = false
                            clock.touching = true
                        }
                        PointerEventType.Move -> if (clock.touching) clock.dragged = true
                        PointerEventType.Release -> clock.touching = event.changes.any { it.pressed }
                        PointerEventType.Scroll -> {
                            clock.dragged = true
                            clock.wake()
                        }
                    }
                }
            }
        } finally {
            clock.touching = false
        }
    }
}

@Composable
internal fun PauseSeasonalMotion() {
    val clock = LocalClock.current ?: return
    DisposableEffect(clock) {
        clock.overlays++
        onDispose { clock.overlays-- }
    }
}

@Stable
internal class SeasonalReader(private val clock: SeasonalClock?) {
    var visible by mutableStateOf(false)
    val seconds get() = if (visible) clock?.seconds ?: 0f else 0f
    val visibility = if (clock == null) Modifier else
        Modifier.onVisibilityChanged(minFractionVisible = .01f) { visible = it }
}

@Composable
internal fun rememberSeasonalReader(): SeasonalReader {
    val active = LocalSauceEffects.current != SauceEffects.Minimal && LocalImageTabActive.current?.value != false
    val clock = if (active) LocalClock.current else null
    val reader = remember(clock) { SeasonalReader(clock) }
    if (clock != null && reader.visible) DisposableEffect(clock) {
        clock.readers++
        clock.wake()
        onDispose { clock.readers-- }
    }
    return reader
}

internal fun winterWind(seconds: Float): Float {
    val gust = (.5f + .5f * sin(seconds * .81f)) * (.5f + .5f * sin(seconds * .39f + 1.2f))
    return 7f * sin(seconds * .43f) + 22f * gust * sin(seconds * 1.16f)
}

// Phase modulation creates occasional dips in the flame without random frame-to-frame jumps.
internal fun candleLight(time: Float): Float {
    val drift = sin(time * 1.31f)
    val flicker = sin(time * 7.1f + 2.2f * sin(time * 2.3f))
    val dip = (.5f + .5f * sin(time * 3.9f + drift))
    return .84f + .06f * drift + .08f * flicker - .26f * dip * dip * dip
}
