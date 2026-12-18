package com.markettwits.core_ui.items.image

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceTheme

// Only remember which URLs showed the runner, never bitmaps or failed responses.
// Re-entering a lazy list still retries the request, with the last visible fallback.
internal class CoverFailures {
    private val urls = linkedSetOf<String>()

    operator fun contains(url: String) = url in urls

    fun failed(url: String) {
        urls.add(url)
        if (urls.size > 128) urls.remove(urls.first())
    }

    fun loaded(url: String) {
        urls.remove(url)
    }
}

internal val LocalCoverFailures = staticCompositionLocalOf { CoverFailures() }

// Keep a runner already shown for an empty slot when the server supplies a URL later.
// Decide once per request so a recomposition can't change its placeholder mid-load.
@Composable
internal fun CoverFailures.rememberRunnerWhileLoading(url: String?): Boolean {
    val wasEmpty = remember { mutableStateOf(false) }
    val showRunner = remember(this, url) { wasEmpty.value || (url != null && url in this) }
    SideEffect { wasEmpty.value = url.isNullOrBlank() }
    return showRunner
}

/** The small start photos in profile and registration cards use the album thumbnail proxy. */
@Composable
fun StartThumbnail(
    image: String,
    modifier: Modifier,
    imageLoader: ImageLoader = SingletonImageLoader.get(LocalPlatformContext.current),
) {
    val frame = modifier.clip(SauceShapes.field).background(SauceTheme.colors.surfaceSubtle)
    val failures = LocalCoverFailures.current
    val showRunner = failures.rememberRunnerWhileLoading(image)
    if (image.isBlank()) {
        Image(DefaultImages.EmptyImageStart(), null, frame, contentScale = ContentScale.Crop)
        return
    }
    AlbumImage(
        url = image,
        size = AlbumImageSize.Grid,
        imageLoader = imageLoader,
        modifier = frame,
        onPainter = { failures.loaded(image) },
        loading = {
            if (showRunner) {
                Image(DefaultImages.EmptyImageStart(), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            } else {
                SauceSkeleton(Modifier.matchParentSize(), SauceShapes.field)
            }
        },
        error = { hasPreview, _ ->
            if (!hasPreview) {
                SideEffect { failures.failed(image) }
                Image(DefaultImages.EmptyImageStart(), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            }
        },
    )
}
