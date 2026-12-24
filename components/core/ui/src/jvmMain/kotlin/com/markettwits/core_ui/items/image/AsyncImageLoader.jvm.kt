package com.markettwits.core_ui.items.image

import coil3.ImageLoader
import coil3.PlatformContext
import io.ktor.client.*
import io.ktor.client.engine.okhttp.*

actual fun PlatformContext.asyncImageLoader(): ImageLoader =
    ImageLoader
        .Builder(this)
        .withManagedImageCache()
        .components {
            add(ImageVariantInterceptor())
            add(imageNetworkFetcher { HttpClient(OkHttp) })
        }
        .build()
