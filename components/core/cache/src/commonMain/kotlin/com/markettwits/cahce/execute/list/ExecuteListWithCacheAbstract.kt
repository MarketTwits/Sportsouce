package com.markettwits.cahce.execute.list

import com.markettwits.cahce.Cache
import com.markettwits.cahce.execute.forceRefresh
import com.markettwits.cahce.execute.loadThenRefresh

abstract class ExecuteListWithCacheAbstract : ExecuteListWithCache {
    protected suspend fun <T> executeListWithCacheWithForced(
        cache: Cache<List<T>>,
        launch: suspend () -> List<T>,
        callback: suspend (List<T>) -> Unit,
    ) = cache.forceRefresh(
        launch,
        isUsable = List<T>::isNotEmpty,
        useCachedValueBeforeInvalidation = true,
        emit = callback,
    )

    protected suspend fun <T> executeListWithCacheWithoutForced(
        cache: Cache<List<T>>,
        launch: suspend () -> List<T>,
        callback: suspend (List<T>) -> Unit,
    ) = cache.loadThenRefresh(launch, isUsable = List<T>::isNotEmpty, emit = callback)
}
