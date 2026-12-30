package com.markettwits.sportsouce.shop.cart.data

import com.markettwits.sportsouce.shop.cart.domain.ShopItemCart
import com.markettwits.sportsouce.shop.domain.model.ShopItem
import kotlin.test.Test
import kotlin.test.assertEquals

class PurchasedCartTest {
    private fun item(id: String, count: Int) = ShopItemCart(
        ShopItem(id, "code", 12, ShopItem.Price("100", null, null),
            ShopItem.Visual(emptyList(), "", "Товар"), emptyList()), count,
    )

    @Test
    fun checkoutSubtractsOrderedQuantitiesAndKeepsLaterAdditions() {
        val cart = listOf(item("a", 3), item("b", 7), item("c", 1), item("d", 2))
        val order = listOf(item("a", 3), item("b", 4), item("b", 1), item("d", 4), item("gone", 2))
        assertEquals(listOf(item("b", 2), item("c", 1)), cart.withoutPurchased(order))
        assertEquals(cart, cart.withoutPurchased(emptyList()))
    }
}
