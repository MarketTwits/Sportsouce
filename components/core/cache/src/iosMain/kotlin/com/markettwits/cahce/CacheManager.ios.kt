@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.markettwits.cahce

import kotlinx.coroutines.*
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize

actual fun createCacheManager(): CacheManager? =
    InStorageCacheDirectory.path.takeIf { it.isNotBlank() }?.let(::IosCacheManager)

internal class IosCacheManager(private val root: String) : CacheManager {
    private val manager get() = NSFileManager.defaultManager

    // Only KStore files directly under our dedicated cache directory are disposable.
    // The image loader manages its own journal and may have active leases.
    private fun files(): List<String> = manager.contentsOfDirectoryAtPath(root, null)
        .orEmpty().filterIsInstance<String>().filter { name ->
            name.startsWith("sportsouce.") && name !in retained && !name.endsWith(".temp")
        }

    override suspend fun measure(): CachedFiles = withContext(Dispatchers.IO) {
        val bytes = files().sumOf { name ->
            val attrs = manager.attributesOfItemAtPath("$root/$name", null)
            (attrs?.get(NSFileSize) as? Number)?.toLong() ?: 0L
        }
        CachedFiles(bytes, 0)
    }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        for (name in files()) {
            val path = "$root/$name"
            check(manager.removeItemAtPath(path, null) || !manager.fileExistsAtPath(path)) {
                "Unable to clear the application cache"
            }
        }
    }

    private companion object {
        val retained = setOf("sportsouce.shop.cart", "sportsouce.start.search")
    }
}
