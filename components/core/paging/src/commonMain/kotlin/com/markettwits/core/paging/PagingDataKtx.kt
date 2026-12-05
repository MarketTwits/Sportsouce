package com.markettwits.core.paging

import app.cash.paging.LoadStateError
import app.cash.paging.LoadStateLoading
import app.cash.paging.LoadStateNotLoading
import app.cash.paging.compose.LazyPagingItems

inline fun <T : Any> LazyPagingItems<T>.isPagingDataFailed(throwable: (Throwable) -> Unit) {
    if (this.loadState.refresh is LoadStateError)
        throwable((this.loadState.refresh as LoadStateError).error)
}

inline fun <T : Any> LazyPagingItems<T>.isPagingDataLoadingFirstTime(block: () -> Unit) {
    if (this.loadState.refresh is LoadStateLoading && itemCount == 0) block()
}

inline fun <T : Any> LazyPagingItems<T>.isPagingDataLoaded(block: () -> Unit) {
    if (this.loadState.append is LoadStateNotLoading && this.itemCount >= 1) block()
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
        refresh is LoadStateError && (!hasItems || !keepLoadedItemsOnRefreshError) -> onException(refresh.error)
        hasItems -> onSuccess(refresh is LoadStateLoading)
        refresh is LoadStateLoading -> onLoading()
        refresh is LoadStateNotLoading -> onEmpty()
    }
}




