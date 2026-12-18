package com.markettwits.sportsouce.news.news_list.components

import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.news.common.model.NewsItem
import com.markettwits.sportsouce.news.news_event.component.NewsEventComponent
import com.markettwits.sportsouce.news.news_event.components.NewsEventContent
import com.markettwits.sportsouce.news.news_event.components.articleBody
import com.markettwits.sportsouce.news.news_event.screen.NewsEventScreen
import com.markettwits.sportsouce.news.news_event.store.NewsEventStore
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle
import dev.chrisbanes.haze.glass.GlassAccessibilitySettings
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.MutableStateFlow

@OptIn(ExperimentalComposeUiApi::class)
class NewsFeedLoadingTest {
    @Test
    fun articleTintIsLocalAndDisappearsWithTheCover() {
        val file = File.createTempFile("news-cover", ".png")
        try {
            val red = BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB)
            red.setRGB(0, 0, 32, 32, IntArray(1024) { 0xFFFF0000.toInt() }, 0, 32)
            ImageIO.write(red, "png", file)
            var article by mutableStateOf(NewsItem(1, "Старт", "", "Текст", file.toURI().toString(), "12 декабря", emptyList()))
            ImageComposeScene(320, 620) {
                SauceTheme(colors = LightSauceColors, darkTheme = false) { NewsEventContent(article) }
            }.use { scene ->
                var t = System.nanoTime()
                fun sample(y: Int) = scene.render(t.also { t += 100_000_000L }).use {
                    it.toComposeImageBitmap().toPixelMap()[4, y]
                }
                var header = sample(10)
                for (i in 1..100) {
                    if (header.red - header.green > .1f) break
                    Thread.sleep(10)
                    header = sample(10)
                }
                assertTrue(header.red - header.green > .1f)
                val page = sample(420)
                assertTrue(page.red - page.green < .05f)
                article = article.copy(imageUrl = "")
                repeat(3) { sample(10) }
                assertEquals(page, sample(10))
            }
        } finally { file.delete() }
    }

    @Test
    fun articleTintContinuesBehindTheToolbarAndScrollsAwayWithTheCover() {
        val file = File.createTempFile("news-header", ".png")
        try {
            val red = BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB)
            red.setRGB(0, 0, 32, 32, IntArray(1024) { 0xFFFF0000.toInt() }, 0, 32)
            ImageIO.write(red, "png", file)
            val news = NewsItem(1, "Старт", "", "<p>Анонс</p>".repeat(40),
                file.toURI().toString(), "12 декабря", emptyList())
            for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
                val component = object : NewsEventComponent {
                    override val state = MutableStateFlow(NewsEventStore.State(news = news))
                    override fun obtainEvent(intent: NewsEventStore.Intent) = Unit
                }
                ImageComposeScene(320, 620, density = Density(1f, 1.5f)) {
                    CompositionLocalProvider(LocalGlassAccessibilitySettings provides
                        GlassAccessibilitySettings(reduceTransparency = colors != DarkSauceColors)) {
                        SauceTheme(colors, darkTheme = colors != LightSauceColors) { NewsEventScreen(component) }
                    }
                }.use { scene ->
                    var time = System.nanoTime()
                    fun frame() = scene.render(time.also { time += 100_000_000L }).use {
                        it.toComposeImageBitmap().toPixelMap()
                    }
                    var pixels = frame()
                    fun coverTop() = (0 until pixels.height).firstOrNull { y ->
                        val pixel = pixels[160, y]
                        pixel.red > .95f && pixel.green < .05f
                    }
                    for (i in 1..100) {
                        if (coverTop() != null) break
                        Thread.sleep(10)
                        pixels = frame()
                    }
                    repeat(10) { pixels = frame() }
                    val tint = pixels[310, 80]
                    if (colors.imageBackdropTintEnabled) assertTrue(tint.red - tint.green > .1f)
                    else assertEquals(colors.background, tint)
                    for (y in 2..75) assertEquals(tint, pixels[310, y], "Visible edge at y=$y")
                    fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
                    val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
                    val title = nodes.first { it.config.contains(SemanticsProperties.Heading) }
                    val article = nodes.first { node ->
                        node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { "Анонс" in it.text }
                    }
                    fun toolbarTitles() = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
                        .filter { !it.config.contains(SemanticsProperties.Heading) && it.boundsInRoot.top < 56f }
                        .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }
                    assertTrue(news.title !in toolbarTitles())
                    val photo = checkNotNull(coverTop())
                    assertTrue(title.boundsInRoot.bottom < photo && photo < article.positionInRoot.y)
                    val scroll = nodes.first { it.config.contains(SemanticsActions.ScrollBy) }
                    assertTrue(scroll.config[SemanticsActions.ScrollBy].action!!.invoke(0f, 460f))
                    repeat(15) { pixels = frame() }
                    assertEquals(1, toolbarTitles().count { it == news.title })
                    assertEquals(colors.background, pixels[310, 80])
                    if (colors.imageBackdropTintEnabled) assertTrue(pixels[310, 8] != tint)
                    assertTrue(scroll.config[SemanticsActions.ScrollBy].action!!.invoke(0f, -460f))
                    repeat(15) { frame() }
                    assertTrue(news.title !in toolbarTitles())
                }
            }
        } finally { file.delete() }
    }

    @Test
    fun onlyACompleteRepeatedHeadlineIsRemoved() {
        val article = NewsItem(1, "Старт открыт", "", "", "", "", emptyList())
        val content = "<ul><li>5 км</li></ul><blockquote>До встречи</blockquote>"
        assertEquals(content, article.copy(fullDescription = "<p><strong>Старт&nbsp;открыт</strong></p>$content").articleBody())
        val spaced = "<p>Старт открыт</p><p><br></p><p>&nbsp;</p>$content"
        assertEquals(content, article.copy(fullDescription = spaced).articleBody())
        assertEquals(content, article.copy(fullDescription = "<p><br></p>$content").articleBody())
        assertEquals("", article.copy(fullDescription = "<p>Старт открыт</p><p><br></p>").articleBody())
        val link = "<p><a href='https://example.org'>Старт открыт</a></p>"
        assertEquals(link, article.copy(fullDescription = link).articleBody())
        assertEquals("Старт открыт сегодня", article.copy(fullDescription = "Старт открыт сегодня").articleBody())
    }

    @Test
    fun readingModeKeepsLongTitlesAndMetadataAtLargeFontSizes() {
        val article = NewsItem(1, "Очень длинное название старта ".repeat(4), "", "<p>Анонс</p>",
            "", "12 декабря", emptyList(), categoryName = "Информация к стартам")
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            val component = object : NewsEventComponent {
                override val state = MutableStateFlow(NewsEventStore.State(news = article))
                override fun obtainEvent(intent: NewsEventStore.Intent) = Unit
            }
            ImageComposeScene(320, 920, density = Density(1f, 2f)) {
                CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                    SauceTheme(colors, darkTheme = colors != LightSauceColors) { NewsEventScreen(component) }
                }
            }.use { scene ->
                repeat(6) { scene.render(System.nanoTime()).close() }
                fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
                val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
                val labels = nodes.flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }
                assertTrue(labels.containsAll(listOf(article.title, article.createData, article.categoryName!!)))
                fun textNode(text: String) = nodes.first { node ->
                    node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text.trim() == text.trim() }
                }
                val headline = textNode(article.title)
                val date = textNode(article.createData)
                val body = textNode("Анонс")
                assertTrue(headline.config.contains(SemanticsProperties.Heading))
                assertTrue(headline.positionInRoot.y + headline.size.height <= date.positionInRoot.y)
                assertTrue(date.positionInRoot.y + date.size.height < body.positionInRoot.y)
                assertTrue(nodes.any { it.config.contains(SemanticsActions.ScrollBy) })
                val back = nodes.first { "Назад" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
                assertTrue(generateSequence(back) { it.parent }.any { it.config.contains(SemanticsActions.RequestFocus) })
            }
        }
    }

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
