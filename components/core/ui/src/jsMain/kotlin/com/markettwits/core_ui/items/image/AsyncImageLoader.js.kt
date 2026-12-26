package com.markettwits.core_ui.items.image

import coil3.ImageLoader
import coil3.PlatformContext
import kotlinx.browser.document

// Set at build time only in the production browser distribution.
val webProxyOrigin: String? by lazy {
    document.querySelector("meta[name=sportsauce-proxy]")?.getAttribute("content")?.takeIf { it.isNotBlank() }
}

actual fun PlatformContext.asyncImageLoader(): ImageLoader =
    ImageLoader
        .Builder(this)
        .components {
            add(imageNetworkFetcher())
            val proxy = ProxyInterceptor(webProxyOrigin)
            add(ImageVariantInterceptor(webProxy = proxy))
            add(proxy)
        }
        .build()
