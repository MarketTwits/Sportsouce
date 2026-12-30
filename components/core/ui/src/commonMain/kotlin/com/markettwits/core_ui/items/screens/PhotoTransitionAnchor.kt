package com.markettwits.core_ui.items.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection

/** A preview can serve as a transition target while its image is loaded and visible. */
class PhotoTransitionAnchor {
    // A missing cover can move between screens but is never a full-screen photo.
    internal var posterFallback: Painter? = null
    internal fun posterSnapshot() = snapshot(posterFallback)

    internal var onPositioned: (() -> Unit)? = null
    private var source: ((Painter) -> PhotoTransitionSource?)? = null
    private var painter by mutableStateOf<Painter?>(null)
    /** Only a loaded image can be opened. A transition fallback is decorative. */
    val hasImage: Boolean get() = painter != null
    private val drawingInViewer = mutableStateOf(false)
    private val setDrawingInViewer: (Boolean) -> Unit = { drawingInViewer.value = it }

    @Composable
    fun modifier(
        shape: Shape = RectangleShape,
        contentScale: ContentScale = ContentScale.Crop,
        alignment: Alignment = Alignment.Center,
    ): Modifier {
        val density = LocalDensity.current
        val direction = LocalLayoutDirection.current
        DisposableEffect(this) {
            onDispose {
                source = null
                painter = null
            }
        }
        return Modifier.onGloballyPositioned { layout ->
            source = source@{ preview ->
                if (!layout.isAttached) return@source null
                val size = Size(layout.size.width.toFloat(), layout.size.height.toFloat())
                val visibleBounds = layout.boundsInWindow()
                if (size.isEmpty() || visibleBounds.isEmpty) return@source null
                val outline = shape.createOutline(size, direction, density)
                val radius = (outline as? Outline.Rounded)?.roundRect?.topLeftCornerRadius?.x ?: 0f
                PhotoTransitionSource(
                    bounds = Rect(layout.localToWindow(Offset.Zero), size),
                    painter = preview,
                    cornerRadiusPx = radius,
                    contentScale = contentScale,
                    alignment = alignment,
                    layoutDirection = direction,
                    visibleBounds = visibleBounds,
                    setDrawingInViewer = setDrawingInViewer,
                )
            }
            onPositioned?.invoke()
        }.drawWithContent {
            if (!drawingInViewer.value) drawContent()
        }
    }

    fun updatePainter(painter: Painter?) {
        this.painter = painter
    }

    fun snapshot(): PhotoTransitionSource? = snapshot(null)

    internal fun snapshot(fallback: Painter?): PhotoTransitionSource? {
        val preview = painter ?: fallback ?: return null
        val size = preview.intrinsicSize
        if (!size.width.isFinite() || !size.height.isFinite() || size.isEmpty()) return null
        return source?.invoke(preview)
    }
}
