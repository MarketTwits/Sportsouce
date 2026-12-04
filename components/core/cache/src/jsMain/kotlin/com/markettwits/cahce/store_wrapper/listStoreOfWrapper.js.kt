package com.markettwits.cahce.store_wrapper

import com.markettwits.buildkonfig.SportsauceRuntime
import io.github.xxfast.kstore.KStore
import io.github.xxfast.kstore.storage.storeOf
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

actual inline fun <reified T : @Serializable Any> listStoreOfWrapper(
    path: String,
    fileName: String,
    default: List<T>,
    enableCache: Boolean,
    json: Json
): KStore<List<T>> {
    return storeOf(sportsauceStorageKey(fileName), default)
}

actual inline fun <reified T : @Serializable Any> storeOfWrapper(
    path: String,
    fileName: String,
    default: T?,
    enableCache: Boolean,
    json: Json
): KStore<T> {
    return storeOf(sportsauceStorageKey(fileName), default)
}

@PublishedApi
internal fun sportsauceStorageKey(fileName: String): String =
    if (SportsauceRuntime.environment.isDev) "sportsauce.dev.$fileName" else fileName
