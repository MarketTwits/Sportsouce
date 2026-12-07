package com.markettwits.cahce

interface CacheManager {
    suspend fun getCacheSize(): Long
    suspend fun clearCache(): Boolean
    fun formatCacheSize(sizeInBytes: Long): String
}

expect fun createCacheManager(): CacheManager
