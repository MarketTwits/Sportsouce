package com.markettwits.core_ui.items.image

import coil3.ImageLoader
import coil3.PlatformContext

actual fun PlatformContext.asyncImageLoader(): ImageLoader =
    ImageLoader
        .Builder(this)
        .components {
            add(imageNetworkFetcher())
            add(ImageVariantInterceptor(web = true))
            add(ProxyInterceptor())
        }
        .build()
