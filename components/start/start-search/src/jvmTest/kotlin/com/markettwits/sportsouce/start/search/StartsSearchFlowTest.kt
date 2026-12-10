package com.markettwits.sportsouce.start.search

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.use
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.search.filter.domain.StartFilter
import com.markettwits.sportsouce.start.search.filter.presentation.component.StartFilterUi
import com.markettwits.sportsouce.start.search.search.data.repository.StartsSearchRepository
import com.markettwits.sportsouce.start.search.search.domain.StartsSearch
import com.markettwits.sportsouce.start.search.search.presentation.component.StartsSearchComponent
import com.markettwits.sportsouce.start.search.search.presentation.components.inner.StartsSearchScreen
import com.markettwits.sportsouce.start.search.search.presentation.store.StartsSearchStore
import com.markettwits.sportsouce.start.search.search.presentation.store.StartsSearchStoreFactory
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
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
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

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
            assertTrue(scene.hasDescription("Обновление результатов"))
            assertFalse(scene.hasDescription("Обновление"), "The linear progress indicator is sufficient during refresh")
            assertTrue(scene.hasText("Не удалось обновить результаты"))
            val searchField = scene.nodes().first { it.config.contains(SemanticsProperties.EditableText) }
            val summaryText = scene.text("Бег")
            assertTrue(summaryText.boundsInRoot.top > searchField.boundsInRoot.bottom)
            assertTrue(summaryText.boundsInRoot.bottom < 300f, "Filter summary must stay near search bar, not bottom bar")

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
