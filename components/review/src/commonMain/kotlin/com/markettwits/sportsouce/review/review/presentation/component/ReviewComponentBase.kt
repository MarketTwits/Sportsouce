package com.markettwits.sportsouce.review.review.presentation.component

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.arkivanov.essenty.lifecycle.doOnResume
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import com.markettwits.sportsouce.news.common.model.NewsItem
import com.markettwits.sportsouce.review.review.presentation.ReviewDestination
import com.markettwits.sportsouce.review.review.presentation.store.ReviewStore
import com.markettwits.sportsouce.review.review.presentation.store.ReviewStoreFactory
import com.markettwits.sportsouce.shop.domain.model.ShopItem
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class ReviewComponentBase(
    context: ComponentContext,
    private val storeFactory: ReviewStoreFactory,
    private val onClickMenu: (ReviewDestination) -> Unit,
    private val onStartClick: (StartsListItem) -> Unit,
    private val onClickNews: (NewsItem) -> Unit,
    private val onClickProduct: (ShopItem) -> Unit,
    private val onClickSearch: () -> Unit,
    private val onClickSettings: () -> Unit,
    private val onClickPhotoAlbum: (Int) -> Unit,
) : ReviewComponent, ComponentContext by context {

    private val store = instanceKeeper.getStore {
        storeFactory.create()
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @OptIn(ExperimentalCoroutinesApi::class)
    override val value: StateFlow<ReviewStore.State> = store.stateFlow

    override fun obtainEvent(event: ReviewStore.Intent) {
        store.accept(event)
    }

    init {
        lifecycle.doOnDestroy { scope.cancel() }
        lifecycle.doOnResume { store.accept(ReviewStore.Intent.Launch()) }
        store.labels.onEach {
            when (it) {
                is ReviewStore.Label.OnClickPhotoAlbum -> onClickPhotoAlbum(it.albumId)
                is ReviewStore.Label.OnClickItem -> onStartClick(it.item)
                is ReviewStore.Label.OnClickMenu -> onClickMenu(it.item)
                is ReviewStore.Label.OnClickShowMoreSalesProducts -> onClickMenu(ReviewDestination.Sales)
                is ReviewStore.Label.OnClickShowMoreMerchProducts -> onClickMenu(ReviewDestination.Merch)
                is ReviewStore.Label.OnClickSearch -> onClickSearch()
                is ReviewStore.Label.OnClickNews -> onClickNews(it.news)
                is ReviewStore.Label.OnClickProduct -> onClickProduct(it.product)
                is ReviewStore.Label.OnClickSettings -> onClickSettings()
            }
        }.launchIn(scope)
    }
}
