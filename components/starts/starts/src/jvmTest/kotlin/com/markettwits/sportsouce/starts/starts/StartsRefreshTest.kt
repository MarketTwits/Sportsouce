package com.markettwits.sportsouce.starts.starts

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.*
import com.markettwits.cahce.Cache
import com.markettwits.crashlitics.api.tracker.ExceptionTracker
import com.markettwits.sportsouce.start.search.filter.presentation.component.StartFilterUi
import com.markettwits.sportsouce.starts.common.domain.*
import com.markettwits.sportsouce.starts.starts.data.*
import com.markettwits.sportsouce.starts.starts.domain.StartsRepository
import com.markettwits.sportsouce.starts.starts.presentation.component.*
import java.lang.reflect.Proxy
import kotlin.coroutines.intrinsics.startCoroutineUninterceptedOrReturn
import kotlin.test.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class StartsRefreshTest {
    @Test fun cachedTabRefreshesOnEveryVisitWithoutPullIndicatorAndManualRefreshStillShowsIt() = runTest {
        val cache = MemoryCache(StartsTabsCacheModel(actual = listOf(item(1))))
        var gate = CompletableDeferred<Unit>()
        var calls = 0
        val repository = repository(cache) { _, offset ->
            assertEquals(0, offset)
            calls++
            gate.await()
            listOf(item(calls + 1))
        }
        val first = launch { repository.starts(false, 1) }
        runCurrent()
        assertEquals(listOf(1), repository.state().tabs[1].items.map { it.id })
        assertFalse(repository.state().isRefreshing)
        // Repeated signals while the same request is pending must not duplicate it.
        repository.starts(false, 1)
        assertEquals(1, calls)
        repository.starts(true, 1)
        assertTrue(repository.state().isRefreshing, "A manual pull can join an in-flight background refresh")
        assertEquals(1, calls)
        gate.complete(Unit); first.join()
        assertFalse(repository.state().isRefreshing)
        assertEquals(listOf(2), repository.state().tabs[1].items.map { it.id })
        gate = CompletableDeferred()
        val second = launch { repository.starts(false, 1) }; runCurrent()
        assertEquals(2, calls, "Initialized tabs must revalidate")
        assertEquals(listOf(2), repository.state().tabs[1].items.map { it.id })
        assertFalse(repository.state().isRefreshing)
        gate.complete(Unit); second.join()
        gate = CompletableDeferred()
        val manual = launch { repository.starts(true, 1) }; runCurrent()
        assertTrue(repository.state().isRefreshing)
        gate.complete(Unit); manual.join()
        assertFalse(repository.state().isRefreshing)
        assertEquals(listOf(4), cache.value!!.actual.map { it.id })
    }

    @Test fun parallelTabsMergeIntoLatestStateAndCacheWithoutLosingPagination() = runTest {
        val cache = MemoryCache(StartsTabsCacheModel(actual = (1..20).map(::item), past = listOf(item(50))))
        val actualGate = CompletableDeferred<Unit>()
        val pastGate = CompletableDeferred<Unit>()
        val repository = repository(cache) { statuses, offset ->
            if (StartStatus.ENDED in statuses) {
                pastGate.await(); listOf(item(51))
            } else {
                actualGate.await()
                if (offset == 0) (1..20).map(::item) else listOf(item(21))
            }
        }
        val actual = launch { repository.starts(true, 1) }
        val past = launch { repository.starts(false, 2) }; runCurrent()
        pastGate.complete(Unit); past.join()
        assertTrue(repository.state().tabs[1].isLoading)
        assertTrue(repository.state().isRefreshing, "Another tab finishing must not hide manual refresh")
        actualGate.complete(Unit); actual.join()
        repository.loadNext(1)
        assertEquals((1..21).toList(), repository.state().tabs[1].items.map { it.id })
        assertEquals(listOf(51), repository.state().tabs[2].items.map { it.id })
        assertEquals(repository.state().tabs[1].items, cache.value!!.actual)
        assertEquals(repository.state().tabs[2].items, cache.value!!.past)
        assertFalse(repository.state().tabs[1].isAppending)
    }

    @Test fun offlineRefreshAndCancellationKeepCachedCardsAndAllowRetry() = runTest {
        val cache = MemoryCache(StartsTabsCacheModel(actual = listOf(item(1))))
        var fail = true
        val gate = CompletableDeferred<Unit>()
        val repository = repository(cache) { _, _ ->
            if (fail) error("offline")
            gate.await(); listOf(item(2))
        }
        repository.starts(false, 1)
        assertEquals(listOf(1), repository.state().tabs[1].items.map { it.id })
        assertNull(repository.state().tabs[1].error)
        fail = false
        val cancelled = launch { repository.starts(true, 1) }; runCurrent()
        cancelled.cancelAndJoin()
        assertFalse(repository.state().isRefreshing)
        assertFalse(repository.state().tabs[1].isLoading)
        gate.complete(Unit)
        repository.starts(false, 1)
        assertEquals(listOf(2), repository.state().tabs[1].items.map { it.id })
    }

    @Test fun refreshingAScrolledTabRevalidatesItsLoadedWindowWithoutDroppingPages() = runTest {
        val cache = MemoryCache(StartsTabsCacheModel(actual = (1..40).map(::item)))
        val limits = mutableListOf<Int>()
        val repository = repository(cache, limits) { _, offset ->
            assertEquals(0, offset)
            (1..40).map { item(it).copy(name = "Обновлённый старт $it") }
        }
        repository.starts(false, 1)
        assertEquals(listOf(40), limits)
        assertEquals(40, repository.state().tabs[1].items.size)
        assertTrue(repository.state().tabs[1].items.all { it.name.startsWith("Обновлённый") })
    }

    @Test fun oneTabFailingMustNotDiscardAnotherTabsSuccessfulResponse() = runTest {
        val cache = MemoryCache(null)
        val actualGate = CompletableDeferred<Unit>()
        val repository = repository(cache) { statuses, _ ->
            if (StartStatus.ENDED in statuses) error("offline")
            actualGate.await(); listOf(item(1))
        }
        val actual = launch { repository.starts(false, 1) }; runCurrent()
        repository.starts(false, 2)
        actualGate.complete(Unit); actual.join()
        assertEquals(listOf(1), repository.state().tabs[1].items.map { it.id })
        assertFalse(repository.state().tabs[1].isLoading)
    }

    @Test fun returningToScreenRefreshesSelectedTabAndDestroyUnsubscribes() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val requests = mutableListOf<Pair<Boolean, Int>>()
            val source = object : com.markettwits.sportsouce.starts.starts.domain.StartsRepository {
                override val starts = com.arkivanov.decompose.value.MutableValue<StartsUiState>(StartsUiState.Loading)
                override suspend fun applyPersonalFilter(filter: StartFilterUi) = Unit
                override suspend fun starts(forced: Boolean, page: Int) { requests += forced to page }
            }
            val lifecycle = LifecycleRegistry()
            val component = StartsScreenComponent(DefaultComponentContext(lifecycle), source, {}, {}, {})
            lifecycle.resume(); runCurrent()
            component.onPageSelected(1); runCurrent()
            assertEquals(listOf(false to 1), requests)
            component.onPageSelected(2); runCurrent()
            lifecycle.pause(); lifecycle.resume(); runCurrent()
            assertEquals(listOf(false to 1, false to 2, false to 2), requests)
            lifecycle.destroy()
            source.starts.value = StartsUiState.Success()
            assertEquals(StartsUiState.Loading, component.starts.value, "Destroyed keeper must release repository subscription")
        } finally { Dispatchers.resetMain() }
    }

    private fun personal(city: String) = StartFilterUi(
        listOf(StartFilterUi.FilterGroupItemUi(
            label = "Место проведения", type = StartFilterUi.FilterStartType.DropDown,
            selected = listOf(city), list = listOf("Омск", "Томск"), key = StartFilterUi.Key.City,
        )),
    )

    @Test fun personalTabPersistsOnlyChoicesAndPaginatesIndependently() = runTest {
        val page = StartsRepository.PERSONAL_PAGE
        val cache = MemoryCache(StartsTabsCacheModel(actual = listOf(item(45))))
        val preferences = MemorySettings()
        val queries = mutableListOf<Map<String, String>>()
        val repository = repository(cache, preferences = preferences, queries = queries) { _, offset ->
            if (offset == 0) (1..20).map(::item) else listOf(item(20), item(21))
        }
        repository.starts(false, page)
        repository.loadNext(page)
        assertTrue(queries.isEmpty())
        assertTrue(repository.state().tabs[page].isInitialized)
        repository.applyPersonalFilter(personal("Томск"))
        repository.loadNext(page)
        assertEquals(2, queries.size)
        assertTrue(queries.all { it["city"] == "Томск" && it["group"] == "false" && "maxResultCount" !in it })
        assertEquals((1..21).toList(), repository.state().tabs[page].items.map { it.id })
        assertTrue(preferences.value!!.items.single().list.isEmpty())
        assertEquals(listOf(45), cache.value!!.actual.map { it.id })
        val offline = repository(cache, preferences = preferences) { _, _ -> error("offline") }
        offline.starts(false, page)
        assertEquals(21, offline.state().tabs[page].items.size)
        offline.applyPersonalFilter(personal("Омск"))
        assertTrue(offline.state().tabs[page].items.isEmpty())
        assertNotNull(offline.state().tabs[page].error)
        assertEquals("Омск", preferences.value!!.items.single().selected.single())
        cache.clear()
        val restored = repository(cache, preferences = preferences, queries = queries) { _, _ -> emptyList() }
        restored.starts(false, page)
        assertEquals("Омск", queries.last()["city"])
        assertNotNull(restored.state().tabs[page].personalFilter)
        restored.applyPersonalFilter(personal("Омск").cleared())
        assertNull(preferences.value)
        assertNull(cache.value!!.personalFilter)
        assertNull(restored.state().tabs[page].personalFilter)
        assertEquals(3, queries.size)
    }

    @Test fun retryKeepsTheErrorUntilTheSameRequestFinishes() = runTest {
        val gate = CompletableDeferred<Unit>()
        var fail = true
        val repository = repository(MemoryCache(null)) { _, _ ->
            if (fail) error("offline")
            gate.await()
            listOf(item(1))
        }
        repository.starts(false, 3)
        val error = assertNotNull(repository.state().tabs[3].error)
        assertNull(repository.state().tabs[1].error)
        fail = false
        val retry = launch { repository.starts(true, 3) }
        runCurrent()
        assertTrue(repository.state().tabs[3].isLoading)
        assertSame(error, repository.state().tabs[3].error)
        gate.complete(Unit)
        retry.join()
        assertNull(repository.state().tabs[3].error)
        assertEquals(listOf(1), repository.state().tabs[3].items.map { it.id })
    }

    @Test fun retryingAppendUsesTheSameOffsetAndKeepsTheActiveFilter() = runTest {
        val page = StartsRepository.PERSONAL_PAGE
        val filter = personal("Томск")
        val offsets = mutableListOf<Int>()
        val gate = CompletableDeferred<Unit>()
        val repository = repository(MemoryCache(null)) { _, offset ->
            offsets += offset
            when {
                offset == 0 -> (1..20).map(::item)
                offsets.size == 2 -> error("offline")
                else -> { gate.await(); listOf(item(21)) }
            }
        }
        repository.applyPersonalFilter(filter)
        repository.loadNext(page)
        val error = assertNotNull(repository.state().tabs[page].appendError)
        val retry = launch { repository.loadNext(page) }
        runCurrent()
        assertSame(error, repository.state().tabs[page].appendError)
        gate.complete(Unit)
        retry.join()
        val tab = repository.state().tabs[page]
        assertEquals(listOf(0, 20, 20), offsets)
        assertEquals(filter.selections(), tab.personalFilter)
        assertNull(tab.appendError)
        assertEquals((1..21).toList(), tab.items.map { it.id })
    }

    @Test fun failedAppendKeepsTheFilterAndCardsUntilManualRetry() = runTest {
        val page = StartsRepository.PERSONAL_PAGE
        val filter = personal("Томск")
        val cache = MemoryCache(null)
        val repository = repository(cache) { _, offset ->
            if (offset > 0) error("offline")
            (1..20).map(::item)
        }
        repository.applyPersonalFilter(filter)
        repository.loadNext(page)
        val failed = repository.state().tabs[page]
        assertNotNull(failed.appendError)
        assertNull(failed.error)
        assertEquals(filter.selections(), failed.personalFilter)
        assertEquals(20, failed.items.size)
        assertFalse(failed.isAppending)
        repository.starts(true, page)
        assertNull(repository.state().tabs[page].error)
        assertNull(repository.state().tabs[page].appendError)
        assertEquals(failed.items, repository.state().tabs[page].items)
    }

    @Test fun applyingANewFilterDuringRefreshReplacesThePreviousWindow() = runTest {
        val preferences = MemorySettings().apply { value = personal("Томск").selections() }
        val cache = MemoryCache(null)
        val queries = mutableListOf<Map<String, String>>()
        val gate = CompletableDeferred<Unit>()
        val repository = repository(cache, preferences = preferences, queries = queries) { _, _ ->
            if (queries.last()["city"] == "Томск") { gate.await(); listOf(item(1)) } else listOf(item(2))
        }
        val refresh = launch { repository.starts(true, StartsRepository.PERSONAL_PAGE) }
        runCurrent()
        val apply = launch { repository.applyPersonalFilter(personal("Омск")) }
        runCurrent()
        gate.complete(Unit)
        joinAll(refresh, apply)
        assertEquals(listOf("Томск", "Омск"), queries.map { it["city"] })
        assertEquals(listOf(2), cache.value!!.personal.map { it.id })
        assertFalse(repository.state().isRefreshing)
    }

    private fun StartsRepositoryBase.state() = starts.value as StartsUiState.Success
    private fun repository(
        cache: MemoryCache,
        limits: MutableList<Int> = mutableListOf(),
        preferences: Cache<StartFilterUi> = MemorySettings(),
        queries: MutableList<Map<String, String>> = mutableListOf(),
        load: suspend (List<StartStatus>, Int) -> List<StartsListItem>,
    ): StartsRepositoryBase {
        val api = Proxy.newProxyInstance(SportSauceStartsApi::class.java.classLoader, arrayOf(SportSauceStartsApi::class.java)) { _, method, args ->
            assertEquals("fetchStarts", method.name)
            limits += args[0] as Int
            @Suppress("UNCHECKED_CAST")
            queries += args[6] as Map<String, String>
            @Suppress("UNCHECKED_CAST")
            val continuation = args.last() as kotlin.coroutines.Continuation<List<StartsListItem>>
            @Suppress("UNCHECKED_CAST")
            val block: suspend () -> List<StartsListItem> = { load(args[5] as List<StartStatus>, args[1] as Int) }
            block.startCoroutineUninterceptedOrReturn(continuation)
        } as SportSauceStartsApi
        val tracker = Proxy.newProxyInstance(ExceptionTracker::class.java.classLoader, arrayOf(ExceptionTracker::class.java)) { _, _, _ -> null } as ExceptionTracker
        return StartsRepositoryBase(api, cache, tracker, preferences)
    }
    private class MemorySettings : Cache<StartFilterUi> {
        var value: StartFilterUi? = null
        override suspend fun get(key: Any) = value
        override suspend fun set(key: Any, value: StartFilterUi) { this.value = value }
        override suspend fun clear() { value = null }
        override suspend fun getList(key: Any) = emptyList<StartFilterUi>()
    }

    private class MemoryCache(var value: StartsTabsCacheModel?) : Cache<StartsTabsCacheModel> {
        override suspend fun get(key: Any) = value
        override suspend fun set(key: Any, value: StartsTabsCacheModel) { yield(); this.value = value }
        override suspend fun clear() { value = null }
        override suspend fun getList(key: Any) = emptyList<StartsTabsCacheModel>()
    }
    private fun item(id: Int) = StartsListItem(id, "Старт $id", "", "", StartsListItem.StatusCode(1, ""), "", "", "", false, "", views = 0)
}
