package com.markettwits.sportsouce.shop.order

import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.markettwits.IntentAction
import com.markettwits.sportsouce.shop.cart.domain.ShopCartRepository
import com.markettwits.sportsouce.shop.cart.domain.ShopItemCart
import com.markettwits.sportsouce.shop.domain.model.ShopItem
import com.markettwits.sportsouce.shop.order.domain.ShopOrderRepository
import com.markettwits.sportsouce.shop.order.domain.model.*
import com.markettwits.sportsouce.shop.order.presentation.store.ShopCreateOrderStore.Intent.ShopCreateOrderIntent
import com.markettwits.sportsouce.shop.order.presentation.store.ShopCreateOrderStoreFactory
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class OrderHandoffTest {
    @Test
    fun retryOnlyReopensExistingOrderAndRemovesItemOnce() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = Orders()
        val links = PaymentLinks()
        val item = ShopItemCart(ShopItem("fixture", "code", 2, ShopItem.Price("100", null, null),
            ShopItem.Visual(emptyList(), "", "Товар"), emptyList()), 2)
        val store = ShopCreateOrderStoreFactory(DefaultStoreFactory(), repository, repository, links).create(listOf(item))
        try {
            runCurrent()
            val submit = ShopCreateOrderIntent.OnClickCreateOrder
            store.accept(submit)
            store.accept(submit)
            assertTrue(store.state.shopCreateOrderState.isLoading)
            assertEquals(1, repository.created)
            assertTrue(repository.removed.isEmpty())
            repository.release.complete(Unit)
            runCurrent()
            assertEquals(listOf(repository.url), links.opened)
            assertTrue(store.state.shopCreateOrderState.isAvailable)
            store.accept(submit)
            runCurrent()
            assertFalse(store.state.shopCreateOrderState.isAvailable)
            store.accept(submit)
            runCurrent()
            assertEquals(listOf(item), repository.removed)
            assertEquals(1, repository.created)
            assertEquals(listOf(repository.url, repository.url), links.opened)
        } finally {
            store.dispose()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun storageFailureAfterCreationStillAllowsOpeningTheSameOrder() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = Orders(failCart = true)
        val links = PaymentLinks()
        val item = ShopItemCart(ShopItem("fixture", "code", 2, ShopItem.Price("100", null, null),
            ShopItem.Visual(emptyList(), "", "Товар"), emptyList()), 1)
        val store = ShopCreateOrderStoreFactory(DefaultStoreFactory(), repository, repository, links).create(listOf(item))
        try {
            repository.release.complete(Unit)
            runCurrent()
            val submit = ShopCreateOrderIntent.OnClickCreateOrder
            store.accept(submit)
            runCurrent()
            assertTrue(store.state.shopCreateOrderState.isAvailable)
            store.accept(submit)
            runCurrent()
            assertFalse(store.state.shopCreateOrderState.isAvailable)
            assertEquals(1, repository.created)
            assertEquals(listOf(item), repository.removed)
            assertEquals(listOf(repository.url, repository.url), links.opened)
        } finally {
            store.dispose()
            Dispatchers.resetMain()
        }
    }

    private class Orders(private val failCart: Boolean = false) : ShopOrderRepository, ShopCartRepository {
        val url = "https://example.invalid/pay/shop"
        var created = 0
        val removed = mutableListOf<ShopItemCart>()
        val release = CompletableDeferred<Unit>()
        override suspend fun createOrder(
            deliveryType: ShopDeliveryType, paymentType: ShopPaymentType,
            shopItems: List<ShopItemCart>, recipient: ShopRecipient,
        ): Result<ShopOrderResult> {
            created++
            assertEquals(1, shopItems.size)
            release.await()
            val order = ShopOrder("100", ShopOrderStatus.Pending, id = 1, internalId = "fixture",
                paidOnline = true, createAt = "", paymentMethod = paymentType, shippingMethod = deliveryType)
            return Result.success(ShopOrderResult(emptyList(), order, ShopOrderResult.Payment(url, "fixture")))
        }
        override suspend fun checkOrder(shopItems: List<ShopItemCart>) =
            Result.success(shopItems.map { ShopItemOrderResult(it, true, null) })
        override suspend fun getUserInfo() = ShopRecipient("Тест", "")
        override suspend fun remove(shopItemCart: ShopItemCart) = error("Unexpected single decrement")
        override suspend fun removePurchased(items: List<ShopItemCart>) {
            removed.addAll(items)
            if (failCart) error("Disk unavailable")
        }
        override suspend fun createOrderAvailable() = Result.success(Unit)
        override suspend fun add(shopItemCart: ShopItemCart) = error("Unexpected add")
        override suspend fun delete(shopItemCart: ShopItemCart) = error("Unexpected delete")
        override suspend fun fetchAll() = emptyList<ShopItemCart>()
        override suspend fun fetchByUUID(uuid: String): ShopItemCart? = null
        override fun observe() = flowOf(emptyList<ShopItemCart>())
    }
}

private class PaymentLinks : IntentAction {
    val opened = mutableListOf<String>()
    override suspend fun openWebPageAwait(url: String): Boolean {
        opened.add(url)
        return opened.size > 1
    }
    override fun openWebPage(url: String) = error("Must wait for the OS")
    override fun openPhone(phone: String) = Unit
    override fun shareImage(byteArray: ByteArray, filename: String) = Unit
    override fun saveImage(byteArray: ByteArray, filename: String) = Unit
    override fun copyToSystemBuffer(text: String) = Unit
    override fun sharePlainText(text: String) = Unit
}
