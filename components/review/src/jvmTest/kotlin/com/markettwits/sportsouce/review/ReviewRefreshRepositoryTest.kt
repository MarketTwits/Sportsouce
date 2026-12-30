package com.markettwits.sportsouce.review

import com.markettwits.cahce.Cache
import com.markettwits.sportsouce.review.review.data.ReviewImageWarmup
import com.markettwits.sportsouce.news.common.NewsRepository
import com.markettwits.sportsouce.review.review.data.ReviewRepositoryBase
import com.markettwits.sportsouce.review.review.data.WebReviewRepository
import com.markettwits.sportsouce.review.review.domain.ReviewRepository
import com.markettwits.sportsouce.news.common.model.NewsItem
import com.markettwits.sportsouce.shop.domain.model.ShopItem
import com.markettwits.sportsouce.review.review.domain.Review
import com.markettwits.sportsouce.shop.catalog.domain.ShopCatalogRepository
import com.markettwits.sportsouce.starts.common.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import java.lang.reflect.Proxy
import kotlinx.serialization.SerializationException
import kotlin.coroutines.Continuation
import kotlin.coroutines.intrinsics.startCoroutineUninterceptedOrReturn
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ReviewRefreshRepositoryTest {
    @Test fun aTruncatedFeedIsReplacedByTheFirstSuccessfulRefresh() = runTest {
        val cache = MemoryCache(null, corrupt = true)
        var offline = true
        val repo = repository(cache) {
            if (offline) error("offline")
            listOf(item(42))
        }
        assertFailsWith<IllegalStateException> { repo.review().toList() }
        offline = false
        val fresh = repo.review(true).single()
        assertEquals(42, fresh.actualStarts.single().id)
        assertEquals(fresh, cache.get())
        offline = true
        assertEquals(listOf(fresh), repo.review().toList())
    }

    @Test fun coldFeedStartsPreviewsBeforeTheOtherApiAndSkipsWarmRefresh() = runTest {
        val news = CompletableDeferred<Unit>()
        val trace = mutableListOf<String>()
        val warmup = object : ReviewImageWarmup {
            override fun connect() { trace += "connect" }
            override fun preview(source: String) { trace += source }
        }
        val repo = repository(MemoryCache(null), images = warmup, newsItems = {
            news.await()
            listOf(NewsItem(1, "", "", "", "cover", "", emptyList()))
        }) { (1..5).map { item(it).copy(image = "poster-$it") } }
        val cold = async { repo.review().toList() }
        runCurrent()
        assertEquals(listOf("connect", "poster-1", "poster-2"), trace)
        news.complete(Unit)
        cold.await()
        assertEquals("cover", trace.last())
        repo.review().toList()
        repo.review(true).toList()
        assertEquals(4, trace.size)
    }

    @Test fun emitsDiskCacheImmediatelyThenFreshDataOnEveryCollection() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val cached = Review(actualStarts = listOf(item(1)))
            val cache = MemoryCache(cached)
            var gate = CompletableDeferred<Unit>()
            var requests = 0
            val repo = repository(cache) { gate.await(); requests++; listOf(item(requests + 1)) }
            val values = mutableListOf<Review>()
            val first = launch { repo.review().toList(values) }; runCurrent()
            assertEquals(listOf(cached), values)
            gate.complete(Unit); first.join()
            assertEquals(listOf(1, 2), values.map { it.actualStarts.single().id })
            assertEquals(values.last(), cache.value)
            gate = CompletableDeferred()
            val next = mutableListOf<Review>()
            val second = launch { repo.review().toList(next) }; runCurrent()
            assertEquals(listOf(2), next.map { it.actualStarts.single().id })
            gate.complete(Unit); second.join()
            assertEquals(listOf(2, 3), next.map { it.actualStarts.single().id })
        } finally { Dispatchers.resetMain() }
    }

    @Test fun offlineUsesCacheButSuccessfulEmptyResultClearsObsoleteCards() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val cached = Review(actualStarts = listOf(item(1)))
            val cache = MemoryCache(cached)
            var fail = true
            val repo = repository(cache) { if (fail) error("offline"); emptyList() }
            assertEquals(listOf(cached), repo.review().toList())
            assertEquals(listOf(cached), repo.review(true).toList())
            fail = false
            assertEquals(listOf(cached, Review()), repo.review().toList())
            assertEquals(Review(), cache.value)
            fail = true
            assertEquals(listOf(Review()), repo.review().toList(), "An empty cache is valid data")
            cache.clear()
            assertFailsWith<IllegalStateException> { repo.review().toList() }
        } finally { Dispatchers.resetMain() }
    }

    @Test fun nativeArchiveIsLoadedOnDemandAndSurvivesConcurrentFeedRefresh() = runTest {
        val cache = MemoryCache(Review(archiveStarts = listOf(item(99))))
        val gate = CompletableDeferred<Unit>()
        var pages = 0
        val repo = repository(cache, archive = { List(20) { item(it + pages * 20) }.also { pages++ } }) {
            gate.await()
            listOf(item(42))
        } as ReviewRepositoryBase
        val results = mutableListOf<Review>()
        val job = launch { repo.review().toList(results) }
        runCurrent()
        assertEquals(0, pages)
        assertEquals(99, results.single().archiveStarts.single().id)
        val viewed = repo.loadArchive(0) + repo.loadArchive(20)
        gate.complete(Unit)
        job.join()
        assertEquals(viewed, results.last().archiveStarts)
        assertEquals(42, results.last().actualStarts.single().id)
        assertEquals(results.last(), cache.value)
        repo.review().toList()
        assertEquals(2, pages, "Resuming must not download the entire archive")
    }

    @Test fun androidColdFeedShowsCoversWhileShopLoadsAndOnlyCachesTheCompleteResult() = runTest {
        val cache = MemoryCache(null)
        val news = NewsItem(7, "Новости", "", "", "cover.jpg", "", emptyList())
        val sale = ShopItem("id", "code", 1, ShopItem.Price("100", null, null),
            ShopItem.Visual(emptyList(), "", "Товар"), emptyList())
        val shop = CompletableDeferred<Unit>()
        val primary = Review(news = listOf(news), actualStarts = listOf(item(1)))
        val repo = repository(cache, showFeedBeforeShop = true, newsItems = { primary.news },
            saleItems = { shop.await(); listOf(sale) }) { primary.actualStarts }
        val values = mutableListOf<Review>()
        val job = launch { repo.review().toList(values) }
        runCurrent()
        assertEquals(listOf(primary), values)
        assertNull(cache.value)
        shop.complete(Unit)
        job.join()
        assertEquals(listOf(primary, primary.copy(products = listOf(sale))), values)
        assertEquals(values.last(), cache.value)
    }

    @Test fun androidRefreshNeverReplacesCachedDataWithAnIncompleteFeed() = runTest {
        val cached = Review(actualStarts = listOf(item(42)))
        for (forced in listOf(false, true)) {
            val shop = CompletableDeferred<Unit>()
            val cache = MemoryCache(cached)
            val repo = repository(cache, showFeedBeforeShop = true,
                saleItems = { shop.await(); emptyList() }) { listOf(item(11)) }
            val values = mutableListOf<Review>()
            val job = launch { repo.review(forced).toList(values) }
            runCurrent()
            assertEquals(if (forced) emptyList() else listOf(cached), values)
            assertEquals(cached, cache.value)
            shop.complete(Unit)
            job.join()
            assertEquals(11, values.last().actualStarts.single().id)
        }
    }

    @Test fun emptyShopDoesNotRepeatTheColdFeedAndCancellationDoesNotCacheAPreview() = runTest {
        val cache = MemoryCache(null)
        val shop = CompletableDeferred<Unit>()
        val primary = Review(actualStarts = listOf(item(1)))
        val repo = repository(cache, showFeedBeforeShop = true, saleItems = {
            shop.await()
            emptyList()
        }) { primary.actualStarts }
        assertEquals(primary, repo.review().first())
        assertNull(cache.value)
        val values = mutableListOf<Review>()
        val job = launch { repo.review().toList(values) }
        runCurrent()
        assertEquals(listOf(primary), values)
        shop.complete(Unit)
        job.join()
        assertEquals(listOf(primary), values)
        assertEquals(primary, cache.value)
    }

    @Test fun browserShowsNewsBeforeStartsAndShopAndKeepsOnlyFirstArchivePageOnDisk() = runTest {
        val news = NewsItem(7, "Новости", "", "", "", "", emptyList())
        val cache = MemoryCache(null)
        val starts = CompletableDeferred<Unit>()
        val sales = CompletableDeferred<Unit>()
        var pages = 0
        val repo = repository(cache, web = true, newsItems = { listOf(news) },
            archive = { pages++; List(20) { item(it + 20 * pages) } },
            saleItems = { sales.await(); emptyList() }) {
            starts.await()
            listOf(item(1))
        } as WebReviewRepository
        val results = mutableListOf<Review>()
        val job = launch { repo.review().toList(results) }
        runCurrent()
        assertEquals(listOf(news), results.single().news)
        starts.complete(Unit)
        runCurrent()
        assertEquals(1, results.last().actualStarts.single().id)
        assertFalse(job.isCompleted)
        assertEquals(0, pages)
        val first = repo.loadArchive(0)
        repo.loadArchive(20)
        sales.complete(Unit)
        job.join()
        assertEquals(2, pages)
        assertEquals(first, cache.value?.archiveStarts)
        assertEquals(results.last().copy(archiveStarts = first), cache.value)
    }

    @Test fun browserPreservesSuccessfulSectionsAndPropagatesColdFailure() = runTest {
        val cache = MemoryCache(null)
        val failing = repository(cache, web = true, newsItems = { error("offline") }) { error("offline") }
        assertFailsWith<IllegalStateException> { failing.review().toList() }
        val fresh = Review(actualStarts = listOf(item(2)))
        val partial = repository(cache, web = true, newsItems = { error("offline") },
            saleItems = { error("no shop") }) { fresh.actualStarts }
        assertEquals(listOf(fresh), partial.review().toList())
        assertEquals(listOf(fresh), failing.review(true).toList())
        cache.value = fresh.copy(archiveStarts = List(279) { item(it) })
        assertEquals(20, failing.review().first().archiveStarts.size)
    }

    private fun repository(
        cache: MemoryCache,
        web: Boolean = false,
        showFeedBeforeShop: Boolean = false,
        images: ReviewImageWarmup? = null,
        archive: suspend () -> List<StartsListItem> = { emptyList() },
        newsItems: suspend () -> List<NewsItem> = { emptyList() },
        saleItems: suspend () -> List<ShopItem> = { emptyList() },
        load: suspend () -> List<StartsListItem>,
    ): ReviewRepository {
        val starts = suspendProxy<SportSauceStartsApi> { name ->
            when (name) {
                "fetchStartMain" -> load()
                "fetchStarts" -> archive()
                else -> error("Unexpected $name")
            }
        }
        val news = object : NewsRepository {
            override suspend fun news(categoryId: Int?, hashtag: String?, limit: Int, offset: Int) = Result.success(newsItems())
            override suspend fun newsItem(id: Int): Result<com.markettwits.sportsouce.news.common.model.NewsItem> = error("Unexpected newsItem")
            override suspend fun categories() = Result.success(emptyList<com.markettwits.sportsouce.news.common.model.NewsCategory>())
            override suspend fun hashtags(limit: Int, offset: Int) = Result.success(emptyList<com.markettwits.sportsouce.news.common.model.NewsHashtag>())
        }
        val products = object : ShopCatalogRepository {
            override suspend fun salesProducts() = Result.success(saleItems())
            override suspend fun merchProducts() = Result.success(emptyList<com.markettwits.sportsouce.shop.domain.model.ShopItem>())
            override fun paddingProducts(query: String): Flow<androidx.paging.PagingData<com.markettwits.sportsouce.shop.domain.model.ShopItem>> = error("Unexpected paging")
            override fun paddingProducts(categoryId: Int?, options: List<String>?, maxPrice: Int?, minPrice: Int?): Flow<androidx.paging.PagingData<com.markettwits.sportsouce.shop.domain.model.ShopItem>> = error("Unexpected paging")
        }
        if (web) return WebReviewRepository(starts, news, products, cache)
        return ReviewRepositoryBase(starts, news, products, cache, showFeedBeforeShop, images)
    }
    private inline fun <reified T> suspendProxy(crossinline call: suspend (String) -> Any?): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, args ->
            @Suppress("UNCHECKED_CAST")
            val continuation = args.last() as Continuation<Any?>
            val block: suspend () -> Any? = { call(method.name) }
            block.startCoroutineUninterceptedOrReturn(continuation)
        } as T
    private class MemoryCache(var value: Review?, var corrupt: Boolean = false) : Cache<Review> {
        override suspend fun get(key: Any): Review? {
            if (corrupt) throw SerializationException("Truncated snapshot")
            return value
        }
        override suspend fun set(key: Any, value: Review) {
            this.value = value
            corrupt = false
        }
        override suspend fun clear() { value = null }
        override suspend fun getList(key: Any) = emptyList<Review>()
    }
    private fun item(id: Int) = StartsListItem(id, "Старт $id", "", "", StartsListItem.StatusCode(1, ""), "", "", "", false, "", views = 0)
}
