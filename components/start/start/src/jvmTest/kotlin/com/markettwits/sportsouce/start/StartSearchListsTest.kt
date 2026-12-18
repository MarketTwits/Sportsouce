package com.markettwits.sportsouce.start

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Density
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceEffectsProvider
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.presentation.membres.components.StartMembersItemsContent
import com.markettwits.sportsouce.start.presentation.membres.models.StartMembersUi
import com.markettwits.sportsouce.start.presentation.result.components.MemberResultDetailed
import com.markettwits.sportsouce.start.presentation.result.components.StartMemberResultsItemsContentPaging
import com.markettwits.sportsouce.start.presentation.result.model.MemberResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import java.awt.EventQueue
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class)
class StartSearchListsTest {
    @BeforeTest fun setMain() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @AfterTest fun resetMain() { Dispatchers.resetMain() }

    private val done = LoadState.NotLoading(true)
    private fun <T : Any> page(rows: List<T>, refresh: LoadState = done) =
        PagingData.from(rows, sourceLoadStates = LoadStates(refresh, done, done))

    @Test
    fun membersKeepTheirPositionWithinOneSearchAndShowOnlyIncomingRowsOnFilterChange() = EventQueue.invokeAndWait {
        for (minimal in listOf(false, true)) {
            fun participants(label: String) = List<StartMembersUi>(24) {
                StartMembersUi.Single(it, "$it", label, "10 км", "", "М3", "Омск")
            }
            val rows = participants("Участник")
            val original = MutableStateFlow(page(rows))
            var pages by mutableStateOf(original)
            ImageComposeScene(380, 800, density = Density(1f, if (minimal) 1.6f else 1f)) {
                SauceTheme(darkTheme = minimal) {
                    SauceEffectsProvider(if (minimal) SauceEffects.Minimal else SauceEffects.Full) {
                        StartMembersItemsContent(totalCount = rows.size, items = pages.collectAsLazyPagingItems(), hasSearchCriteria = true)
                    }
                }
            }.use { scene ->
                scene.scrollTo(8)
                val label = "Участник 7"
                val card = scene.card(label)
                assertTrue(card.config[SemanticsActions.RequestFocus].action!!.invoke())
                val top = card.boundsInRoot.top
                scene.click(label)
                assertTrue(scene.texts().any { "Омск" in it })
                scene.click(label)
                assertEquals(top, scene.card(label).boundsInRoot.top, 1f)

                // A temporary empty refresh in the same flow must not discard the viewport.
                original.value = page(emptyList(), LoadState.Loading)
                scene.frames(4)
                assertFalse(label in scene.texts())
                original.value = page(rows)
                scene.frames()
                assertEquals(top, scene.card(label).boundsInRoot.top, 1f)

                pages = MutableStateFlow(page(participants("Фильтр")))
                scene.frames(5)
                assertFalse(scene.texts().any { it.startsWith("Участник ") })
                val enteringTop = scene.card("Фильтр 0").boundsInRoot.top
                scene.frames()
                val settledTop = scene.card("Фильтр 0").boundsInRoot.top
                if (minimal) assertEquals(settledTop, enteringTop)
                else assertTrue(enteringTop > settledTop)
            }
        }
    }

    @Test
    fun returningFromLegacyResultRestoresPositionAndPersonalLabelWithoutReplayingEntrance() = EventQueue.invokeAndWait {
        val rows = List(24) {
            MemberResult("$it", emptyMap(), "5 км", "М3", it, "Бегун $it", it + 1,
                "00:20:00", "М", "", 183, "", legacy = true)
        }
        var pages by mutableStateOf(flowOf(page(rows)))
        var details by mutableStateOf<MemberResult?>(null)
        ImageComposeScene(390, 920) {
            SauceTheme(darkTheme = true) {
                val holder = rememberSaveableStateHolder()
                val opened = details
                if (opened == null) holder.SaveableStateProvider("results") {
                    StartMemberResultsItemsContentPaging(
                        totalCount = rows.size,
                        items = pages.collectAsLazyPagingItems(),
                        filtered = true,
                        mine = setOf(7),
                        selected = 7,
                        onClickMemberResult = { details = it },
                    )
                } else MemberResultDetailed(opened, onBackClick = { details = null })
            }
        }.use { scene ->
            scene.scrollTo(8)
            val label = rows[7].name
            val top = scene.card(label).boundsInRoot.top
            scene.click(label)
            assertEquals(rows[7], details)
            assertTrue(scene.card("Закрыть").config[SemanticsActions.OnClick].action!!.invoke())
            scene.frames(5)
            assertNull(details)
            assertEquals(top, scene.card(label).boundsInRoot.top, 1f)
            scene.frames()
            assertEquals(top, scene.card(label).boundsInRoot.top, 1f)
            assertEquals(1, scene.texts().count { it == "Ваш результат" })
            assertFalse("Выбрано" in scene.texts())

            pages = flowOf(page(emptyList()))
            scene.frames()
            assertTrue("Результаты не найдены" in scene.texts())
            assertFalse(label in scene.texts())
        }
    }

    private var time = System.nanoTime()
    private fun ImageComposeScene.frames(count: Int = 28) {
        repeat(count) { time += 16_000_000L; render(time).close() }
    }

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.rootSemanticsNode) }
    }

    private fun ImageComposeScene.texts() = nodes().flatMap { node ->
        node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
    }

    private fun ImageComposeScene.card(label: String) = nodes().single { node ->
        node.config.contains(SemanticsActions.OnClick) &&
            node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == label }
    }

    private fun ImageComposeScene.scrollTo(index: Int) {
        frames()
        val list = nodes().single { it.config.contains(SemanticsActions.ScrollToIndex) }
        assertTrue(list.config[SemanticsActions.ScrollToIndex].action!!.invoke(index))
        frames()
    }

    private fun ImageComposeScene.click(label: String) {
        assertTrue(card(label).config[SemanticsActions.OnClick].action!!.invoke())
        frames()
    }
}
