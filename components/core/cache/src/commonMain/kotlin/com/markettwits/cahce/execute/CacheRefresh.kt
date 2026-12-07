package com.markettwits.cahce.execute

import com.markettwits.cahce.Cache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.SerializationException

internal suspend fun <T> Cache<T>.loadThenRefresh(
    launch: suspend () -> T,
    isUsable: (T) -> Boolean = { true },
    emit: suspend (T) -> Unit,
) {
    val cached = readOrInvalidate()?.takeIf(isUsable)
    if (cached != null) emit(cached)

    val fresh = try {
        launch()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        currentCoroutineContext().ensureActive()
        if (error is SerializationException) clear()
        if (cached == null) throw error
        return
    }

    currentCoroutineContext().ensureActive()
    if (cached == null || fresh != cached) {
        set(value = fresh)
        emit(fresh)
    }
}

internal suspend fun <T> Cache<T>.forceRefresh(
    launch: suspend () -> T,
    isUsable: (T) -> Boolean = { true },
    useCachedValueBeforeInvalidation: Boolean = false,
    emit: suspend (T) -> Unit,
) {
    val fresh = try {
        launch()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        currentCoroutineContext().ensureActive()
        val fallback = if (error is SerializationException) {
            // List consumers can display the already readable snapshot for this request.
            val saved = try {
                if (useCachedValueBeforeInvalidation) get() else null
            } catch (_: SerializationException) {
                null
            }
            currentCoroutineContext().ensureActive()
            clear()
            saved
        } else {
            readOrInvalidate()
        }
        emit(fallback?.takeIf(isUsable) ?: throw error)
        return
    }

    currentCoroutineContext().ensureActive()
    if (fresh != readOrInvalidate()) set(value = fresh)
    emit(fresh)
}

private suspend fun <T> Cache<T>.readOrInvalidate(): T? = try {
    get()
} catch (_: SerializationException) {
    currentCoroutineContext().ensureActive()
    clear()
    null
}
