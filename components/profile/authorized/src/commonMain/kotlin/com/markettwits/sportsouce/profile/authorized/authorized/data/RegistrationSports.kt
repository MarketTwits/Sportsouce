package com.markettwits.sportsouce.profile.authorized.authorized.data

import com.markettwits.cahce.Cache
import com.markettwits.cahce.InStorageCacheDirectory
import com.markettwits.cahce.InStorageSingleCache
import com.markettwits.cahce.store_wrapper.storeOfWrapper
import com.markettwits.sportsouce.starts.common.domain.SportSauceStartsApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

@Serializable
internal data class SportIndex(val updated: Long, val names: Map<Int, String>)

internal class SportIndexCache : InStorageSingleCache<SportIndex>(
    storeOfWrapper(path = InStorageCacheDirectory.path, fileName = "profile.start.sports")
)

// Registration rows omit kindOfSports. Keep only the public id-to-sport index, never the posters or descriptions.
internal class RegistrationSports(
    private val starts: SportSauceStartsApi,
    private val cache: Cache<SportIndex>,
) {
    fun forStarts(ids: Set<Int>) = flow {
        if (ids.isEmpty()) return@flow
        val cached = try { cache.get() } catch (_: SerializationException) { null }
        if (cached != null) {
            emit(cached.names)
            val age = Clock.System.now().toEpochMilliseconds() - cached.updated
            if (age in 0 until 1.days.inWholeMilliseconds ||
                (age in 0 until 30.days.inWholeMilliseconds && ids.all(cached.names::containsKey))) return@flow
        }
        // The list endpoint ignores id filters. Fetch once in the background, never once per registration.
        val entries = starts.fetchStarts(limit = 1000)
        val names = entries.associate { start ->
            start.id to start.kindOfSports.map { it.name }.singleOrNull().orEmpty()
        }
        emit(names)
        cache.set(value = SportIndex(Clock.System.now().toEpochMilliseconds(), names))
    }.flowOn(Dispatchers.Default)
}
