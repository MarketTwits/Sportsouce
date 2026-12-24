package com.markettwits.core_ui.items.image

import coil3.Image
import coil3.ImageLoader
import coil3.intercept.Interceptor
import coil3.memory.MemoryCache
import coil3.request.CachePolicy
import coil3.request.SuccessResult
import coil3.request.transformations
import coil3.size.Dimension
import coil3.size.Scale
import coil3.size.Size
import kotlinx.coroutines.withContext
import okio.IOException

// Keep the fade painter and the disk entry alive. Only drop the redundant decoded copy.
internal fun MemoryCache.releaseZoomProxy(source: String, result: SuccessResult) {
    val key = result.memoryCacheKey ?: return
    val full = result.image
    if (full.size > maxSize || this[key]?.image !== full) return
    val proxyKey = MemoryCache.Key(imageVariant(source, AlbumImageSize.Full.pixels))
    val proxy = this[proxyKey]?.image ?: return
    if (full.width >= proxy.width && full.height >= proxy.height) remove(proxyKey)
}

private fun Image.fits(size: Size, scale: Scale): Boolean {
    val w = (size.width as? Dimension.Pixels)?.px ?: return false
    val h = (size.height as? Dimension.Pixels)?.px ?: return false
    return if (scale == Scale.FILL) width >= w && height >= h else width >= w || height >= h
}

/** Ask Coil to validate the bitmap against this request, including hardware and precision.
 * A miss or concurrent eviction must never initiate a download of the larger file. */
internal suspend fun cachedVariant(
    chain: Interceptor.Chain,
    variants: PhotoVariants,
    target: String,
    edge: Int,
    loader: ImageLoader,
): SuccessResult? {
    val request = chain.request
    if (request.memoryCacheKeyExtras.isNotEmpty() || request.transformations.isNotEmpty()) return null
    val memory = if (request.memoryCachePolicy.readEnabled) loader.memoryCache else null
    if (memory?.get(MemoryCache.Key(target)) != null) return null
    val candidates = buildList {
        for (next in imageWidths) if (next > edge) add(variants.url(next))
        add(variants.original)
    }
    suspend fun read(key: String, disk: Boolean): SuccessResult? {
        val cached = request.newBuilder().data(key)
            .memoryCacheKey(if (disk) target else key).diskCacheKey(key)
            .memoryCachePolicy(if (disk) request.memoryCachePolicy else CachePolicy.READ_ONLY)
            .networkCachePolicy(CachePolicy.DISABLED)
            .diskCachePolicy(if (disk) CachePolicy.READ_ONLY else CachePolicy.DISABLED).build()
        val result = chain.withRequest(cached).proceed() as? SuccessResult ?: return null
        return result.copy(request = request)
    }
    if (memory != null) {
        for (key in candidates) {
            val value = memory[MemoryCache.Key(key)] ?: continue
            if (value.image.fits(chain.size, request.scale)) read(key, false)?.let { return it }
        }
    }
    if (!request.diskCachePolicy.readEnabled) return null
    val saved = withContext(request.fetcherCoroutineContext) {
        val disk = loader.diskCache ?: return@withContext null
        fun has(key: String) = disk.openSnapshot(key)?.use { true } ?: false
        try {
            if (disk.size == 0L || has(target)) null else candidates.firstOrNull(::has)
        } catch (_: IOException) {
            null
        }
    }
    return saved?.let { read(it, true) }
}

// A lower tier can replace the speculative 48px request, never the main result.
internal suspend fun cachedPreview(
    chain: Interceptor.Chain, source: String, edge: Int, loader: ImageLoader,
): SuccessResult? {
    val request = chain.request
    if (!request.memoryCachePolicy.readEnabled || request.memoryCacheKeyExtras.isNotEmpty() ||
        request.transformations.isNotEmpty()
    ) return null
    val memory = loader.memoryCache ?: return null
    val variants = PhotoVariants(source.substringBefore('#'))
    if (memory[MemoryCache.Key(variants.url(edge))] != null) return null
    for (index in imageWidths.lastIndex downTo -1) {
        val key = if (index < 0) {
            val tiny = AlbumImageSize.Preview
            variants.url(tiny.pixels, tiny.quality)
        } else {
            val width = imageWidths[index]
            if (width >= edge) continue
            variants.url(width)
        }
        val image = memory[MemoryCache.Key(key)]?.image ?: continue
        if (image.width <= 0 || image.height <= 0) continue
        val model = request.newBuilder().data(key).memoryCacheKey(key)
            .memoryCachePolicy(CachePolicy.READ_ONLY).diskCachePolicy(CachePolicy.DISABLED)
            .networkCachePolicy(CachePolicy.DISABLED).build()
        return chain.withRequest(model).withSize(Size(image.width, image.height)).proceed() as? SuccessResult
    }
    return null
}

// A disk preview must never fetch, replace a sharp cache key or decode a full-resolution image.
// Return the exact key as a signal to let the primary request finish without a second GET.
internal suspend fun diskPreviewKey(
    chain: Interceptor.Chain, variants: PhotoVariants, edge: Int, loader: ImageLoader,
): String? {
    val request = chain.request
    if (!request.diskCachePolicy.readEnabled || request.transformations.isNotEmpty() ||
        request.memoryCacheKeyExtras.isNotEmpty()
    ) return null
    return withContext(request.fetcherCoroutineContext) {
        val disk = loader.diskCache ?: return@withContext null
        fun has(key: String) = disk.openSnapshot(key)?.use { true } ?: false
        try {
            if (disk.size == 0L) return@withContext null
            val exact = variants.url(edge)
            if (has(exact)) return@withContext exact
            for (width in imageWidths.reversed()) {
                if (width >= edge) continue
                val key = variants.url(width)
                if (has(key)) return@withContext key
            }
            val tiny = AlbumImageSize.Preview
            variants.url(tiny.pixels, tiny.quality).takeIf(::has)
        } catch (_: IOException) {
            null
        }
    }
}

internal suspend fun readDiskPreview(chain: Interceptor.Chain, key: String, edge: Int): SuccessResult? {
    val model = chain.request.newBuilder().data(key).diskCacheKey(key).memoryCacheKey(key)
        .memoryCachePolicy(CachePolicy.DISABLED).diskCachePolicy(CachePolicy.READ_ONLY)
        .networkCachePolicy(CachePolicy.DISABLED).build()
    val size = minOf(edge, AlbumImageSize.Grid.pixels)
    return chain.withRequest(model).withSize(Size(size, size)).proceed() as? SuccessResult
}
