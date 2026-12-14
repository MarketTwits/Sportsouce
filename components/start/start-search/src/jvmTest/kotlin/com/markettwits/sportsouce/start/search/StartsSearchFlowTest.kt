package com.markettwits.sportsouce.start.search

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import androidx.compose.ui.use
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.search.filter.domain.StartFilter
import com.markettwits.sportsouce.start.search.filter.presentation.component.StartFilterUi
import com.markettwits.sportsouce.start.search.search.data.repository.StartsSearchRepository
import com.markettwits.sportsouce.start.search.search.domain.StartsSearch
import com.markettwits.sportsouce.start.search.search.presentation.component.StartsSearchComponent
import com.markettwits.sportsouce.start.search.search.presentation.components.inner.StartsSearchBarInner
import com.markettwits.sportsouce.start.search.search.presentation.components.inner.StartsSearchScreen
import com.markettwits.sportsouce.start.search.search.presentation.components.publish.StartsSearchBarPublic
import com.markettwits.sportsouce.start.search.search.presentation.store.StartsSearchStore
import com.markettwits.sportsouce.start.search.search.presentation.store.StartsSearchStoreFactory
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.starts.common.presentation.LocalOpenStartCardDetails
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalComposeUiApi::class)
class StartsSearchFlowTest {
    @BeforeTest
    fun installMainDispatcher() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun debounceEntersLoadingImmediatelyAndRefreshPreservesVisibleStarts() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        var failNext = false
        var failBeforeFlow = false
        val firstStart = sampleStart(1, "Осенний трейл")
        val secondStart = sampleStart(2, "Зимний забег")
        val repository = object : StartsSearchRepository {
            override suspend fun search(
                filter: StartFilterUi,
                sorted: StartFilter.Sorted,
                value: String,
            ): Flow<StartsSearch> {
                if (failBeforeFlow) error("Request setup failed")
                return flow {
                    if (failNext) error("Network failure")
                    val result = if (value.contains("Зимний")) listOf(secondStart) else listOf(firstStart)
                    emit(StartsSearch(items = result, searches = emptyList()))
                }
            }

            override suspend fun history(): Flow<List<String>> = flowOf(emptyList())
            override suspend fun addToHistory(value: String) = Unit
            override suspend fun deleteFromHistory(value: String) = Unit
        }
        val store = StartsSearchStoreFactory(DefaultStoreFactory(), repository).create()
        try {
            store.accept(StartsSearchStore.Intent.ChangeTextFiled("Трейл"))
            assertTrue(store.state.isLoading, "Typing must enter loading immediately without flashing empty state")
            assertTrue(store.state.starts.isEmpty())

            advanceTimeBy(300)
            runCurrent()
            assertFalse(store.state.isLoading)
            assertEquals(listOf(firstStart), store.state.starts)

            store.accept(StartsSearchStore.Intent.ChangeTextFiled("Зимний"))
            assertTrue(store.state.isLoading)
            assertEquals(listOf(firstStart), store.state.starts, "Refresh must preserve visible starts")

            failNext = true
            advanceTimeBy(300)
            runCurrent()
            assertFalse(store.state.isLoading)
            assertNotNull(store.state.error)
            assertEquals(listOf(firstStart), store.state.starts, "Refresh error must preserve loaded starts")

            failBeforeFlow = true
            store.accept(StartsSearchStore.Intent.OnClickRetry)
            runCurrent()
            assertFalse(store.state.isLoading)
            assertNotNull(store.state.error, "Errors before the Flow is returned must reach core/errors")
            assertEquals(listOf(firstStart), store.state.starts)

            store.accept(StartsSearchStore.Intent.ChangeTextFiled(""))
            assertFalse(store.state.isLoading)
            assertNull(store.state.error)
            assertTrue(store.state.starts.isEmpty())
        } finally {
            store.dispose()
        }
    }

    @Test
    fun fastSearchCompletionSkipsTheOutgoingLoadingAnimation() {
        val pending = StartsSearchStore.State(query = "Трейл", isLoading = true)
        val results = listOf(
            pending.copy(isLoading = false, starts = listOf(sampleStart(1, "Утренний трейл"))) to "Утренний трейл",
            pending.copy(isLoading = false, error = SauceError.General(IllegalStateException(), "Ошибка сети")) to "Ошибка сети",
            pending.copy(isLoading = false) to "По вашему запросу ничего не найдено",
        )
        for ((response, label) in results) {
            val state = MutableStateFlow(pending)
            val component = object : StartsSearchComponent {
                override val model = state
                override fun obtainEvent(intent: StartsSearchStore.Intent) = Unit
            }
            ImageComposeScene(390, 844) {
                SauceTheme { StartsSearchScreen(component) }
            }.use { scene ->
                val origin = System.nanoTime()
                fun frame(ms: Long) = scene.render(origin + ms * 1_000_000L).close()
                frame(0)
                frame(16)
                frame(100)
                assertFalse(scene.hasDescription("Загрузка стартов"))
                state.value = response
                frame(101)
                frame(117)
                assertTrue(scene.hasText(label), "Missing quick response: $label")
                for (ms in listOf(180L, 220L, 320L, 600L)) {
                    frame(ms)
                    assertFalse(scene.hasDescription("Загрузка стартов"))
                    assertTrue(scene.hasText(label))
                }
            }
        }
    }

    @Test
    fun searchScreenShowsSkeletonsOnFirstLoadKeepsCardsOnRefreshAndMovesFilterSummaryToTop() {
        val stateFlow = MutableStateFlow(
            StartsSearchStore.State(
                isLoading = true,
                query = "Трейл",
                starts = emptyList(),
            ),
        )
        val events = mutableListOf<StartsSearchStore.Intent>()
        val component = object : StartsSearchComponent {
            override val model = stateFlow
            override fun obtainEvent(intent: StartsSearchStore.Intent) {
                events += intent
            }
        }

        ImageComposeScene(width = 400, height = 760) {
            SauceTheme(darkTheme = false) {
                StartsSearchScreen(component)
            }
        }.use { scene ->
            scene.settle()
            assertTrue(
                scene.nodes().any {
                    it.config.contains(SemanticsProperties.ProgressBarRangeInfo) &&
                        "Загрузка стартов" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
                },
            )
            assertFalse(scene.hasText("По вашему запросу ничего не найдено"))

            val activeFilter = StartFilterUi(
                items = listOf(
                    StartFilterUi.FilterGroupItemUi(
                        label = StartFilterUi.Key.Sport.label,
                        type = StartFilterUi.FilterStartType.Dialog,
                        selected = listOf("Бег"),
                        list = listOf("Бег"),
                        key = StartFilterUi.Key.Sport,
                    ),
                ),
            )
            stateFlow.value = StartsSearchStore.State(
                isLoading = true,
                query = "Трейл",
                starts = listOf(sampleStart(1, "Осенний трейл")),
                filter = activeFilter,
                error = SauceError.General(IllegalStateException("refresh failed"), "Ошибка сети"),
            )
            scene.settle()
            assertTrue(scene.hasText("Осенний трейл"))
            assertFalse(scene.hasDescription("Обновление результатов"))
            assertTrue(scene.hasText("Не удалось обновить результаты"))
            val searchField = scene.nodes().first { it.config.contains(SemanticsProperties.EditableText) }
            val summaryText = scene.text("Бег")
            assertTrue(summaryText.boundsInRoot.top > searchField.boundsInRoot.bottom)
            assertTrue(summaryText.boundsInRoot.bottom < 300f, "Filter summary must stay near search bar, not bottom bar")
            assertEquals(summaryText.boundsInRoot.center.y, scene.text("Сбросить").boundsInRoot.center.y, .5f)
            assertFalse(summaryText.config.contains(SemanticsActions.OnClick))
            assertFalse(scene.hasText("РЕЗУЛЬТАТЫ ПОИСКА"))
            scene.clickText("Сбросить")
            assertEquals(listOf<StartsSearchStore.Intent>(StartsSearchStore.Intent.OnClickRemoveFilter), events)
            events.clear()

            stateFlow.value = StartsSearchStore.State(
                isLoading = false,
                query = "",
                starts = emptyList(),
                filter = activeFilter,
            )
            scene.settle()
            assertTrue(scene.hasText("По выбранным фильтрам ничего не найдено"))
            scene.clickText("Сбросить фильтры")
            assertTrue(StartsSearchStore.Intent.OnClickRemoveFilter in events)
        }
    }

    @Test
    fun searchEntryPlaceholderAndQueryUseTheSameTypography() {
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            var query by mutableStateOf("")
            ImageComposeScene(width = 320, height = 180, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                        Column {
                            StartsSearchBarPublic(onClickSearchPanel = {}, onClickSettings = {})
                            StartsSearchBarInner(query = query, isWithFilter = false, onQueryChanged = { query = it },
                                onBrushClicked = {}, onFilterClicked = {}, onClickBack = {})
                        }
                    }
                }
            }.use { scene ->
                fun layout(node: SemanticsNode): TextLayoutResult {
                    val results = mutableListOf<TextLayoutResult>()
                    assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results))
                    return results.single()
                }
                fun assertSearchTypography(layout: TextLayoutResult, allowEllipsis: Boolean = false) {
                    assertEquals(14.sp, layout.layoutInput.style.fontSize)
                    assertEquals(21.sp, layout.layoutInput.style.lineHeight)
                    assertEquals(1, layout.lineCount)
                    if (!allowEllipsis) assertFalse(layout.isLineEllipsized(0))
                    assertTrue(layout.getLineRight(0) <= layout.size.width + 1f)
                    assertTrue(layout.multiParagraph.height <= layout.size.height + 1f)
                }

                scene.settle()
                val labels = scene.nodes().filter { node ->
                    node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "Поиск старта" } == true
                }
                assertEquals(2, labels.size)
                labels.forEach { assertSearchTypography(layout(it), allowEllipsis = scale > 1f) }
                val field = scene.nodes().single { it.config.contains(SemanticsProperties.EditableText) }
                assertTrue(field.config[SemanticsActions.RequestFocus].action!!.invoke())
                query = "Трейл"
                scene.settle()
                val focusedField = scene.nodes().single { it.config.contains(SemanticsProperties.EditableText) }
                assertTrue(focusedField.config[SemanticsProperties.Focused])
                assertSearchTypography(layout(focusedField))
            }
        }
    }

    @Test
    fun historyDeletionSupportsUndo() {
        val stateFlow = MutableStateFlow(
            StartsSearchStore.State(
                query = "",
                searchHistory = listOf("Трейл"),
            ),
        )
        val events = mutableListOf<StartsSearchStore.Intent>()
        val component = object : StartsSearchComponent {
            override val model = stateFlow
            override fun obtainEvent(intent: StartsSearchStore.Intent) {
                events += intent
            }
        }

        ImageComposeScene(width = 400, height = 760) {
            SauceTheme(darkTheme = false) {
                StartsSearchScreen(component)
            }
        }.use { scene ->
            scene.settle()
            var deleteButton = scene.nodes().first {
                it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { label -> label.startsWith("Удалить запрос") }
            }
            while (!deleteButton.config.contains(SemanticsActions.OnClick)) deleteButton = checkNotNull(deleteButton.parent)
            assertTrue(deleteButton.config[SemanticsActions.OnClick].action!!.invoke())
            assertTrue(StartsSearchStore.Intent.OnDeleteHistoryItem("Трейл") in events)
            scene.settle()
            assertTrue(scene.hasText("Отменить"))
            scene.clickText("Отменить")
            scene.settle()
            assertTrue(StartsSearchStore.Intent.OnRestoreHistoryItem("Трейл") in events)
        }
    }

    @OptIn(InternalComposeUiApi::class)
    @Test
    fun searchResultsUseOneFilterButtonAndKeepSortingInsideTheFilterPanel() {
        val sport = StartFilterUi.FilterGroupItemUi(
            label = StartFilterUi.Key.Sport.label,
            type = StartFilterUi.FilterStartType.Dialog,
            selected = listOf("Бег"),
            list = listOf("Бег"),
            key = StartFilterUi.Key.Sport,
        )
        val sort = StartFilterUi.FilterGroupItemUi(
            label = StartFilterUi.Key.Sort.label,
            type = StartFilterUi.FilterStartType.DropDown,
            selected = listOf("Сначала ранние"),
            list = listOf("Сначала ранние"),
            key = StartFilterUi.Key.Sort,
        )
        val results = StartsSearchStore.State(query = "Трейл", starts = listOf(sampleStart(1, "Осенний трейл")))
        for ((dark, scale) in listOf(false to 1f, true to 2f)) {
            val state = MutableStateFlow(results)
            val previews = mutableListOf<StartsListItem>()
            val events = mutableListOf<StartsSearchStore.Intent>()
            val component = object : StartsSearchComponent {
                override val model = state
                override fun obtainEvent(intent: StartsSearchStore.Intent) {
                    events += intent
                }
            }

            ImageComposeScene(width = 360, height = 850, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    CompositionLocalProvider(
                        LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) },
                        LocalOpenStartCardDetails provides { previews += it.start },
                    ) {
                        StartsSearchScreen(component)
                    }
                }
            }.use { scene ->
                for (groups in listOf(emptyList(), listOf(sort), listOf(sport, sort))) {
                    state.value = results.copy(filter = StartFilterUi(groups))
                    scene.settle()
                    assertTrue(scene.hasText("Осенний трейл"))
                    assertFalse(scene.hasText("РЕЗУЛЬТАТЫ ПОИСКА"))
                    assertFalse(scene.hasText("Популярные"))
                    assertFalse(scene.hasText("Сначала ранние"))
                    val descriptions = scene.nodes().flatMap {
                        it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
                    }
                    assertEquals(1, descriptions.count { it == "Фильтры" })
                    assertFalse(descriptions.any { it.startsWith("Сортировка:") || it.startsWith("Открыть фильтры:") })
                    assertEquals(sport in groups, scene.hasText("Сбросить"))
                }

                val card = scene.nodes().single {
                    it.config.getOrNull(SemanticsActions.OnLongClick)?.label == "Подробнее о старте"
                }
                assertTrue(card.config[SemanticsActions.OnLongClick].action!!.invoke())
                assertEquals(listOf(sampleStart(1, "Осенний трейл")), previews)
                assertTrue(events.isEmpty())
                val summary = scene.text("Бег")
                val reset = scene.text("Сбросить")
                assertEquals(summary.boundsInRoot.center.y, reset.boundsInRoot.center.y, 1f)
                assertFalse(summary.config.contains(SemanticsActions.OnClick))
                val filter = scene.nodes().single {
                    "Фильтры" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
                }
                assertTrue(filter.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                assertEquals(listOf<StartsSearchStore.Intent>(StartsSearchStore.Intent.OnClickFilter), events)
            }
        }
    }

    private fun sampleStart(id: Int, name: String) = StartsListItem(
        id = id,
        name = name,
        image = "",
        date = "25.10.2026",
        statusCode = StartsListItem.StatusCode(3, "Регистрация открыта"),
        description = "",
        slug = "start-$id",
        place = "Новосибирск",
        onMainPage = true,
        distance = "10 км",
        views = 100,
    )

    private fun ImageComposeScene.settle() {
        val time = System.nanoTime()
        repeat(12) { render(time + it * 100_000_000L).close() }
    }

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }

    private fun ImageComposeScene.hasText(label: String): Boolean =
        nodes().any { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { s -> s.text == label } }

    private fun ImageComposeScene.text(label: String): SemanticsNode =
        nodes().first { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { s -> s.text == label } }

    private fun ImageComposeScene.hasDescription(label: String): Boolean =
        nodes().any { label in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }

    private fun ImageComposeScene.clickText(label: String) {
        var node = text(label)
        while (!node.config.contains(SemanticsActions.OnClick)) node = checkNotNull(node.parent)
        assertTrue(node.config[SemanticsActions.OnClick].action!!.invoke())
    }
}
