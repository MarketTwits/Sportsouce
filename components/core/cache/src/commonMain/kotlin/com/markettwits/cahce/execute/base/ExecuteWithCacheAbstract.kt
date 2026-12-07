package com.markettwits.cahce.execute.base

import com.markettwits.cahce.Cache
import com.markettwits.cahce.execute.forceRefresh
import com.markettwits.cahce.execute.loadThenRefresh

abstract class ExecuteWithCacheAbstract : ExecuteWithCache {
    protected suspend fun <T> executeWithCacheWithoutForced(
        cache: Cache<T>,
        launch: suspend () -> T,
        callback: suspend (T) -> Unit,
    ) = cache.loadThenRefresh(launch, emit = callback)

    protected suspend fun <T> executeWithCacheWithForced(
        cache: Cache<T>,
        launch: suspend () -> T,
        callback: suspend (T) -> Unit,
    ) = cache.forceRefresh(launch, emit = callback)
}
