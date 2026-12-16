package com.markettwits.sportsouce.club

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.use
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Density
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.club.dashboard.domain.SubscriptionItems
import com.markettwits.sportsouce.club.subscription.screen.SubscriptionPricingContent
import com.markettwits.sportsouce.club.subscription.store.SubscriptionPricingStore
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class ClubPricingLayoutTest {
    @Test
    fun publicPricesKeepKopecksAndShareOnlyIdenticalNotesAcrossOffers() {
        val note = "Итоговую сумму уточнит клуб."
        val plan = subscriptionFixture.copy(name = "Персональная тренировка", description = "", canRegister = false,
            priceDependsOnCount = false, publicPriceInKopecks = 350050, priceNote = note)
        val single = plan.copy(id = 12, name = "Разовая тренировка", publicPriceInKopecks = 100000)
        val groups = listOf(
            SubscriptionItems("Бег", listOf(plan, single)),
            SubscriptionItems("Лыжи", listOf(plan.copy(priceNote = "Прокат включён"), single)),
        )
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            val large = colors == DeepBlackSauceColors
            val state = mutableStateOf(SubscriptionPricingStore.State(isLoading = true))
            ImageComposeScene(if (large) 320 else 390, 950, density = Density(1f, if (large) 1.6f else 1f)) {
                SauceTheme(colors = colors, darkTheme = colors != LightSauceColors) {
                    SauceEffectsProvider(SauceEffects.Minimal) {
                        SubscriptionPricingContent(state.value) { fail("Unexpected action $it") }
                    }
                }
            }.use { scene ->
                var clock = System.nanoTime()
                fun settle() = repeat(8) { clock += 100_000_000L; scene.render(clock).close() }
                fun nodes(): List<SemanticsNode> {
                    fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
                    return scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
                }
                fun text(value: String) = nodes().filter { node ->
                    node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == value }
                }
                fun loading() = nodes().any {
                    "Загрузка абонементов" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
                }

                settle()
                assertTrue(loading())
                state.value = state.value.copy(subscriptions = groups)
                settle()
                assertFalse(loading())
                fun choose(label: String) {
                    var chip = text(label).first()
                    while (!chip.config.contains(SemanticsActions.OnClick)) chip = checkNotNull(chip.parent)
                    assertTrue(chip.config[SemanticsActions.RequestFocus].action!!.invoke())
                    assertTrue(chip.config[SemanticsActions.OnClick].action!!.invoke())
                    settle()
                }
                assertEquals(2, text("Бег").size)
                assertEquals(2, text("Лыжи").size)
                assertTrue(text("Записаться").isEmpty())
                choose("Бег")
                assertEquals(1, text(note).size)
                val name = text(plan.name).single().boundsInRoot
                val price = text("3 500,50 ₽").single().boundsInRoot
                if (large) assertTrue(price.top >= name.bottom)
                else {
                    assertTrue(price.left >= name.right)
                    assertEquals(price.right, text("1 000 ₽").single().boundsInRoot.right, .5f)
                }
                choose("Лыжи")
                assertEquals(1, text("Прокат включён").size)
                assertEquals(1, text(note).size)
                state.value = state.value.copy(subscriptions = listOf(groups.first(), SubscriptionItems("Лыжи", listOf(single))))
                choose("Все")
                assertEquals(1, text(note).size)
                assertEquals(2, text("Лыжи").size)
            }
        }
    }
}
