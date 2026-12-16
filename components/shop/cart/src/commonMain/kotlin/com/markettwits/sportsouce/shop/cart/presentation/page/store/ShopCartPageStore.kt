package com.markettwits.sportsouce.shop.cart.presentation.page.store

import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import com.markettwits.sportsouce.shop.cart.domain.ShopCartRepository
import com.markettwits.sportsouce.shop.cart.domain.ShopItemCart
import com.markettwits.sportsouce.shop.cart.presentation.page.component.ShopCartPageComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ShopCartPageStoreFactory(
    private val repository: ShopCartRepository
) : ShopCartPageStore.Factory {

    override fun create(shopItemCart: ShopItemCart?): ShopCartPageStore {
        return ShopCartPageStoreBase(repository, shopItemCart)
    }
}

interface ShopCartPageStore : InstanceKeeper.Instance {

    val state: StateFlow<ShopCartPageComponent.State>

    fun add()

    fun remove()

    fun updateItem(shopItemCart: ShopItemCart)

    interface Factory {
        fun create(shopItemCart: ShopItemCart?): ShopCartPageStore
    }
}

internal class ShopCartPageStoreBase(
    private val repository: ShopCartRepository,
    initialShopItemCart: ShopItemCart?,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Main.immediate),
) : ShopCartPageStore {

    private val currentShopItemCart = MutableStateFlow(initialShopItemCart)

    // The cart owns the count. The selected variant carries the latest stock from the product page.
    override val state: StateFlow<ShopCartPageComponent.State> =
        combine(repository.observe(), currentShopItemCart) { items, selected ->
            val product = selected?.item ?: return@combine ShopCartPageComponent.State.Empty
            val line = items.firstOrNull { it.item.id == product.id }
                ?: return@combine ShopCartPageComponent.State.Empty
            ShopCartPageComponent.State.InCart(
                count = line.count.toString(),
                quantity = product.quantity,
                isIncreaseAvailable = product.quantity > line.count,
            )
        }.stateIn(scope, SharingStarted.Eagerly, ShopCartPageComponent.State.Empty)

    override fun add() {
        val selected = currentShopItemCart.value ?: return
        val line = state.value as? ShopCartPageComponent.State.InCart
        if (selected.item.quantity <= 0 || line?.isIncreaseAvailable == false) return
        scope.launch { repository.add(selected) }
    }

    override fun remove() {
        val selected = currentShopItemCart.value ?: return
        scope.launch { repository.remove(selected) }
    }

    override fun updateItem(shopItemCart: ShopItemCart) {
        currentShopItemCart.value = shopItemCart
    }

    override fun onDestroy() {
        scope.cancel()
    }
}
