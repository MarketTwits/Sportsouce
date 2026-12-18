package com.markettwits.core_ui.items.image

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.intercept.Interceptor
import coil3.request.ImageResult
import coil3.size.Dimension
import coil3.size.Size
import io.ktor.http.encodeURLParameter

expect fun PlatformContext.asyncImageLoader(): ImageLoader

// Only the browser installs this interceptor. Coil already resolved the target in physical pixels.
internal class ProxyInterceptor : Interceptor {
    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val request = chain.request
        val data = request.data as? String ?: return chain.proceed()
        val proxy = webImageUrl(data, chain.size)
        if (proxy == data) return chain.proceed()
        return chain.withRequest(request.newBuilder().data(proxy).build()).proceed()
    }
}

private val webWidths = intArrayOf(96, 160, 240, 320, 480, 640, 800, 960, 1200, 1600, 2048)

internal fun webImageUrl(url: String, size: Size): String {
    if (!url.startsWith("http://") && !url.startsWith("https://")) return url
    val host = url.substringAfter("://").substringBefore('/').lowercase()
    if (host == "wsrv.nl") return url
    val source = url.substringBefore('#')
    val proxy = "https://wsrv.nl/?url=" + source.encodeURLParameter()
    // Preserve originals for zooming, animations and already transformed album requests.
    val width = (size.width as? Dimension.Pixels)?.px ?: return proxy
    val extension = source.substringBefore('?').substringAfterLast('.', "").lowercase()
    if (host != "cdn.sportsauce.ru" || extension !in listOf("jpg", "jpeg", "png", "webp")) return proxy
    val target = webWidths.firstOrNull { it >= width } ?: return proxy
    return "$proxy&w=$target&fit=inside&output=webp&q=80"
}
