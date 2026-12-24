package com.markettwits.core_ui.items.image

import androidx.compose.runtime.*
import coil3.Extras
import coil3.ImageLoader
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Size
import coil3.memory.MemoryCache

internal fun albumOriginalMemoryKey(url: String, size: AlbumImageSize) =
    originalKeyForSize(albumOriginalUrl(url), size)

internal data class AlbumProxy(val original: String, val edge: Int)
internal val albumProxy = Extras.Key<AlbumProxy?>(null)

internal data class AlbumImageLoad(val state: AsyncImagePainter.State, val retry: () -> Unit)

/** Originals are reserved for zoom, cached photos and explicit transformation failures. */
@Composable
internal fun rememberAlbumImageLoad(
    photo: AlbumPhoto,
    target: String,
    size: AlbumImageSize,
    placeholderKey: String,
    loadOriginal: Boolean,
    imageLoader: ImageLoader,
    probe: ImageFrameProbe? = null,
): AlbumImageLoad {
    val context = LocalPlatformContext.current
    val original = photo.original
    val originalKey = remember(photo, size) { photo.originalKey(size) }
    val hasProxy = target != original
    var originalLoaded by remember(photo, size, imageLoader) {
        mutableStateOf(hasProxy && imageLoader.memoryCache?.get(MemoryCache.Key(originalKey)) != null)
    }
    var attempt by remember(photo, size) { mutableIntStateOf(0) }
    val viewport = if (size == AlbumImageSize.Grid || size == AlbumImageSize.Cover) LocalImageViewport.current else null
    val tab = if (viewport == null) LocalImageTabActive.current else null
    val request = remember(context, target, size, placeholderKey, viewport, tab) {
        ImageRequest.Builder(context).data(target).size(size.pixels)
            .apply {
                if (size == AlbumImageSize.Cover) enableImageColorSampling()
                if (viewport != null) extras[imageViewport] = viewport
                if (tab != null) extras[imageTabActive] = tab
                if (hasProxy) extras[albumProxy] = AlbumProxy(original, size.pixels)
            }
            .memoryCacheKey(target).diskCacheKey(target).placeholderMemoryCacheKey(placeholderKey)
            .crossfade(false).build()
    }
    val proxy = if (!hasProxy || !originalLoaded) key(target, attempt) {
        rememberAsyncImagePainter(probe?.model(request) ?: request, imageLoader = imageLoader)
    } else null
    val proxyState = proxy?.state?.collectAsState()?.value
    val proxyError = (proxyState as? AsyncImagePainter.State.Error)?.result?.throwable
    val needsFallback = proxyError?.canBypassProxy() == true && imageNetwork(context).value.online
    val direct = if (hasProxy && (loadOriginal || needsFallback || originalLoaded)) key(original, size, attempt) {
        val directRequest = remember(context, original, size, placeholderKey, tab, viewport) {
            ImageRequest.Builder(context).data(original)
                // Coil keeps the original bytes on disk; bitmap decoding still has its default 4096px safety cap.
                .size(if (size == AlbumImageSize.Full) Size.ORIGINAL else Size(size.pixels, size.pixels))
                .apply {
                    if (viewport != null) extras[imageViewport] = viewport
                    if (tab != null) extras[imageTabActive] = tab
                    if (size == AlbumImageSize.Cover) enableImageColorSampling()
                }
                .memoryCacheKey(originalKey).diskCacheKey(original)
                .placeholderMemoryCacheKey(placeholderKey).crossfade(false).build()
        }
        rememberAsyncImagePainter(probe?.model(directRequest) ?: directRequest, imageLoader = imageLoader)
    } else null
    val directState = direct?.state?.collectAsState()?.value
    SideEffect { if (directState is AsyncImagePainter.State.Success) originalLoaded = true }
    val state = when {
        directState is AsyncImagePainter.State.Success -> directState
        proxyState is AsyncImagePainter.State.Success -> proxyState
        directState != null && proxyState is AsyncImagePainter.State.Error -> directState
        originalLoaded -> directState ?: AsyncImagePainter.State.Empty
        else -> proxyState ?: AsyncImagePainter.State.Empty
    }
    return AlbumImageLoad(state) {
        originalLoaded = false
        attempt++
    }
}
