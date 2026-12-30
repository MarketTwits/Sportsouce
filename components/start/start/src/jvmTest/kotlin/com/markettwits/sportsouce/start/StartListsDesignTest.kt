package com.markettwits.sportsouce.start

import com.markettwits.sportsouce.start.cloud.model.result.v1.StartMemberResultV1
import com.markettwits.sportsouce.start.data.start.mapper.result.StartMembersResultsToUiMapperBase
import com.markettwits.core_ui.items.theme.LightSauceColors
import com.markettwits.core_ui.items.theme.DarkSauceColors
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.sportsouce.profile.results.domain.MyResult
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.*
import androidx.paging.PagingData
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.presentation.common.components.StartListSearchBar
import com.markettwits.sportsouce.start.presentation.membres.components.*
import com.markettwits.sportsouce.start.presentation.membres.models.*
import com.markettwits.sportsouce.start.presentation.result.components.*
import com.markettwits.sportsouce.start.presentation.result.model.*
import com.markettwits.sportsouce.start.presentation.result.store.StartMemberResultsStore
import kotlinx.coroutines.flow.flowOf
import java.io.File
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class StartListsDesignTest {
    private val single = StartMembersUi.Single(11, "Александр Константинович", "Константинопольский", "Трейл 21 километр", "Клуб любителей длинных дистанций", "Мужчины 35–39 лет", "Петропавловск-Камчатский")
    private val team = StartMembersUi.Team(listOf(StartMembersUi.TeamMember(21, "Александра", "Иванова"), StartMembersUi.TeamMember(22, "Константин", "Петров")), "Эстафета 4 × 5 километров", "Команда с длинным названием", "Смешанная", "Новосибирск")
    private val result = MemberResult("12345", linkedMapOf(1 to "00:18:34.52", 2 to "01:12:40.16"), single.distance, single.group, 11, "${single.surname} ${single.name}", 123, "01:12:40.16", "Мужчины", "+00:03:15.07", 315, single.team)

    @Test
    fun participantAndResultLoadingExposeOneLabelAndNoCardActions() {
        for (results in listOf(false, true)) for (dark in listOf(false, true)) {
            val label = if (results) "Загрузка результатов" else "Загрузка участников"
            ImageComposeScene(320, 920, density = Density(1f, if (dark) 2f else 1f)) {
                SauceTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                        if (results) StartMemberResultsShimmer(showCount = true) else StartMembersShimmer(showCount = true)
                    }
                }
            }.use { scene ->
                scene.settle()
                assertEquals(1, scene.nodes().count { label in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() })
                assertTrue(scene.targets().isEmpty())
                scene.save("start-list-loading-$results-$dark")
            }
        }
    }

    @Test
    fun participantsAndTeamsKeepTheirDetailsAndExpansionDoesNotLeakToAnotherItem() {
        for (color in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) for (scale in listOf(1f, 2f)) {
            val dark = color != LightSauceColors
            var current by mutableStateOf<StartMembersUi>(single)
            ImageComposeScene(width = 320, height = 1300, density = Density(1f, scale)) {
                SauceTheme(colors = color, darkTheme = dark) {
                    CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                        Column(Modifier.fillMaxSize().background(SauceTheme.colors.background).padding(16.dp)) {
                            StartMemberCard(current)
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                assertTrue(scene.texts().any { it == "${single.surname} ${single.name}" }, "Full participant name must be preserved")
                assertFalse(scene.texts().any { it.contains(single.city) })
                assertEquals(1, scene.texts().count { it == single.team })
                assertEquals(1, scene.texts().count { it == "Группа ${single.group}" })
                scene.assertTextFits()
                val action = scene.targets().single()
                assertTrue(action.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.save("participants-compact-${if (color == DeepBlackSauceColors) "black" else if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
                scene.click(scene.targets().single().boundsInRoot.center)
                assertTrue(scene.texts().any { it == "${single.surname} ${single.name}" }, "Expansion must preserve the full name")
                assertTrue(scene.texts().any { it.contains(single.city) })
                assertEquals(1, scene.texts().count { it.contains(single.team) })
                assertEquals(1, scene.texts().count { it.contains(single.group) })
                scene.assertTextFits()
                scene.save("participants-refined-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
                current = team; scene.settle()
                assertEquals(1, scene.texts().count { it == team.team })
                assertTrue("Группа ${team.group}" in scene.texts())
                assertTrue(scene.texts().any { it.contains("Иванова Александра") })
                assertTrue(scene.texts().any { it.contains("Петров Константин") })
                assertEquals("Подробности свёрнуты", scene.targets().single().config[SemanticsProperties.StateDescription])
                scene.click(scene.targets().single().boundsInRoot.center)
                assertTrue(scene.texts().any { it.contains(team.city) })
                scene.assertTextFits()
            }
        }
    }

    @Test
    fun expandingACardMovesTheFollowingRowGraduallyAndKeepsFocus() {
        ImageComposeScene(380, 990) {
            SauceTheme(darkTheme = true) {
                Column {
                    StartMemberCard(single)
                    Text("После карточки")
                }
            }
        }.use { scene ->
            fun nextTop() = scene.unmergedNodes().first {
                it.config.getOrNull(SemanticsProperties.Text)?.singleOrNull()?.text == "После карточки"
            }.boundsInRoot.top
            scene.settle()
            val top = nextTop()
            val card = scene.targets().single()
            assertTrue(card.config[SemanticsActions.RequestFocus].action!!.invoke())
            assertTrue(card.config[SemanticsActions.OnClick].action!!.invoke())
            repeat(5) { frameTime += 16_000_000L; scene.render(frameTime).close() }
            val moving = nextTop()
            scene.settle()
            assertTrue(top < moving && moving < nextTop(), "Expected an intermediate height: $top, $moving, ${nextTop()}")
            assertTrue(scene.targets().single().config[SemanticsProperties.Focused])
            assertTrue(scene.targets().single().config[SemanticsActions.OnClick].action!!.invoke())
            scene.settle()
            assertEquals(top, nextTop(), 1f)
        }
    }

    @Test
    fun compactParticipantOmitsEmptyFieldsAndOnlyExpandsForCity() {
        var row by mutableStateOf(single.copy(team = "  Лично ", group = " М3 ", city = " "))
        ImageComposeScene(320, 600) {
            SauceTheme(darkTheme = false) { StartMemberCard(row) }
        }.use { scene ->
            scene.settle()
            assertTrue(scene.targets().isEmpty())
            assertTrue("Лично" in scene.texts())
            assertTrue("Группа М3" in scene.texts())
            row = row.copy(distance = "", group = " ", team = "")
            scene.settle()
            assertEquals(listOf("${single.surname} ${single.name}"), scene.texts())
            assertTrue(scene.targets().isEmpty())
        }
    }

    @Test
    fun resultSearchKeepsTheWholeEditorInAShortSheet() {
        for (scale in listOf(1f, 1.4f, 2f)) {
            ImageComposeScene(width = 640, height = 169, density = Density(1f, scale)) {
                SauceTheme(darkTheme = false) {
                    FindResultContent(listOf(result), emptySet(), "", onDismiss = {}, select = {})
                }
            }.use { scene ->
                fun editor() = scene.unmergedNodes().single { it.config.contains(SemanticsActions.SetText) }
                scene.settle()
                assertTrue(editor().config[SemanticsActions.RequestFocus].action!!.invoke())
                repeat(2) { scene.settle() }
                assertTrue(editor().config[SemanticsActions.SetText].action!!.invoke(AnnotatedString("750")))
                scene.settle()
                val field = editor()
                assertEquals("750", field.config[SemanticsProperties.EditableText].text)
                assertTrue(field.boundsInRoot.height >= 56f)
                assertEquals(field.size.height.toFloat(), field.boundsInRoot.height, 1f)
            }
        }
    }

    @Test
    fun resultPlacementFitsTheCaptionAsWellAsTheNumber() {
        for (scale in listOf(1f, 1.4f, 2f)) {
            var place by mutableStateOf(1)
            ImageComposeScene(width = 375, height = 1300, density = Density(1f, scale)) {
                SauceTheme(darkTheme = false) {
                    ResultCard(result = result.copy(place = place), onClickMemberResult = {})
                }
            }.use { scene ->
                for (value in listOf(1, 123, 0)) {
                    place = value
                    scene.settle()
                    scene.assertTextFits()
                    scene.assertSingleLine("Место")
                    scene.assertSingleLine(if (value == 0) "—" else value.toString())
                }
            }
        }
    }

    @Test
    fun resultValuesRemainCompleteAndClickOpensTheSameRecord() {
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            var opened: MemberResult? = null
            ImageComposeScene(width = 320, height = 1300, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) { Column(Modifier.fillMaxSize().background(SauceTheme.colors.background).padding(16.dp)) {
                    ResultCard(result = result, onClickMemberResult = { opened = it })
                } }
            }.use { scene ->
                scene.settle()
                for (value in listOf(result.name, result.group, result.team, result.distance, result.result, result.shift)) {
                    assertTrue(scene.texts().any { it.contains(value) }, "Missing $value")
                }
                assertTrue(scene.texts().any { it == result.place.toString() })
                assertTrue(scene.texts().any { it.contains(result.bodyNumber) })
                scene.assertTextFits()
                scene.assertSingleLine(result.result)
                scene.save("results-refined-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
                scene.click(scene.targets().single().boundsInRoot.center)
                assertEquals(result, opened)
            }
        }
    }

    @Test
    fun searchClearBackAndFilterActionsHaveOneAccessibleTargetEach() {
        var query by mutableStateOf("")
        var changes = 0; var back = 0; var filters = 0
        ImageComposeScene(width = 320, height = 220, density = Density(1f, 2f)) {
            SauceTheme { StartListSearchBar(query, { query = it; changes++ }, { back++ }, { query = "" }, filterCount = 0, onFilter = { filters++ }) }
        }.use { scene ->
            scene.settle()
            assertFalse(scene.texts().contains("0"))
            assertEquals(2, scene.targets().size)
            val editor = scene.nodes().single { it.config.contains(SemanticsActions.SetText) }
            assertTrue(editor.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString("Иванов")))
            scene.settle()
            assertEquals("Иванов", query); assertEquals(1, changes)
            fun clickAction(label: String) {
                val node = scene.targets().single { it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true }
                assertTrue(node.size.height >= 48 && node.size.width >= 48)
                scene.click(node.boundsInRoot.center)
            }
            clickAction("Очистить поиск"); assertEquals("", query)
            clickAction("Назад"); assertEquals(1, back)
            clickAction("Фильтры"); assertEquals(1, filters)
        }
    }

    @Test
    fun sharedFilterChipsPreserveSelectedStatesAndEventPayloads() {
        val state = StartMemberResultsStore.State(flowOf(PagingData.empty()), filterState = FilterState(
            distanceFilters = listOf(DistanceFilter("Длинная дистанция 21 километр", true)),
            groupFilters = listOf(GroupFilter("Мужчины 35–39 лет", false)), genderFilters = listOf(GenderFilter("Мужчины", true))))
        val intents = mutableListOf<StartMemberResultsStore.Intent>()
        ImageComposeScene(width = 320, height = 1300, density = Density(1f, 2f)) {
            SauceTheme { ResultFiltersContent(state) { intents += it } }
        }.use { scene ->
            scene.settle(); scene.assertTextFits()
            val selected = scene.nodes().filter { it.config.getOrNull(SemanticsProperties.Selected) == true }
            assertEquals(2, selected.size)
            val group = scene.targets().single { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == "Мужчины 35–39 лет" } == true }
            scene.click(group.boundsInRoot.center)
            assertEquals(StartMemberResultsStore.Intent.OnGroupFilterToggle("Мужчины 35–39 лет"), intents.single())
            val distance = scene.targets().single { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == "Длинная дистанция 21 километр" } == true }
            scene.click(distance.boundsInRoot.center)
            assertEquals(StartMemberResultsStore.Intent.OnDistanceFilterToggle(state.filterState.distanceFilters.single()), intents.last())
        }
    }

    @Test
    @OptIn(InternalComposeUiApi::class)
    fun participantGroupsSupportKeyboardAndResetInAllThemes() {
        val groups = listOf(MembersFilterGroup("Дистанция", listOf(MembersFilterItem.Selected("21 км"))),
            MembersFilterGroup("Пол", listOf(MembersFilterItem.Base("Женщины"))),
            MembersFilterGroup("Группа", listOf(MembersFilterItem.Base("Ж3"), MembersFilterItem.Selected("Ж4"))))
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            val actions = mutableListOf<Pair<String, String>>()
            var cleared = false
            ImageComposeScene(width = 360, height = 950, density = Density(1f, 1.5f)) {
                CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                    SauceTheme(colors, darkTheme = colors != LightSauceColors) {
                        MembersFilterContent(groups, { group, value -> actions += group to value }, { cleared = true })
                    }
                }
            }.use { scene ->
                scene.settle()
                scene.assertTextFits()
                fun target(title: String) = scene.targets().single {
                    it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == title } == true
                }
                scene.click(target("Женщины").boundsInRoot.center)
                assertTrue(target("Ж3").config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                scene.settle()
                assertEquals(listOf("Пол" to "Женщины", "Группа" to "Ж3"), actions)
                scene.click(target("Сбросить фильтры").boundsInRoot.center)
                assertTrue(cleared)
            }
        }
    }

    @Test
    fun archivedProtocolCombinesDistanceAndKeepsOriginalSplitsWhenSearchingByBib() {
        val row = StartMemberResultV1(
            id = 1, startId = 230, distance = "5 км_М", bodyNumber = "134", result = "00:18:20.71",
            circles = mapOf(1 to "0:03:51", 2 to "0:04:58", 3 to " -", 4 to "")
        )
        val rows = StartMembersResultsToUiMapperBase().mapV1(listOf(
            row, row.copy(id = 2, distance = "5 км_Ж", bodyNumber = "34", result = "00:18:20.39")
        )).rankedProtocol(230, 2)
        val filters = MemberResultsFilterApi()
        val state = filters.createInitialFilterState(rows)
        assertEquals(listOf("5 км"), state.distanceFilters.map { it.name })
        assertEquals(listOf(2, 1), filters.filterAndSort(rows, state).map { it.id })
        assertEquals(2, rows.first().place)
        val official = rows.map { it.copy(place = 1) }.rankedProtocol(230, 2)
        assertEquals(listOf(1, 1), official.map { it.place })
        assertEquals(2, filters.filterAndSort(rows, state.copy(searchQuery = "34")).single().finishers)
        assertEquals(listOf("0:03:51", "0:04:58"), rows.first().timeline().map { it.elapsed })
        assertTrue(rows.first().timeline().all { it.split.isEmpty() })
    }

    @Test
    fun finishPlacesIgnoreSearchOrderNonFinishesAndOtherDistances() {
        val rows = listOf(result, result.copy(id = 12, result = "00:20:00"), result.copy(id = 13, result = "00:20:00"),
            result.copy(id = 14, status = "dnf"), result.copy(id = 15, distance = "5 км"))
        val ranked = rows.rankedProtocol(315, 5)
        assertEquals(listOf(3, 1, 1, 0, 1), ranked.map { it.place })
        assertEquals(3, ranked.first().finishers)
        assertNull(ranked[3].poster(RaceEvent(), null))
        assertTrue(rows.rankedProtocol(315, 6).all { it.place == 0 })
        val account = PersonalProtocol(results = listOf(MyResult("my", startId = 315, resultText = result.result, bib = "12345")))
        assertEquals(setOf(11), account.match(ranked.take(4)).keys)
        assertTrue(account.match(ranked).isEmpty(), "Ambiguous bib and time must not identify an athlete")
        assertTrue(account.match(listOf(result.copy(startId = 1))).isEmpty())
    }

    @Test
    fun checkpointSplitsPreserveApiValuesAndSkipGapsAndClockResets() {
        val row = result.copy(checkpoints = listOf(
            ResultCheckpoint("А", "00:05:12.22", "05:12.22"),
            ResultCheckpoint("Б", "00:11:12.77", ""),
            ResultCheckpoint("В", "", ""),
            ResultCheckpoint("Г", "00:21:00", ""),
            ResultCheckpoint("Д", "00:00:02", ""),
        ))
        assertEquals(listOf("05:12.22", "6:00.55", "", "", ""), row.timeline().map { it.split })
    }

    @Test
    fun finishAndShareActionStayReadableInAllThemes() {
        for (color in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) for (scale in listOf(1f, 2f)) {
            var shared = false
            ImageComposeScene(320, 2350, density = Density(1f, scale)) {
                SauceTheme(colors = color, darkTheme = color != LightSauceColors) {
                    CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                        MemberResultDetailed(result.copy(distance = "18 км", finishers = 285, groupPlace = 2,
                            groupFinishers = 42, checkpoints = listOf(ResultCheckpoint("Финиш", "01:12:40.16", "10:30.17"))),
                            onShare = { shared = true })
                    }
                }
            }.use { scene ->
                scene.settle()
                scene.assertTextFits()
                scene.assertSingleLine(result.result)
                assertFalse(scene.texts().any { it.startsWith("ID ") })
                val action = scene.targets().single { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { text -> text.text == "Поделиться результатом" } }
                assertTrue(action.config[SemanticsActions.RequestFocus].action!!.invoke())
                assertTrue(action.config[SemanticsActions.OnClick].action!!.invoke())
                assertTrue(shared)
            }
        }
    }

    @Test
    fun detailSheetRetainsCheckpointsAndDoesNotAddInventedMetrics() {
        var closed = 0
        ImageComposeScene(width = 320, height = 2000, density = Density(1f, 1f)) {
            SauceTheme { MemberResultDetailed(result, { closed++ }) }
        }.use { scene ->
            scene.settle(); scene.assertTextFits()
            assertTrue(scene.texts().contains("КП 1")); assertTrue(scene.texts().contains("КП 2"))
            assertTrue(scene.texts().contains("00:18:34.52"))
            assertFalse(scene.texts().contains("Темп"))
            val close = scene.targets().single { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == "Закрыть" } == true }
            scene.click(close.boundsInRoot.center); assertEquals(1, closed)
        }
    }

    @Test
    fun listPreviewsShowActualRowsInBothThemes() {
        for (dark in listOf(false, true)) for (results in listOf(false, true)) {
            ImageComposeScene(width = 390, height = 1000, density = Density(1f)) {
                SauceTheme(darkTheme = dark) {
                    Column(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                        StartListSearchBar("", {}, {}, {}, onFilter = {})
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (results) "Результаты" else "Участники", Modifier.fillMaxWidth(), style = androidx.compose.material3.MaterialTheme.typography.titleLarge, color = SauceTheme.colors.textPrimary)
                            if (results) {
                                listOf(
                                    result.copy(name = "Иванова Александра", place = 1, bodyNumber = "128", distance = "Трейл 21 км", group = "Женщины 30–39", team = "Беговой клуб", result = "01:42:18", shift = "00:00:00"),
                                    result.copy(name = "Петров Константин", place = 2, bodyNumber = "247", distance = "Трейл 21 км", group = "Мужчины 30–39", team = "", result = "01:44:05", shift = "+00:01:47"),
                                    result.copy(name = "Смирнова Анна", place = 3, bodyNumber = "312", distance = "Трейл 21 км", group = "Женщины 30–39", team = "Спорт Союз", result = "01:46:32", shift = "+00:04:14"),
                                ).forEach { ResultCard(result = it, onClickMemberResult = {}) }
                            } else {
                                StartMemberCard(single.copy(name = "Александра", surname = "Иванова", distance = "Трейл 21 км", group = "Женщины 30–39", city = "Новосибирск", team = "Беговой клуб"))
                                StartMemberCard(single.copy(id = 12, name = "Константин", surname = "Петров", distance = "Трейл 12 км"))
                                StartMemberCard(team.copy(team = "Спорт Союз", distance = "Эстафета 4 × 5 км"))
                            }
                        }
                    }
                }
            }.use { scene ->
                scene.settle(); scene.assertTextFits()
                scene.save("${if (results) "results" else "participants"}-list-refined-${if (dark) "dark" else "light"}")
            }
        }
    }

    @Test
    fun wideParticipantsExposeDetailsAndEmptyResultFieldsDoNotCreateLabels() {
        ImageComposeScene(width = 1000, height = 700) {
            SauceTheme { StartMemberCard(single) }
        }.use { scene ->
            scene.settle(); scene.assertTextFits()
            assertTrue(scene.texts().contains(single.city))
            assertTrue(scene.targets().isEmpty(), "A fully expanded desktop row must not have a disclosure action")
        }
        ImageComposeScene(width = 240, height = 1300, density = Density(1f, 2f)) {
            SauceTheme(darkTheme = true) {
                ResultCard(result = result.copy(bodyNumber = "", distance = "", team = "", group = "", shift = ""), onClickMemberResult = {})
            }
        }.use { scene ->
            scene.settle(); scene.assertTextFits()
            assertTrue(scene.texts().contains(result.result))
            scene.assertSingleLine(result.result)
            assertFalse(scene.texts().any { it.contains("Отставание") || it.startsWith("№") })
        }
    }

    private fun ImageComposeScene.assertTextFits() {
        for (node in unmergedNodes()) {
            if (node.config.contains(SemanticsProperties.EditableText)) continue
            val layouts = mutableListOf<TextLayoutResult>()
            node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.let { readLayout ->
                assertTrue(readLayout(layouts))
            }
            layouts.forEach { assertFalse(it.hasVisualOverflow, "Clipped: ${it.layoutInput.text}, size=${it.size}, width=${it.didOverflowWidth}, height=${it.didOverflowHeight}, font=${it.layoutInput.style.fontSize}, lineHeight=${it.layoutInput.style.lineHeight}, constraints=${it.layoutInput.constraints}") }
        }
    }
    private fun ImageComposeScene.assertSingleLine(value: String) {
        val layouts = unmergedNodes().flatMap { node ->
            val results = mutableListOf<TextLayoutResult>()
            node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.let { readLayout ->
                assertTrue(readLayout(results))
            }
            results
        }.filter { it.layoutInput.text.text == value }
        assertTrue(layouts.isNotEmpty(), "Missing text layout for $value")
        layouts.forEach { assertEquals(1, it.lineCount, "Expected a single line for $value") }
    }

    private var frameTime = System.nanoTime()
    private fun ImageComposeScene.click(at: Offset) {
        sendPointerEvent(PointerEventType.Press, at); settle()
        sendPointerEvent(PointerEventType.Release, at)
        sendPointerEvent(PointerEventType.Move, Offset(-1f, -1f)); settle()
    }
    private fun ImageComposeScene.settle() { repeat(12) { frameTime += 100_000_000L; render(frameTime).close() } }
    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.rootSemanticsNode) }
    }
    private fun ImageComposeScene.unmergedNodes(): List<SemanticsNode> {
        fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }
    private fun ImageComposeScene.targets() = nodes().filter { it.config.contains(SemanticsActions.OnClick) && !it.config.contains(SemanticsProperties.EditableText) }
    private fun ImageComposeScene.texts() = nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty().map { text -> text.text } }
    private fun ImageComposeScene.save(name: String) {
        frameTime += 100_000_000L
        render(frameTime).use { img -> img.encodeToData()!!.use { data ->
            File("build/design-system/$name.png").apply { parentFile.mkdirs(); writeBytes(data.bytes) }
        } }
    }
}
