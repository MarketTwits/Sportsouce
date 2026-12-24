package com.markettwits.core_ui.items.image

import coil3.Extras
import coil3.Image
import coil3.ImageLoader
import coil3.intercept.Interceptor
import coil3.network.HttpException
import coil3.request.CachePolicy
import coil3.request.ErrorResult
import coil3.request.ImageResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Dimension
import coil3.size.Scale
import coil3.size.Size
import io.ktor.http.Url
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal val resumeOriginal = Extras.Key(false)

internal val imageWidths = intArrayOf(96, 160, 240, 320, 480, 640, 800, 960, 1200, 1600, 2048)

internal fun Url.hasPublicParameters(): Boolean = user.isNullOrEmpty() && password.isNullOrEmpty() &&
    parameters.names().all { it.lowercase() in listOf("v", "version", "name", "user") }

internal fun Url.isPublicPhoto(): Boolean =
    protocol.name in listOf("https", "http") && host.equals("cdn.sportsauce.ru", true) &&
        hasPublicParameters() && specifiedPort == 0 &&
        encodedPath.substringAfterLast('.').lowercase() in listOf("jpg", "jpeg", "png", "webp")

// Callers (including avatar colour sampling) match the result to the original model.
internal fun ImageResult.forSource(request: ImageRequest): ImageResult = when (this) {
    is SuccessResult -> copy(request = request)
    is ErrorResult -> copy(request = request)
}

internal fun imageWidth(size: Size, scale: Scale): Int? {
    val width = (size.width as? Dimension.Pixels)?.px ?: return null
    val height = (size.height as? Dimension.Pixels)?.px ?: width
    // A wide photo cropped into a tall poster needs enough pixels along its short side.
    val edge = maxOf(width, height)
    val pixels = if (scale == Scale.FILL && width <= height) edge * 1.5 else edge.toDouble()
    return imageWidths.firstOrNull { it >= pixels } ?: imageWidths.last()
}

internal fun imageVariant(source: String, edge: Int): String =
    PhotoVariants(source.substringBefore('#')).url(edge)

internal class ImageVariantInterceptor(
    private val web: Boolean = false,
    private val throughput: ImageThroughput = ImageThroughput(),
    private val prioritizePreviews: Boolean = false,
    private val loader: (() -> ImageLoader)? = null,
) : Interceptor {
    private val demand = PosterDemand()

    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val request = chain.request
        val source = request.data as? String ?: return chain.proceed()
        if (!request.networkCachePolicy.readEnabled || !source.startsWith("http")) return chain.proceed()
        val album = request.extras[albumProxy]
        if (album != null && loader != null) {
            cachedVariant(chain, PhotoVariants(album.original), source, album.edge, loader())?.let { return it }
            val viewport = request.extras[imageViewport] ?: request.tabViewport()
                ?: return chain.measuredVariant(source, album.edge).proceed().forSource(request)
            // Album sizes are fixed. Warm one tile without a second preview or full-size fallback.
            if (!viewport().visible) chain.cachedOnly()?.let { return it.forSource(request) }
            val network = imageNetwork(request.context)
            return demand.load(source, viewport, { canPreload(network.value) }) {
                chain.measuredVariant(source, album.edge).proceed()
            }.forSource(request)
        }
        // Already transformed thumbnails, private links and special formats are never resumed.
        if (source.startsWith("https://img.sportsauce.ru/") ||
            !runCatching { Url(source).isPublicPhoto() }.getOrDefault(false)
        ) return chain.proceed()
        // Zoom and album fallbacks keep the original file and their own decoded bitmap keys.
        if (request.diskCacheKey != null || request.memoryCacheKey != null) {
            val result = chain.loadOriginal()
            if (!web && chain.size == Size.ORIGINAL && request.diskCacheKey == source &&
                request.memoryCacheKey == originalKeyForSize(source, AlbumImageSize.Full) && result is SuccessResult
            ) {
                loader?.invoke()?.memoryCache?.releaseZoomProxy(source, result)
            }
            return result
        }
        val edge = imageWidth(chain.size, request.scale) ?: return chain.loadOriginal()
        val target = if (web) webImageUrl(source, Size(edge, edge)) else {
            val variants = PhotoVariants(source.substringBefore('#'))
            val key = variants.url(edge)
            if (loader != null) cachedVariant(chain, variants, key, edge, loader())?.let { return it }
            key
        }
        val poster = request.extras[imageViewport]
        val viewport = poster ?: request.tabViewport()
        val network = if (viewport != null) imageNetwork(request.context) else null
        val resized = if (viewport == null) chain.measuredVariant(target, edge)
            else chain.withRequest(request.newBuilder().data(target).build())
        val position = viewport?.invoke()
        val speculative = position == ImageViewport.Hidden || position == ImageViewport.Ahead
        val refining = request.extras[refiningPoster] == true
        fun allowAhead() = network != null && canPreload(network.value)
        fun requestedSize(link: ImageNetwork) = if (poster == null || loader == null || web || refining || !link.online) edge else
            throughput.initialSizeRate(link).edge(edge, position == ImageViewport.Detail)
        suspend fun attempt(): ImageResult? {
            if (network == null || viewport == null) return loadPoster(chain, resized, source, edge)
            // Capture the connection when work starts, including after a reversal or handover.
            val link = network.value
            val transfer = ImageTransfer(throughput, link.generation)
            val size = requestedSize(link)
            val reduced = size < edge
            if (reduced) {
                // Another screen may have cached the sharp poster while this request waited.
                resized.cachedOnly()?.let { return it }
            }
            val url = if (reduced) imageVariant(source, size) else target
            val model = resized.request.newBuilder().data(url).apply {
                if (poster != null || edge >= 320) extras[imageTransfer] = transfer
            }.build()
            val main = resized.withRequest(model)
            suspend fun fetch(): ImageResult? = demand.load(url, viewport, { transfer.received.value || allowAhead() }) {
                // A suspended request can resume on another connection or quality tier.
                // Rebuild its URL before starting Coil so deduplication uses the correct key.
                val current = network.value
                if (current.generation != link.generation || requestedSize(current) != size) return@load null
                if (refining) throughput.refine(
                    visibleNetwork = { network.value.takeIf { it.online && viewport().settled }?.generation },
                    load = { main.proceed() },
                ) else loadPoster(chain, main, source, size, reduced)
            }
            val result = if (reduced && loader != null) {
                // A previously viewed medium poster is better than another smaller download.
                val variants = PhotoVariants(source.substringBefore('#'))
                cachedVariant(main.withSize(Size(size, size)), variants, url, size, loader()) ?: fetch()
            } else fetch()
            if (reduced && result is SuccessResult) {
                val original = request.newBuilder().apply { extras[reducedPoster] = throughput }.build()
                return result.copy(request = original)
            }
            return result
        }

        if (refining || speculative) {
            // Wait before Coil's download deduplication so a visible consumer of the same
            // URL can proceed independently. Cache hits remain available immediately.
            resized.cachedOnly()?.let { return it.forSource(request) }
            if (!refining && viewport != null) demand.awaitApproach(viewport, ::allowAhead)
        }
        // A stale plan never enters the network. Only a change of size or generation retries planning.
        var result = attempt()
        while (result == null) result = attempt()
        if (result is SuccessResult && result.request.extras[reducedPoster] != null) return result
        // A rejected transformation can still refer to a valid source. Do not turn
        // a slow connection, rate limit or offline cache miss into a full download.
        if (!refining && result is ErrorResult && result.throwable.canBypassProxy() && imageNetwork(request.context).value.online) {
            // A rejected resize can fall back to a multi-megabyte original.
            viewport?.awaitVisible()
            if (!imageNetwork(request.context).value.online) return result.forSource(request)
            val direct = if (web) {
                val original = request.newBuilder().data(webImageUrl(source, Size.ORIGINAL)).build()
                chain.withRequest(original).proceed().forSource(request)
            } else chain.loadOriginal()
            if (direct is ErrorResult && result.image != null) return direct.copy(image = result.image)
            return direct
        }
        // Old releases cached originals. On failure look for one locally, without
        // ever starting another network request or overwriting a resized entry.
        if (!web && result is ErrorResult && request.diskCachePolicy.readEnabled) {
            val cached = request.newBuilder().networkCachePolicy(CachePolicy.DISABLED)
                .diskCachePolicy(CachePolicy.READ_ONLY).build()
            val old = chain.withRequest(cached).proceed()
            if (old is SuccessResult) return old.forSource(request)
        }
        return result.forSource(request)
    }

    private fun canPreload(link: ImageNetwork) =
        link.online && !link.metered && throughput.initialSizeRate(link) == ImageRate.Normal

    // Reuse observations from regular covers and album proxies. Only the transport
    // records successful bodies. Keep the requested resolution for these consumers.
    private fun Interceptor.Chain.measuredVariant(url: String, edge: Int): Interceptor.Chain {
        val link = if (loader != null && !web && edge >= 320) imageNetwork(request.context).value else null
        if (link?.online != true && url == request.data) return this
        return withRequest(request.newBuilder().data(url).apply {
            if (link?.online == true) extras[imageTransfer] = ImageTransfer(throughput, link.generation)
        }.build())
    }

    // Visibility alone must not opt fixed-size covers and avatars into adaptive poster sizing.
    private fun ImageRequest.tabViewport(): (() -> ImageViewport)? {
        if (web || loader == null) return null
        val tab = extras[imageTabActive] ?: return null
        return { if (tab.value) ImageViewport.Visible else ImageViewport.Hidden }
    }

    private suspend fun Interceptor.Chain.loadOriginal(): ImageResult {
        val url = request.data as String
        val shared = !web && loader != null && (request.diskCacheKey == null || request.diskCacheKey == url)
        val original = if (shared && request.diskCachePolicy == CachePolicy.ENABLED) {
            withRequest(request.newBuilder().apply { extras[resumeOriginal] = true }.build())
        } else this
        val viewport = request.extras[imageViewport] ?: if (shared) request.tabViewport() else null
        if (viewport == null) return original.proceed().forSource(request)
        if (!viewport().visible) cachedOnly()?.let { return it.forSource(request) }
        return demand.load(url, viewport) { original.proceed() }.forSource(request)
    }

    private suspend fun Interceptor.Chain.cachedOnly(): SuccessResult? {
        val local = request.newBuilder().networkCachePolicy(CachePolicy.DISABLED)
            .diskCachePolicy(if (request.diskCachePolicy.readEnabled) CachePolicy.READ_ONLY else CachePolicy.DISABLED)
            .build()
        return withRequest(local).proceed() as? SuccessResult
    }

    private suspend fun loadPoster(
        chain: Interceptor.Chain, main: Interceptor.Chain, source: String, edge: Int, reduced: Boolean = false,
    ): ImageResult {
        val request = chain.request
        return if ((!reduced && edge < 640) || request.target == null || request.placeholderMemoryCacheKey != null) main.proceed()
        else withPreview(chain, main, source, edge)
    }

    private suspend fun withPreview(
        chain: Interceptor.Chain, resized: Interceptor.Chain, source: String, edge: Int,
    ): ImageResult = coroutineScope {
        val request = chain.request
        var preview: Image? = null
        // Use the same Coil engine and cancellation scope. Only the main result is
        // delivered as success, so previews cannot change shared anchors or palette.
        val job = launch {
            val local = loader?.let { cachedPreview(chain, source, edge, it()) }
            if (local != null) {
                preview = local.image
                request.target?.onStart(local.image)
                return@launch
            }
            val viewport = request.extras[imageViewport]
            if (prioritizePreviews && loader != null) {
                val variants = PhotoVariants(source.substringBefore('#'))
                val key = diskPreviewKey(chain, variants, edge, loader())
                if (key == resized.request.data) return@launch
                if (key != null) {
                    readDiskPreview(chain, key, edge)?.let {
                        preview = it.image
                        request.target?.onStart(it.image)
                        return@launch
                    }
                }
            }
            // Locally cached previews are free at both reduced sizes. Only the very slow
            // tier benefits from a separate tiny response while the card is stationary.
            if (edge < 640 && edge != 320) return@launch
            val transfer = resized.request.extras[imageTransfer]
            val network = imageNetwork(request.context)
            // A visible, stationary Android cover has a dedicated preview queue.
            // Keep the grace period for swipes and neighbours to avoid traffic for fleeting items.
            if (!prioritizePreviews || viewport?.invoke()?.settled == false) {
                delay(if (transfer != null && throughput.slow(network.value.generation)) 40 else 120)
            }
            if (edge == 320 && viewport?.invoke() != ImageViewport.Visible) return@launch
            viewport?.awaitVisible()
            if (!network.value.online || transfer?.received?.value == true ||
                request.extras[imageTabActive]?.value == false
            ) return@launch
            val tiny = if (web) webImageUrl(source, Size(96, 96)) else albumImageUrl(source, AlbumImageSize.Preview)
            val model = request.newBuilder().data(tiny).memoryCacheKey(tiny).diskCacheKey(tiny).build()
            val result = chain.withRequest(model).withSize(Size(48, 48)).proceed()
            if (result is SuccessResult) {
                preview = result.image
                request.target?.onStart(result.image)
            }
        }
        val result = try { resized.proceed() } finally { job.cancel() }
        if (result is ErrorResult && preview != null) result.copy(image = preview) else result
    }
}

internal fun Throwable.canBypassProxy() =
    this is HttpException && response.code in listOf(400, 404, 415, 422, 502)
