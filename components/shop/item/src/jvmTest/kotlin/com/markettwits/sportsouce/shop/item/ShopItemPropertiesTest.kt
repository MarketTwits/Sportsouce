package com.markettwits.sportsouce.shop.item

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.shop.domain.model.ShopItem
import com.markettwits.sportsouce.shop.item.domain.models.ShopExtraOptions
import com.markettwits.sportsouce.shop.item.presentation.components.ShopItemDescriptionOrOptions
import com.markettwits.sportsouce.shop.item.presentation.components.shopItemProperties
import kotlin.test.Test
import kotlin.test.assertEquals

class ShopItemPropertiesTest {
    private fun fixed(title: String, value: String) =
        ShopExtraOptions(title, listOf(ShopExtraOptions.OptionValue("1", value, true)))

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun rendersTheBuffPropertiesOnceInRowAndStackedLayouts() {
        val variants = listOf(fixed("Размер", "OS"), fixed("Пол", "Унисекс"))
        val options = listOf(ShopItem.Option("1", "Рисунок", "Абстракция"), ShopItem.Option("2", "пол", "Унисекс"))
        fun labels(node: SemanticsNode): List<String> =
            node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + node.children.flatMap(::labels)
        for (scale in listOf(1f, 2f)) {
            ImageComposeScene(414, 896, density = Density(1f, scale)) {
                SauceTheme { ShopItemDescriptionOrOptions("", options, variants) }
            }.use { scene ->
                scene.render(System.nanoTime()).close()
                assertEquals(
                    listOf("Характеристики", "Размер", "OS", "Пол", "Унисекс", "Рисунок", "Абстракция"),
                    scene.semanticsOwners.flatMap { labels(it.unmergedRootSemanticsNode) },
                )
            }
        }
    }

    @Test
    fun fixedVariantsWinOverRepeatedPropertiesIncludingCompoundTitles() {
        val variants = listOf(fixed("Пол", "Унисекс"), fixed("Вкус / Цвет", "Тёмно-синий"))
        val options = listOf(
            ShopItem.Option("1", "пол", " Унисекс "),
            ShopItem.Option("2", " ЦВЕТ", "тёмно-синий"),
            ShopItem.Option("3", "Цвет", "Белый"),
        )
        assertEquals(
            listOf("Пол" to "Унисекс", "Вкус / Цвет" to "Тёмно-синий", "Цвет" to "Белый"),
            shopItemProperties(options, variants),
        )
    }

    @Test
    fun deduplicatesWithinEachSourceAndKeepsOriginalLabelsAndDifferentValues() {
        val variants = listOf(fixed("Размер", "OS"), fixed("размер", "os"))
        val options = listOf(
            ShopItem.Option("1", "Пол", "Унисекс"),
            ShopItem.Option("2", "пол", "Унисекс"),
            ShopItem.Option("3", "Основной цвет", "Ярко-синий"),
            ShopItem.Option("4", "основной\u00a0  цвет", "ЯРКО-СИНИЙ"),
            ShopItem.Option("5", "Пол", "Женский"),
            ShopItem.Option("6", "Рисунок", " "),
        )
        assertEquals(
            listOf("Размер" to "OS", "Пол" to "Унисекс", "Основной цвет" to "Ярко-синий", "Пол" to "Женский"),
            shopItemProperties(options, variants),
        )
    }
}
