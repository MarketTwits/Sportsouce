package com.markettwits.core_ui.items.image

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import coil3.ImageLoader
import coil3.SingletonImageLoader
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
    preview: Painter? = null,
    onCoverAccent: ((Color) -> Unit)? = null,
    thumbnail: Boolean = false,
    onCoverPainter: ((Painter?) -> Unit)? = null,
) {
    val frame = modifier.background(SauceTheme.colors.surfaceSubtle)
    val fallback = DefaultImages.EmptyImageStart()
    val failures = LocalCoverFailures.current
    val showRunner = failures.rememberRunnerWhileLoading(url)
    if (transitionAnchor != null) {
        DisposableEffect(transitionAnchor, url, fallback) {
            if (url.isNullOrBlank() || showRunner) transitionAnchor.posterFallback = preview ?: fallback
            onDispose {
                transitionAnchor.posterFallback = null
                transitionAnchor.updatePainter(null)
            }
        }
    }
    if (url.isNullOrBlank()) {
        Image(fallback, contentDescription, frame, contentScale = ContentScale.Crop)
        return
    }

    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val sampleColors = onCoverColor != null || onCoverAccent != null
    fun publishColors(painter: Painter?) {
        if (!sampleColors) return
        val palette = painter?.imagePalette(density, direction)
        onCoverColor?.invoke(palette?.primary ?: Color.Unspecified)
        onCoverAccent?.invoke(palette?.accent ?: Color.Unspecified)
    }
    val viewport = LocalImageViewport.current
    val active = imageRequestsActive()
    val pendingColor = if (sampleColors && viewport != null) remember(url) { mutableStateOf<Painter?>(null) } else null
    pendingColor?.value?.let { painter ->
        LaunchedEffect(painter, viewport) {
            snapshotFlow { viewport?.invoke()?.settled }.first { it == true }
            publishColors(painter)
            pendingColor.value = null
        }
    }
    // Keep only the matching preview until Coil settles, even if the stack animation finishes first.
    val hasPreview = remember(url, transitionAnchor) { preview != null || showRunner }
    val placeholder = if (hasPreview || viewport != null) remember(url, transitionAnchor) {
        mutableStateOf<Painter?>(preview ?: fallback.takeIf { showRunner })
    } else null
    var pendingUpgrade by remember(url, transitionAnchor) { mutableStateOf<PosterUpgrade?>(null) }
    var refining by remember(url, transitionAnchor) { mutableStateOf(false) }
    val upgrade = pendingUpgrade
    if (upgrade != null && viewport != null && active) {
        val network = imageNetwork(LocalPlatformContext.current)
        LaunchedEffect(upgrade, viewport) {
            upgrade.link.awaitUpgrade {
                network.value.takeIf { it.online && viewport().settled }?.generation
            }
            placeholder?.value = upgrade.painter
            refining = true
            pendingUpgrade = null
        }
    }
    // Dispose the old request before Coil can publish a fast success or fallback for the new URL.
    // Reusing its painter can otherwise clear the new transition preview during disposal.
    key(url, transitionAnchor, refining) {
        val model = imageRequestCrossfade(url, sampleColors = sampleColors, fade = !hasPreview, thumbnail = thumbnail)
        SauceAsyncImage(
            model = if (refining) remember(model) {
                model.newBuilder().apply { extras[refiningPoster] = true }.build()
            } else model,
            imageLoader = imageLoader,
            contentDescription = contentDescription,
            modifier = frame,
            contentScale = ContentScale.Crop,
            filterQuality = FilterQuality.Medium,
            placeholder = placeholder?.value,
            // Keep a known good cover when the larger request fails. Never flash the runner over it.
            error = placeholder?.value ?: fallback,
            onError = {
                val retained = placeholder?.value?.takeUnless { it == fallback }
                if (retained == null) failures.failed(url)
                transitionAnchor?.posterFallback = retained ?: fallback
                onCoverPainter?.invoke(retained)
                pendingColor?.value = null
                publishColors(retained)
            },
            onSuccess = { state ->
                failures.loaded(url)
                pendingUpgrade = state.result.request.extras[reducedPoster]?.let { PosterUpgrade(it, state.painter) }
                placeholder?.value = null
                transitionAnchor?.posterFallback = null
                transitionAnchor?.updatePainter(state.painter)
                onCoverPainter?.invoke(state.painter)
                if (pendingColor != null && viewport?.invoke()?.settled != true) {
                    pendingColor.value = state.painter
                } else {
                    pendingColor?.value = null
                    publishColors(state.painter)
                }
            },
        )
    }
}

private data class PosterUpgrade(val link: ImageThroughput, val painter: Painter)
