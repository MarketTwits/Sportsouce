package com.markettwits.core_ui.items.image

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import com.markettwits.core_ui.items.screens.PhotoTransitionAnchor
import com.markettwits.core_ui.items.theme.SauceTheme

/** The caller owns the bounds and clipping. The surface stays visible during Coil's fade. */
@Composable
fun SauceCoverImage(
    url: String?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    onCoverColor: ((Color) -> Unit)? = null,
    transitionAnchor: PhotoTransitionAnchor? = null,
    imageLoader: ImageLoader = SingletonImageLoader.get(LocalPlatformContext.current),
) {
    val frame = modifier.background(SauceTheme.colors.surfaceSubtle)
    val fallback = DefaultImages.EmptyImageStart()
    if (transitionAnchor != null) {
        DisposableEffect(transitionAnchor, url) {
            onDispose { transitionAnchor.updatePainter(null) }
        }
    }
    if (url.isNullOrBlank()) {
        Image(fallback, contentDescription, frame, contentScale = ContentScale.Crop)
        return
    }

    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    AsyncImage(
        model = imageRequestCrossfade(url, sampleColors = onCoverColor != null),
        imageLoader = imageLoader,
        contentDescription = contentDescription,
        modifier = frame,
        contentScale = ContentScale.Crop,
        filterQuality = FilterQuality.Medium,
        error = fallback,
        onError = { transitionAnchor?.updatePainter(null) },
        onSuccess = { state ->
            transitionAnchor?.updatePainter(state.painter)
            onCoverColor?.invoke(state.painter.dominantImageColor(density, direction))
        },
    )
}
