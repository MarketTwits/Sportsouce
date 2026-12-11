package com.markettwits.core_ui.items.image

import coil3.ImageLoader

actual suspend fun ImageLoader.measureDiskImageCache(): Long = 0L

actual suspend fun ImageLoader.clearImageCache() {
    memoryCache?.clear()
}
