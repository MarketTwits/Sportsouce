package com.markettwits.core_ui.items.image

import coil3.ImageLoader
import com.markettwits.cahce.IMAGE_CACHE_DIRECTORY
import com.markettwits.cahce.InStorageCacheDirectory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.Path.Companion.toPath

internal fun ImageLoader.Builder.withManagedImageCache() = diskCache {
    val root = InStorageCacheDirectory.path
    if (root.isBlank()) null else ResizableImageDiskCache(root.toPath() / IMAGE_CACHE_DIRECTORY) {
        imageCacheLimit.value
    }
}

actual suspend fun ImageLoader.measureDiskImageCache(): Long =
    withContext(Dispatchers.IO) {
        val cache = diskCache
        if (cache is ResizableImageDiskCache) cache.measure() else cache?.size ?: 0L
    }

actual suspend fun ImageLoader.clearImageCache() {
    withContext(Dispatchers.IO) {
        diskCache?.clear()
        memoryCache?.clear()
    }
}
