package com.markettwits.sportsouce.shop

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.LoadStates
import androidx.paging.compose.collectAsLazyPagingItems
import com.markettwits.core_ui.items.components.commerce.*
import com.markettwits.core_ui.items.components.navigation.LocalNavigationViewport
import com.markettwits.core_ui.items.components.navigation.NavigationViewport
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.sportsouce.shop.orders.presentation.components.ShopUserOrdersContent
import com.markettwits.sportsouce.shop.orders.presentation.store.ShopUserOrdersReducer
import com.markettwits.sportsouce.shop.orders.presentation.store.ShopUserOrdersStore
import com.markettwits.sportsouce.shop.orders.domain.models.ShopUserOrder
import com.markettwits.core_ui.items.theme.DarkSauceColors
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.LightSauceColors
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceEffectsProvider
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.sauceColors
import com.markettwits.sportsouce.shop.catalog.presentation.components.*
import com.markettwits.sportsouce.shop.catalog.presentation.screen.ShopCatalogScreen
import com.markettwits.sportsouce.shop.search.presentation.component.ShopSearchComponent
import com.markettwits.sportsouce.shop.search.presentation.screen.ShopSearchScreen
import com.markettwits.sportsouce.shop.search.presentation.store.ShopSearchStore
import com.markettwits.sportsouce.shop.catalog.presentation.component.ShopCatalogComponent
import com.markettwits.sportsouce.shop.catalog.presentation.component.bindShopFilterBackHandler
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.backhandler.BackDispatcher
import com.arkivanov.essenty.backhandler.BackCallback
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.create
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.markettwits.sportsouce.shop.catalog.presentation.store.ShopCatalogStore
import com.markettwits.sportsouce.shop.cart.presentation.catalog.component.ShopCartCatalogComponent
import com.markettwits.sportsouce.bottom_bar.component.listener.BottomBarVisibilityListener
import com.markettwits.sportsouce.shop.domain.model.ShopItem
import com.markettwits.sportsouce.shop.cart.domain.ShopItemCart
import com.markettwits.sportsouce.shop.cart.presentation.cart.component.ShopCartComponent
import com.markettwits.sportsouce.shop.cart.presentation.cart.screen.ShopCartScreen
import com.markettwits.sportsouce.shop.cart.presentation.cart.store.ShopCartStore
import com.markettwits.sportsouce.shop.cart.presentation.page.component.ShopCartPageComponent
import com.markettwits.sportsouce.shop.item.presentation.component.ShopItemPageComponent
import com.markettwits.sportsouce.shop.item.presentation.screen.ShopItemPageScreen
import com.markettwits.sportsouce.shop.item.presentation.store.ShopItemPageStore
import com.markettwits.sportsouce.shop.item.domain.models.ShopExtraOptions
import com.markettwits.sportsouce.shop.filter.domain.ShopFilterRepository
import com.markettwits.sportsouce.shop.filter.domain.models.*
import com.markettwits.sportsouce.shop.filter.presentation.component.ShopFilterComponent
import com.markettwits.sportsouce.shop.filter.presentation.component.ShopFilterComponentBase
import com.markettwits.sportsouce.shop.filter.presentation.screen.ShopFilterScreen
import com.markettwits.sportsouce.shop.filter.presentation.store.ShopFilterStore
import com.markettwits.sportsouce.shop.filter.presentation.store.ShopFilterStoreFactory
import com.markettwits.sportsouce.shop.order.presentation.component.ShopCreateOrderComponent
import com.markettwits.sportsouce.shop.order.presentation.screen.ShopCreateOrderScreen
import com.markettwits.sportsouce.shop.order.presentation.store.ShopCreateOrderStore
import com.markettwits.sportsouce.shop.order.domain.model.*
import com.markettwits.sportsouce.shop.search.presentation.components.publish.ShopSearchBar
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import java.io.File
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class)
class ShopDesignSystemTest {
    @BeforeTest fun installMainDispatcher() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @AfterTest fun resetMainDispatcher() { Dispatchers.resetMain() }
    private val product = ShopItem("test", "SKU-123", 2,
        ShopItem.Price("12 999", "15 999", null), ShopItem.Visual(emptyList(), "<p>Куртка для тренировок в прохладную погоду.</p>",
            "Очень длинное название спортивной куртки для осенних тренировок"),
        listOf(ShopItem.Option("material", "Материал", "Полиэстер")))

    @Test fun priceAndQuantityControlsFitAndUnavailableIncreaseCannotFire() {
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            var increases = 0; var decreases = 0
            ImageComposeScene(width = 240, height = 500, density = Density(1f, scale)) {
                Palette(dark) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    SaucePrice("12 999", "15 999", null)
                    SauceQuantityStepper(2, { decreases++ }, { increases++ }, canIncrease = false)
                } }
            }.use { scene ->
                scene.settle()
                assertTrue(scene.nodes().none { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { text -> text.text.contains("null") } })
                assertNotNull(scene.text("12 999 ₽")); assertNotNull(scene.text("15 999 ₽"))
                val plus = scene.clickable(scene.label("Увеличить количество")!!)
                assertTrue(plus.config.contains(SemanticsProperties.Disabled))
                assertTrue(plus.size.width >= 48 && plus.size.height >= 48)
                scene.pointerClick(plus)
                assertEquals(0, increases)
                assertTrue(scene.clickable(scene.label("Уменьшить количество")!!).config[SemanticsActions.OnClick].action!!.invoke())
                assertEquals(1, decreases)
                scene.assertTextFits()
                scene.save("shop-controls-${if(dark) "dark" else "light"}-${(scale*100).toInt()}")
            }
        }
    }

    @Test fun catalogueCardsAndPagingFitNarrowScreensWithoutZeroColumns() {
        for (width in listOf(240, 320, 375, 390, 414)) for (scale in listOf(1f, 1.4f, 2f)) {
            var selected: ShopItem? = null
            val second = product.copy(
                id = "second", visual = product.visual.copy(displayName = "Перчатки MOAX Focus"),
                options = listOf(ShopItem.Option("size", "Размер", "9")),
                price = ShopItem.Price("2 290", null, null),
            )
            val flow = flowOf(PagingData.from(listOf(product, second), sourceLoadStates = LoadStates(LoadState.NotLoading(false), LoadState.NotLoading(false), LoadState.NotLoading(false))))
            ImageComposeScene(width = width, height = 1200, density = Density(1f, scale)) {
                Palette(false) { ShopItemsContent(items = flow.collectAsLazyPagingItems(), onClickItem = { selected = it }) }
            }.use { scene ->
                scene.settle()
                val firstCard = scene.button(product.visual.displayName).boundsInRoot
                val secondCard = scene.button(second.visual.displayName).boundsInRoot
                val size = assertNotNull(scene.text("Размер 9")).boundsInRoot
                val price = assertNotNull(scene.text("2 290 ₽")).boundsInRoot
                assertTrue(size.top >= assertNotNull(scene.text(second.visual.displayName)).boundsInRoot.bottom)
                assertTrue(price.top >= size.bottom)
                if (width >= 375 && scale <= 1.4f) {
                    assertEquals(firstCard.top, secondCard.top, .5f)
                    assertTrue(firstCard.right < secondCard.left)
                    assertEquals(assertNotNull(scene.text("12 999 ₽")).boundsInRoot.top, price.top, 1f)
                } else {
                    assertTrue(firstCard.bottom < secondCard.top)
                }
                scene.click(product.visual.displayName)
                assertEquals(product, selected)
                assertNotNull(scene.text("12 999 ₽"))
                scene.assertTextFits()
                scene.save("shop-catalog-$width-${(scale*100).toInt()}")
            }
        }
    }

    @OptIn(InternalComposeUiApi::class)
    @Test fun catalogueAlignsSingleAndMultiplePhotosAndKeepsTheDiscountAccessible() {
        val single = product.copy(visual = product.visual.copy(displayName = "Куртка",
            imageUrl = listOf("", "file:///test/jacket.png")), price = ShopItem.Price("990", null, null),
            options = listOf(ShopItem.Option("size", "Размер", "S"), ShopItem.Option("color", "Цвет", "Чёрный")))
        val gallery = product.copy(id = "gallery", visual = product.visual.copy(displayName = "Бафф",
            imageUrl = listOf("file:///test/red.png", " ", "file:///test/blue.png")),
            price = ShopItem.Price("504", "630", 20))
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            var selected: ShopItem? = null
            ImageComposeScene(520, 800, density = Density(1f, 1.6f)) {
                SauceTheme(colors, darkTheme = colors != LightSauceColors) {
                    SauceEffectsProvider(SauceEffects.Minimal) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ShopItemCard(Modifier.weight(1f), single) { selected = it }
                            ShopItemCard(Modifier.weight(1f), gallery) { selected = it }
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                fun top(label: String) = assertNotNull(scene.text(label)).boundsInRoot.top
                assertEquals(top("Куртка"), top("Бафф"), .5f)
                assertTrue(top("Размер S · Чёрный") in top("Куртка")..top("990 ₽"))
                assertEquals(top("990 ₽"), top("504 ₽"), .5f)
                assertTrue(top("−20%") < top("Бафф"))
                assertNotNull(scene.text("630 ₽"))
                assertEquals(1, scene.nodes().count {
                    it.config.getOrNull(SemanticsProperties.StateDescription) == "Фото 1 из 2"
                })
                val card = scene.button("Бафф")
                assertTrue(card.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                assertEquals(gallery, selected)
                scene.assertTextFits()
            }
        }
    }

    @Test fun openingShopSearchFocusesTheQueryAndKeepsClearAccessible() {
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            val events = mutableListOf<ShopSearchStore.Intent>()
            val component = object : ShopSearchComponent {
                override val state = MutableStateFlow(ShopSearchStore.State())
                override fun obtainEvent(intent: ShopSearchStore.Intent) { events += intent }
            }
            ImageComposeScene(390, 750, density = Density(1f, 1.5f)) {
                SauceTheme(colors, darkTheme = colors != LightSauceColors) {
                    SauceEffectsProvider(SauceEffects.Minimal) { ShopSearchScreen(component = component) }
                }
            }.use { scene ->
                scene.settle()
                fun field() = scene.nodes().single { it.config.contains(SemanticsProperties.EditableText) }
                assertTrue(field().config[SemanticsProperties.Focused])
                assertNotNull(scene.text("Поиск по магазину"))
                component.state.value = ShopSearchStore.State(query = "MOAX")
                scene.settle()
                assertTrue(field().config[SemanticsProperties.Focused])
                val clear = scene.clickable(assertNotNull(scene.label("Очистить поиск")))
                assertTrue(clear.config[SemanticsActions.OnClick].action!!.invoke())
                assertEquals(ShopSearchStore.Intent.OnClearQuery, events.last())
                scene.assertTextFits()
            }
        }
    }

    @Test fun catalogueOnlyShowsTheSkeletonBeforeItsFirstProduct() {
        val idle = LoadState.NotLoading(false)
        for (dark in listOf(false, true)) {
            val pages = MutableStateFlow(PagingData.from(emptyList<ShopItem>(), LoadStates(LoadState.Loading, idle, idle)))
            ImageComposeScene(width = 390, height = 900, density = Density(1f, if (dark) 2f else 1f)) {
                Palette(dark) { ShopItemsContent(items = pages.collectAsLazyPagingItems(), onClickItem = {}) }
            }.use { scene ->
                scene.render(time).close()
                time += 100_000_000L
                scene.render(time).close()
                assertNull(scene.label("Загрузка товаров"))
                scene.settle()
                assertNotNull(scene.label("Загрузка товаров"))
                scene.save("catalogue-loading-$dark")
                for (states in listOf(LoadStates(LoadState.Loading, idle, idle), LoadStates(idle, idle, LoadState.Loading))) {
                    pages.value = PagingData.from(listOf(product), states)
                    scene.settle()
                    assertNull(scene.label("Загрузка товаров"))
                    assertNotNull(scene.text(product.visual.displayName))
                }
            }
        }
    }

    @Test fun catalogueShowsRefreshAndAppendErrorsAlongsideLoadedProducts() {
        val failure = LoadState.Error(IllegalStateException("Request failed"))
        val idle = LoadState.NotLoading(false)
        val loadFailures = listOf(LoadStates(failure, idle, idle), LoadStates(idle, idle, failure))

        for (states in loadFailures) {
            val flow = flowOf(PagingData.from(listOf(product), sourceLoadStates = states))
            ImageComposeScene(width = 360, height = 900) {
                Palette(false) { ShopItemsContent(items = flow.collectAsLazyPagingItems(), onClickItem = {}) }
            }.use { scene ->
                scene.settle()
                assertNotNull(scene.text(product.visual.displayName))
                assertNotNull(scene.text("Произошла ошибка. Попробуйте ещё раз."))
                assertNotNull(scene.text("Повторить"))
            }
        }
    }

    @Test fun productSkipsEmptyTabsCurrentRecommendationAndRedundantChoices() {
        val idle = LoadState.NotLoading(true)
        val ready = LoadStates(LoadState.NotLoading(false), idle, idle)
        for ((dark, scale) in listOf(false to 1f, true to 2f)) {
            val item = FakeItem()
            val cart = FakeProductCart()
            val current = product.copy(
                visual = product.visual.copy(description = "<p>&nbsp;<br></p>"),
                options = product.options + ShopItem.Option("color", "Цвет", "Черный"),
            )
            val paging = MutableStateFlow(PagingData.from(listOf(current), sourceLoadStates = ready))
            item.state.value = item.state.value.copy(isLoading = false, shopItem = current,
                shopItemOptions = listOf(ShopExtraOptions("Вкус/Цвет", listOf(
                    ShopExtraOptions.OptionValue(current.id, "Черный", true)
                ))), similarProducts = paging)
            ImageComposeScene(width = 390, height = 1800, density = Density(1f, scale)) {
                Palette(dark) {
                    CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                        ShopItemPageScreen(item, cart)
                    }
                }
            }.use { scene ->
                scene.settle()
                assertNotNull(scene.text("Вкус/Цвет"))
                assertNull(scene.text("Цвет"))
                val color = assertNotNull(scene.text("Черный"))
                assertFalse(generateSequence(color) { it.parent }.any { it.config.contains(SemanticsActions.OnClick) })
                assertNull(scene.text("Описание"))
                assertNotNull(scene.text("Полиэстер"))
                assertNull(scene.text("Похожие товары"))
                val other = product.copy(id = "another", visual = product.visual.copy(displayName = "Другой товар"))
                paging.value = PagingData.from(listOf(current, other), sourceLoadStates = ready)
                scene.settle()
                assertNotNull(scene.text("Похожие товары"))
                scene.click("Другой товар")
                assertEquals(ShopItemPageStore.Intent.OnClickProduct(other), item.events.single())
                item.state.value = item.state.value.copy(shopItem = current.copy(options = emptyList()), shopItemOptions = emptyList())
                scene.settle()
                assertNull(scene.text("Характеристики"))
                item.state.value = item.state.value.copy(shopItemOptions = listOf(
                    ShopExtraOptions("Размер", listOf(ShopExtraOptions.OptionValue("other-size", "M", false)))
                ))
                scene.settle()
                scene.click("M")
                assertEquals(ShopItemPageStore.Intent.OnClickOption("other-size"), item.events.last())
            }
        }
    }

    @Test fun productLoadingVariantsAndStockKeepCartActionsSafe() {
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            val item = FakeItem()
            val cart = FakeProductCart()
            ImageComposeScene(width = 390, height = 1200, density = Density(1f, scale)) {
                Palette(dark) { ShopItemPageScreen(item, cart) }
            }.use { scene ->
                scene.settle(); assertNotNull(scene.label("Загрузка товара"))
                item.state.value = item.state.value.copy(isLoading = false, shopItem = product,
                    shopItemOptions = listOf(ShopExtraOptions("Размер", listOf(ShopExtraOptions.OptionValue("s", "S", true), ShopExtraOptions.OptionValue("m", "M", false)))))
                scene.settle(); assertNull(scene.label("Загрузка товара"))
                scene.click("В корзину"); assertEquals(1, cart.added)
                scene.click("M"); assertEquals<List<ShopItemPageStore.Intent>>(listOf(ShopItemPageStore.Intent.OnClickOption("m")), item.events)
                item.state.value = item.state.value.copy(isLoading = true)
                scene.settle(); assertTrue(scene.button("В корзину").config.contains(SemanticsProperties.Disabled))
                item.state.value = item.state.value.copy(isLoading = false, shopItem = product.copy(quantity = 0))
                scene.settle(); assertTrue(scene.button("Нет в наличии").config.contains(SemanticsProperties.Disabled))
                cart.state.value = ShopCartPageComponent.State.InCart("2", 2, false)
                scene.settle(); assertTrue(scene.clickable(scene.label("Увеличить количество")!!).config.contains(SemanticsProperties.Disabled))
                scene.click("В корзине"); assertEquals(1, cart.opened)
                assertTrue(scene.clickable(scene.label("Уменьшить количество")!!).config[SemanticsActions.OnClick].action!!.invoke())
                assertEquals(1, cart.removed)
                scene.assertTextFits()
                scene.save("shop-product-${if(dark) "dark" else "light"}-${(scale*100).toInt()}")
            }
        }
    }

    @Test fun cartKeepsCallbacksAndEmptyCartDoesNotOfferCheckout() {
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            val cart = FakeCart()
            ImageComposeScene(width = 320, height = 1200, density = Density(1f, scale)) {
                Palette(dark) { ShopCartScreen(component = cart) }
            }.use { scene ->
                scene.settle(); scene.click("Продолжить покупки"); assertEquals(listOf("back"), cart.events)
                assertNull(scene.text("Оформить заказ"))
                cart.state.value = ShopCartStore.State(items = listOf(ShopItemCart(product, 2)), isAvailable = true)
                scene.settle(); scene.click(product.visual.displayName)
                assertTrue(scene.clickable(scene.label("Уменьшить количество")!!).config[SemanticsActions.OnClick].action!!.invoke())
                scene.click("Оформить заказ")
                assertEquals(listOf("back", "item", "decrease", "order"), cart.events)
                scene.assertTextFits()
                scene.save("shop-cart-${if(dark) "dark" else "light"}-${(scale*100).toInt()}")
            }
        }
    }

    @Test fun cartCheckoutStaysPinnedWhileScrollingAndChangingTheCart() {
        val items = List(8) { index -> ShopItemCart(product.copy(id = "cart-$index",
            visual = product.visual.copy(displayName = "Товар $index")), 1) }
        for (width in listOf(320, 390, 800)) for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            val cart = FakeCart().apply { state.value = ShopCartStore.State(items = items, isAvailable = true) }
            ImageComposeScene(width, 900, density = Density(1f, scale)) {
                Palette(dark) { ShopCartScreen(component = cart) }
            }.use { scene ->
                scene.settle()
                val initial = scene.button("Оформить заказ").boundsInRoot
                assertTrue(initial.top > 700f && initial.bottom <= 900f, "Checkout must be visible at the bottom before scrolling")
                assertTrue(initial.height >= 48f)
                fun scroll(y: Float) {
                    assertTrue(scene.nodes().single { it.config.contains(SemanticsProperties.VerticalScrollAxisRange) }
                        .config[SemanticsActions.ScrollBy].action!!.invoke(0f, y))
                    scene.settle()
                }
                scroll(650f)
                assertEquals(initial, scene.button("Оформить заказ").boundsInRoot, "Scrolling must not move checkout")
                scroll(10000f)
                assertTrue(scene.nodes().single { it.config.contains(SemanticsProperties.VerticalScrollAxisRange) }
                    .config[SemanticsActions.ScrollToIndex].action!!.invoke(items.lastIndex))
                scene.settle()
                assertEquals(initial, scene.button("Оформить заказ").boundsInRoot)
                val lastCard = scene.button(items.last().item.visual.displayName)
                assertEquals(lastCard.size.height.toFloat(), lastCard.boundsInRoot.height, .5f, "The last item must be fully visible after scrolling to the end: width=$width scale=$scale bounds=${lastCard.boundsInRoot} position=${lastCard.positionInRoot}")
                assertTrue(lastCard.boundsInRoot.bottom <= initial.top, "The last item must be reachable above the footer")
                scene.click("Оформить заказ"); assertEquals(listOf("order"), cart.events)
                cart.state.value = cart.state.value.copy(items = items.take(1)); scene.settle()
                assertEquals(initial, scene.button("Оформить заказ").boundsInRoot, "Removing rows must not move checkout")
                cart.state.value = cart.state.value.copy(isAvailable = false); scene.settle()
                val auth = scene.button("Войти для оформления")
                assertEquals(initial.bottom, auth.boundsInRoot.bottom, .5f)
                scene.click("Войти для оформления"); assertEquals(listOf("order", "auth"), cart.events)
                cart.state.value = cart.state.value.copy(items = emptyList()); scene.settle()
                assertNull(scene.text("Оформить заказ")); assertNull(scene.text("Войти для оформления"))
                assertNotNull(scene.text("Продолжить покупки"))
            }
        }
    }

    @Test fun shortFilterViewportScrollsBothPriceEditorsAndActionsIntoView() {
        for (sidePanel in listOf(false, true)) for (scale in listOf(1f, 1.4f, 2f)) {
            val filter = FakeFilter(ShopFilterStore.State())
            ImageComposeScene(width = 375, height = 190, density = Density(1f, scale)) {
                Palette(false) { ShopFilterScreen(component = filter, sidePanel = sidePanel, onClickApplyFilter = {}) }
            }.use { scene ->
                scene.settle()
                for (label in listOf("До, ₽", "От, ₽")) {
                    val field = assertNotNull(scene.label(label))
                    assertTrue(field.config[SemanticsActions.RequestFocus].action!!.invoke())
                    repeat(2) { scene.settle() }
                    val focused = assertNotNull(scene.label(label))
                    assertEquals(true, focused.config.getOrNull(SemanticsProperties.Focused))
                    assertEquals(focused.size.height.toFloat(), focused.boundsInRoot.height, 1f, "Clipped $label at $scale")
                }
                val scroll = scene.nodes().single { it.config.contains(SemanticsProperties.VerticalScrollAxisRange) }
                assertTrue(scroll.config[SemanticsActions.ScrollBy].action!!.invoke(0f, 20_000f))
                scene.settle()
                assertTrue(scene.button("Сбросить").boundsInRoot.height >= 48f)
            }
        }
    }

    @Test fun focusedPriceFieldScrollsClearOfPinnedButtons() {
        for ((dark, scale) in listOf(false to 1.5f, true to 2f)) {
            val filter = FakeFilter(ShopFilterStore.State())
            ImageComposeScene(width = 390, height = 440, density = Density(1f, scale)) {
                Palette(dark) {
                    CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                        ShopFilterScreen(component = filter, onClickApplyFilter = {})
                    }
                }
            }.use { scene ->
                scene.settle()
                val footer = scene.button("Применить").boundsInRoot
                for (label in listOf("До, ₽", "От, ₽")) {
                    val field = assertNotNull(scene.label(label))
                    assertTrue(field.config[SemanticsActions.RequestFocus].action!!.invoke())
                    scene.settle()
                    val focused = assertNotNull(scene.label(label))
                    assertEquals(true, focused.config.getOrNull(SemanticsProperties.Focused))
                    assertTrue(focused.boundsInRoot.height >= 56f, "Clipped $label at $scale")
                    assertTrue(focused.boundsInRoot.bottom < footer.top)
                    assertEquals(footer, scene.button("Применить").boundsInRoot)
                }
            }
        }
    }

    @Test fun filtersKeepCallbacksAndRejectOversizedPriceWithoutCrashing() {
        val option = ShopOptionInfo.Value("Очень длинное название размера", "size", "size-xl")
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            val filter = FakeFilter(ShopFilterStore.State(options = listOf(ShopOptionInfo(true, "Размер", "size", listOf(option)))))
            ImageComposeScene(width = 320, height = 1400, density = Density(1f, scale)) {
                Palette(dark) { ShopFilterScreen(component = filter, onClickApplyFilter = {}) }
            }.use { scene ->
                scene.settle()
                val min = scene.nodes().first { "От, ₽" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() && it.config.contains(SemanticsActions.SetText) }
                assertTrue(min.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString("9".repeat(100))))
                scene.settle()
                assertTrue(filter.events.isEmpty())
                assertTrue(min.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString("1234")))
                scene.settle()
                scene.click(option.name); scene.click("Применить"); scene.click("Сбросить")
                assertEquals(listOf(ShopFilterStore.Intent.OnUpdatePrice(true, "1234"), ShopFilterStore.Intent.OnClickOption(option),
                    ShopFilterStore.Intent.OnClickApplyFilter, ShopFilterStore.Intent.OnClickResetFilter), filter.events)
                scene.assertTextFits()
                scene.save("shop-filter-${if(dark) "dark" else "light"}-${(scale*100).toInt()}")
            }
        }
    }

    @OptIn(InternalComposeUiApi::class)
    @Test fun filterActionsStayPinnedWhileOptionsScroll() {
        val options = (1..18).map { index ->
            val group = "group-$index"
            ShopOptionInfo(true, "Параметр $index", group, listOf(ShopOptionInfo.Value("Вариант $index", group, "value-$index")))
        }
        for (sidePanel in listOf(false, true)) for ((dark, scale) in listOf(false to 1f, true to 2f)) {
            val filter = FakeFilter(ShopFilterStore.State(options = options))
            ImageComposeScene(width = 390, height = 760, density = Density(1f, scale),
                coroutineContext = StandardTestDispatcher()) {
                Palette(dark) {
                    CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                        ShopFilterScreen(component = filter, sidePanel = sidePanel, onClickApplyFilter = {})
                    }
                }
            }.use { scene ->
                scene.settle()
                val applyBounds = scene.button("Применить").boundsInRoot
                val resetBounds = scene.button("Сбросить").boundsInRoot
                val scroll = scene.nodes().single { it.config.contains(SemanticsProperties.VerticalScrollAxisRange) }
                assertTrue(scroll.boundsInRoot.bottom <= minOf(applyBounds.top, resetBounds.top))
                assertEquals(744f, maxOf(applyBounds.bottom, resetBounds.bottom), 1f)
                val lastOption = options.last().values.single().name
                assertTrue(scene.text(lastOption)?.boundsInRoot?.isEmpty != false)
                assertTrue(scroll.config[SemanticsActions.ScrollBy].action!!.invoke(0f, 20_000f))
                scene.settle()
                assertFalse(assertNotNull(scene.text(lastOption)).boundsInRoot.isEmpty)
                assertEquals(applyBounds, scene.button("Применить").boundsInRoot)
                assertEquals(resetBounds, scene.button("Сбросить").boundsInRoot)
                val apply = scene.button("Применить")
                assertTrue(apply.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                assertEquals(listOf<ShopFilterStore.Intent>(ShopFilterStore.Intent.OnClickApplyFilter), filter.events)
            }
        }
    }

    @Test fun checkoutPreservesDeliveryPaymentAndBusyStates() {
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            val order = FakeOrder(product)
            ImageComposeScene(width = 320, height = 1400, density = Density(1f, scale)) {
                Palette(dark) { ShopCreateOrderScreen(component = order) }
            }.use { scene ->
                scene.settle()
                assertNull(scene.text("Наличными"), "Cash is unavailable for delivery")
                scene.click("Самовывоз")
                assertEquals(ShopCreateOrderStore.Intent.ShopOrderOptionsIntent.OnClickChangeDeliveryType(ShopDeliveryType.Pickup), order.events.last())
                order.state.value = order.state.value.copy(deliveryType = order.state.value.deliveryType.copy(selectedOption = ShopDeliveryType.Pickup))
                scene.settle(); scene.click("Наличными")
                assertEquals(ShopCreateOrderStore.Intent.ShopOrderOptionsIntent.OnClickChangePaymentType(ShopPaymentType.Cache), order.events.last())
                val button = scene.button("Оформить")
                val bounds = button.boundsInRoot
                assertEquals(288f, bounds.width, 1f)
                assertFalse(button.config.contains(SemanticsProperties.Disabled))
                scene.click("Оформить")
                assertEquals(ShopCreateOrderStore.Intent.ShopCreateOrderIntent.OnClickCreateOrder, order.events.last())
                order.state.value = order.state.value.copy(shopCreateOrderState = order.state.value.shopCreateOrderState.copy(isLoading = true))
                scene.settle()
                assertTrue(scene.button("Оформить").config.contains(SemanticsProperties.Disabled))
                assertEquals(bounds, scene.button("Оформить").boundsInRoot)
                scene.assertTextFits()
                scene.save("shop-checkout-${if(dark) "dark" else "light"}-${(scale*100).toInt()}")
            }
        }
    }

    @Test fun catalogueSearchActionsRemainSeparateAndAccessibleForLongQueries() {
        val events = mutableListOf<String>()
        ImageComposeScene(width = 320, height = 260, density = Density(1f, 2f)) {
            Palette(false) { ShopSearchBar(query = "Длинный поисковый запрос товара для осеннего сезона", isShowFilter = true,
                onClickBack = { events += "back" }, onClickSearchPanel = { events += "search" },
                onClickFilter = { events += "filter" }, onBrushClicked = { events += "clear" }) }
        }.use { scene ->
            scene.settle()
            assertTrue(scene.clickable(scene.label("Назад")!!).config[SemanticsActions.OnClick].action!!.invoke())
            scene.click("Длинный поисковый запрос товара для осеннего сезона")
            assertTrue(scene.clickable(scene.label("Очистить поиск")!!).config[SemanticsActions.OnClick].action!!.invoke())
            assertTrue(scene.clickable(scene.label("Фильтры")!!).config[SemanticsActions.OnClick].action!!.invoke())
            assertEquals(listOf("back", "search", "clear", "filter"), events)
            scene.assertTextFits()
        }
    }

    @Test fun ordersKeepCachedContentAndStatusFollowsUpdatedData() {
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            val orders = mutableStateOf(emptyList<ShopUserOrder>())
            val loading = mutableStateOf(true)
            val error = mutableStateOf<SauceError?>(null)
            var retries = 0
            ImageComposeScene(width = 320, height = 1400, density = Density(1f, scale)) {
                Palette(dark) { ShopUserOrdersContent(isLoading = loading.value, isSuccess = !loading.value,
                    error = error.value, items = orders.value, onClickGoBack = {}, onClickRetry = { retries++ }) }
            }.use { scene ->
                scene.settle(); assertNotNull(scene.label("Загрузка заказов"))
                orders.value = listOf(ShopUserOrder(ShopOrder("12 999", ShopOrderStatus.Pending, id = 42,
                    internalId = "test", paidOnline = false, createAt = "17 октября 2026", paymentMethod = ShopPaymentType.Online,
                    shippingMethod = ShopDeliveryType.Pickup), emptyList()))
                loading.value = false
                scene.settle(); assertNull(scene.label("Загрузка заказов"))
                assertNotNull(scene.text("В ожидании"))
                orders.value = orders.value.map { it.copy(order = it.order.copy(status = ShopOrderStatus.Completed)) }
                scene.settle(); assertNotNull(scene.text("Завершён")); assertNull(scene.text("В ожидании"))
                loading.value = true; scene.settle()
                assertNull(scene.label("Загрузка заказов")); assertNotNull(scene.text("№ 42"))
                val failedRefresh = with(ShopUserOrdersReducer) {
                    ShopUserOrdersStore.State(isLoading = true, items = orders.value)
                        .reduce(ShopUserOrdersStore.Message.Error(SauceError.Connection(Exception("offline"))))
                }
                loading.value = failedRefresh.isLoading
                orders.value = failedRefresh.items
                error.value = failedRefresh.sauceError
                scene.settle()
                assertNotNull(scene.text("№ 42")); scene.click("Повторить попытку"); assertEquals(1, retries)
                scene.assertTextFits()
                scene.save("shop-orders-${if(dark) "dark" else "light"}-${(scale*100).toInt()}")
            }
        }
    }

    @OptIn(InternalComposeUiApi::class)
    @Test fun catalogueCartKeepsItsPositionDuringLoadingAndRefresh() {
        val noLoad = LoadState.NotLoading(false)
        val loading = LoadStates(LoadState.Loading, noLoad, noLoad)
        val ready = LoadStates(noLoad, noLoad, noLoad)
        for ((dark, scale) in listOf(false to 1f, true to 2f)) {
            val catalogue = FakeCatalogue()
            val paging = MutableStateFlow(PagingData.from(emptyList<ShopItem>(), sourceLoadStates = loading))
            catalogue.state.value = catalogue.state.value.copy(shopItems = paging)
            val filter = FakeFilter(ShopFilterStore.State(isLoading = true))
            var opened = 0
            val cart = object : ShopCartCatalogComponent {
                override val state = MutableStateFlow<ShopCartCatalogComponent.State>(ShopCartCatalogComponent.State.Expanded("2 290", 1))
                override fun onClickCart() { opened++ }
            }
            val viewport = NavigationViewport()
            var viewportCoordinates: LayoutCoordinates? = null
            var navigationOverlap = 96
            ImageComposeScene(width = 390, height = 840, density = Density(1f, scale),
                coroutineContext = StandardTestDispatcher()) {
                Palette(dark) {
                    Box(Modifier.fillMaxSize().onGloballyPositioned {
                        viewportCoordinates = it
                        viewport.update(it, navigationOverlap)
                    }) {
                        CompositionLocalProvider(
                            LocalNavigationViewport provides viewport,
                            LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) },
                        ) {
                            ShopCatalogScreen(catalogComponent = catalogue, cartComponent = cart, filterComponent = filter)
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                assertNull(scene.label("Корзина"), "The cart must stay clear of the outgoing bottom dock")

                navigationOverlap = 0
                viewport.update(checkNotNull(viewportCoordinates), navigationOverlap)
                scene.settle()
                fun cartAction() = scene.clickable(assertNotNull(scene.label("Корзина")))
                val initial = cartAction().boundsInRoot
                cart.state.value = ShopCartCatalogComponent.State.Expanded("2 290", 2)
                scene.settle()
                assertNotNull(scene.text("2"))
                assertEquals(initial, cartAction().boundsInRoot)
                assertEquals(824f, initial.bottom, .5f)
                assertEquals(374f, initial.right, .5f)
                assertNull(scene.text(product.visual.displayName))

                paging.value = PagingData.from(listOf(product), sourceLoadStates = ready)
                scene.settle()
                assertNotNull(scene.text(product.visual.displayName))
                assertEquals(initial, cartAction().boundsInRoot)
                paging.value = PagingData.from(listOf(product), sourceLoadStates = loading)
                scene.settle()
                assertNotNull(scene.text(product.visual.displayName))
                assertEquals(initial, cartAction().boundsInRoot)

                val button = cartAction()
                assertTrue(button.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                assertEquals(1, opened)
                assertEquals(initial, cartAction().boundsInRoot)

                paging.value = PagingData.from(List(10) { index ->
                    product.copy(id = "item-$index", price = ShopItem.Price("${100 + index}", null, null))
                }, sourceLoadStates = ready)
                scene.settle()
                val grid = scene.nodes().single { it.config.contains(SemanticsProperties.VerticalScrollAxisRange) }
                assertTrue(grid.config[SemanticsActions.ScrollBy].action!!.invoke(0f, 20_000f))
                scene.settle()
                val lastPrice = assertNotNull(scene.text("109 ₽")).boundsInRoot
                assertTrue(lastPrice.height > 0 && lastPrice.bottom < initial.top, "Last price overlaps the cart")
                assertEquals(initial, cartAction().boundsInRoot)

                scene.pointerClick(scene.clickable(assertNotNull(scene.label("Фильтры"))))
                assertNull(scene.label("Корзина"))
                scene.pointerClick(scene.clickable(assertNotNull(scene.label("Закрыть фильтры"))))
                assertEquals(initial, cartAction().boundsInRoot)
            }
        }
    }

    @Test fun filterDrawerCanCloseAndReopenWithoutLeavingTheCatalogue() {
        val catalogue = FakeCatalogue()
        val cart = object : ShopCartCatalogComponent {
            override val state = MutableStateFlow<ShopCartCatalogComponent.State>(ShopCartCatalogComponent.State.Empty)
            override fun onClickCart() {}
        }
        val filter = FakeFilter(ShopFilterStore.State())
        ImageComposeScene(width = 390, height = 1000) {
            Palette(false) { ShopCatalogScreen(catalogComponent = catalogue, cartComponent = cart, filterComponent = filter) }
        }.use { scene ->
            scene.settle()
            repeat(3) {
                assertTrue(scene.clickable(scene.label("Фильтры")!!).config[SemanticsActions.OnClick].action!!.invoke())
                scene.settle()
                assertTrue(catalogue.state.value.isShowFilter)
                assertTrue(scene.nodes().filter { it.config.contains(SemanticsProperties.EditableText) }
                    .none { it.config.getOrNull(SemanticsProperties.Focused) == true },
                    "Opening or reopening filters must not focus a price field")
                val min = scene.nodes().first { "От, ₽" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() && it.config.contains(SemanticsActions.SetText) }
                scene.pointerClick(min)
                assertTrue(scene.nodes().any { it.config.contains(SemanticsProperties.EditableText) && it.config.getOrNull(SemanticsProperties.Focused) == true },
                    "The price field must still accept focus after a tap")
                val close = scene.clickable(scene.label("Закрыть фильтры")!!)
                assertTrue(close.boundsInRoot.left >= 0 && close.boundsInRoot.right <= 390)
                assertTrue(close.config[SemanticsActions.OnClick].action!!.invoke())
                scene.settle()
                assertFalse(catalogue.state.value.isShowFilter)
            }
            assertEquals(6, catalogue.events.count { it == ShopCatalogStore.Intent.OnClickFilter })
            assertFalse(catalogue.events.contains(ShopCatalogStore.Intent.OnClickGoBack))
        }
    }

    @OptIn(InternalComposeUiApi::class)
    @Test fun wideFiltersKeepTheCatalogueVisibleAndEscapeClosesThePanel() {
        for (dark in listOf(false, true)) {
            val catalogue = FakeCatalogue()
            val cart = object : ShopCartCatalogComponent {
                override val state = MutableStateFlow<ShopCartCatalogComponent.State>(ShopCartCatalogComponent.State.Empty)
                override fun onClickCart() {}
            }
            val filter = FakeFilter(ShopFilterStore.State())
            ImageComposeScene(1024, 1000, density = Density(1f, 2f),
                coroutineContext = StandardTestDispatcher()) {
                Palette(dark) {
                    CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                        ShopCatalogScreen(catalogComponent = catalogue, cartComponent = cart, filterComponent = filter)
                    }
                }
            }.use { scene ->
                fun press(key: Key) {
                    scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyDown))
                    scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyUp))
                    scene.settle()
                }
                scene.settle()
                press(Key.Slash)
                assertEquals(ShopCatalogStore.Intent.OnClickSearch, catalogue.events.single())
                val filterButton = scene.clickable(assertNotNull(scene.label("Фильтры")))
                assertTrue(filterButton.config[SemanticsActions.OnClick].action?.invoke() == true)
                scene.settle()
                val close = scene.clickable(assertNotNull(scene.label("Закрыть фильтры")))
                assertEquals(48, close.size.width)
                val results = assertNotNull(scene.text("Товары не найдены"))
                assertTrue(results.boundsInRoot.right < close.boundsInRoot.left)
                assertTrue(close.config[SemanticsActions.RequestFocus].action?.invoke() == true)
                scene.settle()
                assertTrue(scene.label("Закрыть фильтры")?.config?.getOrNull(SemanticsProperties.Focused) == true)
                press(Key.Escape)
                assertFalse(catalogue.state.value.isShowFilter)
                assertNull(scene.label("Закрыть фильтры"))
            }
        }
    }

    @Test fun loadingFiltersDoNotBlockCatalogueBackOrDrawerClose() {
        val catalogue = FakeCatalogue()
        val cart = object : ShopCartCatalogComponent {
            override val state = MutableStateFlow<ShopCartCatalogComponent.State>(ShopCartCatalogComponent.State.Empty)
            override fun onClickCart() {}
        }
        val filter = FakeFilter(ShopFilterStore.State(isLoading = true))
        ImageComposeScene(width = 390, height = 1000) {
            Palette(false) { ShopCatalogScreen(catalogComponent = catalogue, cartComponent = cart, filterComponent = filter) }
        }.use { scene ->
            scene.settle()
            scene.pointerClick(scene.clickable(assertNotNull(scene.label("Назад"))))
            assertEquals(ShopCatalogStore.Intent.OnClickGoBack, catalogue.events.single())

            scene.pointerClick(scene.clickable(assertNotNull(scene.label("Фильтры"))))
            assertTrue(catalogue.state.value.isShowFilter)
            assertNotNull(scene.label("Загрузка фильтров"))
            scene.pointerClick(scene.clickable(assertNotNull(scene.label("Закрыть фильтры"))))
            assertFalse(catalogue.state.value.isShowFilter)
            assertTrue(filter.events.isEmpty())
        }
    }

    @Test fun leavingTheCatalogueCancelsFilterPreload() {
        val lifecycle = LifecycleRegistry().apply { create() }
        var cancelled = false
        val repository = object : ShopFilterRepository {
            override suspend fun filter(): Result<List<ShopCategoryItem>> = try {
                awaitCancellation()
            } finally {
                cancelled = true
            }

            override suspend fun options(catalogId: Int): Result<Pair<List<ShopOptionInfo>, ShopFilterPrice>> =
                error("Options must wait for categories")
        }
        val component = ShopFilterComponentBase(
            componentContext = DefaultComponentContext(lifecycle),
            store = ShopFilterStoreFactory(DefaultStoreFactory(), repository).create(),
            output = object : ShopFilterComponent.Output {
                override fun goBack() = error("Filter must not navigate on cancellation")
                override fun applyFilter(result: ShopFilterResult) = error("Filter must not apply on cancellation")
            },
        )
        assertTrue(component.state.value.isLoading)
        lifecycle.destroy()
        assertTrue(cancelled)
    }

    @Test fun systemBackClosesFilterBeforeParentNavigationAndUnregistersOnDestroy() {
        val dispatcher = BackDispatcher()
        val lifecycle = LifecycleRegistry().apply { create() }
        val catalogue = FakeCatalogue()
        var parentBack = 0
        var closed = 0
        bindShopFilterBackHandler(dispatcher, lifecycle, catalogue.state) {
            closed++
            catalogue.state.value = catalogue.state.value.copy(isShowFilter = false)
        }
        dispatcher.register(BackCallback { parentBack++ })
        dispatcher.back(); assertEquals(1, parentBack)
        catalogue.state.value = catalogue.state.value.copy(isShowFilter = true)
        dispatcher.back(); assertEquals(1, closed); assertEquals(1, parentBack)
        dispatcher.back(); assertEquals(2, parentBack)
        catalogue.state.value = catalogue.state.value.copy(isShowFilter = true)
        lifecycle.destroy()
        dispatcher.back(); assertEquals(3, parentBack); assertEquals(1, closed)
    }

    private class FakeCatalogue : ShopCatalogComponent {
        override val state = MutableStateFlow(ShopCatalogStore.State(flowOf(PagingData.empty(
            sourceLoadStates = LoadStates(LoadState.NotLoading(false), LoadState.NotLoading(false), LoadState.NotLoading(false))))))
        override val listener = object : BottomBarVisibilityListener { override fun show() {}; override fun hide() {} }
        val events = mutableListOf<ShopCatalogStore.Intent>()
        override fun obtainEvent(intent: ShopCatalogStore.Intent) {
            events += intent
            if (intent == ShopCatalogStore.Intent.OnClickFilter) state.value = state.value.copy(isShowFilter = !state.value.isShowFilter)
        }
    }

    private class FakeItem : ShopItemPageComponent {
        override val state = MutableStateFlow(ShopItemPageStore.State(isLoading = true, shopItem = null, shopItemOptions = emptyList(), similarProducts = flowOf(PagingData.empty())))
        val events = mutableListOf<ShopItemPageStore.Intent>()
        override fun obtainEvent(intent: ShopItemPageStore.Intent) { events += intent }
    }
    private class FakeProductCart : ShopCartPageComponent {
        override val state = MutableStateFlow<ShopCartPageComponent.State>(ShopCartPageComponent.State.Empty)
        var added = 0; var removed = 0; var opened = 0
        override fun updateItem(shopItemCart: ShopItemCart) {}
        override fun onClickAddToCart() { added++ }
        override fun onClickRemove() { removed++ }
        override fun onClickCart() { opened++ }
    }
    private class FakeCart : ShopCartComponent {
        override val state = MutableStateFlow(ShopCartStore.State())
        val events = mutableListOf<String>()
        override fun onClickIncrease(item: ShopItemCart) { events += "increase" }
        override fun onClickDecrease(item: ShopItemCart) { events += "decrease" }
        override fun onClickDelete(item: ShopItemCart) { events += "delete" }
        override fun onClickShopCartItem(item: ShopItemCart) { events += "item" }
        override fun onClickGoBack() { events += "back" }
        override fun onClickCreateOrder() { events += "order" }
        override fun onClickGoAuth() { events += "auth" }
    }
    private class FakeFilter(initial: ShopFilterStore.State) : ShopFilterComponent {
        override val state = MutableStateFlow(initial)
        val events = mutableListOf<ShopFilterStore.Intent>()
        override fun obtainEvent(intent: ShopFilterStore.Intent) { events += intent }
    }
    private class FakeOrder(product: ShopItem) : ShopCreateOrderComponent {
        override val state = MutableStateFlow(ShopCreateOrderStore.DEFAULT_SHOP_ORDER_STATE.let { it.copy(
            shopCreateOrderState = it.shopCreateOrderState.copy(isAvailable = true),
            shopOrderPrice = ShopOrderPrice(25998, 6000, 2),
            shopOrderItems = listOf(ShopItemCart(product, 2)),
            shopOrderResultItems = listOf(ShopItemOrderResult(ShopItemCart(product, 2), true, null)),
            shopRecipientState = it.shopRecipientState.copy(currentShopRecipient = ShopRecipient("Анна Иванова", "79991234567"))) })
        val events = mutableListOf<ShopCreateOrderStore.Intent>()
        override fun obtainEvent(intent: ShopCreateOrderStore.Intent) { events += intent }
    }
    @Composable private fun Palette(dark: Boolean, content: @Composable () -> Unit) {
        val c = sauceColors(dark)
        SauceTheme(darkTheme = dark, materialColors = c.material.copy(primary = c.surface, secondary = c.action,
            tertiary = c.textPrimary, primaryContainer = c.surfaceRaised, outline = c.textMuted), content = content)
    }
    private var time = System.nanoTime()
    private fun ImageComposeScene.settle() { repeat(14) { time += 100_000_000L; render(time).close() } }
    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }
    private fun ImageComposeScene.text(s: String) = nodes().firstOrNull { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == s } }
    private fun ImageComposeScene.label(s: String) = nodes().firstOrNull { s in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
    private fun ImageComposeScene.clickable(n: SemanticsNode): SemanticsNode = if (n.config.contains(SemanticsActions.OnClick)) n else clickable(checkNotNull(n.parent))
    private fun ImageComposeScene.button(s: String) = clickable(checkNotNull(text(s)) { "Missing: $s" })
    private fun ImageComposeScene.click(s: String) {
        assertTrue(button(s).config[SemanticsActions.OnClick].action!!.invoke())
        settle()
    }
    private fun ImageComposeScene.pointerClick(n: SemanticsNode) {
        sendPointerEvent(PointerEventType.Press, n.boundsInRoot.center); sendPointerEvent(PointerEventType.Release, n.boundsInRoot.center); settle()
    }
    private fun ImageComposeScene.assertTextFits() {
        nodes().filter { !it.config.contains(SemanticsProperties.EditableText) }.forEach { n ->
            val layouts = mutableListOf<TextLayoutResult>()
            val getTextLayout = n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action ?: return@forEach
            if (!getTextLayout(layouts)) return@forEach
            layouts.filter { it.layoutInput.overflow != TextOverflow.Ellipsis }.forEach {
                assertFalse(it.didOverflowHeight, "Clipped vertically: ${it.layoutInput.text}")
                for (line in 0 until it.lineCount) assertTrue(it.getLineRight(line) <= it.size.width + 0.5f,
                    "Clipped horizontally: ${it.layoutInput.text}, width=${it.size.width}, right=${it.getLineRight(line)}, left=${it.getLineLeft(line)}, scale=${it.layoutInput.density.fontScale}")
            }
        }
    }
    private fun ImageComposeScene.save(name: String) { time += 100_000_000L; render(time).use { img -> img.encodeToData()!!.use {
        File("build/design-system/$name.png").apply { parentFile.mkdirs(); writeBytes(it.bytes) }
    } } }
}
