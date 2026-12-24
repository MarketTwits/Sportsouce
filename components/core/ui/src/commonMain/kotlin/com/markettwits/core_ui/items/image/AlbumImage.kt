package com.markettwits.core_ui.items.image

import com.markettwits.core_ui.items.theme.useLightweightWebEffects
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.Image
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.decode.DataSource
import coil3.memory.MemoryCache
import com.markettwits.core_ui.items.components.progress.shimmer
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceTheme

/** Progressive album loading with an independent original-CDN fallback. */
@Composable
fun AlbumImage(
    url: String,
    size: AlbumImageSize,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    initialPainter: Painter? = null,
    onPainter: (Painter) -> Unit = {},
    loading: @Composable BoxScope.() -> Unit = {
        Box(Modifier.matchParentSize().shimmer().background(SauceTheme.colors.surfaceSubtle))
    },
    error: @Composable BoxScope.(hasPreview: Boolean, retry: () -> Unit) -> Unit = { hasPreview, _ ->
        if (!hasPreview) Icon(SauceIcons.PhotoOff, "Фото недоступно",
            Modifier.align(Alignment.Center).size(SauceSizes.icon), tint = SauceTheme.colors.textMuted)
    },
    imageLoader: ImageLoader = SingletonImageLoader.get(LocalPlatformContext.current),
    alignment: Alignment = Alignment.Center,
    loadOriginal: Boolean = false,
    onCoverColor: ((Color) -> Unit)? = null,
) {
    val lightweight = useLightweightWebEffects() && (size == AlbumImageSize.Grid || size == AlbumImageSize.Filmstrip)
    val context = LocalPlatformContext.current
    var retained by remember(url) { mutableStateOf(initialPainter?.let { AlbumPreview(it, false) }) }
    var lastSuccessPainter by remember(url) { mutableStateOf<Painter?>(null) }
    val currentOnPainter by rememberUpdatedState(onPainter)
    val photo = remember(url) { AlbumPhoto(url) }
    val target = remember(photo, size) { photo.url(size) }
    val tiny = remember(photo) { photo.url(AlbumImageSize.Preview) }
    val cachedTarget = remember(target, imageLoader) { imageLoader.memoryCache?.get(MemoryCache.Key(target)) != null }
    val placeholderKey = remember(photo, size, imageLoader) {
        val memory = imageLoader.memoryCache
        if (memory == null) tiny else photo.placeholder(size, tiny) { memory[MemoryCache.Key(it)] != null }
    }
    val probe = rememberFrameProbe(url)
    val main = rememberAlbumImageLoad(photo, target, size, placeholderKey, loadOriginal, imageLoader, probe)
    val recovery = rememberImageRecovery(target)
    val mainState = main.state
    LaunchedEffect(recovery, mainState) {
        when (mainState) {
            is AsyncImagePainter.State.Error -> recovery?.failed(mainState.result.throwable)
            is AsyncImagePainter.State.Success -> recovery?.success()
            else -> Unit
        }
    }
    val success = mainState as? AsyncImagePainter.State.Success
    if (size == AlbumImageSize.Cover && onCoverColor != null) {
        val density = LocalDensity.current
        val direction = LocalLayoutDirection.current
        // Never sample the temporary thumbnail or a cached placeholder.
        LaunchedEffect(url, success?.painter) {
            onCoverColor(success?.painter?.dominantImageColor(density, direction) ?: Color.Unspecified)
        }
    }
    // The original can arrive before the proxy's fade finishes. Fade from that image, never back to the tiny preview.
    var transitionPreview by remember(target, success?.painter) {
        mutableStateOf(lastSuccessPainter?.let { AlbumPreview(it, false) })
    }
    val cachedPreview = (mainState as? AsyncImagePainter.State.Loading)?.painter
    val reveal = remember(target, success?.painter) { Animatable(0f) }
    val previewReveal = remember(url) { Animatable(if (initialPainter != null) 1f else 0f) }
    // Only the layers need per-frame alpha. Composition changes once at the end of each fade.
    val revealed by remember(reveal) { derivedStateOf { reveal.value >= 1f } }
    val previewRevealed by remember(previewReveal) { derivedStateOf { previewReveal.value >= 1f } }
    LaunchedEffect(target, success, lightweight) {
        if (success != null) {
            if (lightweight || success.result.dataSource == DataSource.MEMORY_CACHE) reveal.snapTo(1f)
            else reveal.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
            // Keep the previous preview behind the new image for the entire fade.
            retained = AlbumPreview(success.painter, false)
            transitionPreview = null
        }
    }
    // A cached grid image (or the tapped tile) is already a better placeholder than a new tiny fetch.
    val needsPreview = success == null && retained == null && cachedPreview == null && !cachedTarget &&
        placeholderKey == tiny && tiny != target && size != AlbumImageSize.Filmstrip && url.isNotBlank()
    // A cached result or a fast response cancels the speculative request.
    val preview = if (needsPreview && previewReady(target, size, mainState)) {
        val previewRequest = remember(context, tiny) {
            ImageRequest.Builder(context).data(tiny).size(AlbumImageSize.Preview.pixels)
                .memoryCacheKey(tiny).diskCacheKey(tiny).build()
        }
        val painter = rememberAsyncImagePainter(probe?.model(previewRequest) ?: previewRequest, imageLoader = imageLoader)
        val state by painter.state.collectAsState()
        (state as? AsyncImagePainter.State.Success)?.let {
            AlbumPreview(it.painter, true, it.result.dataSource == DataSource.MEMORY_CACHE)
        }
    } else null
    SideEffect {
        if (success != null) lastSuccessPainter = success.painter
        val loaded = when {
            retained != null -> retained
            cachedPreview != null -> AlbumPreview(cachedPreview, placeholderKey == tiny)
            preview != null -> preview
            else -> null
        }
        if (loaded != null) {
            retained = loaded
        }
        (success?.painter ?: loaded?.painter)?.let(currentOnPainter)
    }
    val fallback = transitionPreview ?: retained ?: initialPainter?.let { AlbumPreview(it, false) }
    LaunchedEffect(url, fallback, lightweight) {
        if (fallback != null) {
            if (lightweight || fallback.immediate) previewReveal.snapTo(1f)
            else previewReveal.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
        }
    }
    val frame = recovery?.watch(modifier, main.retry) ?: modifier
    Box(probe?.track(frame, { fallback != null && previewReveal.value > 0f }, { success != null && reveal.value > 0f }) ?: frame) {
        if (mainState !is AsyncImagePainter.State.Error &&
            (fallback == null || !previewRevealed) && (success == null || !revealed)) loading()
        if (fallback != null && (success == null || !revealed)) Image(fallback.painter, null,
            Modifier.fillMaxSize().graphicsLayer { alpha = previewReveal.value }
                .then(if (fallback.blurred && !lightweight) Modifier.blur(6.dp) else Modifier), contentScale = contentScale,
            alignment = alignment)
        if (success != null) Image(success.painter, null, Modifier.fillMaxSize().graphicsLayer { alpha = reveal.value },
            contentScale = contentScale, alignment = alignment)
        if (mainState is AsyncImagePainter.State.Error) error(fallback != null) { recovery?.success(); main.retry() }
    }
}

private data class AlbumPreview(val painter: Painter, val blurred: Boolean, val immediate: Boolean = true)

@Composable
private fun previewReady(target: String, size: AlbumImageSize, state: AsyncImagePainter.State): Boolean {
    if (size == AlbumImageSize.Grid || size == AlbumImageSize.Cover) {
        val viewport = LocalImageViewport.current
        if (viewport != null) {
            val visible by remember(viewport) {
                derivedStateOf { viewport().visible }
            }
            if (!visible) return false
        } else if (!imageRequestsActive()) return false
    }
    if (state is AsyncImagePainter.State.Error) return true
    var ready by remember(target) { mutableStateOf(false) }
    LaunchedEffect(target) {
        delay(if (size == AlbumImageSize.Grid) 90 else 120)
        ready = true
    }
    return ready
}
