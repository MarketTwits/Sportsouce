package com.markettwits.sportsouce.shop.item.presentation.store

import androidx.paging.cachedIn
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.markettwits.IntentAction
import com.markettwits.core.errors.api.throwable.mapToSauceError
import com.markettwits.sportsouce.shop.item.domain.ShopItemRepository
import com.markettwits.sportsouce.shop.item.presentation.store.ShopItemPageStore.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus

class ShopItemPageExecutor(
    private val repository: ShopItemRepository,
    private val intentAction: IntentAction,
    private val productId: String,
) : CoroutineExecutor<Intent, Unit, State, Message, Label>() {
    private var requestedItemId = productId
    private var loadJob: Job? = null
    private var similarCategoryId: Int? = null
    private var similarJob: Job? = null

    override fun executeIntent(intent: Intent) {
        when (intent) {
            is Intent.OnClickOption -> launch(intent.itemId)
            is Intent.OnClickGoBack -> publish(Label.GoBack)
            is Intent.OnClickRetry -> launch(requestedItemId, refreshSimilar = true)
            is Intent.OnClickAddToFavorite -> TODO()
            is Intent.OnClickShare -> state().shopItem?.fullPathUrl?.takeIf(String::isNotBlank)?.let(intentAction::sharePlainText)
            is Intent.OnClickProduct -> publish(Label.PushProduct(intent.item))
        }
    }

    override fun executeAction(action: Unit) {
        state().shopItem?.categories?.firstOrNull()?.id?.let { loadSimilarProducts(it) }
        launch(productId)
    }

    private fun launch(itemId: String, refreshSimilar: Boolean = false) {
        loadJob?.cancel()
        requestedItemId = itemId
        loadJob = scope.launch {
            dispatch(Message.Loading)
            val result = repository.item(itemId)
            ensureActive()
            result.fold(
                onSuccess = {
                    dispatch(Message.Loaded(item = it.first, shopItemOptions = it.second))
                    publish(Label.UpdateItem(it.first))
                    loadSimilarProducts(it.first.categories.firstOrNull()?.id, refreshSimilar)
                }, onFailure = {
                    dispatch(Message.Failed(it.mapToSauceError()))
                }
            )
        }
    }

    private fun loadSimilarProducts(categoryId: Int?, refresh: Boolean = false) {
        if (!refresh && similarJob?.isActive == true && similarCategoryId == categoryId) return

        // cachedIn keeps collecting after the UI switches to another product variant.
        similarJob?.cancel()
        val job = SupervisorJob(scope.coroutineContext[Job])
        similarJob = job
        similarCategoryId = categoryId
        dispatch(Message.SimilarProductsLoaded(repository.similarProducts(categoryId).cachedIn(scope + job)))
    }
}
