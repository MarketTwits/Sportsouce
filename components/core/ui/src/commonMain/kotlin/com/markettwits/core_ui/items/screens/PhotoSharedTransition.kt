package com.markettwits.core_ui.items.screens

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.min
import kotlin.math.roundToInt

/** Window coordinates keep the image aligned between its preview and the fullscreen overlay. */
data class PhotoTransitionSource(
    val bounds: Rect,
    val painter: Painter,
    val cornerRadiusPx: Float = 0f,
    val contentScale: ContentScale = ContentScale.Crop,
    val alignment: Alignment = Alignment.Center,
    val layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    val visibleBounds: Rect = bounds,
    internal val setDrawingInViewer: ((Boolean) -> Unit)? = null,
)

internal data class PhotoTransitionGeometry(val clip: Rect, val image: Rect, val cornerRadius: Float)

private fun croppedImageRect(
    source: Rect, imageSize: Size, contentScale: ContentScale, alignment: Alignment, layoutDirection: LayoutDirection,
): Rect {
    val scale = contentScale.computeScaleFactor(imageSize, source.size)
    val previewSize = Size(imageSize.width * scale.scaleX, imageSize.height * scale.scaleY)
    val previewOffset = if (alignment == Alignment.Center) {
        Offset((source.width - previewSize.width) / 2, (source.height - previewSize.height) / 2)
    } else {
        val offset = alignment.align(
            IntSize(previewSize.width.roundToInt(), previewSize.height.roundToInt()),
            IntSize(source.width.roundToInt(), source.height.roundToInt()),
            layoutDirection,
        )
        Offset(offset.x.toFloat(), offset.y.toFloat())
    }
    return Rect(source.topLeft + previewOffset, previewSize)
}

internal fun posterGeometry(from: PhotoTransitionSource, to: PhotoTransitionSource, progress: Float): PhotoTransitionGeometry {
    val p = progress.coerceIn(0f, 1f)
    val size = from.painter.intrinsicSize
    fun PhotoTransitionSource.crop() = croppedImageRect(bounds, size, contentScale, alignment, layoutDirection)
    return PhotoTransitionGeometry(
        clip = lerp(from.bounds, to.bounds, p),
        image = lerp(from.crop(), to.crop(), p),
        cornerRadius = androidx.compose.ui.util.lerp(from.cornerRadiusPx, to.cornerRadiusPx, p),
    )
}

/** Interpolate the crop as well as its bounds: a square thumbnail reveals the original aspect ratio. */
internal fun photoTransitionGeometry(
    source: Rect,
    imageSize: Size,
    viewport: Size,
    progress: Float,
    corner: Float,
    viewerOffset: Offset = Offset.Zero,
    viewerScale: Float = 1f,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    layoutDirection: LayoutDirection = LayoutDirection.Ltr,
): PhotoTransitionGeometry {
    val p = progress.coerceIn(0f, 1f)
    val preview = croppedImageRect(source, imageSize, contentScale, alignment, layoutDirection)
    val fit = min(viewport.width / imageSize.width, viewport.height / imageSize.height) * viewerScale
    val destinationSize = imageSize * fit
    val center = Offset(viewport.width / 2, viewport.height / 2) + viewerOffset
    val destination = Rect(center - Offset(destinationSize.width / 2, destinationSize.height / 2), destinationSize)
    return PhotoTransitionGeometry(lerp(source, destination, p), lerp(preview, destination, p), corner * (1 - p))
}

@Composable
internal fun PhotoSharedTransition(source: PhotoTransitionSource, progress: Float, windowOrigin: Offset, modifier: Modifier = Modifier, viewerOffset: Offset = Offset.Zero, viewerScale: Float = 1f) {
    Canvas(modifier) {
        val intrinsic = source.painter.intrinsicSize
        if (!intrinsic.width.isFinite() || !intrinsic.height.isFinite() || intrinsic.width <= 0 || intrinsic.height <= 0) return@Canvas
        val geometry = photoTransitionGeometry(
            source.bounds.translate(-windowOrigin), intrinsic, size, progress, source.cornerRadiusPx, viewerOffset, viewerScale,
            source.contentScale, source.alignment, source.layoutDirection,
        )
        val remaining = 1f - progress.coerceIn(0f, 1f)
        val visible = Rect(
            geometry.clip.left + (source.visibleBounds.left - source.bounds.left) * remaining,
            geometry.clip.top + (source.visibleBounds.top - source.bounds.top) * remaining,
            geometry.clip.right + (source.visibleBounds.right - source.bounds.right) * remaining,
            geometry.clip.bottom + (source.visibleBounds.bottom - source.bounds.bottom) * remaining,
        )
        drawPhoto(source.painter, geometry, visible)
    }
}

internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPhoto(
    painter: Painter, geometry: PhotoTransitionGeometry, visible: Rect,
) {
    val path = Path().apply { addRoundRect(RoundRect(geometry.clip, CornerRadius(geometry.cornerRadius))) }
    clipRect(visible.left, visible.top, visible.right, visible.bottom) {
        clipPath(path) {
            translate(geometry.image.left, geometry.image.top) {
                with(painter) { draw(geometry.image.size) }
            }
        }
    }
}
