package com.markettwits.core_ui.items.image

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.UnplacedAwareModifierNode
import coil3.Extras
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import kotlin.time.TimeSource
import kotlinx.coroutines.launch

// Installed before the first composition only by the benchmark application.
internal var imageFrameFactory: (() -> ImageFrameProbe)? = null
internal val consumerId = Extras.Key(0)

@Composable
internal fun rememberFrameProbe(model: Any?): ImageFrameProbe? {
    val factory = imageFrameFactory ?: return null
    val url = (if (model is ImageRequest) model.data else model) as? String ?: return null
    if (!url.startsWith("http://") && !url.startsWith("https://")) return null
    val probe = remember(url) { factory() }
    DisposableEffect(probe) { onDispose { probe.visible(false) } }
    return probe
}

internal class ImageFrameProbe(val id: Int, private val emit: (String) -> Unit) {
    // A cached painter can draw before the first visibility callback. Invalidate
    // only the diagnostic draw layer when either half of the measurement arrives.
    private var start by mutableStateOf<TimeSource.Monotonic.ValueTimeMark?>(null)
    private var first = false
    private var final = false
    var previewReady by mutableStateOf(false)
    var finalReady by mutableStateOf(false)

    @Composable
    fun model(model: Any?): ImageRequest {
        val context = LocalPlatformContext.current
        return remember(this, model, context) {
            val builder = if (model is ImageRequest) model.newBuilder() else ImageRequest.Builder(context).data(model)
            builder.apply { extras[consumerId] = id }.build()
        }
    }

    fun visible(value: Boolean) {
        if (value == (start != null)) return
        if (value) {
            start = TimeSource.Monotonic.markNow()
            first = false
            final = false
            emit("visible slot=$id")
        } else {
            if (!final) emit("left slot=$id first=$first")
            start = null
        }
    }

    fun drawn(preview: Boolean, ready: Boolean) {
        val since = start ?: return
        if (final || (!ready && (!preview || first))) return
        val time = since.elapsedNow().inWholeMicroseconds
        if (!first) emit("first slot=$id us=$time preview=${!ready}")
        first = true
        if (ready) {
            final = true
            emit("final slot=$id us=$time")
        }
    }

    @Composable
    fun track(
        modifier: Modifier,
        preview: () -> Boolean = { previewReady },
        ready: () -> Boolean = { finalReady },
    ): Modifier {
        // Retained tabs stop being placed, so no layout callback will announce their exit.
        if (!imageRequestsActive()) {
            SideEffect { visible(false) }
            return modifier
        }
        return modifier.then(ProbePosition(this)).drawWithContent {
            drawContent()
            drawn(preview(), ready())
        }
    }
}

// Lazy layouts keep unplaced rows alive. Observe their lifecycle independently
// from the visibility modifier that schedules real retries.
private data class ProbePosition(val probe: ImageFrameProbe) : ModifierNodeElement<ProbePositionNode>() {
    override fun create() = ProbePositionNode(probe)
    override fun update(node: ProbePositionNode) {
        node.probe.visible(false)
        node.probe = probe
    }
}

private class ProbePositionNode(var probe: ImageFrameProbe) :
    Modifier.Node(), GlobalPositionAwareModifierNode, UnplacedAwareModifierNode {
    private var placed = false

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        placed = true
        probe.visible(!coordinates.boundsInWindow().isEmpty)
    }

    override fun onUnplaced() {
        // Replacing a failed painter also unplaces its node. Detachment cancels
        // this check while the slot itself stays visible across the retry.
        placed = false
        coroutineScope.launch {
            withFrameNanos { }
            if (isAttached && !placed) probe.visible(false)
        }
    }
}
