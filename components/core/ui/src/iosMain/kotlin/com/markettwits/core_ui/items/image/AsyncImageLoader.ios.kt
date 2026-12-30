package com.markettwits.core_ui.items.image

import coil3.ImageLoader
import coil3.PlatformContext
import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin

actual fun PlatformContext.asyncImageLoader(): ImageLoader {
    lateinit var loader: ImageLoader
    loader = ImageLoader.Builder(this)
        .withManagedImageCache()
        .components {
            add(ImageVariantInterceptor { loader })
            add(imageNetworkFetcher { HttpClient(Darwin) })
        }
        .build()
    return loader
}
