package com.markettwits.sportsouce.starts.starts

import com.markettwits.core_ui.items.theme.LocalWebRendering
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceEffectsProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import com.arkivanov.decompose.Child
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.essenty.backhandler.BackDispatcher
import com.arkivanov.essenty.backhandler.BackHandlerOwner
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core_ui.items.components.navigation.PosterStackChildren
import com.markettwits.core_ui.items.components.topbar.SauceTopBarBackdrop
import com.markettwits.core_ui.items.components.topbar.SauceTopBarOverlayHost
import com.markettwits.core_ui.items.components.topbar.SauceTopBarSection
import com.markettwits.core_ui.items.theme.DarkSauceColors
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.LightSauceColors
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.search.filter.presentation.component.StartFilterUi
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.starts.common.presentation.LocalOpenStartCardDetails
import com.markettwits.sportsouce.starts.starts.domain.StartsRepository
import com.markettwits.sportsouce.starts.starts.presentation.component.StartsTabUiState
import com.markettwits.sportsouce.starts.starts.presentation.components.StartsScreenList
import com.markettwits.sportsouce.starts.starts.presentation.components.TabBar
import dev.chrisbanes.haze.glass.GlassAccessibilitySettings
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class StartsListStatesTest {

    @Test
    fun initialLoadingUsesTheResponsivePosterAndKeepsLoadedRowsDuringPagination() {
        for ((width, font) in listOf(390 to 1f, 414 to 1f, 414 to 1.4f, 320 to 2f, 840 to 1f)) for (dark in listOf(false, true)) {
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
                val (posterWidth, posterHeight) = when (width) {
                    320 -> 105 to 138
                    390 -> 130 to 170
                    414 -> 138 to 181
                    else -> 141 to 184
                }
                val posters = scene.nodes().filter { it.size.width == posterWidth && it.size.height == posterHeight }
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
    fun personalTabOffersSetupEditingAndFilteredCardsInEveryTheme() {
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            var edits = 0
            var state by mutableStateOf(StartsTabUiState(isInitialized = true))
            val filter = StartFilterUi(listOf(StartFilterUi.FilterGroupItemUi(
                label = "Место проведения", type = StartFilterUi.FilterStartType.DropDown,
                selected = listOf("Омск"), list = emptyList(), key = StartFilterUi.Key.City,
            )))
            val scale = if (colors == DeepBlackSauceColors) 1.8f else 1f
            ImageComposeScene(360, 840, density = Density(1f, scale)) {
                CompositionLocalProvider(
                    LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(
                        reduceTransparency = colors == DeepBlackSauceColors,
                    )
                ) {
                    SauceTheme(colors = colors, darkTheme = colors != LightSauceColors) {
                        SauceTopBarOverlayHost {
                            Box(Modifier.fillMaxSize()) {
                                SauceTopBarBackdrop(Modifier.fillMaxSize()) {
                                    StartsScreenList(
                                        page = StartsRepository.PERSONAL_PAGE, state = state, topContentPadding = 56.dp,
                                        onClickItem = {}, onClickRetry = {}, onLoadNext = {}, onConfigure = { edits++ },
                                    )
                                }
                                SauceTopBarSection(floating = true) { Box(Modifier.height(56.dp)) }
                            }
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                assertNotNull(scene.text("Старты для вас"))
                assertNull(scene.description("Загрузка стартов"))
                val setupTitle = assertNotNull(scene.text("Старты для вас")).boundsInRoot
                val button = scene.nodes().first { it.config.contains(SemanticsActions.OnClick) }
                assertTrue(button.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                assertTrue(scene.nodes().any { it.config.getOrNull(SemanticsProperties.Focused) == true })
                scene.click("Настроить")
                assertEquals(1, edits)
                state = state.copy(personalFilter = filter, endReached = true)
                scene.settle()
                assertNotNull(scene.text("Подходящих стартов пока нет"))
                val noMatchesTitle = assertNotNull(scene.text("Подходящих стартов пока нет")).boundsInRoot
                val summary = assertNotNull(scene.text("Омск")).boundsInRoot
                assertTrue(summary.bottom < noMatchesTitle.top)
                if (scale == 1f) {
                    // Inserting the filter must not push the message below the center of the window.
                    assertEquals(setupTitle.center.y, noMatchesTitle.center.y, 1f)
                    assertTrue(noMatchesTitle.center.y in 390f..460f)
                }
                scene.click("Омск")
                assertEquals(2, edits)
                state = state.copy(isLoading = true)
                scene.settle()
                assertNull(scene.description("Загрузка стартов"))
                assertNotNull(scene.text("Подходящих стартов пока нет"))
                assertEquals(summary, scene.text("Омск")?.boundsInRoot)
                scene.click("Изменить фильтры")
                assertEquals(3, edits)
                state = state.copy(isLoading = false, items = listOf(sampleStart()))
                scene.settle()
                assertNotNull(scene.text(sampleStart().name))
                assertNotNull(scene.description("Изменить фильтры"))
                assertEquals(summary, scene.text("Омск")?.boundsInRoot)
                scene.click("Омск")
                assertEquals(4, edits)
            }
        }
    }

    @Test
    fun personalPagePrecedesMainAndKeepsTheUpcomingPageAsDefault() {
        var selected = -1
        ImageComposeScene(960, 720) {
            SauceTheme { TabBar(onPageChanged = { selected = it }) { _, _ -> } }
        }.use { scene ->
            scene.settle()
            assertEquals(StartsRepository.DEFAULT_STARTS_PAGE, selected)
            assertTrue(scene.nodes().any { it.config.getOrNull(SemanticsProperties.TestTag) == "starts_tabs" })
            val personal = assertNotNull(scene.text("Моя вкладка"))
            val main = assertNotNull(scene.text("Главная"))
            assertTrue(personal.boundsInRoot.right < main.boundsInRoot.left)
            scene.click("Моя вкладка")
            scene.settle()
            assertEquals(StartsRepository.PERSONAL_PAGE, selected)
            scene.click("Главная")
            scene.settle()
            assertEquals(0, selected)
        }
    }

    @OptIn(InternalComposeUiApi::class)
    @Test
    fun announcementsStayCenteredDuringRefreshAndSupportKeyboardFocus() {
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            val scale = if (colors == DeepBlackSauceColors) 1.8f else 1f
            var refreshing by mutableStateOf(false)
            var topPadding by mutableStateOf(56.dp)
            ImageComposeScene(390, 844, density = Density(1f, scale)) {
                CompositionLocalProvider(
                    LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(reduceTransparency = true)
                ) {
                    SauceTheme(colors = colors, darkTheme = colors != LightSauceColors) {
                        StartsScreenList(
                            page = 3,
                            state = StartsTabUiState(isInitialized = true, endReached = true, isLoading = refreshing),
                            topContentPadding = topPadding,
                            onClickItem = {}, onClickRetry = { refreshing = true }, onLoadNext = {},
                        )
                    }
                }
            }.use { scene ->
                scene.settle()
                val title = assertNotNull(scene.text("Анонсов пока нет")).boundsInRoot
                topPadding = 144.dp
                scene.settle()
                if (scale == 1f) {
                    assertTrue(title.center.y in 390f..460f)
                    assertEquals(title, scene.text("Анонсов пока нет")?.boundsInRoot)
                }
                val button = scene.nodes().first { it.config.contains(SemanticsActions.OnClick) }
                assertTrue(button.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                assertTrue(scene.nodes().any { it.config.getOrNull(SemanticsProperties.Focused) == true })
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                scene.settle()
                assertTrue(refreshing)
                assertNotNull(scene.text("Анонсов пока нет"))
                assertNull(scene.description("Загрузка стартов"))
            }
        }
    }

    @Test
    fun emptyStateAppearsOnlyAfterTheFirstResponseAndAllowsRefresh() {
        var retries = 0
        var state by mutableStateOf(StartsTabUiState())
        ImageComposeScene(width = 390, height = 844) {
            SauceTheme {
                Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                    StartsScreenList(
                        page = 0,
                        state = state,
                        onClickItem = {},
                        onClickRetry = { retries++ },
                        onLoadNext = {},
                    )
                }
            }
        }.use { scene ->
            scene.settle()
            assertNull(scene.text("Здесь пока пусто"))
            state = StartsTabUiState(isInitialized = true, endReached = true)
            scene.settle()
            assertNotNull(scene.text("Здесь пока пусто"))
            scene.click("Обновить")
            scene.settle()
            assertEquals(1, retries)
        }
    }

    @Test
    fun initialErrorStaysCenteredAndRetryReplacesItWithTheLoadedList() {
        var state by mutableStateOf(StartsTabUiState(error = SauceError.Connection(Exception("offline"))))
        var top by mutableStateOf(56.dp)
        ImageComposeScene(390, 844) {
            SauceTheme {
                StartsScreenList(
                    page = 3, state = state, topContentPadding = top,
                    onClickItem = {}, onLoadNext = {},
                    onClickRetry = { state = StartsTabUiState(items = listOf(sampleStart())) },
                )
            }
        }.use { scene ->
            scene.settle()
            val title = assertNotNull(scene.text("Не удалось загрузить данные")).boundsInRoot
            assertNull(scene.text("Анонсов пока нет"))
            assertNull(scene.description("Загрузка стартов"))
            assertNotNull(scene.text("Сообщить об ошибке"))
            top = 120.dp
            scene.settle()
            assertEquals(title, scene.text("Не удалось загрузить данные")?.boundsInRoot)
            scene.click("Повторить")
            scene.settle()
            assertNull(scene.text("Сообщить об ошибке"))
            assertNotNull(scene.text(sampleStart().name))
        }
    }

    @Test
    fun appendErrorAppearsAfterTheLastCardAndRetriesOnlyOnDemand() {
        var requests = 0
        val start = sampleStart()
        ImageComposeScene(390, 844) {
            SauceTheme(darkTheme = true) {
                StartsScreenList(
                    page = 3,
                    state = StartsTabUiState(
                        items = listOf(start), isInitialized = true,
                        appendError = SauceError.Connection(Exception("offline")),
                    ),
                    onClickItem = {}, onClickRetry = { error("Unexpected refresh") }, onLoadNext = { requests++ },
                )
            }
        }.use { scene ->
            scene.settle()
            assertEquals(0, requests)
            val title = assertNotNull(scene.text("Не удалось загрузить следующие старты"))
            assertTrue(title.boundsInRoot.top > assertNotNull(scene.text(start.name)).boundsInRoot.bottom)
            scene.click("Повторить")
            scene.settle()
            assertEquals(1, requests)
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

    @Test
    @OptIn(InternalComposeUiApi::class)
    fun webCardsKeepPlainAndRichDistancesAndKeyboardFocusInAllThemes() {
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            var start by mutableStateOf(sampleStart().copy(distance = "5 км / 10 км"))
            val opened = mutableListOf<Int>()
            ImageComposeScene(390, 844, density = Density(1f, 1.6f)) {
                CompositionLocalProvider(LocalWebRendering provides true) {
                    SauceEffectsProvider(SauceEffects.Minimal) {
                        SauceTheme(colors = colors, darkTheme = colors != LightSauceColors) {
                            StartsScreenList(
                                page = 0, state = StartsTabUiState(items = listOf(start)),
                                onClickItem = { opened += it.id }, onClickRetry = {}, onLoadNext = {},
                            )
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                assertNotNull(scene.text("5 км / 10 км"))
                val card = scene.nodes().first { it.config.contains(SemanticsActions.OnClick) }
                assertTrue(card.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                start = start.copy(distance = "<b>21 км</b>")
                scene.settle()
                assertNotNull(scene.text("21 км"))
                assertTrue(scene.nodes().any { it.config.getOrNull(SemanticsProperties.Focused) == true })
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                scene.settle()
                assertEquals(listOf(start.id), opened)
            }
        }
    }

    @Test
    fun webInitialGridWaitsOnlyForTheSkeletonAndNeverDelaysData() {
        var state by mutableStateOf(StartsTabUiState(isLoading = true))
        ImageComposeScene(390, 844) {
            CompositionLocalProvider(LocalWebRendering provides true) {
                SauceTheme {
                    StartsScreenList(
                        page = StartsRepository.DEFAULT_STARTS_PAGE,
                        state = state, onClickItem = {}, onClickRetry = {}, onLoadNext = {},
                    )
                }
            }
        }.use { scene ->
            scene.render(time).close()
            scene.render(time + 16_000_000L).close()
            assertNull(scene.text("Стартуем вместе"))
            state = StartsTabUiState(items = listOf(sampleStart()))
            scene.render(time + 32_000_000L).close()
            assertNotNull(scene.text(sampleStart().name))
            assertNotNull(scene.text("Стартуем вместе"))
            state = StartsTabUiState(isLoading = true)
            scene.settle()
            assertNotNull(scene.text("Стартуем вместе"))
            assertNotNull(scene.description("Загрузка стартов"))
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
