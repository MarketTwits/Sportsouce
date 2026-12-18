package com.markettwits.core_ui.items.extensions

inline fun <R, T> Result<R>.flatMapCallback(transform: (R) -> Result<T>): Result<T> =
    fold(onSuccess = transform, onFailure = { Result.failure(it) })
