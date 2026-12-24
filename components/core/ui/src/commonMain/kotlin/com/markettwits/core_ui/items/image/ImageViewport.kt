package com.markettwits.core_ui.items.image

import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshotFlow
import coil3.Extras
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.transformLatest

/** Read from the image coroutine, never from the item's composition on every scroll tick. */
enum class ImageViewport {
    Hidden, Ahead, Fast, Visible, Detail;

    internal val settled get() = this == Visible || this == Detail
    internal val visible get() = settled || this == Fast
}

val LocalImageViewport = compositionLocalOf<(() -> ImageViewport)?> { null }
// Retained tabs can stay composed after disappearing. Keep their live visibility
// separate from grid priorities so a thumbnail does not acquire a poster quality policy.
internal val imageTabActive = Extras.Key<State<Boolean>?>(null)
internal val imageViewport = Extras.Key<(() -> ImageViewport)?>(null)

internal suspend fun (() -> ImageViewport).awaitVisible() {
    if (!invoke().visible) snapshotFlow { invoke().visible }.first { it }
}

private fun (() -> ImageViewport).needed(allowAhead: () -> Boolean) = when (invoke()) {
    ImageViewport.Hidden -> false
    ImageViewport.Ahead -> allowAhead()
    else -> true
}

/**
 * Coil lets the first consumer do the download. If that consumer cancels, the next
 * one retries from scratch. Keep the leader while another visible poster needs its
 * exact URL. Nothing here owns bytes, bitmaps or work outside the request scope.
 */
internal class PosterDemand {
    private class Consumer(val url: String, val needed: () -> Boolean)
    private val active = mutableStateListOf<Consumer>()

    // Give visible requests from this layout pass time to register. Becoming visible
    // bypasses both the quiet period and the queue, even on a metered connection.
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    suspend fun awaitApproach(viewport: () -> ImageViewport, allowAhead: () -> Boolean) {
        snapshotFlow {
            val position = viewport()
            if (position == ImageViewport.Ahead && (!allowAhead() || active.isNotEmpty())) {
                ImageViewport.Hidden
            } else position
        }.transformLatest { position ->
            if (position == ImageViewport.Hidden) return@transformLatest
            if (position == ImageViewport.Ahead) delay(64)
            emit(Unit)
        }.first()
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    suspend fun <T> load(
        url: String,
        viewport: () -> ImageViewport,
        allowAhead: () -> Boolean = { false },
        fetch: suspend () -> T,
    ): T {
        val consumer = Consumer(url) { viewport.needed(allowAhead) }
        suspend fun run(): T {
            active.add(consumer)
            return try { fetch() } finally { active.remove(consumer) }
        }
        if (viewport() == ImageViewport.Detail) return run()
        return snapshotFlow {
            // Read the registry only when leaving the viewport. Hidden requests
            // that never started must not wake up when another card appears.
            consumer.needed() || (consumer in active && active.any {
                it !== consumer && it.url == url && it.needed()
            })
        }.transformLatest { needed -> if (needed) emit(run()) }.first()
    }
}
