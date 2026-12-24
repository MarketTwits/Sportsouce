package com.markettwits.sportsouce.review

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.*
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.IntentAction
import com.markettwits.sportsouce.review.review.domain.*
import com.markettwits.sportsouce.review.review.presentation.component.ReviewComponentBase
import com.markettwits.sportsouce.review.review.presentation.store.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import java.lang.reflect.Proxy
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ReviewRefreshTest {
    @Test fun lifecycleRefreshesOnReturnAndKeepsCachedContentWithoutPullIndicator() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val lifecycle = LifecycleRegistry()
        try {
            val loads = mutableListOf<Boolean>()
            var gate = CompletableDeferred<Unit>()
            val cached = Review(actualStarts = listOf(item(1)))
            val repo = object : ReviewRepository {
                override suspend fun review(forced: Boolean) = flow {
                    loads += forced
                    if (!forced) emit(cached)
                    gate.await()
                    emit(Review(actualStarts = listOf(item(2))))
                }
            }
            var albumsLoads = 0
            val albums = object : ReviewPhotoAlbumsRepository {
                override fun albums() = flow { albumsLoads++; emit(emptyList<ReviewPhotoAlbum>()) }
            }
            val component = ReviewComponentBase(DefaultComponentContext(lifecycle), factory(repo, albums), {}, {}, {}, {}, {}, {}, {})
            lifecycle.resume(); runCurrent()
            assertEquals(listOf(false), loads)
            assertFalse(component.value.value.isLoading)
            assertFalse(component.value.value.isRefreshing)
            assertTrue(component.value.value.hasLoaded, "Cached data must not be replaced by a loading screen")
            // A second open signal during the same network refresh must be coalesced.
            component.obtainEvent(ReviewStore.Intent.Launch()); runCurrent()
            assertEquals(1, loads.size)
            assertEquals(1, component.value.value.review.actualStarts.single().id)
            gate.complete(Unit); runCurrent()
            assertEquals(2, component.value.value.review.actualStarts.single().id)
            gate = CompletableDeferred()
            lifecycle.pause(); lifecycle.resume(); runCurrent()
            assertEquals(listOf(false, false), loads)
            assertFalse(component.value.value.isRefreshing)
            assertFalse(component.value.value.isLoading)
            assertTrue(albumsLoads >= 2, "Optional albums must refresh on return too")
            component.obtainEvent(ReviewStore.Intent.Launch(true)); runCurrent()
            assertTrue(component.value.value.isRefreshing)
            assertFalse(component.value.value.isLoading)
            gate.complete(Unit); runCurrent()
            assertFalse(component.value.value.isRefreshing)
            assertEquals(listOf(false, false, true), loads)
        } finally { lifecycle.destroy(); Dispatchers.resetMain() }
    }

    @Test fun firstLoadShowsLoadingAndFailedBackgroundRefreshPreservesContent() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val gate = CompletableDeferred<Unit>()
        var fail = false
        val repo = object : ReviewRepository {
            override suspend fun review(forced: Boolean) = flow {
                gate.await()
                if (fail) error("offline")
                emit(Review())
            }
        }
        val store = factory(repo).create()
        try {
            store.accept(ReviewStore.Intent.Launch()); runCurrent()
            assertTrue(store.state.isLoading)
            assertFalse(store.state.isRefreshing)
            gate.complete(Unit); runCurrent()
            fail = true
            store.accept(ReviewStore.Intent.Launch()); runCurrent()
            assertFalse(store.state.isLoading)
            assertFalse(store.state.isRefreshing)
            assertNull(store.state.error)
            assertTrue(store.state.hasLoaded)
            store.accept(ReviewStore.Intent.Launch(true)); runCurrent()
            assertFalse(store.state.isRefreshing, "Failure must release the manual refresh indicator")
        } finally { store.dispose(); Dispatchers.resetMain() }
    }

    @Test fun retryKeepsTheInitialErrorUntilTheFeedActuallyArrives() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var gate = CompletableDeferred<Unit>()
        var attempts = 0
        val repo = object : ReviewRepository {
            override suspend fun review(forced: Boolean) = flow {
                attempts++
                if (attempts > 1) gate.await()
                if (attempts < 3) error("offline")
                emit(Review(actualStarts = listOf(item(42))))
            }
        }
        val album = ReviewPhotoAlbum(27, "Трейл", "Фото", "17 октября", 10, "")
        var albumLoads = 0
        val photos = object : ReviewPhotoAlbumsRepository {
            override fun albums() = flow {
                albumLoads++
                if (albumLoads == 1) error("offline")
                emit(listOf(album))
            }
        }
        val store = factory(repo, photos).create()
        try {
            store.accept(ReviewStore.Intent.Launch())
            runCurrent()
            for (forced in listOf(true, false)) {
                val error = assertNotNull(store.state.error)
                val beforeRetry = store.state.visibleAlbums
                assertFalse(store.state.isLoading)
                assertFalse(store.state.isRefreshing)
                store.accept(ReviewStore.Intent.Launch(forced))
                runCurrent()
                assertSame(error, store.state.error)
                assertTrue(store.state.isLoading)
                assertEquals(forced, store.state.isRefreshing)
                assertEquals(listOf(album), store.state.photoAlbums)
                // First retry starts empty. Next retry already has an album, so keep it visible.
                assertEquals(beforeRetry, store.state.visibleAlbums)
                store.accept(ReviewStore.Intent.Launch(true))
                runCurrent()
                assertSame(error, store.state.error)
                gate.complete(Unit)
                runCurrent()
                assertEquals(listOf(album), store.state.visibleAlbums)
                gate = CompletableDeferred()
            }
            assertEquals(3, attempts)
            assertEquals(3, albumLoads)
            assertNull(store.state.error)
            assertFalse(store.state.isLoading)
            assertFalse(store.state.isRefreshing)
            assertEquals(42, store.state.review.actualStarts.single().id)
        } finally { store.dispose(); Dispatchers.resetMain() }
    }

    @Test fun demandPagingCoalescesRequestsAndKeepsPagesAcrossLateUpdates() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val first = CompletableDeferred<Unit>()
        val late = CompletableDeferred<Unit>()
        val requests = mutableListOf<Int>()
        val repository = object : PagedReviewRepository {
            override suspend fun review(forced: Boolean) = flow {
                emit(Review(actualStarts = listOf(item(1))))
                late.await()
                emit(Review(actualStarts = listOf(item(2))))
            }

            override suspend fun loadArchive(offset: Int): List<StartsListItem> {
                requests += offset
                first.await()
                if (requests.size == 2) error("offline")
                return if (offset == 0) List(20) { item(it) } else listOf(item(19), item(20))
            }
        }
        val store = factory(repository).create()
        try {
            store.accept(ReviewStore.Intent.Launch())
            runCurrent()
            assertTrue(requests.isEmpty())
            fun page(offset: Int) {
                store.accept(ReviewStore.Intent.OnLoadArchive(offset))
                runCurrent()
            }
            page(0)
            page(0)
            first.complete(Unit)
            runCurrent()
            assertEquals(20, store.state.archiveOffset)
            page(0)
            page(20)
            assertTrue(store.state.archiveFailed)
            assertEquals(20, store.state.review.archiveStarts.size)
            page(20)
            assertFalse(store.state.archiveFailed)
            assertNull(store.state.archiveOffset)
            late.complete(Unit)
            runCurrent()
            page(20)
            assertEquals(listOf(0, 20, 20), requests)
            assertEquals(2, store.state.review.actualStarts.single().id)
            assertEquals((0..20).toList(), store.state.review.archiveStarts.map { it.id })
        } finally {
            store.dispose()
            Dispatchers.resetMain()
        }
    }

    private fun item(id: Int) = StartsListItem(id, "Старт $id", "", "", StartsListItem.StatusCode(1, ""), "", "", "", false, "", views = 0)
    private fun factory(repo: ReviewRepository, albums: ReviewPhotoAlbumsRepository = object : ReviewPhotoAlbumsRepository {
        override fun albums() = flowOf(emptyList<ReviewPhotoAlbum>())
    }): ReviewStoreFactory {
        val action = Proxy.newProxyInstance(IntentAction::class.java.classLoader, arrayOf(IntentAction::class.java)) { _, method, _ ->
            error("Unexpected ${method.name}")
        } as IntentAction
        return ReviewStoreFactory(DefaultStoreFactory(), repo, action, albums)
    }
}
