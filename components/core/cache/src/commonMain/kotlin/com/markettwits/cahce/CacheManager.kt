package com.markettwits.cahce

interface CacheManager {
    suspend fun measure(): CachedFiles
    suspend fun clear()
}

data class CachedFiles(val dataBytes: Long, val temporaryBytes: Long)

const val IMAGE_CACHE_DIRECTORY = "coil3_disk_cache"

expect fun createCacheManager(): CacheManager?
