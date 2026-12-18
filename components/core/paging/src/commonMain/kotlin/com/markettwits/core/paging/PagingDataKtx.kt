package com.markettwits.core.paging

import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems

inline fun <T : Any> LazyPagingItems<T>.isPagingDataFailed(throwable: (Throwable) -> Unit) {
    if (this.loadState.refresh is LoadState.Error)
        throwable((this.loadState.refresh as LoadState.Error).error)
}

inline fun <T : Any> LazyPagingItems<T>.isPagingDataLoadingFirstTime(block: () -> Unit) {
    if (this.loadState.refresh is LoadState.Loading && itemCount == 0) block()
}

inline fun <T : Any> LazyPagingItems<T>.isPagingDataLoaded(block: () -> Unit) {
    if (this.loadState.append is LoadState.NotLoading && this.itemCount >= 1) block()
}

inline fun <T : Any> LazyPagingItems<T>.fold(
    onLoading: () -> Unit,
    onException: (Throwable) -> Unit,
    onSuccess: (isRefresh: Boolean) -> Unit,
    onEmpty: () -> Unit,
    keepLoadedItemsOnRefreshError: Boolean = false,
) {
    val refresh = loadState.refresh
    val hasItems = itemCount > 0
    when {
        refresh is LoadState.Error && (!hasItems || !keepLoadedItemsOnRefreshError) -> onException(refresh.error)
        hasItems -> onSuccess(refresh is LoadState.Loading)
        refresh is LoadState.Loading -> onLoading()
        refresh is LoadState.NotLoading -> onEmpty()
    }
}




