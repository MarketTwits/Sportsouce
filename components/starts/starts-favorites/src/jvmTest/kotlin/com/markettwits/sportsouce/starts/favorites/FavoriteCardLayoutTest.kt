package com.markettwits.sportsouce.starts.favorites

import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.starts.favorites.presentation.components.FavoriteStartCard
import com.markettwits.sportsouce.starts.favorites.presentation.components.FavoritesEmptyCard
import com.markettwits.sportsouce.starts.favorites.presentation.components.StartsFavoritesContent
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle
import java.io.File
import kotlin.test.*
import com.markettwits.sportsouce.starts.favorites.presentation.component.StartsFavoritesComponent
import com.markettwits.sportsouce.starts.favorites.presentation.screen.FavoriteStartsScreen
import kotlinx.coroutines.flow.MutableStateFlow
import com.markettwits.sportsouce.starts.favorites.presentation.components.favoriteDistanceLabel
import com.markettwits.sportsouce.starts.favorites.presentation.store.StartsPopularReducer
import com.markettwits.sportsouce.starts.favorites.presentation.store.StartsPopularStore

@OptIn(ExperimentalComposeUiApi::class)
class FavoriteCardLayoutTest {
    @Test
    fun placeholdersKeepTheGridAndDisappearOnFirstDataEvenWhileRefreshing() {
        for ((width, font) in listOf(390 to 1f, 414 to 1.4f, 320 to 2f, 840 to 1f)) for (dark in listOf(false, true)) {
            var loaded by mutableStateOf(false)
            ImageComposeScene(width, 990, density = Density(1f, font)) {
                SauceTheme(darkTheme = dark) {
                    CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                        Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                            StartsFavoritesContent(
                                items = if (loaded) List(6) { start().copy(id = it, name = "Кросс $it", place = "Парк", distance = "5 км") } else emptyList(),
                                deletingStartIds = emptySet(), removedStartIds = emptySet(), isEmpty = false,
                                isLoading = true, isRefreshing = loaded,
                                onClick = {}, onFavoriteClick = {}, onAddToFavorites = {}, onRefresh = {},
                            )
                        }
                    }
                }
            }.use { scene ->
                fun loading() = scene.nodes().count {
                    "Загрузка избранного" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
                }
                scene.render(time).close()
                time += 100_000_000L
                scene.render(time).close()
                assertEquals(0, loading())
                scene.settle()
                fun cards() = scene.nodes().filter {
                    it.size.width >= 250 && it.size.height in 150..550 && it.positionInRoot.y > 0
                }.map { it.boundsInRoot }.distinct()
                assertEquals(1, loading())
                assertFalse(scene.nodes().any { it.config.contains(SemanticsActions.OnClick) })
                val before = cards().first()
                if (width == 414) {
                    assertTrue(scene.nodes().any { it.size.width == 120 && it.size.height == 157 },
                        "A larger system font must preserve the portrait poster")
                }
                scene.save("favorites-loading-$width-$dark")
                loaded = true
                if (width == 390) {
                    // A fade-in on the whole first page used to leave a blank grid after the shimmer.
                    repeat(2) { time += 16_000_000L; scene.render(time).close() }
                    val title = scene.text("Кросс 0").boundsInRoot
                    scene.render(time + 1L).use { frame ->
                        val pixels = frame.toComposeImageBitmap().toPixelMap()
                        assertTrue((title.left.toInt() until title.right.toInt()).any { x ->
                            (title.top.toInt() until title.bottom.toInt()).any { y ->
                                val green = pixels[x, y].green
                                if (dark) green > .65f else green < .45f
                            }
                        }, "The first title must be visible as soon as the placeholders have gone")
                    }
                }
                scene.settle()
                assertEquals(0, loading())
                scene.text("Кросс 0")
                val first = scene.nodes().first { it.config.contains(SemanticsActions.OnClick) && it.size.width >= 250 }
                assertEquals(before.left, first.boundsInRoot.left, 1f)
                assertEquals(before.top, first.boundsInRoot.top, 2f)
                assertEquals(before.width, first.boundsInRoot.width, 1f)
                assertEquals(before.height, first.boundsInRoot.height, 4f)
                val date = scene.text(start().date).boundsInRoot
                assertTrue(date.top >= scene.text("Кросс 0").boundsInRoot.bottom)
                assertTrue(scene.text("Парк").boundsInRoot.top >= date.bottom)
                assertTrue(scene.text("5 км").boundsInRoot.top >= scene.text("Парк").boundsInRoot.bottom)
                scene.save("favorites-loaded-$width-$dark")
                assertTrue(first.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                assertTrue(scene.nodes().any { it.config.getOrNull(SemanticsProperties.Focused) == true })
            }
        }
    }

    @Test
    fun favoriteRemoveLoadingAndRestoreKeepGeometryAndDoNotOpenTheCard() {
        var loading by mutableStateOf(false)
        var removed by mutableStateOf(false)
        var opens = 0
        var removes = 0
        var adds = 0
        ImageComposeScene(width = 390, height = 800) {
            SauceTheme {
                Box(Modifier.fillMaxSize().background(SauceTheme.colors.background).padding(16.dp)) {
                    FavoriteStartCard(start = start(), isDeleting = loading, isRemoved = removed,
                        onItemClick = { opens++ }, onFavoriteClick = { removes++ }, onAddToFavorites = { adds++ })
                }
            }
        }.use { scene ->
            scene.settle()
            val action = scene.action("Убрать из избранного")
            assertTrue(action.config.contains(SemanticsActions.RequestFocus))
            val first = action.boundsInRoot
            assertTrue(first.width >= 48f && first.height >= 48f)
            scene.tap(scene.action("Убрать из избранного")); scene.settle()
            assertEquals(1, removes); assertEquals(0, opens)
            loading = true; scene.settle()
            assertEquals(first, scene.action("Обновление избранного").boundsInRoot)
            scene.tap(scene.action("Обновление избранного")); scene.settle()
            assertEquals(1, removes); assertEquals(0, opens, "Disabled favorite control must absorb taps")
            loading = false; removed = true; scene.settle()
            assertEquals(first, scene.action("Добавить в избранное").boundsInRoot)
            scene.tap(scene.action("Добавить в избранное")); scene.settle()
            assertEquals(1, adds); assertEquals(0, opens)
            scene.tap(scene.text(start().name)); scene.settle()
            assertEquals(1, opens)
        }
    }

    @Test
    fun compactCardsFitLongContentAndLargeTextInBothThemes() {
        for (dark in listOf(false, true)) for (width in listOf(320, 390, 600)) for (scale in listOf(1f, 2f)) {
            val item = start().copy(name = "Открытие зимнего спортивного сезона Центрального округа Новосибирска",
                kindOfSports = listOf(StartsListItem.KindOfSport(1, "Лыжные гонки")),
                place = "Академгородок, лыжная база имени Алика Тульского", distance = "<b>5 км</b>, детский забег")
            ImageComposeScene(width = width, height = 1300, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize().background(SauceTheme.colors.background).padding(16.dp)) {
                        FavoriteStartCard(start = item, onItemClick = {}, onFavoriteClick = {}, onAddToFavorites = {})
                    }
                }
            }.use { scene ->
                scene.settle()
                val card = scene.nodes().first { it.config.contains(SemanticsActions.OnClick) }
                if (scale == 1f) assertTrue(card.boundsInRoot.height <= 280f, "Card should remain compact: ${card.boundsInRoot}")
                assertTrue(card.boundsInRoot.right <= width - 16f)
                scene.text(item.name); scene.text(item.date); scene.text(item.place); scene.text("Лыжные гонки")
                scene.assertTextFits()
                if (width == 390 && scale == 1f) scene.save("favorite-${if (dark) "dark" else "light"}")
                if (width == 320 && scale == 2f && !dark) scene.save("favorite-large-text")
            }
        }
    }

    @Test
    fun undoIsOfferedOnlyAfterSuccessfulDeletionAndRestoresTheSameStart() {
        val item = start()
        val events = mutableListOf<StartsPopularStore.Intent>()
        val component = object : StartsFavoritesComponent {
            override val state = MutableStateFlow(StartsPopularStore.State(starts = listOf(item)))
            override fun obtainEvent(intent: StartsPopularStore.Intent) { events += intent }
        }
        ImageComposeScene(390, 870) {
            SauceTheme { FavoriteStartsScreen(component) }
        }.use { scene ->
            scene.settle()
            scene.tap(scene.action("Убрать из избранного"))
            scene.settle()
            assertEquals(StartsPopularStore.Intent.OnClickRemoveStart(item), events.single())
            assertFalse(scene.nodes().any { node ->
                node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == "Отменить" }
            })
            component.state.value = component.state.value.copy(removedStartIds = setOf(item.id))
            scene.settle()
            scene.tap(scene.text("Отменить"))
            scene.settle()
            assertEquals(StartsPopularStore.Intent.OnClickAddStart(item), events.last())
        }
    }

    @Test
    fun omitOnlyEmptyDistancesAndRestoreAfterRefresh() {
        assertEquals("", favoriteDistanceLabel("<b>Дистанции:</b>&nbsp;<br>"))
        assertEquals("5 км", favoriteDistanceLabel("Дистанции:<br>5 км"))
        assertEquals("Дистанции: 5 км", favoriteDistanceLabel("Дистанции: 5 км"))
        val item = start()
        with(StartsPopularReducer) {
            val removed = StartsPopularStore.State(starts = listOf(item))
                .reduce(StartsPopularStore.Message.StartDeletionCompleted(item.id, true))
            val restored = removed.reduce(StartsPopularStore.Message.Loaded(emptyList()))
                .reduce(StartsPopularStore.Message.StartAdditionCompleted(item, true))
            assertEquals(listOf(item), restored.starts)
            assertTrue(restored.removedStartIds.isEmpty())
        }
    }

    @Test
    fun partialStartDataDoesNotLeaveEmptyMetadataRows() {
        ImageComposeScene(width = 320, height = 700) {
            SauceTheme {
                Box(Modifier.padding(16.dp)) {
                    FavoriteStartCard(start = start().copy(place = "", distance = "", date = "", kindOfSports = emptyList()),
                        onItemClick = {}, onFavoriteClick = {}, onAddToFavorites = {})
                }
            }
        }.use { scene -> scene.settle(); scene.assertTextFits(); scene.text(start().name) }
    }

    @Test
    fun emptyFavoritesCardShowsActionAndRefreshes() {
        var refreshed = 0
        ImageComposeScene(width = 390, height = 700) {
            SauceTheme {
                Box(Modifier.padding(16.dp)) {
                    FavoritesEmptyCard(onRefresh = { refreshed++ })
                }
            }
        }.use { scene ->
            scene.settle()
            scene.assertTextFits()
            scene.text("Избранных стартов пока нет")
            scene.tap(scene.text("Обновить"))
            scene.settle()
            assertEquals(1, refreshed)
        }
    }

    private fun start() = StartsListItem(315, "Страшно добрый забег", "", "25 октября 2026", StartsListItem.StatusCode(3, ""),
        "", "albatros", "Новосибирск, Заельцовский парк", false, "4 км, детский забег",
        kindOfSports = listOf(StartsListItem.KindOfSport(1, "Бег")), views = 0)
    private var time = System.nanoTime()
    private fun ImageComposeScene.settle() { repeat(15) { time += 100_000_000L; render(time).close() } }
    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }
    private fun ImageComposeScene.action(description: String) = nodes().single {
        it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(description) == true
    }
    private fun ImageComposeScene.text(text: String) = nodes().first {
        it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == text } == true
    }
    private fun ImageComposeScene.tap(n: SemanticsNode) {
        sendPointerEvent(PointerEventType.Press, n.boundsInRoot.center)
        sendPointerEvent(PointerEventType.Release, n.boundsInRoot.center)
    }
    private fun ImageComposeScene.assertTextFits() {
        for (node in nodes().filter { it.config.contains(SemanticsActions.GetTextLayoutResult) }) {
            val layouts = mutableListOf<TextLayoutResult>()
            assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts))
            for (layout in layouts) {
                if (layout.layoutInput.overflow != TextOverflow.Ellipsis) {
                    assertTrue(layout.multiParagraph.height <= layout.size.height + 1f, "Text too tall: ${layout.layoutInput.text}")
                    for (line in 0 until layout.lineCount) assertTrue(layout.getLineRight(line) <= layout.size.width + 1f,
                        "Text too wide: ${layout.layoutInput.text}")
                }
                assertTrue(node.boundsInRoot.width + 1f >= layout.size.width, "Text clipped: ${layout.layoutInput.text}")
            }
        }
    }
    private fun ImageComposeScene.save(name: String) {
        time += 100_000_000L
        render(time).use { image -> image.encodeToData()!!.use { data ->
            File("build/design-system/$name.png").apply { parentFile.mkdirs(); writeBytes(data.bytes) }
        } }
    }
}
