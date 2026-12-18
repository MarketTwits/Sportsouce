package com.markettwits.cahce.execute

import com.markettwits.cahce.ObservableCache
import com.markettwits.cahce.InStorageSingleCache
import com.markettwits.cahce.execute.base.ExecuteWithCacheBase
import com.markettwits.cahce.execute.list.ExecuteListWithCacheBase
import com.markettwits.cahce.store_wrapper.storeOfWrapper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

@OptIn(ExperimentalCoroutinesApi::class)
class CacheRefreshTest {
    private val cacheExecutor = ExecuteWithCacheBase()
    private val listExecutor = ExecuteListWithCacheBase()

    @Test
    fun membersWithEmptyCacheFetchAndEmitOnce() = runTest {
        val cache = TestCache(emptyList<String>())
        val values = mutableListOf<List<String>>()
        var requests = 0

        listExecutor.executeListWithCache(cache = cache, launch = {
            requests++
            listOf("member")
        }, callback = { values.add(it) })

        assertEquals(1, requests)
        assertEquals(listOf(listOf("member")), values)
        assertEquals(1, cache.writes)
    }

    @Test
    fun scheduleShowsCachedDataBeforeOneRefreshAndObservesLaterWrites() = runTest {
        val cache = TestCache(listOf("cached"))
        val values = mutableListOf<List<String>>()
        var requests = 0
        val collector = backgroundScope.launch {
            cacheExecutor.executeWithCache(cache = cache, launch = {
                assertEquals(listOf(listOf("cached")), values)
                requests++
                listOf("fresh")
            }).toList(values)
        }
        runCurrent()
        cache.set(value = listOf("external"))
        runCurrent()

        assertEquals(1, requests)
        assertEquals(listOf(listOf("cached"), listOf("fresh"), listOf("external")), values)
        collector.cancel()
    }

    @Test
    fun scheduleWithColdCacheDoesNotRefreshInResponseToItsOwnWrite() = runTest {
        val cache = TestCache<List<String>>(null)
        val values = mutableListOf<List<String>>()
        var requests = 0
        val collector = backgroundScope.launch {
            cacheExecutor.executeWithCache(cache = cache, launch = {
                requests++
                listOf("fresh")
            }).toList(values)
        }
        runCurrent()

        assertEquals(1, requests)
        assertEquals(listOf(listOf("fresh")), values)
        collector.cancel()
    }

    @Test
    fun forcedRefreshEmitsExactlyOnceForEachApi() = runTest {
        val cache = TestCache(listOf("cached"))
        val listValues = mutableListOf<List<String>>()
        listExecutor.executeListWithCache(true, cache, { listOf("members") }) { listValues.add(it) }

        val flowValues = cacheExecutor.executeWithCache(true, cache) { listOf("schedule") }.toList()

        val singleValues = mutableListOf<List<String>>()
        cacheExecutor.executeWithCache(true, cache, { listOf("new") }) { singleValues.add(it) }

        assertEquals(listOf(listOf("members")), listValues)
        assertEquals(listOf(listOf("schedule")), flowValues)
        assertEquals(listOf(listOf("new")), singleValues)
        assertEquals(3, cache.writes)
    }

    @Test
    fun outdatedSchemaIsClearedAndFetchedImmediately() = runTest {
        val cache = TestCache(listOf("outdated"))
        cache.unreadable = true
        var requests = 0

        val values = cacheExecutor.executeWithCache(true, cache) {
            requests++
            listOf("replacement")
        }.toList()

        assertEquals(1, requests)
        assertEquals(1, cache.clears)
        assertEquals(listOf(listOf("replacement")), values)
        assertEquals(listOf("replacement"), cache.get())
    }

    @Test
    fun membersRecoverFromOutdatedSchemaOnTheNonForcedPath() = runTest {
        val cache = TestCache(listOf("outdated"))
        cache.unreadable = true
        val values = mutableListOf<List<String>>()

        listExecutor.executeListWithCache(cache = cache, launch = {
            assertEquals(1, cache.clears)
            listOf("replacement")
        }, callback = { values.add(it) })

        assertEquals(listOf(listOf("replacement")), values)
        assertEquals(listOf("replacement"), cache.get())
    }

    @Test
    fun scheduleReplacesAnIncompatibleStoredFile() = runTest {
        val directory = createTempDirectory().toFile()
        try {
            val filename = "schedule.json"
            val file = directory.resolve(filename)
            file.writeText("""{"oldSchema":[] }""")
            val store = storeOfWrapper<List<String>>(
                path = directory.absolutePath,
                fileName = filename,
                enableCache = false,
            )
            val cache = object : InStorageSingleCache<List<String>>(store) {}

            val result = cacheExecutor.executeWithCache(cache = cache) { listOf("replacement") }.first()

            assertEquals(listOf("replacement"), result)
            assertEquals(listOf("replacement"), cache.get())
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun schemaFailureClearsCacheAndPreservesTheListFallback() = runTest {
        val saved = listOf("readable")
        val cache = TestCache(saved)
        val failure = SerializationException("Unsupported response schema")
        val values = mutableListOf<List<String>>()

        listExecutor.executeListWithCache(true, cache, { throw failure }) { values.add(it) }

        assertEquals(listOf(saved), values)
        assertEquals(1, cache.clears)
        assertEquals(null, cache.get())
    }

    @Test
    fun forcedCancellationDoesNotFallBackToCache() = runTest {
        val cache = TestCache(listOf("cached"))
        val cancellation = CancellationException("Stopped")
        val values = mutableListOf<List<String>>()

        assertSame(cancellation, assertFailsWith<CancellationException> {
            listExecutor.executeListWithCache(true, cache, { throw cancellation }) { values.add(it) }
        })
        assertEquals(emptyList(), values)
        assertEquals(0, cache.writes + cache.clears)
    }

    @Test
    fun cancellationStopsAnInFlightObservableRefresh() = runTest {
        val cache = TestCache("cached")
        val values = mutableListOf<String>()
        var refreshStopped = false
        val collector = backgroundScope.launch {
            cacheExecutor.executeWithCache(cache = cache, launch = {
                try {
                    awaitCancellation()
                } finally {
                    refreshStopped = true
                }
            }).toList(values)
        }
        runCurrent()
        collector.cancel()
        collector.join()

        assertEquals(listOf("cached"), values)
        assertEquals(true, refreshStopped)
        assertEquals(0, cache.writes + cache.clears)
    }

    private class TestCache<T>(initial: T?) : ObservableCache<T> {
        private val data = MutableStateFlow(initial)
        var unreadable = false
        var writes = 0
            private set
        var clears = 0
            private set

        override suspend fun get(key: Any): T? {
            if (unreadable) throw SerializationException("Outdated stored schema")
            return data.value
        }

        override suspend fun getList(key: Any): List<T> = get(key)?.let { listOf(it) }.orEmpty()

        override suspend fun set(key: Any, value: T) {
            writes++
            data.value = value
        }

        override suspend fun clear() {
            clears++
            unreadable = false
            data.value = null
        }

        override fun observe() = data
    }
}
