package com.markettwits.sportsouce.review.review.data

import com.markettwits.sportsouce.news.common.NewsRepository
import com.markettwits.cahce.Cache
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import com.markettwits.sportsouce.review.review.domain.Review
import com.markettwits.sportsouce.review.review.domain.PagedReviewRepository
import com.markettwits.sportsouce.shop.catalog.domain.ShopCatalogRepository
import com.markettwits.sportsouce.starts.common.domain.*
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface ReviewImageWarmup {
    fun connect()
    fun preview(source: String)
}

class ReviewRepositoryBase(
    private val startsService: SportSauceStartsApi,
    private val newsService: NewsRepository,
    private val productsService: ShopCatalogRepository,
    private val cache: Cache<Review>,
    private val showFeedBeforeShop: Boolean = false,
    private val images: ReviewImageWarmup? = null,
) : PagedReviewRepository {
    private val writes = Mutex()

    override suspend fun review(forced: Boolean): Flow<Review> = flow {
        val cached = cache.readReviewSnapshot()
        if (!forced && cached != null) emit(cached)
        var preview: Review? = null
        val fresh = try {
            val cold = images?.takeIf { cached == null && !forced }
            cold?.connect()
            val feed = loadInitialReview(cold) { primary ->
                // Start loading visible covers immediately on first install. A refresh
                // must never replace existing shop sections with a partial response.
                if (showFeedBeforeShop && cached == null && !forced) {
                    preview = primary
                    emit(primary)
                }
            }
            // The archive may have advanced while the main feed was refreshing.
            writes.withLock {
                val current = cache.readReviewSnapshot()
                val updated = feed.copy(archiveStarts = current?.archiveStarts.orEmpty())
                if (updated != current) cache.set(value = updated)
                updated
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            if (cached == null) throw error
            if (forced) emit(cache.readReviewSnapshot() ?: cached)
            return@flow
        }
        if (fresh != preview) emit(fresh)
    }

    private suspend fun loadInitialReview(cold: ReviewImageWarmup?, onPrimaryReady: suspend (Review) -> Unit): Review = coroutineScope {
        val actual = async {
            startsService.fetchStartMain().also { items ->
                if (cold != null) items.take(2).forEach { cold.preview(it.image) }
            }
        }
        val news = async {
            newsService.news().getOrThrow().also { items ->
                if (cold != null) items.take(2).forEach { cold.preview(it.imageUrl) }
            }
        }
        val products = async { productsService.salesProducts().getOrDefault(emptyList()) }
        val merch = async { productsService.merchProducts().getOrDefault(emptyList()) }
        val primary = Review(news = news.await(), actualStarts = actual.await())
        if ((!products.isCompleted || !merch.isCompleted) &&
            (primary.news.isNotEmpty() || primary.actualStarts.isNotEmpty())
        ) {
            onPrimaryReady(primary)
        }
        primary.copy(
            products = products.await().reversed(),
            merchProducts = merch.await().reversed(),
        )
    }

    // ArchiveStarts requests the first page on visibility and the next one near the end.
    override suspend fun loadArchive(offset: Int): List<StartsListItem> {
        val page = startsService.fetchStarts(
            limit = STARTS_PAGE_SIZE, offset = offset, isGroup = true, statuses = listOf(StartStatus.ENDED),
        )
        writes.withLock {
            val current = cache.readReviewSnapshot() ?: Review()
            val previous = if (offset == 0) emptyList() else current.archiveStarts
            val archive = (previous + page).distinctBy(StartsListItem::id)
            if (archive != current.archiveStarts) cache.set(value = current.copy(archiveStarts = archive))
        }
        return page
    }
}

/** A failed decode must not block refresh. The next valid response replaces only this file. */
internal suspend fun <T> Cache<T>.readReviewSnapshot(): T? = try {
    get()
} catch (_: SerializationException) {
    null
}
