package com.markettwits.sportsouce.starts.starts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.arkivanov.decompose.Child
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.essenty.backhandler.BackDispatcher
import com.arkivanov.essenty.backhandler.BackHandlerOwner
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core_ui.items.components.navigation.PosterStackChildren
import com.markettwits.core_ui.items.theme.DarkSauceColors
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.LightSauceColors
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.starts.common.presentation.LocalOpenStartCardDetails
import com.markettwits.sportsouce.starts.starts.presentation.component.StartsTabUiState
import com.markettwits.sportsouce.starts.starts.presentation.components.StartsScreenList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class StartsListStatesTest {

    @Test
    fun initialLoadingUsesTheResponsivePosterAndKeepsLoadedRowsDuringPagination() {
        for ((width, font) in listOf(390 to 1f, 320 to 2f, 840 to 1f)) for (dark in listOf(false, true)) {
            var state by mutableStateOf(StartsTabUiState(isLoading = true, items = emptyList()))
            ImageComposeScene(width, 844, density = Density(1f, font)) {
                SauceTheme(darkTheme = dark) {
                    StartsScreenList(page = 0, state = state, onClickItem = {}, onClickRetry = {}, onLoadNext = {})
                }
            }.use { scene ->
                scene.render(time).close()
                scene.render(time + 120_000_000L).close()
                assertNull(scene.description("Загрузка стартов"))
                time += 120_000_000L
                scene.settle()
                assertNotNull(scene.description("Загрузка стартов"))
                val posters = scene.nodes().filter {
                    if (font > 1f) it.size.width == 88 && it.size.height == 88
                    else it.size.width == 130 && it.size.height == 170
                }
                assertEquals(if (width == 840) 2 else 1, posters.map { it.positionInRoot.x }.distinct().size)
                assertTrue(scene.nodes().none { it.config.contains(SemanticsActions.OnClick) })
                state = StartsTabUiState(items = listOf(sampleStart()), isAppending = true)
                scene.settle()
                assertNull(scene.description("Загрузка стартов"))
                assertNotNull(scene.text(sampleStart().name))
            }
        }
    }

    @Test
    fun emptyListRendersEmptyCardWithRefreshAction() {
        var retries = 0
        ImageComposeScene(width = 390, height = 844) {
            SauceTheme {
                Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                    StartsScreenList(
                        page = 0,
                        state = StartsTabUiState(items = emptyList()),
                        onClickItem = {},
                        onClickRetry = { retries++ },
                        onLoadNext = {},
                    )
                }
            }
        }.use { scene ->
            scene.settle()
            assertNotNull(scene.text("Здесь пока пусто"))
            scene.click("Обновить")
            scene.settle()
            assertEquals(1, retries)
        }
    }

    @Test
    fun refreshWithExistingItemsAndErrorKeepsItemsVisibleAndAllowsRetry() {
        var retries = 0
        val start = sampleStart()
        ImageComposeScene(width = 390, height = 844) {
            SauceTheme {
                Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                    StartsScreenList(
                        page = 0,
                        state = StartsTabUiState(
                            items = listOf(start),
                            error = SauceError.Connection(IllegalStateException("offline")),
                        ),
                        onClickItem = {},
                        onClickRetry = { retries++ },
                        onLoadNext = {},
                    )
                }
            }
        }.use { scene ->
            scene.settle()
            assertNotNull(scene.text(start.name))
            assertNotNull(scene.text("Не удалось обновить список стартов"))
            scene.click("Повторить")
            scene.settle()
            assertEquals(1, retries)
        }
    }

    @OptIn(InternalComposeUiApi::class)
    @Test
    fun mouseAndKeyboardOpenExactlyOneDetailWithoutPosterAndRestoreTheGrid() {
        val start = sampleStart()
        for (palette in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            val home = Child.Created("starts", "starts")
            val detail = Child.Created("detail", "detail")
            val stack = MutableValue(ChildStack(home))
            val dispatcher = BackDispatcher()
            val owner = object : BackHandlerOwner { override val backHandler = dispatcher }
            val opened = mutableListOf<StartsListItem>()
            val previews = mutableListOf<StartsListItem>()
            ImageComposeScene(840, 840, density = Density(1f, 2f)) {
                SauceTheme(colors = palette, darkTheme = palette !== LightSauceColors) {
                    PosterStackChildren(stack, owner, { stack.value = ChildStack(home) },
                        isList = { it == "starts" }, isDetail = { it == "detail" }) { child ->
                        if (child.instance == "starts") {
                            CompositionLocalProvider(LocalOpenStartCardDetails provides { previews += it.start }) {
                                StartsScreenList(
                                    page = 0, state = StartsTabUiState(items = listOf(start)),
                                    onClickItem = { opened += it; stack.value = ChildStack(detail, listOf(home)) },
                                    onClickRetry = {}, onLoadNext = {},
                                )
                            }
                        } else Box(Modifier.fillMaxSize())
                    }
                }
            }.use { scene ->
                scene.settle()
                val initial = assertNotNull(scene.text(start.name)).boundsInRoot
                scene.sendPointerEvent(PointerEventType.Press, initial.center, type = PointerType.Mouse)
                scene.sendPointerEvent(PointerEventType.Release, initial.center, type = PointerType.Mouse)
                scene.settle()
                assertEquals(listOf(start), opened)
                assertNull(scene.text(start.name))
                assertTrue(dispatcher.back())
                scene.settle()
                assertEquals(initial, scene.text(start.name)?.boundsInRoot)
                val card = scene.nodes().single { it.config.contains(SemanticsActions.OnLongClick) }
                assertTrue(card.config[SemanticsActions.OnLongClick].action!!.invoke())
                assertEquals(listOf(start), previews)
                assertEquals(listOf(start), opened)
                assertTrue(card.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                assertTrue(scene.nodes().any { it.config.getOrNull(SemanticsProperties.Focused) == true })
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                scene.settle()
                assertEquals(listOf(start, start), opened)
                assertTrue(dispatcher.back())
                scene.settle()
                assertEquals(initial, scene.text(start.name)?.boundsInRoot)
            }
        }
    }

    private fun sampleStart() = StartsListItem(
        id = 101,
        name = "Страшно добрый забег",
        image = "",
        date = "25 октября 2026",
        statusCode = StartsListItem.StatusCode(3, ""),
        description = "",
        slug = "albatros",
        place = "Новосибирск",
        onMainPage = false,
        distance = "4 км",
        kindOfSports = listOf(StartsListItem.KindOfSport(1, "Бег")),
        views = 12,
    )

    private var time = System.nanoTime()
    private fun ImageComposeScene.settle() {
        repeat(10) { time += 100_000_000L; render(time).close() }
    }

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }

    private fun ImageComposeScene.text(label: String) = nodes().firstOrNull {
        it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == label } == true
    }

    private fun ImageComposeScene.description(label: String) = nodes().firstOrNull {
        it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true
    }

    private fun ImageComposeScene.click(label: String) {
        val node = assertNotNull(text(label), "Missing $label")
        sendPointerEvent(PointerEventType.Press, node.boundsInRoot.center)
        sendPointerEvent(PointerEventType.Release, node.boundsInRoot.center)
    }
}
