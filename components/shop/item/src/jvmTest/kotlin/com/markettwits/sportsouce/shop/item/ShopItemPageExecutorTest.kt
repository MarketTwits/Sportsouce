package com.markettwits.sportsouce.shop.item

import androidx.paging.PagingData
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.markettwits.IntentAction
import com.markettwits.sportsouce.shop.domain.model.ShopItem
import com.markettwits.sportsouce.shop.item.domain.ShopItemRepository
import com.markettwits.sportsouce.shop.item.domain.models.ShopExtraOptions
import com.markettwits.sportsouce.shop.item.presentation.store.ShopItemPageStore.Intent
import com.markettwits.sportsouce.shop.item.presentation.store.ShopItemPageStoreFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ShopItemPageExecutorTest {
    @Test fun recommendationsFollowCategoryChangesAndExplicitRefresh() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            for (preview in listOf(null, product("s", 1))) {
                val items = Items()
                val store = ShopItemPageStoreFactory(DefaultStoreFactory(), items, NoActions).create("s", preview)
                try {
                    if (preview == null) assertTrue(items.requests.isEmpty())
                    runCurrent()
                    assertEquals(listOf<Int?>(1), items.requests)
                    val first = store.state.similarProducts
                    first.launchIn(backgroundScope)
                    runCurrent()
                    assertEquals(1, items.active)

                    store.accept(Intent.OnClickOption("m"))
                    runCurrent()
                    assertSame(first, store.state.similarProducts)
                    assertEquals("m", store.state.shopItem?.id)

                    store.accept(Intent.OnClickOption("other"))
                    runCurrent()
                    assertEquals(0, items.active)
                    val second = store.state.similarProducts
                    second.launchIn(backgroundScope)
                    runCurrent()
                    assertEquals(1, items.active)

                    store.accept(Intent.OnClickRetry)
                    runCurrent()
                    assertNotSame(second, store.state.similarProducts)
                    assertEquals(0, items.active)
                    assertEquals(listOf<Int?>(1, 2, 2), items.requests)
                } finally {
                    store.dispose()
                }
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    private class Items : ShopItemRepository {
        val requests = mutableListOf<Int?>()
        var active = 0

        override suspend fun item(id: String) =
            Result.success(product(id, if (id == "other") 2 else 1) to emptyList<ShopExtraOptions>())

        override fun similarProducts(categoryId: Int?) = flow<PagingData<ShopItem>> {
            active++
            try {
                awaitCancellation()
            } finally {
                active--
            }
        }.also { requests += categoryId }
    }

    private object NoActions : IntentAction {
        override fun openWebPage(url: String) = Unit
        override fun openPhone(phone: String) = Unit
        override fun shareImage(byteArray: ByteArray, filename: String) = Unit
        override fun saveImage(byteArray: ByteArray, filename: String) = Unit
        override fun copyToSystemBuffer(text: String) = Unit
        override fun sharePlainText(text: String) = Unit
    }
}

private fun product(id: String, category: Int) = ShopItem(
    id, id, 1, "", ShopItem.Price("100", null, null), ShopItem.Visual(emptyList(), "", id),
    emptyList(), listOf(ShopItem.Category(category, "Экипировка")),
)
