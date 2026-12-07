package com.markettwits.cahce

actual fun createCacheManager(): CacheManager = CacheManagerImpl()

private class CacheManagerImpl : CacheManager {

    override suspend fun getCacheSize(): Long {
        // Web platform doesn't support direct file system access
        // Could potentially use IndexedDB size calculation in the future
        return 0L
    }

    override suspend fun clearCache(): Boolean {
        // Web platform cache clearing would need different approach
        // For now, return true as cache clearing is not supported
        return true
    }

    override fun formatCacheSize(sizeInBytes: Long): String {
        return "Недоступно"
    }
}