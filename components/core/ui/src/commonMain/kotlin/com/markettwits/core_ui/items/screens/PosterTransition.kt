package com.markettwits.core_ui.items.screens

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow

internal data class PosterKey(val list: Any, val item: Int, val url: String)

internal data class PosterPair(val card: PhotoTransitionSource, val detail: PhotoTransitionSource) {
    fun hideImages(hidden: Boolean) {
        card.setDrawingInViewer?.invoke(hidden)
        detail.setDrawingInViewer?.invoke(hidden)
    }
}

/** Owned by one outer stack. Between animations only the key and live detail anchor are needed. */
internal class PosterTransition {
    private var selected: PosterKey? = null
    private var detail: PhotoTransitionAnchor? = null
    private var initial by mutableStateOf<PhotoTransitionSource?>(null)
    private var pair by mutableStateOf<PosterPair?>(null)
    private var progress by mutableFloatStateOf(0f)
    private var returning = false
    private var awaitingLayout: PhotoTransitionAnchor? = null
    private var acceptLayout = false
    val moving get() = pair != null
    private val betweenEndpoints get() = progress > 0f && progress < 1f
    val pending get() = initial != null
    val preview get() = initial?.painter

    fun open(key: PosterKey, source: PhotoTransitionSource?) {
        reset()
        if (source == null) return
        selected = key
        initial = source
        progress = 0f
    }

    // A store label may reach navigation one or more frames after a click. Only the
    // first layout of the entering route can pair the posters, never a later network response.
    fun startLayout() {
        acceptLayout = pending
    }

    fun attachDetail(id: Int, url: String, anchor: PhotoTransitionAnchor): Boolean {
        val key = selected ?: return false
        if (key.item != id || key.url != url) return false
        detail = anchor
        if (!returning) connect(anchor)
        return true
    }

    fun detach(anchor: PhotoTransitionAnchor) {
        anchor.onPositioned = null
        if (detail === anchor) {
            detail = null
            release()
        }
    }

    fun beginReturn(): Boolean {
        val source = detail?.posterSnapshot() ?: return false
        release()
        returning = true
        progress = 1f
        initial = source
        startLayout()
        return true
    }

    fun attachCard(key: PosterKey, anchor: PhotoTransitionAnchor): Boolean {
        if (!returning || selected != key) return false
        connect(anchor)
        return true
    }

    // Resolve the other end at its first layout, even before a large Coil image is ready.
    private fun connect(anchor: PhotoTransitionAnchor) {
        val first = initial ?: return
        if (!acceptLayout) return
        awaitingLayout = anchor
        anchor.onPositioned = {
            anchor.onPositioned = null
            val last = anchor.snapshot(first.painter)
            awaitingLayout = null
            if (initial === first && acceptLayout && last != null && !moving) {
                val endpoints = if (returning) PosterPair(last.copy(painter = first.painter), first)
                    else PosterPair(first, last)
                endpoints.hideImages(betweenEndpoints)
                pair = endpoints
            }
        }
    }

    fun cardPreview(): Painter? = if (returning) preview else null

    fun frame(amount: Float) {
        // Layout can complete a frame before Decompose advances. Keep the actual
        // endpoint visible until there is an intermediate position to draw.
        val wasBetween = betweenEndpoints
        progress = amount.coerceIn(0f, 1f)
        if (betweenEndpoints != wasBetween) pair?.hideImages(betweenEndpoints)
    }

    fun release() {
        pair?.hideImages(false)
        pair = null
        initial = null
        returning = false
        acceptLayout = false
        awaitingLayout?.onPositioned = null
        awaitingLayout = null
    }

    fun reset() {
        release()
        selected = null
        detail = null
    }

    fun layer(): Modifier {
        var origin = Offset.Zero
        return Modifier.onGloballyPositioned { origin = it.positionInWindow() }.drawWithContent {
            acceptLayout = false
            drawContent()
            val (card, target) = pair ?: return@drawWithContent
            if (!betweenEndpoints) return@drawWithContent
            val geometry = posterGeometry(card, target, progress)
            val visible = lerp(card.visibleBounds, target.visibleBounds, progress)
            translate(-origin.x, -origin.y) {
                drawPhoto(card.painter, geometry, visible)
            }
        }
    }
}

internal val LocalPosterList = staticCompositionLocalOf<PosterTransition?> { null }
internal val LocalPosterDetail = staticCompositionLocalOf<PosterTransition?> { null }

class PosterOrigin internal constructor(
    private val transition: PosterTransition,
    private val key: PosterKey,
) {
    val anchor = PhotoTransitionAnchor()
    private val connected = transition.attachCard(key, anchor)
    val preview get() = if (connected) transition.cardPreview() else null

    fun open(navigate: () -> Unit) {
        if (transition.pending) return
        transition.open(key, anchor.posterSnapshot())
        navigate()
    }
}

@Composable
fun rememberPosterOrigin(list: Any, id: Int, url: String): PosterOrigin? {
    val transition = LocalPosterList.current ?: return null
    val key = PosterKey(list, id, url)
    val origin = remember(transition, key) {
        PosterOrigin(transition, key)
    }
    DisposableEffect(origin) { onDispose { transition.detach(origin.anchor) } }
    return origin
}

@Composable
internal fun posterPreview(id: Int?, url: String, anchor: PhotoTransitionAnchor?): Painter? {
    val transition = LocalPosterDetail.current ?: return null
    if (id == null || anchor == null) return null
    val preview = remember(transition, id, url, anchor) { transition.attachDetail(id, url, anchor) }
    DisposableEffect(transition, id, url, anchor) { onDispose { transition.detach(anchor) } }
    return if (preview) transition.preview else null
}
