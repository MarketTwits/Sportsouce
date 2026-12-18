package com.markettwits.sportsouce.unauthorized.data

import com.markettwits.sportsouce.unauthorized.domain.GuestWelcomeContent
import com.markettwits.sportsouce.unauthorized.domain.GuestWelcomeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random
import kotlin.time.Clock

internal class GuestWelcomeRepositoryBase(
    private val url: String,
    private val cache: GuestWelcomeCache,
    private val remote: GuestWelcomeRemoteSource,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val choose: (Int) -> Int = { Random.nextInt(it) },
) : GuestWelcomeRepository {
    private val refreshLock = Mutex()
    private val selectionLock = Mutex()
    private var history: GuestWelcomeHistory? = null
    private var nextAttemptAt = 0L

    override suspend fun cachedContent(): GuestWelcomeContent {
        if (!isPublicHttpsUrl(url)) return GuestWelcomeContent.Local
        return selectionLock.withLock {
            val photos = recover { cache.read()?.takeIf { it.source == url }?.config?.contents() }
                .orEmpty().associateBy { requireNotNull(it.imageUrl) }
            if (photos.isEmpty()) return@withLock GuestWelcomeContent.Local

            val previous = history ?: recover { cache.readHistory() }?.takeIf { it.source == url }
            val shown = previous?.shownUrls.orEmpty().filter { it in photos }
            val remaining = photos.keys.filterNot { it in shown }
            // A new round must not start with the photo that finished the previous one.
            val candidates = remaining.ifEmpty {
                photos.keys.filterNot { photos.size > 1 && it == shown.lastOrNull() }
            }
            val selected = candidates[choose(candidates.size)]
            val next = GuestWelcomeHistory(url, if (remaining.isEmpty()) listOf(selected) else shown + selected)
            history = next
            if (next != previous) recover { cache.writeHistory(next) }
            photos.getValue(selected)
        }
    }

    override suspend fun refresh() {
        if (!isPublicHttpsUrl(url)) return
        refreshLock.withLock {
            val time = now()
            if (time < nextAttemptAt) return@withLock
            val previous = recover {
                cache.read()?.takeIf { it.source == url }?.also { it.config.contents() }
            }
            if (previous != null && time >= previous.fetchedAt && time - previous.fetchedAt < 6 * 60 * 60 * 1000L) return@withLock
            // Avoid retry storms when offline, but preserve the last working content indefinitely.
            nextAttemptAt = time + 5 * 60 * 1000L
            recover {
                val entry = when (val result = remote.revalidate(url, previous?.etag, previous?.lastModified)) {
                    is GuestWelcomeRemoteResult.Updated -> {
                        result.config.contents()
                        GuestWelcomeCacheEntry(url, time, result.config, result.etag, result.lastModified)
                    }
                    is GuestWelcomeRemoteResult.NotModified -> {
                        requireNotNull(previous).copy(fetchedAt = time,
                            etag = result.etag ?: previous.etag,
                            lastModified = result.lastModified ?: previous.lastModified)
                    }
                }
                cache.write(entry)
                nextAttemptAt = time + 6 * 60 * 60 * 1000L
            }
        }
    }

    private suspend fun <T> recover(block: suspend () -> T): T? = try { block() }
    catch (cancelled: CancellationException) { throw cancelled }
    catch (_: Exception) { null }
}
