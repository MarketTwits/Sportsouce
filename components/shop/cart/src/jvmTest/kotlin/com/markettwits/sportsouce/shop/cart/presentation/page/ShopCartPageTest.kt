package com.markettwits.sportsouce.shop.cart.presentation.page

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.shop.cart.domain.ShopCartRepository
import com.markettwits.sportsouce.shop.cart.domain.ShopItemCart
import com.markettwits.sportsouce.shop.cart.presentation.cart.components.ShopCartItem
import com.markettwits.sportsouce.shop.cart.presentation.page.component.ShopCartPageComponent
import com.markettwits.sportsouce.shop.cart.presentation.page.components.ShopCartItemWidget
import com.markettwits.sportsouce.shop.cart.presentation.page.store.ShopCartPageStoreBase
import com.markettwits.sportsouce.shop.domain.model.ShopItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.json.Json
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class ShopCartPageTest {
    @Test
    fun cartUsesSpaceNextToMissingPhotoUnlessTheNameNeedsMoreThanThreeLines() {
        val short = "Перчатки MOAX Focus"
        val long = "Спортивные лыжные перчатки для тренировок на открытом воздухе зимой и весной"
        for (name in listOf(short, long)) {
            val item = ShopItem(
                id = "s", code = "s", quantity = 5,
                price = ShopItem.Price("100", null, null),
                visual = ShopItem.Visual(emptyList(), "", name), options = emptyList(),
            )
            ImageComposeScene(382, 600, density = Density(1f, 1.4f)) {
                SauceTheme(darkTheme = false) {
                    ShopCartItem(shopCartItemCart = ShopItemCart(item, count = 1),
                        onClickIncrease = {}, onClickDecrease = {}, onClickDelete = {}, onItemClick = {})
                }
            }.use { scene ->
                repeat(8) { scene.render(1_000_000_000L + it * 100_000_000L).close() }
                fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
                val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
                val title = nodes.single { node ->
                    node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == name }
                }
                val menu = nodes.single {
                    "Действия с товаром" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
                }
                if (name == short) {
                    assertTrue(title.boundsInRoot.left >= 72f)
                    assertTrue(title.boundsInRoot.right <= menu.boundsInRoot.left)
                    assertTrue(title.boundsInRoot.top < menu.boundsInRoot.bottom)
                } else {
                    assertTrue(title.boundsInRoot.top > menu.boundsInRoot.bottom)
                }
            }
        }
    }

    @Test
    fun savedCartUsesCurrentProductLinkAndDropsTheObsoleteUrl() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val cart = json.decodeFromString<ShopItemCart>(
            """
            {
                "count": 3,
                "item": {
                    "id": "variant-1", "code": "SKU", "quantity": 4,
                    "fullPathUrl": "https://obsolete.example/product/old",
                    "price": { "currentPrice": "100", "previousPrice": null, "discount": null },
                    "visual": { "imageUrl": [], "description": "", "displayName": "Майка" },
                    "options": []
                }
            }
            """.trimIndent(),
        )
        assertEquals(3, cart.count)
        assertTrue(cart.item.fullPathUrl.endsWith("/shop/product/variant-1"))
        assertTrue(cart.item.copy(id = "variant-2").fullPathUrl.endsWith("/shop/product/variant-2"))
        assertFalse("fullPathUrl" in json.encodeToString(cart))
    }

    @Test
    fun variantChangesReuseOneObserverAndCombineCartCountWithCurrentStock() {
        val product = ShopItem(
            id = "s", code = "s", quantity = 5,
            price = ShopItem.Price("100", null, null),
            visual = ShopItem.Visual(emptyList(), "", "Майка"), options = emptyList(),
        )
        val cart = Cart()
        cart.items.value = listOf(ShopItemCart(product, count = 2))
        val store = ShopCartPageStoreBase(cart, null, CoroutineScope(Dispatchers.Unconfined))
        try {
            assertEquals(ShopCartPageComponent.State.Empty, store.state.value)
            repeat(4) {
                store.updateItem(ShopItemCart(product))
                assertEquals(ShopCartPageComponent.State.InCart("2", 5, true), store.state.value)
                store.updateItem(ShopItemCart(product.copy(id = "m")))
                assertEquals(ShopCartPageComponent.State.Empty, store.state.value)
            }
            assertEquals(1, cart.items.subscriptionCount.value)
            store.updateItem(ShopItemCart(product.copy(quantity = 2)))
            assertEquals(ShopCartPageComponent.State.InCart("2", 2, false), store.state.value)
            store.add()
            store.updateItem(ShopItemCart(product.copy(quantity = 0)))
            assertEquals(ShopCartPageComponent.State.InCart("2", 0, false), store.state.value)
            store.add()
            assertTrue(cart.added.isEmpty())
            store.remove()
            assertEquals(listOf("s"), cart.removed)
            cart.items.value = emptyList()
            assertEquals(ShopCartPageComponent.State.Empty, store.state.value)
            store.updateItem(ShopItemCart(product.copy(id = "m")))
            store.add()
            assertEquals(listOf("m"), cart.added)
        } finally {
            store.onDestroy()
        }
        assertEquals(0, cart.items.subscriptionCount.value)
    }

    @Test
    fun unavailableVariantDisablesOnlyIncreaseEvenWhenCartStillReportsStock() {
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            for (scale in listOf(1f, 2f)) {
                var available by mutableStateOf(false)
                val cart = object : ShopCartPageComponent {
                    override val state = MutableStateFlow(ShopCartPageComponent.State.InCart("1", 3, true))
                    override fun updateItem(shopItemCart: ShopItemCart) = Unit
                    override fun onClickAddToCart() = Unit
                    override fun onClickRemove() = Unit
                    override fun onClickCart() = Unit
                }
                ImageComposeScene(380, 420, density = Density(1f, scale)) {
                    SauceTheme(colors, darkTheme = colors != LightSauceColors) {
                        SauceEffectsProvider(SauceEffects.Minimal) {
                            ShopCartItemWidget(component = cart, available = available)
                        }
                    }
                }.use { scene ->
                    var time = System.nanoTime()
                    fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
                    for (inStock in listOf(false, true)) {
                        available = inStock
                        repeat(4) { time += 100_000_000L; scene.render(time).close() }
                        val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
                        fun button(label: String): SemanticsConfiguration {
                            val icon = nodes.first { label in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
                            return generateSequence(icon) { it.parent }.first { it.config.contains(SemanticsActions.OnClick) }.config
                        }
                        assertEquals(!inStock, nodes.any { node ->
                            node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == "Нет в наличии" }
                        })
                        assertEquals(!inStock, button("Увеличить количество").contains(SemanticsProperties.Disabled))
                        val decrease = button("Уменьшить количество")
                        assertFalse(decrease.contains(SemanticsProperties.Disabled))
                        assertTrue(decrease[SemanticsActions.RequestFocus].action!!.invoke())
                    }
                }
            }
        }
    }

    private class Cart : ShopCartRepository {
        val items = MutableStateFlow<List<ShopItemCart>>(emptyList())
        val added = mutableListOf<String>()
        val removed = mutableListOf<String>()
        override fun observe() = items
        override suspend fun add(shopItemCart: ShopItemCart) { added += shopItemCart.item.id }
        override suspend fun remove(shopItemCart: ShopItemCart) { removed += shopItemCart.item.id }
        override suspend fun removePurchased(items: List<ShopItemCart>): Unit = error("Unexpected checkout")
        override suspend fun delete(shopItemCart: ShopItemCart): Unit = error("Unexpected delete")
        override suspend fun fetchAll(): List<ShopItemCart> = error("Unexpected fetch")
        override suspend fun fetchByUUID(uuid: String): ShopItemCart? = error("Unexpected fetch")
        override suspend fun createOrderAvailable(): Result<Unit> = error("Unexpected checkout")
    }
}
