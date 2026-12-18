package com.markettwits.sportsouce.shop.cart.presentation.catalog.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.markettwits.core_ui.items.theme.*
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class ShopCartCatalogButtonTest {
    @Test
    fun badgeReservesSpaceBesidePriceAtEveryCountAndFontSize() {
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            for (scale in listOf(1f, 2f)) {
                var count by mutableIntStateOf(1)
                var clicks = 0
                ImageComposeScene(288, 120, density = Density(1f, scale)) {
                    SauceTheme(colors, darkTheme = colors != LightSauceColors) {
                        Box { ShopCartCatalogButton(price = "2 290", count = count) { clicks++ } }
                    }
                }.use { scene ->
                    var time = System.nanoTime()
                    fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
                    for ((amount, label) in listOf(1 to "1", 27 to "27", 110 to "99+")) {
                        count = amount
                        repeat(12) {
                            scene.render(time.also { time += 20_000_000L }).close()
                            val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
                            fun text(value: String) = nodes.first { node ->
                                node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == value }
                            }.boundsInRoot
                            val button = nodes.first { it.config.contains(SemanticsActions.OnClick) }
                            val badge = text(label)
                            val price = text("2 290 ₽")
                            assertTrue(badge.right < price.left && badge.top > button.boundsInRoot.top)
                            assertTrue(badge.width > 0 && badge.height > 0)
                            assertTrue(button.config.contains(SemanticsActions.RequestFocus))
                            if (it == 11) assertTrue(button.config[SemanticsActions.OnClick].action!!.invoke())
                        }
                    }
                    assertEquals(3, clicks)
                }
            }
        }
    }
}
