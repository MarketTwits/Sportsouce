package com.markettwits.sportsouce.news.news_list.components

import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.news.common.model.NewsItem
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class NewsFeedLoadingTest {
    @Test
    fun headlineStartsBelowTheSameCoverInBothStates() {
        val article = NewsItem(1, "Забег", "", "Регистрация открыта", "", "12 декабря", emptyList())
        for ((width, font) in listOf(200 to 1f, 340 to 2f, 420 to 1f)) for (dark in listOf(false, true)) {
            var loaded by mutableStateOf(false)
            ImageComposeScene(width, 940, density = Density(1f, font)) {
                SauceTheme(darkTheme = dark) {
                    if (loaded) NewsFeedItemCard(newsInfo = article, badgeText = "Спорт", onClick = {})
                    else NewsFeedItemShimmer()
                }
            }.use { scene ->
                var time = System.nanoTime()
                fun settle() = repeat(8) { time += 100_000_000L; scene.render(time).close() }
                fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
                fun nodes() = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
                settle()
                val height = (width / if (width < 220) 1.2f else 1.5f).roundToInt()
                assertTrue(nodes().any { it.size.width == width && it.size.height == height })
                assertTrue(nodes().none { it.config.contains(SemanticsActions.OnClick) })
                loaded = true
                settle()
                val headline = nodes().first { node ->
                    node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == article.title }
                }
                assertEquals(height + 10f, headline.positionInRoot.y, 1f)
            }
        }
    }
}
