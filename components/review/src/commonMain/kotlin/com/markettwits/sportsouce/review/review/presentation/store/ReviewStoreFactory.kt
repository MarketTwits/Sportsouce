package com.markettwits.sportsouce.review.review.presentation.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.markettwits.IntentAction
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core.errors.api.throwable.mapToSauceError
import com.markettwits.core.log.LogTagProvider
import com.markettwits.core.log.errorLog
import com.markettwits.sportsouce.review.review.domain.Review
import com.markettwits.sportsouce.review.review.domain.ReviewRepository
import com.markettwits.sportsouce.review.review.domain.ReviewPhotoAlbum
import com.markettwits.sportsouce.review.review.domain.ReviewPhotoAlbumsRepository
import com.markettwits.sportsouce.review.review.domain.PagedReviewRepository
import com.markettwits.sportsouce.starts.common.domain.STARTS_PAGE_SIZE
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch

class ReviewStoreFactory(
    private val storeFactory: StoreFactory,
    private val repository: ReviewRepository,
    private val intentAction: IntentAction,
    private val photoAlbumsRepository: ReviewPhotoAlbumsRepository,
) {

    fun create(): ReviewStore =
        object : ReviewStore,
            Store<ReviewStore.Intent, ReviewStore.State, ReviewStore.Label> by storeFactory.create(
                name = "ReviewStore",
                initialState = ReviewStore.State(),
                executorFactory = { ExecutorImpl(intentAction) },
                reducer = ReducerImpl
            ) {}

    private sealed interface Msg {
        data object PhotoAlbumsLoading : Msg
        data class PhotoAlbumsLoaded(val items: List<ReviewPhotoAlbum>) : Msg
        data object PhotoAlbumsFailed : Msg
        data class ArchiveLoaded(val offset: Int, val items: List<StartsListItem>) : Msg
        data object ArchiveFailed : Msg
        data object ArchiveLoading : Msg
        data class Loading(val forced: Boolean, val paged: Boolean) : Msg
        data class InfoLoaded(val review: Review, val paged: Boolean) : Msg
        data class InfoFailed(val error: SauceError) : Msg
    }

    private inner class ExecutorImpl(
        private val intentAction: IntentAction,
    ) : CoroutineExecutor<ReviewStore.Intent, Unit, ReviewStore.State, Msg, ReviewStore.Label>(), LogTagProvider {

        override val tag: String = "ReviewStoreFactory"
        private var archiveJob: Job? = null
        private var launchJob: Job? = null
        private var photoAlbumsJob: Job? = null

        override fun executeIntent(intent: ReviewStore.Intent) {
            when (intent) {
                is ReviewStore.Intent.OnLoadArchive -> loadArchive(intent.offset)
                is ReviewStore.Intent.Launch -> {
                    if (state().error != null && launchJob?.isActive == true) return
                    launch(intent.forced)
                    loadPhotoAlbums()
                }
                is ReviewStore.Intent.OnClickPhotoAlbum -> if (state().photoAlbums.any { it.id == intent.albumId }) {
                    publish(ReviewStore.Label.OnClickPhotoAlbum(intent.albumId))
                }
                ReviewStore.Intent.OnRetryPhotoAlbums -> if (photoAlbumsJob?.isActive != true) loadPhotoAlbums()
                is ReviewStore.Intent.OnClickItem -> publish(ReviewStore.Label.OnClickItem(intent.item))
                is ReviewStore.Intent.OnClickMenu -> publish(ReviewStore.Label.OnClickMenu(intent.item))
                is ReviewStore.Intent.OnClickNews -> publish(ReviewStore.Label.OnClickNews(intent.news))
                is ReviewStore.Intent.OnClickProduct -> publish(ReviewStore.Label.OnClickProduct(intent.product))
                is ReviewStore.Intent.OnClickShowMoreSalesProducts -> publish(ReviewStore.Label.OnClickShowMoreSalesProducts)
                is ReviewStore.Intent.OnClickShowMoreMerchProducts -> publish(ReviewStore.Label.OnClickShowMoreMerchProducts)
                is ReviewStore.Intent.OnClickSearch -> publish(ReviewStore.Label.OnClickSearch)
                is ReviewStore.Intent.OnClickSettings -> publish(ReviewStore.Label.OnClickSettings)
                is ReviewStore.Intent.OnClickTelegram -> intentAction.openWebPage(SPORT_SAUCE_TG_URL)
                is ReviewStore.Intent.OnClickVk -> intentAction.openWebPage(SPORT_SAUCE_VK_URL)
            }
        }

        private fun loadArchive(offset: Int) {
            val paged = repository as? PagedReviewRepository ?: return
            if (archiveJob?.isActive == true || state().archiveOffset != offset) return
            archiveJob = scope.launch {
                dispatch(Msg.ArchiveLoading)
                try {
                    dispatch(Msg.ArchiveLoaded(offset, paged.loadArchive(offset)))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    errorLog(error) { "Failed to load the review archive" }
                    dispatch(Msg.ArchiveFailed)
                }
            }
        }

        private fun loadPhotoAlbums() {
            if (photoAlbumsJob?.isActive == true) return
            photoAlbumsJob = scope.launch {
                photoAlbumsRepository.albums()
                    .onStart {
                        // A background reload should not invalidate the entire feed on tab resume.
                        if (state().photoAlbums.isEmpty() || state().photoAlbumsFailed) {
                            dispatch(Msg.PhotoAlbumsLoading)
                        }
                    }
                    .catch { dispatch(Msg.PhotoAlbumsFailed) }
                    .collect { dispatch(Msg.PhotoAlbumsLoaded(it)) }
            }
        }

        private fun launch(forced: Boolean) {
            if (!forced && launchJob?.isActive == true) return
            launchJob?.cancel()
            if (state().archiveOffset != 0) archiveJob?.cancel()
            launchJob = scope.launch {
                repository.review(forced)
                    .onStart {
                        dispatch(Msg.Loading(forced, repository is PagedReviewRepository))
                    }
                    .catch {
                        errorLog(it) { "Failed when launch review content" }
                        dispatch(Msg.InfoFailed(it.mapToSauceError()))
                    }
                    .collect { result ->
                        dispatch(Msg.InfoLoaded(result, repository is PagedReviewRepository))
                    }
            }
        }
    }

    private companion object {
        const val SPORT_SAUCE_TG_URL = "https://t.me/sportsauce"
        const val SPORT_SAUCE_VK_URL = "https://vk.com/sportsoyuznsk"
    }

    private object ReducerImpl : Reducer<ReviewStore.State, Msg> {
        override fun ReviewStore.State.reduce(msg: Msg): ReviewStore.State =
            when (msg) {
                Msg.PhotoAlbumsLoading -> copy(photoAlbumsLoading = true, photoAlbumsFailed = false)
                is Msg.PhotoAlbumsLoaded -> copy(photoAlbums = msg.items, photoAlbumsLoading = false, photoAlbumsFailed = false)
                Msg.PhotoAlbumsFailed -> copy(photoAlbumsLoading = false, photoAlbumsFailed = true)
                is Msg.InfoFailed -> copy(
                    isLoading = false,
                    isRefreshing = false,
                    retryingEmptyFeed = false,
                    error = if (hasLoaded) null else msg.error,
                )

                is Msg.Loading -> copy(
                    // Keep the error visible until InfoLoaded replaces it with usable content.
                    isLoading = !hasLoaded, isRefreshing = msg.forced,
                    retryingEmptyFeed = error != null && photoAlbums.isEmpty(),
                    archiveOffset = if (msg.paged) 0 else null, archiveFailed = false,
                )
                Msg.ArchiveLoading -> copy(archiveFailed = false)
                Msg.ArchiveFailed -> copy(archiveFailed = true)
                is Msg.ArchiveLoaded -> {
                    val previous = if (msg.offset == 0) emptyList() else review.archiveStarts
                    val items = (previous + msg.items).distinctBy { it.id }
                    copy(
                        archiveOffset = if (msg.items.size < STARTS_PAGE_SIZE || items.size == previous.size) null
                            else msg.offset + msg.items.size,
                        review = review.copy(archiveStarts = items),
                    )
                }

                is Msg.InfoLoaded -> copy(
                    isLoading = false,
                    isRefreshing = false,
                    hasLoaded = true,
                    retryingEmptyFeed = false,
                    error = null,
                    review = if (msg.paged && archiveOffset != 0)
                        msg.review.copy(archiveStarts = review.archiveStarts) else msg.review,
                )
            }
    }
}
