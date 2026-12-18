package com.markettwits.cahce

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.file.Files

actual fun createCacheManager(): CacheManager? =
    InStorageCacheDirectory.path.takeIf { it.isNotBlank() }?.let { FileCacheManager(File(it)) }

internal class FileCacheManager(private val root: File) : CacheManager {
    override suspend fun measure(): CachedFiles = withContext(Dispatchers.IO) {
        var dataBytes = 0L
        var temporaryBytes = 0L
        for (entry in entries()) {
            val size = entry.sizeOnDisk()
            if (entry.name.startsWith("sportsouce.")) dataBytes += size else temporaryBytes += size
        }
        CachedFiles(dataBytes, temporaryBytes)
    }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        entries().forEach { it.deleteFromCache() }
    }

    private fun entries(): List<File> {
        if (!root.exists()) return emptyList()
        return root.children().filterNot { entry ->
            val name = entry.name
            name == IMAGE_CACHE_DIRECTORY || isUserData(name) || isPendingStoreWrite(name)
        }
    }

    private fun File.sizeOnDisk(): Long = when {
        Files.isSymbolicLink(toPath()) -> 0L
        isDirectory -> children().sumOf { it.sizeOnDisk() }
        else -> length()
    }

    private fun File.deleteFromCache() {
        if (!Files.isSymbolicLink(toPath()) && isDirectory) {
            children().forEach { it.deleteFromCache() }
        }
        Files.deleteIfExists(toPath())
    }

    private fun File.children(): List<File> =
        listFiles()?.asList() ?: if (!exists()) emptyList() else throw IOException("Cannot read cache directory")

    // KStore writes to this file before atomically replacing the committed entry.
    private fun isPendingStoreWrite(name: String): Boolean =
        name.endsWith(".temp") && (name.startsWith("sportsouce.") || name == "filterCached.temp")

    private fun isUserData(name: String): Boolean =
        name == "sportsouce.shop.cart" || name == "sportsouce.start.search" || name == "filterCached"
}
