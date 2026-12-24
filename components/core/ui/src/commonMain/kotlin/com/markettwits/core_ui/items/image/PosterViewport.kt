package com.markettwits.core_ui.items.image

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridLayoutInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.time.TimeSource

/** Exclude the card's vertical padding at both edges. A sliver of empty space
 * is not a visible poster, but can still be the next item during a scroll. */
@Composable
fun rememberPosterViewport(
    state: LazyGridState,
    active: Boolean = true,
    itemVerticalPadding: Dp = 0.dp,
): PosterViewport {
    val inset = with(LocalDensity.current) { itemVerticalPadding.roundToPx() }
    return rememberPosters(state, active, inset, { state.layoutInfo }, { layout, time -> update(layout, time) }) { id, neighbour, fast ->
        val layout = state.layoutInfo
        position(id, neighbour, fast, layout.visibleItemsInfo, layout.viewportStartOffset + inset, layout.viewportEndOffset - inset,
            { it.key }, { it.offset.y }, { it.size.height })
    }
}

@Composable
fun rememberPosterViewport(
    state: LazyListState,
    active: Boolean = true,
    itemVerticalPadding: Dp = 0.dp,
): PosterViewport {
    val inset = with(LocalDensity.current) { itemVerticalPadding.roundToPx() }
    return rememberPosters(state, active, inset, { state.layoutInfo }, { layout, time -> updateList(layout, time) }) { id, neighbour, fast ->
        val layout = state.layoutInfo
        position(id, neighbour, fast, layout.visibleItemsInfo, layout.viewportStartOffset + inset, layout.viewportEndOffset - inset,
            { it.key }, { it.offset }, { it.size })
    }
}

@Composable
private fun <T : Any> rememberPosters(
    state: ScrollableState,
    active: Boolean,
    inset: Int,
    layout: () -> T,
    update: PosterScrollTracker.(T?, Long) -> Boolean,
    position: (Any, Any?, Boolean) -> ImageViewport,
): PosterViewport {
    val enabled = rememberUpdatedState(active && imageRequestsActive())
    val fast = remember(state) { mutableStateOf(false) }
    LaunchedEffect(state, enabled.value) {
        fast.value = false
        if (!enabled.value) return@LaunchedEffect
        val tracker = PosterScrollTracker()
        val start = TimeSource.Monotonic.markNow()
        snapshotFlow { if (state.isScrollInProgress) layout() else null }
            .collect { fast.value = tracker.update(it, start.elapsedNow().inWholeMicroseconds) }
    }
    return remember(state, inset) { PosterViewport(state, enabled, fast, inset > 0, position) }
}

class PosterViewport internal constructor(
    private val state: ScrollableState,
    private val active: State<Boolean>,
    private val fast: State<Boolean>,
    private val paddedCards: Boolean,
    private val position: (Any, Any?, Boolean) -> ImageViewport,
) {
    /** Use the same key as the lazy collection. Headers and error rows do not shift neighbours. */
    @Composable
    fun <T : Any> Item(items: List<T>, index: Int, key: (T) -> Any, content: @Composable () -> Unit) {
        Item(key(items[index]), items.getOrNull(index - 1)?.let(key), items.getOrNull(index + 1)?.let(key), content)
    }

    /** Paging callers pass only keys already present in the current snapshot. */
    @Composable
    fun Item(id: Any, previousKey: Any? = null, nextKey: Any? = null, content: @Composable () -> Unit) {
        val before = rememberUpdatedState(previousKey)
        val after = rememberUpdatedState(nextKey)
        val viewport = remember(this, id) {
            {
                if (!active.value) ImageViewport.Hidden else {
                    val moving = state.isScrollInProgress
                    val rapid = moving && fast.value
                    val neighbour = when {
                        // At the start of a padded feed only the next poster can be approached.
                        // It waits for the visible row to finish before spending any bandwidth.
                        !moving && paddedCards && !state.canScrollBackward && !state.lastScrolledBackward -> before.value
                        !moving || rapid -> null
                        state.lastScrolledForward -> before.value
                        state.lastScrolledBackward -> after.value
                        else -> null
                    }
                    position(id, neighbour, rapid)
                }
            }
        }
        CompositionLocalProvider(LocalImageViewport provides viewport, content = content)
    }
}

private inline fun <T> position(
    id: Any, neighbour: Any?, fast: Boolean, items: List<T>, start: Int, end: Int,
    key: (T) -> Any, offset: (T) -> Int, size: (T) -> Int,
): ImageViewport {
    var ahead = false
    for (item in items) {
        if (offset(item) >= end || offset(item) + size(item) <= start) continue
        if (key(item) == id) return if (fast) ImageViewport.Fast else ImageViewport.Visible
        if (key(item) == neighbour) ahead = true
    }
    return if (ahead) ImageViewport.Ahead else ImageViewport.Hidden
}

// Compose can mutate an item's offset in place between measurements. Keep the
// previous coordinate, never a reference to the previous layout or its items.
internal class PosterScrollTracker {
    private var anchor: Any? = null
    private var y = 0
    private var height = 0
    private var lastMicros = 0L
    private var fast = false

    fun update(layout: LazyGridLayoutInfo?, nowMicros: Long): Boolean {
        return update(layout?.visibleItemsInfo.orEmpty(), layout?.viewportSize?.height ?: 0, nowMicros,
            { it.key }, { it.offset.y })
    }

    fun updateList(layout: LazyListLayoutInfo?, nowMicros: Long): Boolean {
        return update(layout?.visibleItemsInfo.orEmpty(), layout?.viewportSize?.height ?: 0, nowMicros,
            { it.key }, { it.offset })
    }

    private inline fun <T> update(
        items: List<T>, viewportHeight: Int, nowMicros: Long, key: (T) -> Any, offset: (T) -> Int,
    ): Boolean {
        if (items.isEmpty() || viewportHeight <= 0) {
            anchor = null
            fast = false
            return false
        }
        val elapsed = nowMicros - lastMicros
        val current = items.firstOrNull { key(it) == anchor }
        fast = when {
            anchor == null || height != viewportHeight -> false
            elapsed <= 0 -> fast
            current == null -> true
            else -> {
                val distance = abs(offset(current) - y)
                if (distance == 0) return fast
                val speed = distance * 1_000_000f / height / elapsed
                speed > if (fast) 1.5f else 3f
            }
        }
        // The middle row stays in view as the first or last row crosses an edge.
        val next = items[items.size / 2]
        anchor = key(next)
        y = offset(next)
        height = viewportHeight
        lastMicros = nowMicros
        return fast
    }
}
