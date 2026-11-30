package com.markettwits.core_ui.items.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.window.DialogProperties

@Composable
fun FullImageScreen(
    image: Painter,
    transitionAnchor: PhotoTransitionAnchor? = null,
    onDismiss: () -> Unit,
) {
    FullImageViewer(listOf(""), 0, 1, {}, { transitionAnchor?.snapshot() }, onDismiss, image)
}

@Composable
fun FullImageScreen(
    image: String,
    transitionAnchor: PhotoTransitionAnchor? = null,
    onDismiss: () -> Unit,
) {
    FullImageViewer(listOf(image), 0, 1, {}, { transitionAnchor?.snapshot() }, onDismiss)
}

@Composable
fun FullImageScreen(
    image: List<String>,
    selectedImageUrl: String,
    transitionSource: (Int) -> PhotoTransitionSource? = { null },
    prepareReturn: suspend (Int) -> PhotoTransitionSource? = { transitionSource(it) },
    onDismiss: () -> Unit,
) {
    FullImageScreen(image, image.indexOf(selectedImageUrl), transitionSource = transitionSource, prepareReturn = prepareReturn, onDismiss = onDismiss)
}

@Composable
fun FullImageScreen(
    image: List<String>,
    selectedImageIndex: Int,
    totalImages: Int? = null,
    onImageSelected: (Int) -> Unit = {},
    transitionSource: (Int) -> PhotoTransitionSource? = { null },
    prepareReturn: suspend (Int) -> PhotoTransitionSource? = { transitionSource(it) },
    onDismiss: () -> Unit,
) {
    FullImageViewer(image, selectedImageIndex, totalImages ?: image.size, onImageSelected, transitionSource, onDismiss, prepareReturn = prepareReturn)
}

@Composable
private fun FullImageViewer(
    images: List<String>,
    selectedIndex: Int,
    totalCount: Int,
    onImageSelected: (Int) -> Unit,
    transitionSource: (Int) -> PhotoTransitionSource?,
    onDismiss: () -> Unit,
    painter: Painter? = null,
    prepareReturn: suspend (Int) -> PhotoTransitionSource? = { transitionSource(it) },
) {
    if (images.isEmpty()) return
    val initialIndex = remember { selectedIndex.takeIf { it in images.indices } ?: 0 }
    val source = remember { transitionSource(initialIndex) }
    PhotoViewer(
        images = images,
        initialIndex = initialIndex,
        title = null,
        totalCount = totalCount,
        appendError = false,
        onRetry = {},
        onPageChanged = onImageSelected,
        onDismiss = { onDismiss() },
        transitionSource = source,
        prepareReturn = prepareReturn,
        painter = painter,
    )
}

@Composable
expect fun SauceDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    content: @Composable (() -> Unit),
)
