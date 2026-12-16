package com.markettwits.core_ui.items.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

// A monochrome mask. The caller supplies size, tint and semantics, as with any Material 3 Icon.
private val ink = SolidColor(Color.Black)

internal fun icon(
    name: String,
    mirror: Boolean = false,
    build: ImageVector.Builder.() -> Unit,
): ImageVector = ImageVector.Builder(
    name = "Sauce.$name",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
    autoMirror = mirror,
).apply(build).build()

internal fun ImageVector.Builder.outline(filled: Boolean = false, draw: PathBuilder.() -> Unit) {
    path(
        stroke = ink,
        strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        fill = if (filled) ink else null,
        pathBuilder = draw,
    )
}

internal fun ImageVector.Builder.solid(draw: PathBuilder.() -> Unit) {
    path(fill = ink, pathBuilder = draw)
}
