package com.markettwits.sportsouce.review.review.data

import com.markettwits.cahce.Cache
import com.markettwits.sportsouce.news.common.NewsRepository
import com.markettwits.sportsouce.review.review.domain.PagedReviewRepository
import com.markettwits.sportsouce.review.review.domain.Review
import com.markettwits.sportsouce.shop.catalog.domain.ShopCatalogRepository
import com.markettwits.sportsouce.starts.common.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Browser storage is synchronous. Keep just the first archive page on disk. */
internal class WebReviewRepository(
    private val starts: SportSauceStartsApi,
    private val news: NewsRepository,
    private val shop: ShopCatalogRepository,
    private val cache: Cache<Review>,
) : PagedReviewRepository {
    private val writes = Mutex()

    override suspend fun review(forced: Boolean): Flow<Review> = flow {
        val cached = cache.get()?.let { it.copy(archiveStarts = it.archiveStarts.take(STARTS_PAGE_SIZE)) }
        var current = cached ?: Review()
        var shown = cached != null && !forced
        if (shown) emit(current)

        var completed = 0
        var failure: Throwable? = null
        var saved = cached
        merge(
            section(primary = true) {
                val items = starts.fetchStartMain()
                return@section { copy(actualStarts = items) }
            },
            section(primary = true) {
                val items = news.news().getOrThrow()
                return@section { copy(news = items) }
            },
            section {
                val items = shop.salesProducts().getOrThrow().reversed()
                return@section { copy(products = items) }
            },
            section {
                val items = shop.merchProducts().getOrThrow().reversed()
                return@section { copy(merchProducts = items) }
            },
        ).collect { result ->
            if (result.primary) {
                completed++
                if (result.error != null) {
                    failure = result.error
                }
            }
            val updated = result.update(current)
            val ready = completed == 2 || (result.primary && result.error == null &&
                (updated.news.isNotEmpty() || updated.actualStarts.isNotEmpty()))
            if (completed == 2 && failure != null && cached == null &&
                updated.news.isEmpty() && updated.actualStarts.isEmpty()) throw checkNotNull(failure)
            if ((shown && current != updated) || (!shown && ready)) {
                emit(updated)
                if (saved == null) {
                    save(updated)
                    saved = updated
                }
                shown = true
            }
            current = updated
        }
        if (saved != current || cached != null) save(current)
    }

    private suspend fun save(current: Review) {
        writes.withLock {
            val archive = cache.get()?.archiveStarts.orEmpty().take(STARTS_PAGE_SIZE)
            cache.set(value = current.copy(archiveStarts = archive))
        }
    }

    override suspend fun loadArchive(offset: Int): List<StartsListItem> {
        val page = starts.fetchStarts(
            limit = STARTS_PAGE_SIZE, offset = offset, isGroup = true, statuses = listOf(StartStatus.ENDED),
        )
        if (offset == 0) writes.withLock {
            val current = cache.get() ?: Review()
            cache.set(value = current.copy(archiveStarts = page))
        }
        return page
    }

    private data class Section(
        val primary: Boolean,
        val error: Throwable? = null,
        val update: Review.() -> Review = { this },
    )

    private fun section(primary: Boolean = false, load: suspend () -> Review.() -> Review) = flow {
        val result = try {
            Section(primary, update = load())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Section(primary, error)
        }
        emit(result)
    }
}
