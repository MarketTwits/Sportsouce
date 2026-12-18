package com.markettwits.sportsouce.starts.albums

import androidx.paging.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.flow.MutableStateFlow
import com.markettwits.sportsouce.starts.albums.presentation.component.StartsAlbumsComponent
import com.markettwits.sportsouce.starts.albums.presentation.screen.StartsAlbumsScreen
import com.markettwits.sportsouce.starts.albums.presentation.store.StartsAlbumsStore
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.starts.albums.domain.StartAlbumsItem
import com.markettwits.sportsouce.starts.albums.presentation.components.StartAlbumCard
import com.markettwits.sportsouce.starts.albums.presentation.components.AlbumsSearchBar
import com.markettwits.sportsouce.starts.albums.filter.screen.AlbumsFilterContent
import com.markettwits.sportsouce.starts.albums.filter.store.AlbumsFilterStore
import java.io.File
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class)
class AlbumCardLayoutTest {
    @BeforeTest fun installMainDispatcher() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @AfterTest fun resetMainDispatcher() { Dispatchers.resetMain() }

    @Test fun archiveSearchKeepsEditingAndFilterActionsAccessibleOnNarrowScreens() {
        var query by mutableStateOf("")
        val changes = mutableListOf<String>()
        var filters = 0
        var backs = 0
        ImageComposeScene(width = 320, height = 220, density = Density(1f, 1.5f)) {
            SauceTheme(darkTheme = true) {
                AlbumsSearchBar(
                    query = query,
                    withFilter = true,
                    onQueryChanged = { query = it; changes.add(it) },
                    onFilters = { filters++ },
                    onBack = { backs++ },
                )
            }
        }.use { scene ->
            fun settle() {
                val time = System.nanoTime()
                repeat(8) { scene.render(time + it * 100_000_000L).close() }
            }
            fun nodes() = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
            fun action(label: String) {
                val button = nodes().single { label in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
                assertTrue(button.size.width >= 48 && button.size.height >= 48)
                assertTrue(button.config[SemanticsActions.OnClick].action!!.invoke())
            }
            settle()
            val editor = nodes().single { it.config.contains(SemanticsActions.SetText) }
            assertTrue(editor.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString("Трейл")))
            settle()
            assertEquals("Трейл", query)
            action("Очистить поиск")
            settle()
            assertEquals(listOf("Трейл", ""), changes)
            assertEquals("", nodes().single { it.config.contains(SemanticsProperties.EditableText) }
                .config[SemanticsProperties.EditableText].text)
            action("Фильтры")
            action("Назад")
            assertEquals(1, filters)
            assertEquals(1, backs)
        }
    }

    @Test fun archiveFiltersAndAlbumCardFitSmallScreensInBothThemes() {
        for ((width, scale) in listOf(390 to 1f, 320 to 1.5f)) for (dark in listOf(false, true)) {
            var opened = false
            ImageComposeScene(width = width, height = 1250, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    Column(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                        AlbumsSearchBar("", false, {}, {}, {})
                        Box(Modifier.padding(16.dp)) {
                            StartAlbumCard(StartAlbumsItem.Album(27, "Фотографии с трейла — большой альбом участников", 448, "")) { opened = true }
                        }
                    }
                }
            }.use { scene ->
                repeat(8) { scene.render(System.nanoTime() + it * 100_000_000L).close() }
                val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
                val cardTitle = nodes.first { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text.startsWith("Фотографии с трейла") } }
                var card = cardTitle
                while (!card.config.contains(SemanticsActions.OnClick)) card = checkNotNull(card.parent)
                assertTrue(card.config[SemanticsActions.OnClick].action!!.invoke())
                assertTrue(opened)
                assertTrue(card.size.height >= 48)
                for (node in nodes) {
                    if (node.config.contains(SemanticsProperties.EditableText)) continue
                    val getTextLayout = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action ?: continue
                    val layouts = mutableListOf<TextLayoutResult>()
                    if (!getTextLayout(layouts)) continue
                    layouts.filter { it.layoutInput.overflow != TextOverflow.Ellipsis }.forEach {
                        assertFalse(it.didOverflowHeight, "Clipped text: ${it.layoutInput.text}")
                    }
                }
                scene.render(System.nanoTime() + 1_000_000_000L).use { image -> image.encodeToData()!!.use { data ->
                    File("build/design-system/albums-${if (dark) "dark" else "light"}-$width.png").apply { parentFile.mkdirs(); writeBytes(data.bytes) }
                } }
            }
        }
    }
    @Test fun filterSheetActionsFitLargeTextInBothThemes() {
        for (dark in listOf(false, true)) {
            val events = mutableListOf<AlbumsFilterStore.Intent>()
            ImageComposeScene(width = 320, height = 900, density = Density(1f, 1.5f)) {
                SauceTheme(darkTheme = dark) {
                    Column(Modifier.fillMaxSize().background(SauceTheme.colors.surface)) {
                        AlbumsFilterContent(2025) { events += it }
                    }
                }
            }.use { scene ->
                repeat(8) { scene.render(System.nanoTime() + it * 100_000_000L).close() }
                val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
                for (label in listOf("Сбросить", "Применить")) {
                    var node = nodes.first { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == label } }
                    while (!node.config.contains(SemanticsActions.OnClick)) node = checkNotNull(node.parent)
                    assertTrue(node.size.height >= 48)
                    assertTrue(node.config[SemanticsActions.OnClick].action!!.invoke())
                }
                assertEquals(listOf(AlbumsFilterStore.Intent.Reset, AlbumsFilterStore.Intent.Apply), events)
                for (node in nodes) {
                    if (node.config.contains(SemanticsProperties.EditableText)) continue
                    val getTextLayout = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action ?: continue
                    val layouts = mutableListOf<TextLayoutResult>()
                    if (!getTextLayout(layouts)) continue
                    layouts.forEach { assertFalse(it.didOverflowHeight, "Clipped filter text: ${it.layoutInput.text}") }
                }
            }
        }
    }
    @Test fun albumsFromDifferentStartsShareRowsOnWideScreens() {
        val albums = listOf(
            StartAlbumsItem.Album(1, "На старте", 10, ""),
            StartAlbumsItem.Album(2, "На финише", 20, ""),
            StartAlbumsItem.Album(3, "Награждение", 30, ""),
        )
        val firstStart = StartAlbumsItem(1, "Кросс", "15 октября 2026", listOf(albums[0]))
        val secondStart = StartAlbumsItem(2, "Осенний трейл в окрестностях горнолыжного комплекса", "16 октября 2026", albums.drop(1))
        for (width in listOf(320, 800, 1120)) for (dark in listOf(false, true)) {
            var selected: StartAlbumsItem.Album? = null
            val flow = flowOf(PagingData.from(listOf(firstStart, secondStart),
                sourceLoadStates = LoadStates(LoadState.NotLoading(false), LoadState.NotLoading(false), LoadState.NotLoading(false))))
            val component = object : StartsAlbumsComponent {
                override val state = MutableStateFlow(StartsAlbumsStore.State(items = flow))
                override fun obtainEvent(intent: StartsAlbumsStore.Intent) {
                    if (intent is StartsAlbumsStore.Intent.OpenAlbum) selected = intent.album
                }
            }
            ImageComposeScene(width = width, height = 1200, density = Density(1f)) {
                SauceTheme(darkTheme = dark) {
                    StartsAlbumsScreen(component)
                }
            }.use { scene ->
                repeat(14) { scene.render(System.nanoTime() + it * 100_000_000L).close() }
                val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
                fun text(value: String) = nodes.first { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == value } }
                fun albumCard(label: String): SemanticsNode {
                    var node = text(label)
                    while (!node.config.contains(SemanticsActions.OnClick)) node = checkNotNull(node.parent)
                    return node
                }
                val first = albumCard("10 фото")
                val second = albumCard("20 фото")
                val third = albumCard("30 фото")
                if (width == 320) {
                    assertEquals(first.boundsInRoot.left, second.boundsInRoot.left)
                    assertTrue(second.boundsInRoot.top > first.boundsInRoot.bottom)
                    assertTrue(text("10 фото").boundsInRoot.top - text("На старте").boundsInRoot.bottom in 0f..12f,
                        "Short titles on phones must not reserve an empty second line")
                } else {
                    assertEquals(first.boundsInRoot.top, second.boundsInRoot.top)
                    assertTrue(second.boundsInRoot.left > first.boundsInRoot.right)
                    assertTrue(kotlin.math.abs(first.size.width - second.size.width) <= 1)
                    assertEquals(first.size.height, second.size.height)
                    assertTrue(walk(first).any { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { label -> label.text == firstStart.name } })
                    assertTrue(text("На финише · 16 октября 2026").boundsInRoot.top >= second.boundsInRoot.top)
                    if (width == 1120) {
                        assertEquals(first.boundsInRoot.top, third.boundsInRoot.top)
                        assertTrue(third.boundsInRoot.left > second.boundsInRoot.right)
                    } else {
                        assertEquals(first.boundsInRoot.left, third.boundsInRoot.left)
                        assertTrue(third.boundsInRoot.top > first.boundsInRoot.bottom)
                    }
                }
                assertTrue(second.config[SemanticsActions.OnClick].action!!.invoke())
                assertEquals(albums[1], selected)
                scene.render(System.nanoTime() + 2_000_000_000L).use { image -> image.encodeToData()!!.use { data ->
                    File("build/design-system/albums-grid-${if (dark) "dark" else "light"}-$width.png").apply { parentFile.mkdirs(); writeBytes(data.bytes) }
                } }
            }
        }
    }

    @Test
    fun emptyFilteredAndErrorStatesOfferActionsAndSummaryResetsYear() {
        val events = mutableListOf<StartsAlbumsStore.Intent>()
        val emptyFlow = flowOf(
            PagingData.from(
                emptyList<StartAlbumsItem>(),
                sourceLoadStates = LoadStates(
                    refresh = LoadState.NotLoading(true),
                    prepend = LoadState.NotLoading(true),
                    append = LoadState.NotLoading(true),
                ),
            ),
        )
        val state = MutableStateFlow(StartsAlbumsStore.State(year = 2025, items = emptyFlow))
        val component = object : StartsAlbumsComponent {
            override val state = state
            override fun obtainEvent(intent: StartsAlbumsStore.Intent) {
                events += intent
            }
        }
        ImageComposeScene(width = 400, height = 760) {
            SauceTheme(darkTheme = false) {
                StartsAlbumsScreen(component)
            }
        }.use { scene ->
            repeat(12) { scene.render(System.nanoTime() + it * 100_000_000L).close() }
            val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
            val summary = nodes.first { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { t -> t.text == "Год: 2025" } }
            val searchField = nodes.first { it.config.contains(SemanticsProperties.EditableText) }
            assertTrue(summary.boundsInRoot.top > searchField.boundsInRoot.bottom)
            var resetEmpty = nodes.first { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { t -> t.text == "Сбросить фильтры" } }
            while (!resetEmpty.config.contains(SemanticsActions.OnClick)) resetEmpty = checkNotNull(resetEmpty.parent)
            assertTrue(resetEmpty.config[SemanticsActions.OnClick].action!!.invoke())
            assertTrue(StartsAlbumsStore.Intent.SelectYear(null) in events)

            state.value = StartsAlbumsStore.State(
                items = flowOf(
                    PagingData.from(
                        emptyList(),
                        sourceLoadStates = LoadStates(
                            refresh = LoadState.Error(IllegalStateException("network")),
                            prepend = LoadState.NotLoading(true),
                            append = LoadState.NotLoading(true),
                        ),
                    ),
                ),
            )
            repeat(12) { scene.render(System.nanoTime() + it * 100_000_000L).close() }
            val errorNodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
            assertTrue(errorNodes.any { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { t -> t.text == "Не удалось загрузить фотоархив" } })
            assertTrue(errorNodes.any { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { t -> t.text == "Повторить" } })
        }
    }

    private fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
}
