package com.markettwits.cahce.execute.base

import com.markettwits.cahce.Cache
import com.markettwits.cahce.ObservableCache
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow

abstract class ExecuteWithObservableCacheAbstract : ExecuteWithCacheAbstract() {
    protected fun <T> executeObservableCacheWithoutForced(
        cache: ObservableCache<T>,
        launch: suspend () -> T,
    ): Flow<T> = flow {
        executeWithCacheWithoutForced(cache, launch) { emit(it) }
        // Cache updates, including our own writes, must not start another refresh.
        cache.observe().collect { cached ->
            if (cached != null) emit(cached)
        }
    }.distinctUntilChanged()

    protected fun <T> executeObservableCacheWithForced(
        cache: Cache<T>,
        launch: suspend () -> T,
    ): Flow<T> = flow {
        executeWithCacheWithForced(cache, launch) { emit(it) }
    }
}
