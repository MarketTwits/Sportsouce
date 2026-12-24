package com.markettwits.sportsouce.review

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.mutableStateOf
import com.markettwits.sportsouce.review.review.presentation.components.content.deferActualStarts
import com.markettwits.sportsouce.review.review.presentation.components.content.reviewReady
import com.markettwits.sportsouce.review.review.presentation.components.content.shouldDeferReviewTail
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.*
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.pause
import com.arkivanov.essenty.lifecycle.resume
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceEffectsProvider
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.sauceColors
import com.markettwits.sportsouce.news.common.model.NewsItem
import com.markettwits.sportsouce.news.news_list.components.NewsItemCard
import com.markettwits.sportsouce.review.review.domain.Review
import com.markettwits.sportsouce.review.review.domain.ReviewPhotoAlbum
import com.markettwits.sportsouce.review.review.presentation.ReviewDestination
import com.markettwits.sportsouce.review.review.presentation.component.ReviewComponent
import com.markettwits.sportsouce.review.review.presentation.components.review_menu.ReviewMenu
import com.markettwits.sportsouce.review.review.presentation.components.review_menu.ReviewShortcut
import com.markettwits.sportsouce.review.review.presentation.components.review_menu.reviewShortcuts
import com.markettwits.sportsouce.review.review.presentation.screen.ReviewScreen
import com.markettwits.sportsouce.review.review.presentation.store.ReviewStore
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import java.io.File
import kotlin.test.*
import kotlinx.coroutines.flow.MutableStateFlow

@OptIn(ExperimentalComposeUiApi::class)
class ReviewScreenDesignTest {
    private val news = NewsItem(1, "Открыта регистрация на осенний забег", "",
        "<p>Приглашаем участников на старт. Дистанции для новичков и опытных спортсменов. Подробности и программа на сайте.</p>".repeat(6),
        "", "", emptyList())
    private val start = StartsListItem(315, "Кросс трейл Альбатрос", "", "20 сентября 2026", StartsListItem.StatusCode(3, ""),
        "", "albatros", "Новосибирск", false, "6 км, 12 км", views = 0)

    @Test
    fun startupWaitsForFirstRowButCompletesOnEmptyOrError() {
        assertFalse(reviewReady(hasLoaded = false, failed = false, splitFrame = false))
        assertFalse(reviewReady(hasLoaded = true, failed = false, splitFrame = true))
        assertTrue(reviewReady(hasLoaded = true, failed = false, splitFrame = false))
        assertTrue(reviewReady(hasLoaded = false, failed = true, splitFrame = false))
    }

    @Test
    fun shortPlaceholderDoesNotStartAlbumImagesUntilTheFeedIsReady() {
        val top = LazyListState()
        assertTrue(shouldDeferReviewTail(initialLoading = true, splitFrame = false, scroll = top))
        assertTrue(shouldDeferReviewTail(initialLoading = false, splitFrame = true, scroll = top))
        assertFalse(shouldDeferReviewTail(initialLoading = false, splitFrame = false, scroll = top))
        for (restored in listOf(LazyListState(0, 1), LazyListState(1, 0))) {
            assertFalse(shouldDeferReviewTail(initialLoading = true, splitFrame = false, scroll = restored))
        }
    }

    @Test
    fun onlyFirstCombinedResponseAtTopDefersStartsForAFrame() {
        for ((emptyAtEntry, bothReady, offset) in listOf(
            Triple(true, true, 0), Triple(false, true, 0),
            Triple(true, false, 0), Triple(true, true, 12),
        )) {
            val empty = mutableStateOf(emptyAtEntry)
            val scroll = LazyListState(firstVisibleItemScrollOffset = offset)
            val observed = mutableListOf<Boolean>()
            ImageComposeScene(390, 620, density = Density(1f)) {
                val defer = deferActualStarts(empty.value, !empty.value && bothReady, scroll)
                androidx.compose.runtime.SideEffect { observed += defer }
            }.use { scene ->
                scene.settle()
                assertFalse(observed.last())
                empty.value = false
                scene.settle()
                assertEquals(emptyAtEntry && bothReady && offset == 0, observed.contains(true))
                assertFalse(observed.last())
                observed.clear()
                empty.value = true
                scene.settle()
                empty.value = false
                scene.settle()
                assertFalse(observed.contains(true))
            }
        }
    }

    @Test
    fun actualRowsAreLazyAndKeepAdaptiveColumns() {
        for ((width, columns) in listOf(390 to 1, 720 to 2, 1080 to 3)) {
            val component = FakeReviewComponent()
            val cards = (1..12).map { start.copy(id = it, name = "Старт $it", slug = "race-$it") }
            component.value.value = ReviewStore.State(hasLoaded = true, review = Review(actualStarts = cards))
            ImageComposeScene(width, 620, density = Density(1f)) {
                Palette(width == 390) { ReviewScreen(component, notification = {}) }
            }.use { scene ->
                scene.settle()
                assertTrue(scene.nodes().any { it.config.getOrNull(SemanticsProperties.TestTag) == "review_actual" })
                val titles = scene.nodes().filter { node ->
                    node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text.startsWith("Старт ") }
                }
                assertTrue(titles.size in columns until cards.size, "Only visible rows should be composed")
                val first = scene.text("Старт 1").boundsInRoot.top
                assertEquals(columns, titles.count { it.boundsInRoot.top == first })
                val list = scene.nodes().first { it.config.contains(SemanticsActions.ScrollToIndex) }
                assertTrue(list.config[SemanticsActions.ScrollToIndex].action!!.invoke(2 + 12 / columns - 1))
                scene.settle()
                assertNotNull(scene.text("Старт 12"))
            }
        }
    }

    @Test
    fun shortcutIconsShareTheThemeAccentOnLegibleTilesInEachPalette() {
        val palettes = listOf(sauceColors(false), sauceColors(true), DeepBlackSauceColors)
        for (colors in palettes) for (effects in listOf(SauceEffects.Full, SauceEffects.Minimal)) {
            val accent = colors.action
            ImageComposeScene(780, 192, density = Density(2f)) {
                SauceTheme(colors = colors, darkTheme = colors != palettes.first()) {
                    SauceEffectsProvider(effects) {
                        Column(Modifier.fillMaxSize().background(colors.background)) { ReviewMenu {} }
                    }
                }
            }.use { scene ->
                scene.settle()
                scene.render(time + 1).use { frame ->
                    val pixels = frame.toComposeImageBitmap().toPixelMap()
                    reviewShortcuts.forEach { shortcut ->
                        val bounds = scene.clickableForText(shortcut.title).boundsInRoot
                        val x = bounds.center.x.toInt()
                        val y = bounds.top.toInt()
                        val iconPainted = (y + 24 until y + 72).any { row ->
                            (x - 24 until x + 24).any { col -> pixels[col, row].toArgb() == accent.toArgb() }
                        }
                        assertTrue(iconPainted, shortcut.title)
                        val fg = accent.luminance()
                        val bg = pixels[x, y + 80].luminance()
                        assertTrue((maxOf(fg, bg) + .05f) / (minOf(fg, bg) + .05f) >= 3f, shortcut.title)
                    }
                }
                scene.save("review-monochrome-" + palettes.indexOf(colors) + "-" + effects.name)
            }
        }
    }

    @OptIn(InternalComposeUiApi::class)
    @Test
    fun shortcutsReflowWithoutClippingAndKeepTheirDestinationsWhenReordered() {
        val extra = listOf(
            ReviewShortcut(ReviewDestination.Sales, "Акции", SauceIcons.Tag),
            ReviewShortcut(ReviewDestination.Merch, "Мерч", SauceIcons.ShoppingBag),
        )
        for ((width, count, scale) in listOf(
            Triple(390, 5, 1f), Triple(350, 6, 1f), Triple(390, 7, 1f),
            Triple(900, 7, 1f), Triple(320, 7, 2f),
        )) {
            val items = (reviewShortcuts + extra).take(count).reversed()
            val opened = mutableListOf<ReviewDestination>()
            ImageComposeScene(width, 900, density = Density(1f, scale)) {
                SauceTheme(colors = DeepBlackSauceColors, darkTheme = true) {
                    SauceEffectsProvider(SauceEffects.Minimal) {
                        Column(Modifier.fillMaxSize().background(DeepBlackSauceColors.background)) {
                            ReviewMenu(items = items, onClick = { opened += it })
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                val bounds = items.map { item ->
                    val layouts = mutableListOf<TextLayoutResult>()
                    assertTrue(scene.text(item.title).config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts))
                    val label = layouts.single()
                    assertFalse(label.hasVisualOverflow, "$width: ${item.title}")
                    val button = scene.clickableForText(item.title)
                    assertEquals(Role.Button, button.config[SemanticsProperties.Role])
                    button.boundsInRoot.also {
                        assertTrue(it.left >= 0 && it.right <= width && it.width >= 48 && it.height >= 48, "$width: $it")
                    }
                }
                val rows = bounds.groupBy { it.top }.values
                rows.forEach { row ->
                    assertTrue(row.zipWithNext().all { (left, right) -> left.right <= right.left })
                }
                if (scale == 1f) {
                    val expected = when {
                        width == 900 || count == 5 -> listOf(count)
                        count == 6 -> listOf(3, 3)
                        else -> listOf(4, 3)
                    }
                    assertEquals(expected, rows.map { it.size })
                }
                val target = items.first()
                assertTrue(scene.clickableForText(target.title).config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                assertTrue(scene.clickableForText(target.title).config[SemanticsProperties.Focused])
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                scene.settle()
                assertEquals(listOf(target.destination), opened)
                scene.save("review-shortcuts-$width-$count")
            }
        }
    }

    @Test
    fun loadingKeepsMenuUsableAndRefreshPreservesContentWithoutSkeletons() {
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) for (width in listOf(320, 390)) {
            val component = FakeReviewComponent()
            val feedback = mutableListOf<HapticFeedbackType>()
            val haptics = object : HapticFeedback {
                override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                    feedback += hapticFeedbackType
                }
            }
            ImageComposeScene(width = width, height = 1400, density = Density(1f, scale)) {
                CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                    Palette(dark) { ReviewScreen(component, notification = {}) }
                }
            }.use { scene ->
                scene.advanceFrames(2)
                assertTrue(scene.loadingLabels().isEmpty())
                val initialMenuTop = scene.clickableForText("Популярные").boundsInRoot.top
                scene.settle()
                assertEquals(initialMenuTop, scene.clickableForText("Популярные").boundsInRoot.top, 2f)
                assertEquals(setOf("Загрузка новостей", "Загрузка актуальных стартов"), scene.loadingLabels())
                val menuTop = scene.clickableForText("Популярные").boundsInRoot.top
                for (title in listOf("Популярные", "Новости", "Клуб", "Фотоархив", "Магазин")) {
                    val button = scene.clickableForText(title)
                    assertTrue(button.size.height >= 48)
                    assertTrue(button.config[SemanticsActions.OnClick].action!!.invoke())
                }
                assertEquals(
                    listOf(ReviewDestination.Popular, ReviewDestination.News, ReviewDestination.Club,
                        ReviewDestination.Albums, ReviewDestination.Shop),
                    component.events.filterIsInstance<ReviewStore.Intent.OnClickMenu>().map { it.item },
                )
                assertEquals(List(5) { HapticFeedbackType.TextHandleMove }, feedback)
                scene.save("review-loading-${if (dark) "dark" else "light"}-$width-${(scale * 100).toInt()}")

                component.value.value = ReviewStore.State(review = Review(news = listOf(news), actualStarts = listOf(start)))
                scene.settle()
                assertTrue(scene.loadingLabels().isEmpty())
                assertEquals(menuTop, scene.clickableForText("Популярные").boundsInRoot.top, 2f,
                    "News skeleton must reserve the loaded text height at font scale $scale")
                assertTrue(scene.clickableForText(news.title).config[SemanticsActions.OnClick].action!!.invoke())
                assertEquals(news, component.events.filterIsInstance<ReviewStore.Intent.OnClickNews>().single().news)
                scene.save("review-loaded-${if (dark) "dark" else "light"}-$width-${(scale * 100).toInt()}")

                component.value.value = component.value.value.copy(isLoading = true)
                scene.settle()
                assertTrue(scene.loadingLabels().isEmpty(), "Refresh must retain cached content")
                assertNotNull(scene.text(news.title))
                component.value.value = ReviewStore.State()
                scene.settle()
                assertTrue(scene.loadingLabels().isEmpty(), "A finished empty response must not keep shimmering")
                assertNotNull(scene.text("Магазин"))
            }
        }
    }

    @Test
    fun newsDescriptionEndsWithEllipsisOnSecondLineAndGrowsWithFontScale() {
        for (scale in listOf(1f, 2f)) {
            ImageComposeScene(width = 300, height = 500, density = Density(1f, scale)) {
                Palette(false) {
                    val formattedNews = news.copy(fullDescription = news.fullDescription.replace("Приглашаем", "<strong>Приглашаем</strong>"))
                    NewsItemCard(newsInfo = formattedNews, cardWidth = 240.dp, onClick = {})
                }
            }.use { scene ->
                scene.settle()
                val description = scene.nodes().single { node ->
                    node.config.getOrNull(SemanticsProperties.Text)?.singleOrNull()
                        ?.text?.startsWith("Приглашаем") == true
                }
                val fullText = description.config[SemanticsProperties.Text].single().text
                val layouts = mutableListOf<TextLayoutResult>()
                assertTrue(description.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts) == true)
                val body = layouts.single()
                scene.save("news-ellipsis-${(scale * 100).toInt()}")
                assertEquals(2, body.lineCount)
                assertEquals(FontWeight.Normal, body.layoutInput.style.fontWeight)
                val firstWordWeight = body.layoutInput.text.spanStyles.last { it.start == 0 && it.item.fontWeight != null }
                assertEquals(FontWeight.Normal, firstWordWeight.item.fontWeight)
                assertEquals(TextOverflow.Ellipsis, body.layoutInput.overflow)
                val renderedEnd = body.getLineEnd(1, visibleEnd = true)
                assertTrue(renderedEnd in 1 until fullText.length)
                assertEquals(fullText.substring(0, renderedEnd), body.layoutInput.text.text)
                assertTrue(body.getLineBottom(1) <= body.size.height + 0.5f, "Both lines must fit at large font scale")
            }
        }
    }

    @Test
    fun globalFailureTakesPriorityAndAlbumRetryOnlyAppearsAfterReviewLoads() {
        val albumError = "Не удалось загрузить альбомы"
        val albumTitle = "Фото со стартов"
        val retry = "Повторить"
        val failure = SauceError.Connection(IllegalStateException("offline"))
        for (dark in listOf(false, true)) {
            val component = FakeReviewComponent()
            ImageComposeScene(390, 900, density = Density(1f)) {
                Palette(dark) { ReviewScreen(component, notification = {}) }
            }.use { scene ->
                fun render(state: ReviewStore.State): List<String> {
                    component.value.value = state
                    scene.settle()
                    return scene.nodes().flatMap { node ->
                        node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
                    }
                }
                val pending = ReviewStore.State(isLoading = true, photoAlbumsFailed = true)
                assertFalse(albumError in render(pending))
                val offline = ReviewStore.State(error = failure, photoAlbumsFailed = true)
                val messages = render(offline)
                assertFalse("Популярные" in messages)
                assertTrue("Сообщить об ошибке" in messages)
                assertFalse(albumTitle in messages)
                assertFalse(albumError in messages)
                assertEquals(1, messages.count { it == retry })
                assertTrue(scene.clickableForText(retry).config[SemanticsActions.OnClick].action!!.invoke())
                assertEquals(ReviewStore.Intent.Launch(true), component.events.single())
                assertFalse(albumTitle in render(ReviewStore.State(error = failure, photoAlbumsLoading = true)))

                val cached = ReviewPhotoAlbum(27, "Юрманка трейл", "Фото", "17 октября 2026", 448, "")
                assertTrue(cached.startName in render(offline.copy(photoAlbums = listOf(cached))))
                val partial = render(ReviewStore.State(hasLoaded = true, photoAlbumsFailed = true))
                assertFalse(retry in partial)
                assertTrue(albumError in partial)
                assertTrue(scene.clickableForText(albumError).config[SemanticsActions.OnClick].action!!.invoke())
                assertEquals(ReviewStore.Intent.OnRetryPhotoAlbums, component.events.last())
            }
        }
    }

    @Test
    fun retryKeepsTheFullErrorInPlaceWithoutFlashingFeedOrSkeletons() {
        val offline = ReviewStore.State(error = SauceError.Connection(IllegalStateException("offline")))
        val palettes = listOf(sauceColors(false), sauceColors(true), DeepBlackSauceColors)
        for ((index, colors) in palettes.withIndex()) {
            val component = FakeReviewComponent()
            component.value.value = offline
            val scale = if (index == 2) 1.6f else 1f
            ImageComposeScene(390, 900, density = Density(1f, scale)) {
                SauceTheme(colors, darkTheme = index != 0) {
                    SauceEffectsProvider(if (index == 2) SauceEffects.Minimal else SauceEffects.Full) {
                        ReviewScreen(component, notification = {})
                    }
                }
            }.use { scene ->
                scene.settle()
                val retry = scene.clickableForText("Повторить")
                val bounds = retry.boundsInRoot
                assertEquals(195f, bounds.center.x, 2f)
                assertTrue(bounds.center.y > 450f)
                assertTrue(retry.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.save("review-offline-$index")
                component.value.value = offline.copy(isLoading = true, isRefreshing = true, photoAlbumsLoading = true)
                repeat(8) {
                    scene.advanceFrames(1)
                    assertEquals(bounds, scene.clickableForText("Повторить").boundsInRoot)
                    assertTrue(scene.loadingLabels().isEmpty())
                    assertFalse(scene.nodes().any { node ->
                        node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == "Популярные" }
                    })
                }
                assertTrue(scene.clickableForText("Повторить").config.contains(SemanticsProperties.Disabled))
                component.value.value = offline
                scene.settle()
                assertFalse(scene.clickableForText("Повторить").config.contains(SemanticsProperties.Disabled))
                component.value.value = ReviewStore.State(hasLoaded = true, review = Review(news = listOf(news)))
                scene.settle()
                assertNotNull(scene.text(news.title))
                assertNotNull(scene.text("Популярные"))
            }
        }
    }

    @Test
    fun newsPagerSurvivesLoadingAndShrinkingToOnePage() {
        val component = FakeReviewComponent()
        val second = news.copy(id = 2, title = "Следующий старт")
        ImageComposeScene(390, 950, density = Density(1f, 1.4f)) {
            Palette(true) { ReviewScreen(component, notification = {}) }
        }.use { scene ->
            scene.settle()
            val menuTop = scene.clickableForText("Популярные").boundsInRoot.top
            assertTrue("Загрузка новостей" in scene.loadingLabels())
            component.value.value = ReviewStore.State(review = Review(news = listOf(news, second)))
            scene.settle()
            val firstX = scene.text(news.title).boundsInRoot.left
            component.lifecycle.resume()
            scene.advanceFrames(75)
            assertEquals(firstX, scene.text(second.title).boundsInRoot.left, 1f)
            component.value.value = ReviewStore.State(review = Review(news = listOf(news)))
            scene.settle()
            assertEquals(firstX, scene.text(news.title).boundsInRoot.left, 1f)
            assertEquals(menuTop, scene.clickableForText("Популярные").boundsInRoot.top, 2f)
            assertTrue(scene.loadingLabels().isEmpty())
            component.lifecycle.pause()
        }
    }

    @Test
    fun carouselAdvancesAfterSixAndAHalfSecondsOnlyWhileReviewIsActive() {
        val second = news.copy(id = 2, title = "Следующий старт")
        val component = FakeReviewComponent()
        component.value.value = ReviewStore.State(review = Review(news = listOf(news, second)))
        ImageComposeScene(width = 390, height = 800, density = Density(1f)) {
            Palette(false) { ReviewScreen(component, notification = {}) }
        }.use { scene ->
            scene.advanceFrames(80)
            val startX = scene.text(news.title).boundsInRoot.left

            component.lifecycle.resume()
            scene.advanceFrames(63)
            assertEquals(startX, scene.text(news.title).boundsInRoot.left, 1f)
            scene.advanceFrames(10)
            assertEquals(startX, scene.text(second.title).boundsInRoot.left, 1f)

            component.lifecycle.pause()
            scene.advanceFrames(80)
            assertEquals(startX, scene.text(second.title).boundsInRoot.left, 1f)
            component.lifecycle.resume()
            scene.advanceFrames(73)
            assertEquals(startX, scene.text(news.title).boundsInRoot.left, 1f)
        }
    }

    @Composable
    private fun Palette(dark: Boolean, content: @Composable () -> Unit) {
        val colors = sauceColors(dark)
        SauceTheme(darkTheme = dark, materialColors = colors.material.copy(primary = colors.surface, secondary = colors.action,
            tertiary = colors.textPrimary, primaryContainer = colors.surfaceRaised, outline = colors.textMuted)) {
            Box(Modifier.fillMaxSize().background(colors.background)) { content() }
        }
    }

    private class FakeReviewComponent : ReviewComponent {
        override val lifecycle = LifecycleRegistry()
        override val value = MutableStateFlow(ReviewStore.State(isLoading = true))
        val events = mutableListOf<ReviewStore.Intent>()
        override fun obtainEvent(event: ReviewStore.Intent) { events += event }
    }
    private var time = System.nanoTime()
    private fun ImageComposeScene.settle() = advanceFrames(12)
    private fun ImageComposeScene.advanceFrames(count: Int) {
        repeat(count) { time += 100_000_000L; render(time).close() }
    }
    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }
    private fun ImageComposeScene.text(value: String) = nodes().single { node ->
        node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == value }
    }
    private fun ImageComposeScene.clickableForText(value: String): SemanticsNode {
        var node = text(value)
        while (!node.config.contains(SemanticsActions.OnClick)) node = checkNotNull(node.parent)
        return node
    }
    private fun ImageComposeScene.loadingLabels() = nodes().filter {
        it.config.contains(SemanticsProperties.ProgressBarRangeInfo)
    }.flatMap { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }.toSet()
    private fun ImageComposeScene.save(name: String) {
        time += 100_000_000L
        render(time).use { image -> image.encodeToData()!!.use { data ->
            File("build/design-system/$name.png").apply { parentFile.mkdirs(); writeBytes(data.bytes) }
        } }
    }
}
