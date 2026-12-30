package com.markettwits.sportsouce.start

import com.markettwits.sportsouce.start.presentation.membres.models.MembersDistance
import com.markettwits.core_ui.items.screens.FullImageContent
import com.markettwits.core_ui.items.seasonal.LocalSeasonalEvent
import com.markettwits.core_ui.items.seasonal.SeasonalEvent
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceEffectsProvider
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.*
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.event.EventContent
import com.markettwits.core_ui.items.event.consumed
import com.markettwits.core_ui.items.event.triggered
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.DarkSauceColors
import com.markettwits.core_ui.items.theme.LightSauceColors
import com.markettwits.sportsouce.start.presentation.comments.components.StartCommentsCompactPanel
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle
import com.markettwits.sportsouce.start.cloud.model.start.fields.*
import com.markettwits.sportsouce.start.domain.StartItem
import com.markettwits.sportsouce.start.domain.StartParticipantInfo
import com.markettwits.sportsouce.start.domain.ReviewCriterionScore
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.start.presentation.membres.models.StartMembersUi
import com.markettwits.sportsouce.start.presentation.result.components.EmptyMemberResults
import com.markettwits.sportsouce.start.presentation.start.components.*
import com.markettwits.sportsouce.start.presentation.start.screen.StartScreenInnerContent
import com.markettwits.sportsouce.start.presentation.start.store.StartScreenStore
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import com.markettwits.sportsouce.start.support.presentation.component.StartSupportComponent
import com.markettwits.sportsouce.start.support.presentation.store.StartSupportStore
import com.markettwits.sportsouce.start.support.domain.StartDonationCheck
import androidx.compose.ui.text.AnnotatedString
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class StartDetailsDesignTest {
    @Test
    fun posterBackdropKeepsTheImageUnderTheTintAndFadesWithScroll() {
        val poster = java.io.File.createTempFile("start-poster", ".png")
        try {
            val image = java.awt.image.BufferedImage(48, 72, java.awt.image.BufferedImage.TYPE_INT_RGB)
            val colors = IntArray(48 * 72) { if (it % 48 < 32) 0xFFFF0000.toInt() else 0xFF0000FF.toInt() }
            image.setRGB(0, 0, 48, 72, colors, 0, 48)
            javax.imageio.ImageIO.write(image, "png", poster)
            for (palette in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
                var scroll by mutableIntStateOf(0)
                ImageComposeScene(320, 500) {
                    SauceTheme(colors = palette, darkTheme = palette !== LightSauceColors) {
                        Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                            FullImageContent(imageUrl = poster.toURI().toString(),
                                backgroundColor = SauceTheme.colors.background, backdropScrollOffset = { scroll })
                        }
                    }
                }.use { scene ->
                    var t = System.nanoTime()
                    fun frame() = scene.render(t.also { t += 100_000_000L }).use { it.toComposeImageBitmap().toPixelMap() }
                    var pixels = frame()
                    val plain = pixels[3, 480]
                    for (i in 1..120) {
                        if (pixels[160, 165].red > .95f && pixels[160, 165].green < .05f) break
                        Thread.sleep(10)
                        pixels = frame()
                    }
                    assertTrue(pixels[160, 165].red > .95f && pixels[160, 165].green < .05f)
                    repeat(6) { pixels = frame() }
                    val left = pixels[32, 110]
                    val right = pixels[288, 110]
                    assertTrue(left.green in (plain.green * .55f)..(plain.green * .85f + .02f))
                    assertTrue(left.red > right.red + .15f && right.blue > left.blue + .15f)
                    scroll = 500
                    repeat(3) { pixels = frame() }
                    assertEquals(plain, pixels[32, 110])
                    assertEquals(plain, pixels[288, 110])
                    assertTrue(pixels[160, 165].green < .05f)
                }
            }
        } finally { poster.delete() }
    }

    @Test
    fun seasonalArtworkStaysBesideThePosterAndFadesWithIt() {
        for (palette in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            var holiday by mutableStateOf<SeasonalEvent?>(null)
            var effects by mutableStateOf(SauceEffects.Full)
            var scroll by mutableIntStateOf(0)
            ImageComposeScene(320, 420, density = Density(1f, 2f)) {
                SauceTheme(colors = palette, darkTheme = palette !== LightSauceColors) {
                    SauceEffectsProvider(effects) {
                        CompositionLocalProvider(LocalSeasonalEvent provides holiday) {
                            Box(Modifier.fillMaxSize().background(palette.background)) {
                                FullImageContent(imageUrl = "", backdropScrollOffset = { scroll })
                            }
                        }
                    }
                }
            }.use { scene ->
                var t = System.nanoTime()
                fun frame() = scene.render(t.also { t += 200_000_000L }).use { it.toComposeImageBitmap().toPixelMap() }
                repeat(5) { frame() }
                val plain = frame()
                for (mode in listOf(SauceEffects.Full, SauceEffects.Minimal)) {
                    effects = mode
                    holiday = null
                    scroll = 0
                    repeat(3) { frame() }
                    val base = frame()
                    for (event in SeasonalEvent.entries) {
                        holiday = event
                        val decorated = frame()
                        fun changedAt(x: Int, y: Int) = decorated[x, y] != base[x, y]
                        for (side in listOf(0..69, 250..319)) {
                            assertTrue(side.any { x -> (240..318).any { y -> changedAt(x, y) } })
                        }
                        assertFalse((0..319 step 3).any { x -> (0..419 step 3).any { y ->
                            (x in 71..248 || y < 52 || y >= 322) && changedAt(x, y)
                        } })
                        scroll = 420
                        repeat(2) { frame() }
                        val collapsed = frame()
                        assertEquals(plain[0, 400], collapsed[32, 290])
                        scroll = 0
                    }
                }
            }
        }
    }

    private val person = Organizer(1, "", true, name = "Беговой клуб Спорт Союз", phone = "+7 999 000-00-00",
        socialNetworks = listOf(SocialNetwork("vk", 1, 1, null, "https://example.com/vk"),
            SocialNetwork("telegram", 2, 1, null, "https://example.com/tg"),
            SocialNetwork("other", 3, 1, null, "https://example.com/other")), startId = 315)
    private val members = listOf(
        StartMembersUi.Single(1, "Анна", "Иванова", "Трейл 12 км", "", "", ""),
        StartMembersUi.Single(2, "Иван", "Петров", "Трейл 12 км", "", "", ""),
        StartMembersUi.Team(emptyList(), "Эстафета 4 × 5 км", "Спорт Союз", "", ""))
    private fun distance(id: Int, name: String) = DistinctDistance(null, null, null, null,
        format = null, id = id, infiniteSlots = true, name = name, openSlots = null,
        orderNumber = id, slots = null, stages = emptyList(), staticPrice = null)
    private val distances = listOf(distance(1, "Трейл 12 км"), distance(2, "Трейл 21 км"),
        distance(3, "Эстафета 4 × 5 км"), distance(4, "Детский старт 1 км"))
    private val rating = StartItem.ReviewState.Rated(StartItem.ReviewScores(4.25, 5, null, listOf(
        ReviewCriterionScore("Локация", 4.0),
        ReviewCriterionScore("Трасса", 5.0),
        ReviewCriterionScore("Организация", 3.0),
    )))
    private val files = (1..4).map { StartItem.Result(it, "Документ $it: информация для участников", "https://example.com/$it.pdf") }

    @Test
    fun latestUpdateCentersContentAndKeepsTheActionVisibleAtDifferentWidths() {
        val message = "Обновлено: Уточнено время старта и место выдачи номеров"
        for ((width, scale) in listOf(320 to 1f, 320 to 2f, 768 to 1f)) {
            var clicks = 0
            startDetailsScene(width = width, height = 300, density = Density(1f, scale)) {
                SauceTheme(darkTheme = scale == 2f) {
                    Box(Modifier.fillMaxSize().background(SauceTheme.colors.background).padding(16.dp)) {
                        StartLatestUpdate(Modifier, StartParticipantInfo.Update("30 ноября 2026",
                            "Уточнено время старта и место выдачи номеров", null)) { clicks++ }
                    }
                }
            }.use { scene ->
                scene.settle()
                fun bounds(text: String) = scene.nodes().single {
                    it.config.getOrNull(SemanticsProperties.Text)?.any { label -> label.text == text } == true
                }.boundsInRoot
                val label = bounds(message)
                val button = bounds("Все изменения")
                if (width <= 320) {
                    assertEquals(width / 2f, label.center.x, 1f)
                    assertEquals(width / 2f, button.center.x, 1f)
                    assertTrue(label.bottom <= button.top)
                } else {
                    assertEquals(label.center.y, button.center.y, 1f)
                    assertTrue(label.right < button.left)
                }
                scene.click("Все изменения")
                assertEquals(1, clicks)
                scene.save("start-latest-update-$width-${scale.toInt()}")
            }
        }
    }

    @Test
    fun starFillTracksPartialScoresWithoutChangingTheSilhouette() {
        for (palette in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            val scores = listOf(0f, .5f, 1f, 4.7f, 5f)
            ImageComposeScene(120, 100) {
                SauceTheme(colors = palette, darkTheme = palette !== LightSauceColors) {
                    Column(Modifier.background(palette.background)) {
                        scores.forEach { RatingStars(it / 5f) }
                    }
                }
            }.use { scene ->
                scene.settle()
                scene.render(time + 100_000_000L).use { image ->
                    val pixels = image.toComposeImageBitmap().toPixelMap()
                    val filled = scores.indices.map { index ->
                        (0 until 116).sumOf { x ->
                            (0 until 20).count { y -> pixels[x, index * 20 + y] == palette.action }
                        }
                    }
                    assertEquals(0, filled.first())
                    assertTrue(filled.zipWithNext().all { (a, b) -> a < b }, filled.toString())
                    assertEquals(.5f, filled[1].toFloat() / filled[2], .08f)
                    assertEquals(5 * filled[2], filled.last())
                }
            }
        }
    }

    @Test
    fun ratingPanelShowsTenPointScaleAndAllParticipantCriteria() {
        val criteria = listOf(
            ReviewCriterionScore("Трасса и разметка", 6.0), ReviewCriterionScore("Площадка старта", 5.25),
            ReviewCriterionScore("Работа команды, волонтёров", 8.0), ReviewCriterionScore("Удобства и комфорт", 5.0),
            ReviewCriterionScore("Стартовый пакет", 8.0), ReviewCriterionScore("Награждение", 4.0),
            ReviewCriterionScore("Вероятность рекомендации друзьям", 8.0),
        )
        val state = StartItem.ReviewState.Rated(StartItem.ReviewScores(6.29, 10, 1, criteria))
        for ((dark, scale) in listOf(false to 1f, true to 1f, false to 2f, true to 2f)) {
            startDetailsScene(width = 320, height = 1250, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                        StartReviewPanel(reviewState = state)
                    }
                }
            }.use { scene ->
                scene.settle()
                assertTrue("6,29 из 10" in scene.texts())
                assertTrue("1 отзыв" in scene.texts())
                val bars = scene.nodes().filter { it.config.contains(SemanticsProperties.ProgressBarRangeInfo) }
                assertEquals(7, bars.size)
                criteria.zip(bars).forEach { (criterion, bar) ->
                    assertEquals(listOf(criterion.title), bar.config[SemanticsProperties.ContentDescription])
                    assertEquals((criterion.score / 10).toFloat(),
                        bar.config[SemanticsProperties.ProgressBarRangeInfo].current)
                    assertFalse(bar.config.contains(SemanticsActions.RequestFocus))
                }
                assertEquals("5,25/10", bars[1].config[SemanticsProperties.StateDescription])
                scene.assertTextFits()
                if (!dark && scale == 1f) scene.save("start-ten-point-review")
            }
        }
    }

    @Test
    fun participantTabsFillTheMobileWidthEvenlyAndKeepLabelsReadable() {
        val info = StartParticipantInfo(
            guide = listOf(
                StartParticipantInfo.GuideSection("Получение стартовых пакетов",
                    "<p>Возьмите паспорт и медицинскую справку. Пакеты выдают в зоне регистрации.</p>"),
                StartParticipantInfo.GuideSection("Как добраться", "<p>Вход со стороны стадиона.</p>"),
            ),
            program = listOf(
                StartParticipantInfo.ProgramDay("20 сентября 2026", listOf(
                    StartParticipantInfo.ProgramItem("08:00", "Выдача стартовых пакетов", "ЛДС «Сибирь»"),
                    StartParticipantInfo.ProgramItem("10:30", "Старт на дистанцию 12 км", "Стартовый городок"),
                    StartParticipantInfo.ProgramItem("В течение дня", "Награждение победителей", null),
                )),
            ),
            faq = listOf(
                StartParticipantInfo.FaqEntry("Можно ли забрать пакет за другого участника?", "Да, по доверенности."),
                StartParticipantInfo.FaqEntry("Где оставить вещи?", "Камера хранения открыта в стартовом городке."),
            ),
            updates = listOf(
                StartParticipantInfo.Update("18 сентября 2026", "Время старта на 12 км перенесено на 10:30.", "Программа"),
                StartParticipantInfo.Update("18 сентября 2026", "Опубликована схема стартового городка.", null),
                StartParticipantInfo.Update("15 сентября 2026", "Добавили информацию о парковке.", "Гид"),
            ),
        )
        for ((width, scale) in listOf(320 to 1f, 390 to 1f, 320 to 2f, 768 to 1f)) {
            var selected by mutableStateOf(StartParticipantSection.Program)
            startDetailsScene(width = width, height = 720, density = Density(1f, scale)) {
                SauceTheme(darkTheme = scale == 2f) {
                    Box(Modifier.fillMaxSize().background(SauceTheme.colors.background).padding(horizontal = 16.dp)) {
                        StartParticipantInfoPanels(
                            state = StartScreenStore.ParticipantInfoState(data = info),
                            selectedSection = selected,
                            onSelect = { selected = it },
                            onRetry = {},
                        )
                    }
                }
            }.use { scene ->
                scene.settle()
                val tabs = scene.nodes().filter { it.config.getOrNull(SemanticsProperties.Role) == Role.Tab }
                assertEquals(4, tabs.size)
                assertTrue(tabs.all { it.size.width >= 48 && it.size.height >= 48 })
                assertTrue(tabs.maxOf { it.size.width } - tabs.minOf { it.size.width } <= 1)
                val rows = tabs.groupBy { it.boundsInRoot.top }
                assertEquals(if (scale == 2f) 2 else 1, rows.size)
                rows.values.forEach { row ->
                    assertEquals(16f, row.first().boundsInRoot.left, 1f)
                    // Material gives each tab the same integer width, leaving at most one row's rounding remainder.
                    assertEquals(width - 16f, row.last().boundsInRoot.right, (row.size - 1).toFloat())
                }
                fun textBounds(value: String) = scene.nodes(unmerged = true).single { node ->
                    node.config.contains(SemanticsActions.GetTextLayoutResult) &&
                        node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == value } == true
                }.boundsInRoot

                for (section in StartParticipantSection.entries) {
                    scene.click(section.tab)
                    assertEquals(section, selected)
                    if (section == StartParticipantSection.Program) {
                        val time = textBounds("08:00")
                        val title = textBounds("Выдача стартовых пакетов")
                        if (scale == 2f) assertTrue(time.bottom <= title.top)
                        else assertTrue(time.right <= title.left)
                    }
                    if (section == StartParticipantSection.Faq) {
                        val (first, next) = info.faq
                        val answer = textBounds(first.answer)
                        val gapAbove = answer.top - textBounds(first.question).bottom
                        val gapBelow = textBounds(next.question).top - answer.bottom
                        assertTrue(gapAbove >= 24f, "Question to answer: $gapAbove, width=$width scale=$scale")
                        assertTrue(gapBelow >= 32f, "Answer to next question: $gapBelow, width=$width scale=$scale")
                    }
                    if (width <= 390) scene.save("start-participant-${section.name.lowercase()}-$width-${scale.toInt()}")
                    scene.nodes(unmerged = true).forEach { node ->
                        val layouts = mutableListOf<TextLayoutResult>()
                        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.let { readLayout ->
                            assertTrue(readLayout(layouts))
                        }
                        layouts.forEach { layout ->
                            val label = layout.layoutInput.text.text
                            if (StartParticipantSection.entries.any { it.tab == label }) {
                                assertEquals(1, layout.lineCount, label)
                            }
                            val inkWidth = (0 until layout.lineCount).maxOfOrNull {
                                layout.getLineRight(it) - layout.getLineLeft(it)
                            } ?: 0f
                            assertTrue(inkWidth <= layout.size.width + 1f, "Clipped text: $label")
                        }
                    }
                }
            }
        }
    }

    @Test
    fun sectionsKeepLongTextReadableInBothThemesAndAtLargeFontSizes() {
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            var bodySize = TextUnit.Unspecified
            startDetailsScene(width = 390, height = 1800, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    bodySize = MaterialTheme.typography.bodyMedium.fontSize
                    Column(Modifier.fillMaxSize().background(SauceTheme.colors.background).sauceVerticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        StartTitle(title = "Кросс трейл Альбатрос — осенний старт")
                        StartDescription(Modifier, "<p>Кросс по лесным тропам</p>")
                        StartExtraFieldsPanel(place = "Новосибирск, Горнолыжный комплекс Альбатрос", organizers = listOf(person), startDate = "20 сентября 2026")
                        StartEntryActions(membersCount = 123456, resultsCount = 1234, onClickMembers = {}, onClickResults = {})
                        StartConditionGrid(conditionItems = listOf(StartItem.ConditionDetail.Regulation("<p>Регламент</p>"), StartItem.ConditionDetail.Statement("<p>Положение</p>")))
                        StartDistanceInfo(distances = distances, membersUi = members)
                        StartReviewPanel(reviewState = rating)
                        StartAllFiles(results = files) {}
                        StartOrganizers(organizer = listOf(person), onClickPhone = {}, onClickUrl = {})
                    }
                }
            }.use { scene ->
                scene.settle(); scene.assertTextFits()
                val description = scene.nodes(unmerged = true).first { node ->
                    node.config.contains(SemanticsActions.GetTextLayoutResult) &&
                        node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { "Кросс по лесным тропам" in it.text }
                }
                val layouts = mutableListOf<TextLayoutResult>()
                assertTrue(description.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts))
                assertEquals(bodySize, layouts.first().layoutInput.style.fontSize)
                for (value in listOf("Кросс трейл Альбатрос — осенний старт", "123456", "1234", person.name)) {
                    assertTrue(scene.texts().contains(value), "Missing $value")
                }
                assertTrue(scene.nodes().any { it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Локация") == true })
                val headingLefts = listOf("Дистанции", "Регистрации").map { label ->
                    scene.nodes(unmerged = true).first { node -> node.config.contains(SemanticsActions.GetTextLayoutResult) &&
                        node.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == label } == true }.positionInRoot.x
                }
                headingLefts.forEach { assertEquals(headingLefts.first(), it, 0.5f,
                    "Navigation and section headings must share the same icon/text grid") }
                scene.save("start-details-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
            }
        }
    }

    @Test
    fun entryRowsKeepOneActionAndOriginalCountsAndHideWhenEmpty() {
        var participants = 0; var results = 0
        startDetailsScene(width = 320, height = 650, density = Density(1f, 2f)) {
            SauceTheme { Column {
                StartEntryActions(membersCount = 0, resultsCount = 0,
                    onClickMembers = { error("Empty action clicked") }, onClickResults = { error("Empty action clicked") })
                StartEntryActions(membersCount = 12345, resultsCount = 678,
                    onClickMembers = { participants++ }, onClickResults = { results++ })
            } }
        }.use { scene ->
            scene.settle(); scene.assertTextFits(); assertEquals(2, scene.targets().size)
            scene.targets().forEach { assertTrue(it.size.height >= 48 && it.size.width >= 48) }
            scene.click("Участники"); scene.click("Результаты")
            assertEquals(1, participants); assertEquals(1, results)
            assertTrue(scene.texts().contains("12345")); assertTrue(scene.texts().contains("678"))
        }
    }

    @Test
    fun unpublishedTimesAreDistinctFromAnEmptyFilteredSearch() {
        var filtered by mutableStateOf(false)
        startDetailsScene(360, 800, Density(1f, 1.5f)) {
            SauceTheme { EmptyMemberResults(filtered) }
        }.use { scene ->
            scene.settle()
            assertTrue("Таблица результатов пока пуста" in scene.texts())
            assertFalse(scene.texts().any { "фильтр" in it })
            filtered = true
            scene.settle()
            assertTrue("Результаты не найдены" in scene.texts())
            assertTrue(scene.texts().any { "фильтр" in it })
        }
    }

    @OptIn(InternalComposeUiApi::class)
    @Test
    fun publishedProtocolsStaySeparateFromEmptyOrValidLinks() {
        val protocols = listOf("5 км группы", "эстафета", "5км абсолют").mapIndexed { index, name ->
            StartItem.Result(index, name, "https://example.com/$index.pdf?download=1")
        }
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            var links by mutableStateOf(listOf(StartItem.Result(219, "", "")))
            val opened = mutableListOf<String>()
            startDetailsScene(360, 1400, Density(1f, 1.5f)) {
                CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                    SauceTheme(colors, darkTheme = colors != LightSauceColors) {
                        Column {
                            StartAllFiles(results = protocols, usefulLinks = links,
                                onClickResults = { opened += "protocol" }, onClickFile = { opened += it })
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                scene.assertTextFits()
                assertFalse(scene.texts().any { it == "Полезные ссылки" || it.startsWith("Ещё") })
                assertEquals(3, scene.texts().count { it == "PDF" })
                val button = scene.targets().single { node ->
                    node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == "Смотреть результаты старта" }
                }
                assertTrue(button.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                protocols.forEach { scene.click(it.name) }
                assertEquals(listOf("protocol") + protocols.map { it.url }, opened)
                links = links + StartItem.Result(220, "Маршрут", "https://example.com/map")
                scene.settle()
                assertTrue("Полезные ссылки" in scene.texts())
                scene.click("Маршрут")
                assertEquals("https://example.com/map", opened.last())
            }
        }
    }

    @Test
    fun fileExpansionAndLinksKeepTheirExactPayloads() {
        val opened = mutableListOf<String>()
        startDetailsScene(width = 320, height = 1600, density = Density(1f, 2f)) {
            SauceTheme {
                Column {
                    StartAllFiles(results = files, conditionFile = StartItem.ConditionFile.Base("https://example.com/rules.pdf")) { opened += it }
                }
            }
        }.use { scene ->
            scene.settle(); scene.assertTextFits()
            assertFalse(scene.texts().contains(files.last().name))
            scene.click("Ещё 1"); scene.assertTextFits()
            scene.click(files.last().name)
            assertEquals(files.last().url, opened.last())
            scene.click("Положение"); assertEquals("https://example.com/rules.pdf", opened.last())
            scene.click("Свернуть"); assertFalse(scene.texts().contains(files.last().name))
        }
    }

    @Test
    fun onlyDistancesWithUsefulDetailsExpandAndKeepKeyboardFocus() {
        val route = distances.first().copy(detailedDescription = "<p>Круг по лесу</p>")
        val duplicate = distances[1].copy(description = "<b>Трейл 21 км</b>")
        val image = distances[2].copy(detailedDescription = "<img src='https://example.org/route.jpg'>")
        assertNull(duplicate.descriptionForDetails())
        assertEquals(image.detailedDescription, image.descriptionForDetails())
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            startDetailsScene(width = 320, height = 1250, density = Density(1f, 2f)) {
                SauceTheme(colors = colors, darkTheme = colors != LightSauceColors) {
                    CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                        StartDistanceInfo(distances = listOf(route, duplicate))
                    }
                }
            }.use { scene ->
                scene.settle()
                val action = scene.targets().single()
                assertTrue(action.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.click(route.name)
                scene.assertTextFits()
                assertTrue(scene.texts().any { "Круг по лесу" in it })
                assertTrue(scene.targets().single().config[SemanticsProperties.Focused])
                scene.click(route.name)
                assertFalse(scene.texts().any { "Круг по лесу" in it })
            }
        }
    }

    @Test
    fun chartOpensExactDistanceIdsAndKeepsLargeLabelsReadable() {
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            var selected: MembersDistance? = null
            val rows = listOf(
                (members[0] as StartMembersUi.Single).copy(distanceId = 29),
                (members[1] as StartMembersUi.Single).copy(distanceId = 30),
                members[2],
            )
            startDetailsScene(width = 320, height = 1900, density = Density(1f, 2f)) {
                SauceTheme(colors = colors, darkTheme = colors != LightSauceColors) {
                    CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                        StartDistanceInfo(distances = distances, membersUi = rows, onMembers = { selected = it })
                    }
                }
            }.use { scene ->
                scene.settle()
                scene.assertTextFits()
                val target = scene.targets().single { it.config[SemanticsActions.OnClick].label == "Участники · Трейл 12 км" }
                assertTrue(target.config[SemanticsActions.RequestFocus].action!!.invoke())
                assertTrue(target.config[SemanticsActions.OnClick].action!!.invoke())
                assertEquals(MembersDistance("Трейл 12 км", listOf(29, 30)), selected)
                assertTrue(scene.nodes(true).any { it.config.getOrNull(SemanticsProperties.StateDescription) == "2 · 67%" })
            }
        }
    }

    @Test
    fun distanceExpansionAndChartValuesKeepTheOriginalGroupingIncludingTeams() {
        startDetailsScene(width = 320, height = 1400, density = Density(1f, 2f)) {
            SauceTheme { StartDistanceInfo(distances = distances, membersUi = members) }
        }.use { scene ->
            scene.settle(); scene.assertTextFits()
            assertFalse(scene.texts().contains(distances.last().name))
            scene.click("Дистанции"); assertTrue(scene.texts().contains(distances.last().name))
            val progress = scene.nodes().mapNotNull { it.config.getOrNull(SemanticsProperties.ProgressBarRangeInfo)?.current }
            assertEquals(listOf(2f / 3, 1f / 3), progress)
            scene.click("Регистрации")
            assertFalse(scene.nodes().any { it.config.contains(SemanticsProperties.ProgressBarRangeInfo) })
            scene.click("Регистрации"); scene.assertTextFits()
            assertEquals(2, scene.nodes().count { it.config.contains(SemanticsProperties.ProgressBarRangeInfo) })
        }
    }

    @OptIn(InternalComposeUiApi::class)
    @Test
    fun organizerLogosKeepTheirOriginalUrlsAndFocusAcrossThemes() {
        val networks = listOf("vk", "telegram", " Instagram ", "WhatsApp", "other", "vk").mapIndexed { i, code ->
            SocialNetwork(code, i, 1, null, if (i == 5) " " else "https://example.com/$i")
        }
        val labels = listOf("ВКонтакте", "Telegram", "Instagram", "WhatsApp", "other")
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            val opened = mutableListOf<String>()
            startDetailsScene(360, 460, Density(1f, 1.5f)) {
                CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                    SauceTheme(colors, darkTheme = colors != LightSauceColors) {
                        OrganizerContactContent(person.copy(socialNetworks = networks, phone = null),
                            { opened += it }, {}, Modifier.fillMaxSize().background(colors.surface).padding(16.dp))
                    }
                }
            }.use { scene ->
                scene.settle()
                scene.assertTextFits()
                assertEquals(labels.size, scene.targets().size)
                val theme = when (colors) {
                    LightSauceColors -> "light"
                    DeepBlackSauceColors -> "black"
                    else -> "dark"
                }
                scene.save("organizer-socials-$theme")
                for (label in labels) {
                    val button = scene.targets().single {
                        label in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
                    }
                    assertTrue(button.size.width >= 48 && button.size.height >= 48)
                    assertTrue(button.config[SemanticsActions.RequestFocus].action!!.invoke())
                    scene.settle()
                    scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                    scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                }
                assertEquals(networks.take(5).map { it.url }, opened)
            }
        }
    }

    @Test
    fun contactTargetsKeepPhoneAndSocialUrlsAndRemainAtLeast48Dp() {
        val opened = mutableListOf<String>(); val phones = mutableListOf<String>()
        startDetailsScene(width = 320, height = 1000, density = Density(1f, 2f)) {
            SauceTheme(darkTheme = true) { OrganizerContactContent(person, { opened += it }, { phones += it }) }
        }.use { scene ->
            scene.settle(); scene.assertTextFits(); assertEquals(4, scene.targets().size)
            scene.targets().forEach { assertTrue(it.size.width >= 48 && it.size.height >= 48) }
            scene.click(person.phone!!); assertEquals(listOf(person.phone), phones)
            for (label in listOf("ВКонтакте", "Telegram", "other")) scene.clickDescription(label)
            assertEquals(person.socialNetworks.map { it.url }, opened)
        }
    }

    @Test
    fun eachOrganizerHasOneFullWidthActionIncludingAvatarNameAndArrow() {
        val other = person.copy(id = 2, isMain = false, name = "Второй организатор", phone = "+7 999 111-11-11")
        startDetailsScene(width = 390, height = 1000) {
            SauceTheme { StartOrganizers(organizer = listOf(other, person), onClickUrl = {}, onClickPhone = {}) }
        }.use { scene ->
            scene.settle()
            assertEquals(2, scene.targets().size, "The arrow and avatar must not have separate actions")
            val heading = scene.nodes().single { node ->
                node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == "Контактное лицо" }
            }
            assertEquals(scene.targets().first().positionInRoot.x, heading.positionInRoot.x, 0.5f)
            for (organizer in listOf(person, other)) for (region in listOf(0f, .5f, 1f)) {
                val row = scene.targets().single { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { t -> t.text == organizer.name } }
                val bounds = row.boundsInRoot
                assertTrue(bounds.width >= 350 && bounds.height >= 48)
                val point = Offset(bounds.left + 24 + (bounds.width - 48) * region, bounds.center.y)
                time += 20_000_000L
                scene.sendPointerEvent(PointerEventType.Press, point, type = PointerType.Touch, timeMillis = time / 1_000_000)
                time += 20_000_000L
                scene.sendPointerEvent(PointerEventType.Release, point, type = PointerType.Touch, timeMillis = time / 1_000_000)
                scene.settle()
                assertTrue(scene.texts().contains("Контакты организатора"))
                assertTrue(scene.texts().contains(organizer.phone), "The contact sheet must belong to the tapped organizer")
                scene.clickDescription("Закрыть")
            }
        }
    }

    @Test
    fun conditionDocumentKeepsItsHtmlAndFileAction() {
        var opened = ""
        startDetailsScene(width = 320, height = 1000, density = Density(1f, 2f)) {
            SauceTheme { ConditionDetailContent("<p>Условия участия</p><ul><li>Документы участника</li></ul>",
                StartItem.ConditionFile.Base("https://example.com/statement.pdf"), onClickFile = { opened = it }) }
        }.use { scene ->
            scene.settle(); scene.assertTextFits()
            assertTrue(scene.texts().any { it.contains("Документы участника") })
            scene.click("Положение"); assertEquals("https://example.com/statement.pdf", opened)
        }
    }

    @Test
    fun readySectionsAppearTogetherWithoutTheOldStaggerAndSlotsArePreserved() {
        var partial by mutableStateOf(true)
        val start = startItem()
        startDetailsScene(width = 390, height = 1400) {
            SauceTheme { Column(Modifier.sauceVerticalScroll(rememberScrollState())) {
                StartScreenInnerContent(Modifier, start, recommendedStarts = emptyList(), seriesStarts = emptyList(), isPartialData = partial,
                    onClickMembers = {}, onClickMembersResults = {}, onClickFullAlbum = {}, onClickUrl = {}, onClickPhone = {},
                    onClickRetry = {}, onClickRelatedStarts = {}, onClickRecommendedStart = {},
                    comments = { Text("COMMENTS_SLOT") }, donations = { Text("DONATIONS_SLOT") })
            } }
        }.use { scene ->
            scene.settle()
            assertFalse(scene.texts().contains("Файлы протоколов"))
            partial = false
            scene.settle(frames = 6, step = 50_000_000L)
            for (label in listOf("Файлы протоколов", "Контактное лицо", "Дистанции", "Участники", "COMMENTS_SLOT", "DONATIONS_SLOT"))
                assertTrue(scene.texts().contains(label), "Ready section still hidden: $label")
        }
    }

    @OptIn(InternalComposeUiApi::class)
    @Test
    fun reviewSummaryFollowsOrganizersAndKeepsCommentsReachableByKeyboard() {
        val comments = StartItem.Comments(315, listOf(StartCommentsStoreTest.row(2, review = true)),
            postingAvailable = false)
        val start = startItem().copy(reviewState = rating, commentsRemote = comments)
        for ((dark, scale) in listOf(false to 1f, true to 2f)) {
            var opened = 0
            startDetailsScene(width = 320, height = 2600, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                        Column(Modifier.fillMaxSize().sauceVerticalScroll(rememberScrollState())) {
                            StartScreenInnerContent(Modifier, start, recommendedStarts = emptyList(),
                                seriesStarts = emptyList(), onClickMembers = {}, onClickMembersResults = {},
                                onClickFullAlbum = {}, onClickUrl = {}, onClickPhone = {}, onClickRetry = {},
                                onClickRelatedStarts = {}, onClickRecommendedStart = {},
                                donations = { Text("DONATIONS_SLOT") },
                                comments = { modifier ->
                                    StartCommentsCompactPanel(modifier, comments, onClickViewAll = { opened++ },
                                        onClickReply = { _, _ -> }, onClickShowReplies = {}, onClickTextField = {})
                                })
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                fun label(value: String) = scene.nodes().single { node ->
                    node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == value }
                }
                val lastBar = scene.nodes().last { it.config.contains(SemanticsProperties.ProgressBarRangeInfo) }
                assertTrue(label("Контактное лицо").positionInRoot.y < label("Рейтинг").positionInRoot.y)
                assertTrue(lastBar.positionInRoot.y < label("DONATIONS_SLOT").positionInRoot.y)
                assertTrue(lastBar.positionInRoot.y < label("Комментарии").positionInRoot.y)
                val viewAll = label("Все · 1")
                var action = viewAll
                while (!action.config.contains(SemanticsActions.RequestFocus)) {
                    action = checkNotNull(action.parent)
                }
                assertTrue(action.config[SemanticsActions.RequestFocus].action?.invoke() == true)
                scene.settle()
                assertTrue(scene.nodes().any { it.config.getOrNull(SemanticsProperties.Focused) == true })
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                assertEquals(1, opened)
            }
        }
    }

    @Test
    fun recommendationsScrollThroughTheScreenGuttersAndKeepOnlyOuterItemPadding() {
        val items = List(5) { i -> StartsListItem(i + 1, "Рекомендуемый старт $i", "", "25 октября 2026",
            StartsListItem.StatusCode(3, "Регистрация"), "", "", "Новосибирск", false, "4 км", views = 0) }
        for (width in listOf(320, 390, 800)) {
            var opened: StartsListItem? = null
            startDetailsScene(width, 1000, density = Density(1f)) {
                SauceTheme {
                    Column(Modifier.fillMaxSize().sauceVerticalScroll(rememberScrollState())) {
                        StartScreenInnerContent(Modifier, startItem(), recommendedStarts = items, seriesStarts = emptyList(),
                            onClickMembers = {}, onClickMembersResults = {}, onClickFullAlbum = {}, onClickUrl = {}, onClickPhone = {},
                            onClickRetry = {}, onClickRelatedStarts = {}, onClickRecommendedStart = { opened = it },
                            comments = {}, donations = {})
                    }
                }
            }.use { scene ->
                scene.settle()
                fun text(value: String) = scene.nodes(unmerged = true).first { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == value } == true }
                fun card(value: String): SemanticsNode {
                    var node = text(value)
                    while (!node.config.contains(SemanticsActions.OnClick)) node = node.parent!!
                    return node
                }
                val vertical = scene.nodes().single { it.config.contains(SemanticsProperties.VerticalScrollAxisRange) }
                assertTrue(vertical.config[SemanticsActions.ScrollBy].action!!.invoke(0f, text("Также рекомендуем").positionInRoot.y))
                scene.settle()
                fun viewport() = scene.nodes().single { it.config.contains(SemanticsProperties.HorizontalScrollAxisRange) }
                assertEquals(0f, viewport().boundsInRoot.left, .5f)
                assertEquals(width.toFloat(), viewport().boundsInRoot.right, .5f)
                assertEquals(16f, text("Также рекомендуем").positionInRoot.x, .5f)
                assertEquals(16f, card(items.first().name).positionInRoot.x, .5f)
                assertTrue(viewport().config[SemanticsActions.ScrollBy].action!!.invoke(10f, 0f))
                scene.settle()
                assertEquals(6f, card(items.first().name).boundsInRoot.left, .5f, "The first card must remain visible inside the gutter")
                assertTrue(viewport().config[SemanticsActions.ScrollBy].action!!.invoke(10000f, 0f))
                scene.settle()
                assertEquals(width - 16f, card(items.last().name).boundsInRoot.right, .5f)
                assertEquals(16f, text("Также рекомендуем").positionInRoot.x, .5f, "The heading must not scroll with the cards")
                assertTrue(card(items.last().name).config[SemanticsActions.OnClick].action!!.invoke())
                assertEquals(items.last(), opened)
            }
        }
    }

    @Test
    fun insuranceFollowsSupportAndOpensTheWebsiteFromItsWholeCard() {
        for (width in listOf(320, 390, 800)) for (scale in listOf(1f, 2f)) for (dark in listOf(false, true)) {
            val opened = mutableListOf<String>()
            startDetailsScene(width, 900, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    Column(Modifier.fillMaxSize().background(SauceTheme.colors.background).sauceVerticalScroll(rememberScrollState())) {
                        StartScreenInnerContent(Modifier, startItem(), recommendedStarts = emptyList(), seriesStarts = emptyList(),
                            onClickMembers = {}, onClickMembersResults = {}, onClickFullAlbum = {}, onClickUrl = { opened += it },
                            onClickPhone = {}, onClickRetry = {}, onClickRelatedStarts = {}, onClickRecommendedStart = {},
                            donations = { Text("SUPPORT", it) }, comments = { Text("COMMENTS", it) })
                    }
                }
            }.use { scene ->
                scene.settle()
                assertTrue(
                    scene.nodes().single { it.config.contains(SemanticsProperties.VerticalScrollAxisRange) }
                        .config[SemanticsActions.ScrollBy].action!!.invoke(0f, 100000f)
                )
                scene.settle()
                fun text(value: String) = scene.nodes(unmerged = true).first {
                    it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { t -> t.text == value }
                }
                val title = text("Спортивная страховка")
                assertTrue(text("SUPPORT").positionInRoot.y < title.positionInRoot.y)
                assertTrue(title.positionInRoot.y < text("COMMENTS").positionInRoot.y)
                val labels = listOf("Спортивная страховка", "Полис для соревнований и сборов. От 1 дня до 1 года.", "Оформить страховку")
                labels.forEach { label ->
                    val node = text(label)
                    assertEquals(node.size.height.toFloat(), node.boundsInRoot.height, .5f)
                    val layouts = mutableListOf<TextLayoutResult>()
                    assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts))
                    layouts.forEach { layout ->
                        assertTrue(layout.multiParagraph.height <= layout.size.height + 1f)
                        for (line in 0 until layout.lineCount) assertTrue(
                            layout.getLineRight(line) - layout.getLineLeft(line) <= layout.size.width + 1f)
                    }
                }
                if (width == 390 && scale == 1f) scene.save("start-insurance-${if (dark) "dark" else "light"}")
                labels.forEach { label ->
                    scene.sendPointerEvent(PointerEventType.Press, text(label).boundsInRoot.center)
                    scene.sendPointerEvent(PointerEventType.Release, text(label).boundsInRoot.center)
                    scene.settle()
                }
                assertEquals(List(3) { "https://sportsauce.ru/insurance" }, opened)
            }
        }
    }

    @Test
    fun supportKeepsSponsorLinksAndTheDonationFormUsableInBothThemes() {
        val sponsors = List(5) { StartItem.Sponsor(it, if (it == 0) "Спортивная команда с длинным названием" else "Партнёр $it", "", "https://example.com/sponsor/$it") }
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            val urls = mutableListOf<String>()
            val events = mutableListOf<StartSupportStore.Intent>()
            var shownSponsors by mutableStateOf(emptyList<StartItem.Sponsor>())
            val component = object : StartSupportComponent {
                override val state = MutableStateFlow(StartSupportStore.State())
                override fun obtainEvent(intent: StartSupportStore.Intent) {
                    events += intent
                    if (intent is StartSupportStore.Intent.OnChangeValue) state.value = state.value.copy(cost = intent.value)
                    if (intent == StartSupportStore.Intent.OnOpen) state.value = state.value.copy(
                        isOpen = true, sheetSession = state.value.sheetSession + 1,
                        checkState = StartSupportStore.CheckState.Ready(StartDonationCheck("none", null, null)))
                    if (intent == StartSupportStore.Intent.OnClose) state.value = state.value.copy(isOpen = false)
                    if (intent == StartSupportStore.Intent.OnClickSupport) state.value = state.value.copy(isOpen = false)
                }
            }
            startDetailsScene(390, 1000, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    Column(Modifier.fillMaxSize().background(SauceTheme.colors.background).padding(16.dp)) {
                        StartSupport(Modifier, component, shownSponsors, { urls += it })
                        StartInsurancePanel(Modifier.padding(top = 16.dp)) {}
                    }
                }
            }.use { scene ->
                scene.settle()
                assertTrue(scene.nodes().none { it.config.contains(SemanticsProperties.HorizontalScrollAxisRange) })
                fun title(value: String) = scene.nodes(unmerged = true).first {
                    it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { text -> text.text == value }
                }
                assertEquals(title("Поддержка проекта").positionInRoot.x, title("Спортивная страховка").positionInRoot.x, .5f)
                assertEquals(title("Поддержать проект").positionInRoot.x, title("Оформить страховку").positionInRoot.x, .5f)
                assertEquals(title("Поддержать проект").size.height, title("Оформить страховку").size.height)
                scene.save("start-services-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
                shownSponsors = sponsors; scene.settle()
                val row = scene.nodes().single { it.config.contains(SemanticsProperties.HorizontalScrollAxisRange) }
                assertEquals(16f, row.boundsInRoot.left, .5f)
                assertEquals(374f, row.boundsInRoot.right, .5f)
                scene.click(sponsors.first().name)
                assertEquals(sponsors.first().link, urls.last())
                assertTrue(row.config[SemanticsActions.ScrollBy].action!!.invoke(10f, 0f))
                scene.settle()
                val first = scene.targets().first { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { t -> t.text == sponsors.first().name } }
                assertEquals(22f, first.boundsInRoot.left, .5f)
                assertTrue(row.config[SemanticsActions.ScrollBy].action!!.invoke(10000f, 0f))
                scene.settle()
                scene.click(sponsors.last().name); assertEquals(sponsors.last().link, urls.last())
                scene.save("start-support-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
                scene.click("Поддержать проект")
                assertEquals(listOf<StartSupportStore.Intent>(StartSupportStore.Intent.OnOpen), events, "Opening support must only check registrations")
                val field = scene.nodes(unmerged = true).single { it.config.contains(SemanticsActions.SetText) }
                assertTrue(field.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString("500")))
                scene.settle()
                assertEquals(StartSupportStore.Intent.OnChangeValue("500"), events.last())
                scene.save("start-support-sheet-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
                scene.click("Поддержать")
                assertTrue(StartSupportStore.Intent.OnClickSupport in events)
                assertFalse(scene.nodes().any { it.config.contains(SemanticsActions.SetText) })
            }
        }
    }

    @Test
    fun donationCheckHidesTheFormUntilReadyAndKeepsRegistrationPaymentSeparate() {
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            val events = mutableListOf<StartSupportStore.Intent>()
            val unpaid = StartDonationCheck("registered_unpaid", StartDonationCheck.Registration(52803, 0, 50000, true), null)
            val component = object : StartSupportComponent {
                override val state = MutableStateFlow(StartSupportStore.State(startId = 326))
                override fun obtainEvent(intent: StartSupportStore.Intent) {
                    events += intent
                    when (intent) {
                        StartSupportStore.Intent.OnOpen -> state.value = state.value.copy(isOpen = true,
                            sheetSession = state.value.sheetSession + 1,
                            checkState = StartSupportStore.CheckState.Loading, donationConfirmed = false)
                        StartSupportStore.Intent.OnRetryCheck -> state.value = state.value.copy(checkState = StartSupportStore.CheckState.Loading)
                        StartSupportStore.Intent.OnClose -> state.value = state.value.copy(isOpen = false, eventWithContent = consumed())
                        StartSupportStore.Intent.OnConsumedEvent -> state.value = state.value.copy(eventWithContent = consumed())
                        StartSupportStore.Intent.OnConfirmDonation -> state.value = state.value.copy(donationConfirmed = true)
                        is StartSupportStore.Intent.OnChangeValue -> state.value = state.value.copy(cost = intent.value)
                        StartSupportStore.Intent.OnClickSupport -> state.value = state.value.copy(isLoading = true)
                        else -> Unit
                    }
                }
            }
            startDetailsScene(390, 1600, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                        StartSupport(Modifier.padding(16.dp), component)
                    }
                }
            }.use { scene ->
                scene.settle(); scene.click("Поддержать проект")
                fun fields() = scene.nodes(unmerged = true).filter { it.config.contains(SemanticsActions.SetText) }
                assertTrue(fields().isEmpty())
                assertTrue(scene.texts().contains("Проверяем ваши регистрации…"))
                component.state.value = component.state.value.copy(checkState = StartSupportStore.CheckState.AuthorizationRequired); scene.settle()
                assertTrue(fields().isEmpty())
                assertTrue(scene.texts().contains("Войдите в аккаунт"))
                assertFalse(scene.texts().contains("Повторить проверку"))
                scene.save("donation-login-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
                scene.click("Войти")
                assertEquals(StartSupportStore.Intent.OnSignIn, events.last())
                component.state.value = component.state.value.copy(checkState = StartSupportStore.CheckState.Failed); scene.settle()
                scene.click("Повторить проверку")
                assertEquals(StartSupportStore.Intent.OnRetryCheck, events.last())
                component.state.value = component.state.value.copy(checkState = StartSupportStore.CheckState.Ready(unpaid)); scene.settle()
                assertTrue(fields().isEmpty())
                assertTrue(scene.texts().any { it.contains("неоплаченная регистрация") && it.contains("500 ₽") })
                scene.save("donation-warning-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
                scene.click("Оплатить регистрацию")
                assertEquals(StartSupportStore.Intent.OnPayRegistration, events.last())
                assertFalse(StartSupportStore.Intent.OnClickSupport in events)
                scene.click("Всё равно поддержать проект")
                assertEquals(1, fields().size)
                assertTrue(fields().single().config[SemanticsActions.SetText].action!!.invoke(AnnotatedString("500")))
                scene.settle()
                scene.click("Поддержать")
                assertTrue(StartSupportStore.Intent.OnClickSupport in events)
                assertTrue(scene.nodes().any { "Закрыть" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() },
                    "The sheet must stay open until the payment URL is received")
                assertFalse(StartSupportStore.Intent.OnClose in events)
                val paymentError = "Не удалось перейти к оплате. Попробуйте ещё раз."
                component.state.value = component.state.value.copy(isLoading = false,
                    eventWithContent = triggered(EventContent(false, paymentError)))
                scene.settle()
                assertEquals(1, scene.texts().count { it == paymentError })
                val message = scene.nodes().single {
                    it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { text -> text.text == paymentError }
                }
                assertTrue(message.config[SemanticsActions.RequestFocus].action!!.invoke())
                assertFalse(scene.nodes().any {
                    "Закрыть сообщение" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
                })
                scene.settle()
                scene.save("donation-payment-error-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
                scene.clickDescription("Закрыть")
                scene.click("Поддержать проект")
                assertTrue(fields().isEmpty(), "Reopening must recheck and reset donation consent")
                component.state.value = component.state.value.copy(checkState = StartSupportStore.CheckState.Ready(
                    unpaid.copy(registration = unpaid.registration!!.copy(canPay = false))))
                scene.settle()
                assertFalse(scene.texts().contains("Оплатить регистрацию"))
            }
        }
    }

    private fun startItem() = StartItem(id = 315, title = "Кросс трейл Альбатрос", startPlace = "Новосибирск", slug = "albatros", image = "",
        startMembersUi = members, kindOfSports = emptyList(), sponsors = emptyList(), startSeries = StartItem.StartSeries.Empty,
        startStatus = StartItem.StartStatus(3, "Регистрация открыта"), startData = "", startAlbum = emptyList(), startTime = "20 сентября 2026",
        description = "<p>Осенний трейл</p>", paymentDisabled = false, regLink = "", regOnSite = true, reviewState = StartItem.ReviewState.NoReviews,
        distanceInfoNew = distances, conditionDetails = emptyList(), distanceMapNew = emptyList(), paymentType = "", organizers = listOf(person),
        membersResults = emptyList(), conditionFile = StartItem.ConditionFile.Empty, commentsRemote = StartItem.Comments(315, emptyList()),
        result = files, usefulLinks = emptyList(), startTimes = StartItem.StartTimes("", "", "", ""))

    private fun startDetailsScene(
        width: Int,
        height: Int,
        density: Density = Density(1f),
        content: @Composable () -> Unit,
    ) = ImageComposeScene(width, height, density = density, coroutineContext = StandardTestDispatcher(), content = content)

    private var time = System.nanoTime()
    private fun ImageComposeScene.settle(frames: Int = 14, step: Long = 100_000_000L) { repeat(frames) { time += step; render(time).close() } }
    private fun ImageComposeScene.nodes(unmerged: Boolean = false): List<SemanticsNode> {
        fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(if (unmerged) it.unmergedRootSemanticsNode else it.rootSemanticsNode) }
    }
    private fun ImageComposeScene.texts() = nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty().map { text -> text.text } }
    private fun ImageComposeScene.targets() = nodes().filter { it.config.contains(SemanticsActions.OnClick) }
    private fun ImageComposeScene.click(label: String) {
        val candidates = targets().filter { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == label } == true }
        assertEquals(1, candidates.size, "Expected one action for $label")
        assertTrue(candidates.single().config[SemanticsActions.OnClick].action!!.invoke())
        settle()
    }
    private fun ImageComposeScene.clickDescription(label: String) {
        val target = targets().single { it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true }
        assertTrue(target.config[SemanticsActions.OnClick].action!!.invoke())
        settle()
    }
    private fun ImageComposeScene.assertTextFits() {
        nodes(unmerged = true).forEach { node ->
            val layouts = mutableListOf<TextLayoutResult>()
            node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.let { readLayout ->
                assertTrue(readLayout(layouts))
            }
            layouts.forEach { assertFalse(it.hasVisualOverflow, "Clipped: ${it.layoutInput.text}, ${it.layoutInput.constraints}, ${it.size}") }
        }
    }
    private fun ImageComposeScene.save(name: String) {
        time += 100_000_000L
        render(time).use { img -> img.encodeToData()!!.use { data ->
            File("build/design-system/$name.png").apply { parentFile.mkdirs(); writeBytes(data.bytes) }
        } }
    }

    @OptIn(InternalComposeUiApi::class)
    @Test fun legacyProgramSupportsKeyboardAndLargeTextInEveryTheme() {
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            startDetailsScene(360, 1400, Density(1f, 1.5f)) {
                CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                    SauceTheme(colors, darkTheme = colors != LightSauceColors) {
                        Column {
                            StartStatus(Modifier, emptyList(), emptyList(), StartItem.StartStatus(6, "Завершён"), isLegacy = true)
                            LegacyStartProgram(Modifier, "<p>Первый этап</p>", members)
                            StartAllFiles(results = listOf(StartItem.Result(1, "Итоги", "https://example.com/1.pdf")),
                                onClickResults = null, onClickFile = {})
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                assertTrue("Архивный старт" in scene.texts())
                assertTrue("Итоги" in scene.texts())
                assertFalse("Смотреть результаты старта" in scene.texts())
                val target = scene.targets().single { node ->
                    node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == "Регистрации" }
                }
                assertTrue(target.config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                scene.settle()
                assertEquals(2, scene.nodes().count { it.config.contains(SemanticsProperties.ProgressBarRangeInfo) })
                scene.assertTextFits()
            }
        }
    }
}
