package com.markettwits.core_ui.items.image

import coil3.ImageLoader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

private val configuredLimit = MutableStateFlow<Long?>(null)
val imageCacheLimit = configuredLimit.asStateFlow()

fun configureImageCacheLimit(bytes: Long) {
    require(bytes > 0)
    configuredLimit.value = bytes
}

expect suspend fun ImageLoader.measureDiskImageCache(): Long

expect suspend fun ImageLoader.clearImageCache()
