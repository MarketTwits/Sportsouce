package com.markettwits.sportsouce.start

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.*
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import com.markettwits.sportsouce.start.domain.StartItem
import com.markettwits.sportsouce.start.domain.ReviewCriterionScore
import com.markettwits.sportsouce.start.domain.StartReviewCriterion
import com.markettwits.sportsouce.start.presentation.comments.store.StartReviewDraft
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.*
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core_ui.items.components.navigation.LocalNavigationViewport
import com.markettwits.core_ui.items.components.navigation.NavigationViewport
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.presentation.comments.component.StartCommentsComponent
import com.markettwits.sportsouce.start.presentation.comments.components.StartCommentCard
import com.markettwits.sportsouce.start.presentation.comments.screen.StartCommentsContent
import com.markettwits.sportsouce.start.presentation.comments.store.StartCommentsStore
import com.markettwits.sportsouce.start.presentation.comments.screen.StartCommentsFilters
import com.markettwits.sportsouce.start.presentation.comments.screen.StartCommentsScreen
import com.markettwits.sportsouce.start.presentation.comments.store.StartCommentsFilter
import com.markettwits.sportsouce.start.presentation.start.component.CommentData
import com.markettwits.sportsouce.start.presentation.start.component.ReplyData
import com.markettwits.sportsouce.start.presentation.comments.components.replyGroups
import com.markettwits.sportsouce.start.presentation.comments.components.StartReplyGroup
import com.markettwits.sportsouce.start.presentation.common.components.AppliedStartFilter
import com.markettwits.sportsouce.start.presentation.common.components.StartAppliedFiltersRow
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceEffectsProvider
import com.markettwits.sportsouce.start.presentation.start.component.CommentMode
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class StartCommentsDesignTest {
    @Test fun onlyConsecutiveKnownAuthorsWithTheSameRoleShareAHeader() {
        val first = ReplyData(1, true, "Иван", "", "Первый ответ", "Вчера", userId = 12)
        val replies = listOf(first, first.copy(id = 2, commentText = "Ещё ответ", createdAt = "Сегодня"),
            first.copy(id = 3, isAdminAnswer = false), first.copy(id = 4, userId = 13),
            first.copy(id = 5), first.copy(id = 6, userId = 0), first.copy(id = 7, userId = 0))
        val groups = replies.replyGroups()
        assertEquals(listOf(2, 1, 1, 1, 1, 1), groups.map { it.size })
        assertEquals(replies, groups.flatten())
        for (dark in listOf(false, true)) {
            ImageComposeScene(320, 960, density = Density(1f, 1.6f)) {
                SauceTheme(darkTheme = dark) {
                    Column(Modifier.fillMaxSize().background(SauceTheme.colors.background).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StartReplyGroup(groups.first(), false, 10.dp)
                        StartReplyGroup(listOf(first.copy(userName = "Анна", commentText = "Спасибо", isAdminAnswer = false)), true, 10.dp)
                    }
                }
            }.use { scene ->
                scene.settle()
                val texts = scene.texts()
                assertEquals(1, texts.count { it == "Иван" })
                assertEquals(1, texts.count { it == "Администратор" })
                assertTrue(texts.containsAll(listOf("Вчера", "Сегодня", "Первый ответ", "Ещё ответ", "Спасибо")))
                scene.save("thread-groups-$dark")
            }
        }
    }

    @Test fun removingAMiddleFilterKeepsOtherChipsInOneRowAndPreservesActions() {
        for (dark in listOf(false, true)) {
            var labels by mutableStateOf(listOf("5 км", "М", "А"))
            ImageComposeScene(390, 180, density = Density(1f, 1.5f)) {
                SauceTheme(darkTheme = dark) {
                    SauceEffectsProvider(SauceEffects.Minimal) {
                        Column {
                            StartAppliedFiltersRow(labels.map { label ->
                                AppliedStartFilter(label, label) { labels = labels - label }
                            })
                            androidx.compose.material3.Text("Список")
                        }
                    }
                }
            }.use { scene ->
                fun text(value: String) = scene.nodes().first {
                    it.config.getOrNull(SemanticsProperties.Text)?.singleOrNull()?.text == value
                }
                scene.settle()
                val original = text("А").boundsInRoot
                scene.clickText("М")
                scene.settle()
                assertEquals(listOf("5 км", "А"), labels)
                assertFalse("М" in scene.texts())
                assertTrue(text("А").boundsInRoot.left < original.left)
                assertEquals(text("5 км").boundsInRoot.top, text("А").boundsInRoot.top, 1f)
                scene.clickText("А")
                scene.settle()
                scene.clickText("5 км")
                scene.settle()
                assertTrue(labels.isEmpty())
                assertEquals(0f, text("Список").boundsInRoot.top, 1f)
            }
        }
    }

    @Test fun lastCommentClearsTheFloatingEditorAfterScrolling() {
        val rows = List(25) { StartCommentsStoreTest.row(it).copy(comment = "Запись $it") }
        val state = StartCommentsStore.State(startId = 315, comments = StartItem.Comments(315, rows))
        for (dark in listOf(false, true)) {
            ImageComposeScene(360, 780, density = Density(1f, 1.5f)) {
                SauceTheme(darkTheme = dark) { StartCommentsContent(state) {} }
            }.use { scene ->
                scene.settle()
                val list = scene.nodes().single { it.config.contains(SemanticsProperties.VerticalScrollAxisRange) }
                assertTrue(list.config[SemanticsActions.ScrollBy].action!!.invoke(0f, 50000f))
                scene.settle()
                val last = scene.nodes().single {
                    it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == "Запись 24" } == true
                }
                val header = scene.nodes().single {
                    it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == "Нужен ответ администратора" } == true
                }
                assertTrue(last.boundsInRoot.bottom < header.boundsInRoot.top)
                assertTrue(list.boundsInRoot.bottom > header.boundsInRoot.bottom)
            }
        }
    }

    @Test fun nativeReviewEditorKeepsItsTenScoresReachableAndPreselectsTheSavedRating() {
        val criteria = listOf(StartReviewCriterion("Трасса и разметка", "Качество разметки"))
        val review = StartCommentsStoreTest.row(2, review = true).copy(personId = "42")
        val state = StartCommentsStore.State(
            startId = 315, comments = StartItem.Comments(315, listOf(review), reviewCriteria = criteria),
            reviewAuthorId = 42, reviewDraft = StartReviewDraft(42, 2, "Хорошая трасса и организация.", criteria, listOf(8)),
        )
        val intents = mutableListOf<StartCommentsStore.Intent>()
        for (scale in listOf(1f, 2f)) {
            ImageComposeScene(width = 320, height = 1000, density = Density(1f, scale)) {
                SauceTheme { StartCommentsContent(state, intents::add) }
            }.use { scene ->
                scene.settle()
                val options = scene.nodes().filter { it.config.getOrNull(SemanticsProperties.Role) == Role.RadioButton }
                assertEquals(10, options.size)
                assertTrue(options.all { it.size.width >= 48 && it.size.height >= 48 })
                assertTrue(options[7].config[SemanticsProperties.Selected])
                assertTrue("Средняя оценка 8 из 10" in scene.texts())
                assertTrue(options[9].config[SemanticsActions.OnClick].action!!.invoke())
                assertEquals(StartCommentsStore.Intent.RateReviewCriterion(0, 10), intents.last())
                assertTrue("Сохранить отзыв" in scene.texts())
                if (scale == 1f) scene.save("start-edit-review")
            }
        }
    }

    @Test fun aReadOnlyDiscussionShowsReviewsAndHidesWriteActions() {
        val review = StartCommentsStoreTest.row(2, review = true).copy(
            comment = "Сохранённый отзыв", personId = "42", averageScore = 7.0, reviewScale = 10,
        )
        val state = StartCommentsStore.State(
            comments = StartItem.Comments(315, listOf(review), postingAvailable = false,
                reviewCriteria = listOf(StartReviewCriterion("Трасса"))),
            reviewAuthorId = 42,
        )
        ImageComposeScene(width = 320, height = 600) {
            SauceTheme { StartCommentsContent(state) {} }
        }.use { scene ->
            scene.settle()
            assertTrue("Сохранённый отзыв" in scene.texts())
            assertTrue(scene.texts().none { it in listOf("Оставить отзыв", "Редактировать отзыв", "Ответить") })
            assertFalse(scene.nodes().any { it.config.contains(SemanticsProperties.EditableText) })
        }
    }

    @Test fun reviewShowsItsOriginalScaleAndCanExpandCriterionScores() {
        ImageComposeScene(width = 320, height = 500) {
            SauceTheme {
                StartCommentCard(userImageUrl = "", userName = "Иван", commentCreateDate = "Сегодня",
                    message = "Впечатление о старте", isReview = true, averageScore = 6.29, reviewScale = 10,
                    reviewCriteria = listOf(ReviewCriterionScore("Стартовый пакет", 8.0)), onClickReply = {})
            }
        }.use { scene ->
            scene.settle()
            assertTrue("★ 6,29/10" in scene.texts())
            assertFalse("Стартовый пакет" in scene.texts())
            var details = scene.nodes().single { it.config.getOrNull(SemanticsProperties.Text)?.any { text ->
                text.text == "Оценки по критериям"
            } == true }
            while (!details.config.contains(SemanticsActions.OnClick)) details = checkNotNull(details.parent)
            assertTrue(details.config[SemanticsActions.OnClick].action!!.invoke())
            scene.settle()
            assertTrue("Стартовый пакет" in scene.texts())
            assertTrue("8/10" in scene.texts())
        }
    }

    @Test fun editorKeepsItsPositionWhileTheRootDockLeavesAndReturns() {
        val viewport = NavigationViewport()
        var viewportCoordinates: LayoutCoordinates? = null
        var dockOverlap by mutableIntStateOf(104)
        var showComments by mutableStateOf(false)
        val component = object : StartCommentsComponent {
            override val state = MutableStateFlow(StartCommentsStore.State())
            override fun obtainEvent(intent: StartCommentsStore.Intent) = Unit
        }

        ImageComposeScene(width = 390, height = 844, density = Density(1f)) {
            SauceTheme {
                Box(Modifier.fillMaxSize().onGloballyPositioned { viewportCoordinates = it }) {
                    CompositionLocalProvider(LocalNavigationViewport provides viewport) {
                        Box(Modifier.fillMaxSize().consumeWindowInsets(PaddingValues(bottom = dockOverlap.dp))) {
                            if (showComments) StartCommentsScreen(component)
                        }
                    }
                }
            }
        }.use { scene ->
            fun updateDock(overlap: Int) {
                dockOverlap = overlap
                viewport.update(checkNotNull(viewportCoordinates), overlap)
                scene.settle()
            }
            fun editorBounds() = scene.nodes().single { it.config.contains(SemanticsProperties.EditableText) }.boundsInRoot

            scene.settle()
            updateDock(104)
            showComments = true
            scene.settle()
            val entering = editorBounds()
            updateDock(0)
            assertEquals(entering, editorBounds())
            updateDock(104)
            assertEquals(entering, editorBounds())
        }
    }

    @Test fun commentAndReplyBodiesKeepNumbersSymbolsAndLineBreaksAsWritten() {
        val message = "12345\n10 20 30\n3 < 5 > 2 & 100%\n<b>42</b> &amp; #123\nЦена 1 234,50 ₽; 01.02.2026; +7 913 000 00 00"
        for (isReply in listOf(false, true)) {
            ImageComposeScene(width = 390, height = 600) {
                SauceTheme {
                    StartCommentCard(userImageUrl = "", userName = "Иван", commentCreateDate = "Сегодня",
                        message = message, isReply = isReply, onClickReply = {})
                }
            }.use { scene ->
                scene.settle()
                val body = scene.nodes().single { node ->
                    node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == message } == true
                }
                val layouts = mutableListOf<TextLayoutResult>()
                assertTrue(body.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts))
                val rendered = layouts.single().layoutInput.text
                assertEquals(message, rendered.text)
                assertTrue(rendered.spanStyles.isEmpty(), "Comment numbers must not be styled as phone numbers")
                assertTrue(rendered.getLinkAnnotations(0, rendered.length).isEmpty())
            }
        }
    }

    @Test fun questionsAnswersAndReviewsFitSmallScreensInBothThemesAndLargeFonts() {
        for (dark in listOf(false, true)) for (width in listOf(320, 390)) for (scale in listOf(1f, 2f)) {
            ImageComposeScene(width = width, height = 2400, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    Column(Modifier.fillMaxSize().background(SauceTheme.colors.background)
                        .verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        StartCommentsFilters(StartCommentsFilter.Unanswered, 12, modifier = Modifier.requiredWidth(width.dp)) {}
                        Comment(isQuestion = true)
                        Comment(isQuestion = true, isAnswered = true)
                        Comment(isReply = true, isAdminAnswer = true)
                        Comment(isReview = true)
                    }
                }
            }.use { scene ->
                scene.settle()
                scene.nodes().forEach { node ->
                    val layouts = mutableListOf<TextLayoutResult>()
                    node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.let { readLayout ->
                        assertTrue(readLayout(layouts))
                    }
                    layouts.filter { it.layoutInput.maxLines == Int.MAX_VALUE }.forEach { layout ->
                        // A cached paragraph may keep the available width after Text chooses its intrinsic width.
                        // Check the rendered lines rather than hasVisualOverflow's paragraph-width comparison.
                        val inkWidth = (0 until layout.lineCount).maxOfOrNull { layout.getLineRight(it) - layout.getLineLeft(it) } ?: 0f
                        assertTrue(inkWidth <= layout.size.width + 1f && layout.multiParagraph.height <= layout.size.height + 1f,
                            "Clipped text: ${layout.layoutInput.text}, width=$width scale=$scale")
                    }
                    if (layouts.isNotEmpty()) {
                        assertTrue(node.boundsInRoot.left >= -1f && node.boundsInRoot.right <= width + 1f,
                            "Text outside screen: ${layouts.first().layoutInput.text}")
                    }
                }
                assertTrue(scene.texts().any { it == "Ждёт ответа" })
                assertTrue(scene.texts().any { it == "Администратор" })
                assertTrue(scene.texts().any { it == "★ 4,5/5" })
                if (width == 390 && scale == 1f) scene.save("start-comments-${if (dark) "dark" else "light"}")
            }
        }
    }

    @Test fun replyFooterKeepsItsTouchTargetWithoutLargeGaps() {
        ImageComposeScene(width = 390, height = 400, density = Density(1f)) {
            SauceTheme { Box(Modifier.fillMaxSize().padding(16.dp)) { Comment() } }
        }.use { scene ->
            scene.settle()
            val action = scene.nodes().single { it.config.contains(SemanticsActions.OnClick) }
            val message = scene.nodes().single { node -> node.config.getOrNull(SemanticsProperties.Text)?.any {
                it.text == "Могу ли я сделать возврат билета, если не смогу принять участие?"
            } == true }
            assertTrue(action.boundsInRoot.height >= 48f, "Keep a comfortable touch target")
            assertTrue(action.boundsInRoot.top - message.boundsInRoot.bottom <= 10f,
                "The reply action must sit next to the comment without a separate spacious footer")
            assertTrue(action.boundsInRoot.bottom <= 240f, "A short comment should remain compact")
        }
    }

    @Test fun replyConnectorReachesItsButtonAndStaysAttachedWhenExpanded() {
        val reply = StartItem.Comments.Reply("Ответ организатора", "25 октября 2026", 1,
            StartItem.Comments.User(2, "Иван", null, "Иванов"), isAdminAnswer = true)
        val messages = listOf("Где старт?", "Подскажите, пожалуйста, где можно получить стартовый пакет? Можно ли забрать его утром перед стартом?")
        for (dark in listOf(false, true)) for (width in listOf(320, 390)) for (scale in listOf(1f, 2f)) for (message in messages) {
            ImageComposeScene(width, 1600, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    Column(Modifier.fillMaxSize().background(SauceTheme.colors.background).padding(16.dp)) {
                        StartCommentCard(userImageUrl = "", userName = "Александра Константинопольская",
                            commentCreateDate = "25 октября 2026, 12:51",
                            message = message,
                            replies = listOf(reply), isQuestion = true, isAnswered = true, onClickReply = {})
                    }
                }
            }.use { scene ->
                scene.settle()
                fun assertConnector(label: String) {
                    var button = scene.nodes().single { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == label } == true }
                    while (!button.config.contains(SemanticsActions.OnClick)) button = button.parent!!
                    val x = (button.positionInRoot.x - 28f).roundToInt()
                    val y = (button.positionInRoot.y + button.size.height / 2f).roundToInt()
                    val endX = button.positionInRoot.x.roundToInt() - 2
                    scene.render(++now).use { image ->
                        val pixels = image.toComposeImageBitmap().toPixelMap()
                        fun inkAt(px: Int, py: Int): Boolean {
                            val color = pixels[px, py]
                            val surface = pixels[x + 5, y - 24]
                            return maxOf(abs(color.red - surface.red), abs(color.green - surface.green), abs(color.blue - surface.blue)) > .02f
                        }
                        assertTrue(inkAt(x, y - 24), "Connector must run below the avatar: width=$width scale=$scale dark=$dark")
                        assertTrue(inkAt(endX, y) || inkAt(endX, y - 1), "The curve must end at the replies button")
                        assertFalse(inkAt(x, y + 12), "Connector must stop at its button, including when replies expand")
                    }
                    assertTrue(button.size.height >= 48, "Keep the replies action accessible")
                }
                assertConnector("Ответы · 1")
                if (width == 390 && scale == 1f && message == messages.last()) scene.save("start-comment-thread-${if (dark) "dark" else "light"}")
                var action = scene.nodes().single { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == "Ответы · 1" } == true }
                while (!action.config.contains(SemanticsActions.OnClick)) action = action.parent!!
                assertTrue(action.config[SemanticsActions.OnClick].action!!.invoke())
                scene.settle()
                assertTrue("Ответ организатора" in scene.texts())
                assertConnector("Скрыть ответы")
            }
        }
    }

    @Test fun filterActionsReturnTheirOwnFilter() {
        val selected = mutableListOf<StartCommentsFilter>()
        ImageComposeScene(width = 320, height = 300, density = Density(1f)) {
            SauceTheme { StartCommentsFilters(StartCommentsFilter.All, 3, onSelected = selected::add) }
        }.use { scene ->
            scene.settle()
            val actions = scene.nodes().filter { it.config.contains(SemanticsActions.OnClick) }
            assertEquals(4, actions.size)
            assertEquals(1, actions.map { it.positionInRoot.y }.distinct().size, "Filters stay in one row")
            val scroll = scene.nodes().single { it.config.contains(SemanticsProperties.HorizontalScrollAxisRange) }
            assertTrue(scroll.config[SemanticsProperties.HorizontalScrollAxisRange].maxValue() > 0f)
            assertTrue(scroll.config[SemanticsActions.ScrollBy].action!!.invoke(10000f, 0f))
            scene.settle()
            val last = scene.nodes().single { it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == "Отвеченные" } == true }
            assertTrue(last.boundsInRoot.width > 0f && last.boundsInRoot.right <= 320f, "The last filter is reachable by scrolling")
            actions.forEach { assertTrue(it.config[SemanticsActions.OnClick].action!!.invoke()) }
            assertEquals(StartCommentsFilter.entries.toList(), selected)
        }
    }

    @Test fun filterViewportReachesScreenEdgesWhileOnlyContentEndsAreInset() {
        ImageComposeScene(width = 320, height = 800, density = Density(1f)) {
            SauceTheme { StartCommentsContent(StartCommentsStore.State()) {} }
        }.use { scene ->
            scene.settle()
            fun viewport() = scene.nodes().single { it.config.contains(SemanticsProperties.HorizontalScrollAxisRange) }
            fun chips(): List<SemanticsNode> {
                fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
                return walk(viewport()).filter { it.config.contains(SemanticsActions.OnClick) }
            }
            assertEquals(0f, viewport().boundsInRoot.left, .5f)
            assertEquals(320f, viewport().boundsInRoot.right, .5f)
            assertEquals(16f, chips().first().boundsInRoot.left, .5f)
            assertTrue(viewport().config[SemanticsActions.ScrollBy].action!!.invoke(10f, 0f))
            scene.settle()
            assertEquals(6f, chips().first().boundsInRoot.left, .5f, "Scrolling chips must pass through the screen inset")
            assertTrue(viewport().config[SemanticsActions.ScrollBy].action!!.invoke(10000f, 0f))
            scene.settle()
            assertEquals(304f, chips().last().boundsInRoot.right, .5f)
        }
    }

    @Test fun unifiedStatesAndReplyQuoteEmitExpectedIntents() {
        val loadingIntents = mutableListOf<StartCommentsStore.Intent>()
        ImageComposeScene(width = 390, height = 800, density = Density(1f)) {
            SauceTheme {
                StartCommentsContent(StartCommentsStore.State(isLoadingComments = true), loadingIntents::add)
            }
        }.use { scene ->
            scene.settle()
            assertEquals(1, scene.nodes().count {
                it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Загрузка комментариев") == true
            })
            assertTrue(scene.nodes().count { it.size.width == 36 && it.size.height == 36 } >= 2)
            scene.save("comments-loading")
        }

        val emptyIntents = mutableListOf<StartCommentsStore.Intent>()
        ImageComposeScene(width = 390, height = 800, density = Density(1f)) {
            SauceTheme {
                StartCommentsContent(
                    StartCommentsStore.State(
                        filter = StartCommentsFilter.Unanswered,
                        comments = StartItem.Comments(315, emptyList(), postingAvailable = true),
                    ),
                    emptyIntents::add,
                )
            }
        }.use { scene ->
            scene.settle()
            assertTrue("Нет вопросов без ответа" in scene.texts())
            scene.clickText("Показать все")
            assertEquals(StartCommentsStore.Intent.OnFilterChanged(StartCommentsFilter.All), emptyIntents.last())
        }

        val existingRow = StartCommentsStoreTest.row(7, review = false).copy(comment = "Сохранённый комментарий")
        val refreshIntents = mutableListOf<StartCommentsStore.Intent>()
        ImageComposeScene(width = 390, height = 800, density = Density(1f)) {
            SauceTheme {
                StartCommentsContent(
                    StartCommentsStore.State(
                        comments = StartItem.Comments(315, listOf(existingRow), postingAvailable = true),
                        error = SauceError.Connection(IllegalStateException("offline")),
                        mode = CommentMode.Reply(
                            replier = "Иван",
                            messageId = 7,
                            parentComment = CommentData("Иван", "", "Сохранённый комментарий", "Сегодня", emptyList()),
                            focusEditor = false,
                        ),
                    ),
                    refreshIntents::add,
                )
            }
        }.use { scene ->
            scene.settle()
            assertEquals(1, scene.texts().count { it == "Сохранённый комментарий" })
            assertTrue("Не удалось обновить комментарии" in scene.texts())
            assertTrue("Ответить: Иван" in scene.texts())
            scene.clickText("Повторить")
            scene.settle()
            assertEquals(StartCommentsStore.Intent.OnRefresh, refreshIntents.last())
            val cancel = scene.nodes().single {
                it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Отменить ответ") == true
            }
            assertTrue(cancel.config[SemanticsActions.OnClick].action!!.invoke())
            scene.settle()
            assertEquals(StartCommentsStore.Intent.OnClickCloseReply, refreshIntents.last())
        }
    }

    private fun ImageComposeScene.clickText(label: String) {
        var node = nodes().first { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == label } == true }
        while (!node.config.contains(SemanticsActions.OnClick)) node = node.parent!!
        assertTrue(node.config[SemanticsActions.OnClick].action!!.invoke())
    }

    @Composable private fun Comment(isQuestion: Boolean = false, isAnswered: Boolean = false, isReply: Boolean = false,
                                    isAdminAnswer: Boolean = false, isReview: Boolean = false) {
        StartCommentCard(userImageUrl = "", userName = "Александра Константинопольская", commentCreateDate = "24 октября 2026, 11:48",
            message = "Могу ли я сделать возврат билета, если не смогу принять участие?", isQuestion = isQuestion,
            isAnswered = isAnswered, isReply = isReply, isAdminAnswer = isAdminAnswer, isReview = isReview,
            averageScore = 4.5, onClickReply = {})
    }
    private var now = System.nanoTime()
    private fun ImageComposeScene.settle() { repeat(10) { now += 100_000_000L; render(now).close() } }
    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }
    private fun ImageComposeScene.texts() = nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty().map { text -> text.text } }
    private fun ImageComposeScene.save(name: String) {
        now += 100_000_000L
        render(now).use { img -> img.encodeToData()!!.use { data -> File("build/design-system/$name.png").apply { parentFile.mkdirs(); writeBytes(data.bytes) } } }
    }
}
