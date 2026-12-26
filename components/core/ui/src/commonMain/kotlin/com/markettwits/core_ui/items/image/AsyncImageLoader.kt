package com.markettwits.core_ui.items.image

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.intercept.Interceptor
import coil3.network.HttpException
import coil3.request.ErrorResult
import coil3.request.ImageResult
import coil3.request.SuccessResult
import coil3.size.Dimension
import coil3.size.Size
import io.ktor.http.Url
import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.CancellationException
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource

expect fun PlatformContext.asyncImageLoader(): ImageLoader

// Browser only. A blocked cross-origin fetch hides even the HTTP status from Coil.
internal class ProxyInterceptor(
    private val worker: String?,
    private val clock: TimeSource = TimeSource.Monotonic,
) : Interceptor {
    private var retryAt: TimeMark? = null

    fun available() = retryAt?.hasPassedNow() != false

    fun preview(source: String): String? =
        if (worker == null || !available()) null else webImageUrl(source, Size(96, 96), worker)

    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val request = chain.request
        val data = request.data as? String ?: return chain.proceed()
        val edge = if (request.diskCacheKey == null && request.memoryCacheKey == null)
            imageWidth(chain.size, request.scale) else null
        val proxy = webImageUrl(data, edge?.let { Size(it, it) } ?: Size.ORIGINAL, worker)
        if (proxy == data) return chain.proceed()

        suspend fun load(url: String) = chain.withRequest(request.newBuilder().data(url).build())
            .proceed().forSource(request)

        // An album preview is optional and must never trigger a second full download.
        if (data.startsWith(PREVIEW_PREFIX)) return load(proxy)
        val source = albumOriginalUrl(data)
        val publicCdn = source.startsWith("https://cdn.sportsauce.ru/") &&
            runCatching { Url(source).isPublicPhoto() }.getOrDefault(false)
        if (proxy == source || !publicCdn || !request.networkCachePolicy.readEnabled) return load(proxy)

        val failure = if (available()) {
            val result = load(proxy)
            if (result !is ErrorResult) return result
            val error = result.throwable
            if (error is CancellationException) return result
            if (error is HttpException && error.response.code != 403 && !error.canBypassProxy()) return result
            result
        } else null

        // Never start a full-size download for a speculative poster.
        request.extras[imageViewport]?.awaitVisible()
        if (failure != null && !imageNetwork(request.context).value.online) return failure
        val direct = load(source)
        // Avoid retrying a blocked proxy on every card. A missing photo is not an outage.
        if (direct is SuccessResult && failure != null && !failure.throwable.canBypassProxy()) {
            retryAt = clock.markNow() + 1.minutes
        }
        return direct
    }
}

internal fun webImageUrl(url: String, size: Size, worker: String?): String {
    if (worker != null && url.startsWith("$worker/")) return url
    if (!url.startsWith("http://") && !url.startsWith("https://")) return url
    val parsed = runCatching { Url(url) }.getOrNull() ?: return url
    if (!parsed.hasPublicParameters()) return url
    val album = parsed.host == "img.sportsauce.ru"
    if (album || parsed.host == "cdn.sportsauce.ru") {
        val source = if (album) albumOriginalUrl(url) else url.substringBefore('#')
        if (!source.startsWith("https://cdn.sportsauce.ru/") ||
            !runCatching { Url(source).isPublicPhoto() }.getOrDefault(false)
        ) return url
        if (worker == null) return source
        // Album requests have their own cache key and carry the desired size in the URL.
        val edge = if (album) {
            parsed.encodedPath.substringAfter("/rs:fit:", "").substringBefore(':').toIntOrNull()
        } else {
            val width = (size.width as? Dimension.Pixels)?.px ?: return source
            imageWidths.firstOrNull { it >= width }
        } ?: return source
        return "$worker/images/$edge?src=" + source.encodeURLParameter()
    }
    // Never pass arbitrary third-party hosts to the SportSauce Worker.
    if (parsed.host == "wsrv.nl" || parsed.host.endsWith(".sportsauce.ru")) return url
    return "https://wsrv.nl/?url=" + url.substringBefore('#').encodeURLParameter()
}
