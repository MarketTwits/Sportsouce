package com.markettwits.sportsouce.start.register

import com.markettwits.sportsouce.start.register.presentation.success.RegisterSuccessComponent
import com.markettwits.sportsouce.start.register.presentation.success.RegisterSuccessScreen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.arkivanov.decompose.Child
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.essenty.backhandler.BackEvent
import androidx.compose.runtime.snapshots.Snapshot
import com.arkivanov.essenty.backhandler.BackDispatcher
import com.arkivanov.decompose.value.MutableValue
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.cloud.model.register.price.fields.StartRegisterAnswer
import com.markettwits.sportsouce.start.cloud.model.start.fields.*
import com.markettwits.sportsouce.start.register.domain.StartRegType
import com.markettwits.sportsouce.start.register.presentation.distances.component.StartDistancesInput
import com.markettwits.sportsouce.start.register.presentation.distances.components.StartDistancesContent
import com.markettwits.sportsouce.start.register.presentation.registration.common.domain.models.*
import com.markettwits.sportsouce.start.register.presentation.registration.distance.components.RenderAdditionalFields
import com.markettwits.sportsouce.start.register.presentation.registration.distance.components.fields.*
import com.markettwits.sportsouce.start.register.presentation.registration.registration.component.StartRegistrationPageComponent
import com.markettwits.sportsouce.start.register.presentation.registration.registration.component.StartStageComponent
import com.markettwits.sportsouce.start.register.presentation.registration.registration.components.*
import com.markettwits.sportsouce.start.register.presentation.registration.registration.store.StartRegistrationPageStore
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File as LocalFile
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class StartFlowInteractionTest {
    @Test
    fun registrationSuccessKeepsContinueReachableAtLargeFontSizes() {
        for (dark in listOf(false, true)) {
            var continued = false
            val component = object : RegisterSuccessComponent {
                override fun onClickContinue() { continued = true }
            }
            ImageComposeScene(320, 1600, density = Density(1f, 2f)) {
                SauceTheme(darkTheme = dark) { RegisterSuccessScreen(component) }
            }.use { scene ->
                scene.settle()
                scene.assertNoClippedText()
                val action = scene.nodes().single { it.config.contains(SemanticsActions.OnClick) }
                assertTrue(action.config[SemanticsActions.OnClick].action!!.invoke())
                assertTrue(continued)
            }
        }
    }

    private val distance = StartRegistrationDistance(1, "Описание этапа", "Длинное название дистанции для командного зачёта", emptyList(), emptyList(), StartRegistrationFieldPrice.Empty, "")
    private val page = StartRegistrationStagePage.Registration(0, distance.title, distance.description, false, true, distance = distance)
    private val field = StartRegistrationStatementAnswer(
        StartRegistrationAdditionalField(8, StartRegistrationAdditionalField.Type.SINGLE_SELECT, "Размер футболки",
            listOf(Option(8, 51, null, "Одинаковая подпись"), Option(8, 98, null, "Одинаковая подпись")), StartRegistrationFieldPrice.Empty, false, emptyList()),
        StartRegisterAnswer(8, false, "Синглселект", singleSelect = 98),
    )

    @Test
    fun registrationToolbarFollowsTheActiveDistanceAndEllipsizesIt() {
        val startTitle = "Тестовый старт"
        val shortPage = page.copy(id = 1, title = "5 км", distance = distance.copy(title = "5 км"))
        val component = object : StartRegistrationPageComponent {
            override val backHandler = BackDispatcher()
            override fun popBackStack() = Unit
            override val pages = MutableValue(ChildStack<Int, StartStageComponent>(0, StartStageComponent.Empty))
            override val state = MutableStateFlow(
                StartRegistrationPageStore.State(
                    stages = emptyList(),
                    registrationInfo = StartRegistrationInfo(
                        1, startTitle, paymentType = "", isPaymentDisabled = false, regType = StartRegType.Default,
                    ),
                    pagesState = StartRegistrationPageStore.PagesState(isLoading = false),
                )
            )
            override fun obtainEvent(intent: StartRegistrationPageStore.Intent) = Unit

            fun show(stage: StartRegistrationStagePage.Registration) {
                pages.value = ChildStack(stage.id, object : StartStageComponent {
                    override val value = stage
                })
            }
        }
        ImageComposeScene(width = 320, height = 600) {
            SauceTheme { StartRegistrationPage(component = component) }
        }.use { scene ->
            fun titleLayout(title: String): TextLayoutResult {
                scene.settle()
                val titleNode = scene.nodes().single {
                    it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == title } == true
                }
                val results = mutableListOf<TextLayoutResult>()
                assertTrue(titleNode.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results))
                return results.single()
            }
            assertFalse(titleLayout(startTitle).hasVisualOverflow)
            component.show(shortPage)
            assertFalse(titleLayout(shortPage.title).hasVisualOverflow)
            component.show(page)
            val longTitle = titleLayout(page.title)
            assertEquals(1, longTitle.lineCount)
            assertTrue(longTitle.didOverflowHeight)
            assertEquals(TextOverflow.Ellipsis, longTitle.layoutInput.overflow)
        }
    }

    @Test
    fun stageIndicatorFitsLongTitlesAndUsesPageIdentityInsteadOfPosition() {
        val stages = (0..3).map { page.copy(id = it * 2) }
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            ImageComposeScene(width = 320, height = 1400, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    StartStagesIndicatorContent(Modifier.fillMaxWidth().background(SauceTheme.colors.background).padding(16.dp), 4, stages)
                }
            }.use { scene ->
                scene.settle()
                val states = scene.nodes().mapNotNull { it.config.getOrNull(SemanticsProperties.StateDescription) }
                assertEquals(listOf("Шаг 3 из 4"), states)
                val step = scene.nodes().single { it.config.contains(SemanticsProperties.ProgressBarRangeInfo) }
                assertEquals(3f, step.config[SemanticsProperties.ProgressBarRangeInfo].current)
                assertTrue(step.size.height <= 20 * scale, "The caption should fit a single line")
                assertTrue(step.size.width <= 288)
                scene.save("start-flow-steps-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
            }
        }
    }

    @Test
    fun glassToolbarPreviewsPreviousStepBeforeBackCommitsAndRestoresOnCancellation() {
        val info = StartRegistrationInfo(1, "Старт", paymentType = "", isPaymentDisabled = false, regType = StartRegType.Default)
        val stages = listOf(distance.copy(title = "ДУТ")).createStartStagesContent(info)
        fun child(stage: StartRegistrationStagePage) = Child.Created<Int, StartStageComponent>(
            stage.id, object : StartStageComponent { override val value = stage },
        )
        val form = child(stages.first())
        val pay = child(stages.last())
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            val dispatcher = BackDispatcher()
            val component = object : StartRegistrationPageComponent {
                override val backHandler = dispatcher
                override val pages = MutableValue(ChildStack(pay, listOf(form)))
                override val state = MutableStateFlow(StartRegistrationPageStore.State(
                    stages = stages, registrationInfo = info,
                    pagesState = StartRegistrationPageStore.PagesState(isLoading = false),
                ))
                override fun popBackStack() { pages.value = ChildStack(form) }
                override fun obtainEvent(intent: StartRegistrationPageStore.Intent) = Unit
            }
            ImageComposeScene(width = 320, height = 640, density = Density(1f, scale)) {
                CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                    SauceTheme(darkTheme = dark) { StartRegistrationPage(component = component) }
                }
            }.use { scene ->
                var t = System.nanoTime()
                fun render(frames: Int) {
                    Snapshot.sendApplyNotifications()
                    repeat(frames) {
                        scene.render(t).close()
                        t += 16_000_000L
                    }
                }
                fun steps() = scene.nodes().mapNotNull { it.config.getOrNull(SemanticsProperties.StateDescription) }.toSet()
                val event = BackEvent(swipeEdge = BackEvent.SwipeEdge.LEFT, touchY = 260f)
                fun preview() {
                    assertTrue(dispatcher.startPredictiveBack(event))
                    dispatcher.progressPredictiveBack(event.copy(progress = .65f))
                    render(4)
                    assertEquals(setOf("Шаг 1 из 2", "Шаг 2 из 2"), steps())
                    assertEquals(pay, component.pages.value.active)
                }
                render(6)
                assertEquals(setOf("Шаг 2 из 2"), steps())
                val step = scene.nodes().single { it.config.contains(SemanticsProperties.ProgressBarRangeInfo) }
                val header = step.boundsInRoot
                val title = scene.nodes().single { node ->
                    node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == info.startTitle }
                }.boundsInRoot
                assertTrue(header.top - title.bottom >= 4f, "Keep space between title and caption")
                assertTrue(step.boundsInRoot.bottom <= 56 * scale, "Caption must stay inside the toolbar")
                val back = scene.nodes().first { "Назад" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
                assertTrue(back.boundsInRoot.right <= step.boundsInRoot.left)
                assertTrue(back.config[SemanticsActions.RequestFocus].action!!.invoke())
                render(2)
                assertTrue(scene.nodes().any { it.config.getOrNull(SemanticsProperties.Focused) == true })
                preview()
                dispatcher.cancelPredictiveBack()
                render(40)
                assertEquals(setOf("Шаг 2 из 2"), steps())
                preview()
                assertTrue(dispatcher.back())
                render(32)
                assertEquals(form, component.pages.value.active)
                assertEquals(setOf("Шаг 1 из 2"), steps())
                val firstStep = scene.nodes().single { it.config.contains(SemanticsProperties.ProgressBarRangeInfo) }
                assertEquals(header.center.y, firstStep.boundsInRoot.center.y, 1f)
                scene.save("registration-glass-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
            }
        }
    }

    @Test
    fun everyStageStartsAtTopAndRestoresItsOwnScrollPositionOnReturn() {
        var current by mutableStateOf("A")
        ImageComposeScene(width = 320, height = 500) {
            SauceTheme {
                val holder = rememberSaveableStateHolder()
                holder.SaveableStateProvider(current) {
                    RegistrationStageViewport { repeat(20) { Text("$current Участник $it", Modifier.fillMaxWidth().height(60.dp)) } }
                }
            }
        }.use { scene ->
            scene.settle()
            assertTrue(scene.scrollNode().config[SemanticsActions.ScrollBy].action!!.invoke(0f, 650f))
            scene.settle()
            val firstScroll = scene.scrollNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
            assertTrue(firstScroll > 400)
            current = "B"; scene.settle()
            assertEquals(0f, scene.scrollNode().config[SemanticsProperties.VerticalScrollAxisRange].value())
            current = "A"; scene.settle()
            assertEquals(firstScroll, scene.scrollNode().config[SemanticsProperties.VerticalScrollAxisRange].value(), 1f)
        }
    }

    @Test
    fun additionalFieldDescriptionsAndDependentControlsAreVisibleInTheForm() {
        val plan = field.field.copy(
            id = 284,
            type = StartRegistrationAdditionalField.Type.TEXT,
            title = "План на гонку",
            description = "Пример: 24 круга или 100 км",
        ).emptyAnswer()
        val size = field.field.copy(id = 286, title = "Размер", description = null)
        val merch = field.field.copy(id = 285, title = "Мерч стартового пакета", dependentFields = listOf(size),
            description = "На фото показан пример мерча 2026 года").emptyAnswer()
        var current by mutableStateOf(merch)
        ImageComposeScene(width = 360, height = 520) {
            SauceTheme(darkTheme = true) { RenderAdditionalFields(fields = listOf(plan, current), onFieldChanged = {}) }
        }.use { scene ->
            fun labels() = scene.nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }
            scene.settle()
            assertTrue("Пример: 24 круга или 100 км" in labels())
            assertTrue("На фото показан пример мерча 2026 года" in labels())
            assertFalse(labels().any { it.startsWith("Размер") })
            current = merch.copy(answer = merch.answer.copy(singleSelect = 51))
            scene.settle()
            assertTrue(labels().any { it.startsWith("Размер") })
            fun bounds(text: String) = scene.nodes(unmerged = true).last { node ->
                node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == text }
            }.boundsInRoot
            val selected = bounds("Одинаковая подпись")
            val description = bounds("На фото показан пример мерча 2026 года")
            val nextLabel = bounds("Размер *")
            scene.save("registration-additional-fields-dark")
            assertTrue(description.top - selected.bottom >= 8f, "Selected option: $selected, description: $description")
            assertTrue(nextLabel.top - description.bottom >= 16f, "Description: $description, next field: $nextLabel")
        }
    }

    @OptIn(InternalComposeUiApi::class)
    @Test
    fun additionalFieldPhotoAppearsUnderTheDescriptionAndOpensWithTheKeyboard() {
        val title = "Мерч стартового пакета"
        val description = "На фото показан пример мерча 2026 года"
        val photo = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jRZsAAAAASUVORK5CYII="
        val merch = field.copy(field = field.field.copy(title = title, description = description, imageUrls = listOf(photo)))

        for (dark in listOf(false, true)) {
            ImageComposeScene(width = 320, height = 560, density = Density(1f, 1.6f)) {
                SauceTheme(darkTheme = dark) {
                    RenderAdditionalFields(fields = listOf(merch), onFieldChanged = { fail("Opening a photo changed the answer") })
                }
            }.use { scene ->
                fun photoButton() = scene.nodes().first { node ->
                    node.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Фото: $title") == true
                }
                scene.settle()
                val descriptionNode = scene.nodes(unmerged = true).first { node ->
                    node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == description } == true
                }
                assertTrue(photoButton().boundsInRoot.top > descriptionNode.boundsInRoot.bottom)
                assertEquals(Role.Button, photoButton().config[SemanticsProperties.Role])
                assertTrue(photoButton().config[SemanticsActions.RequestFocus].action!!.invoke())
                scene.settle()
                assertTrue(photoButton().config[SemanticsProperties.Focused])
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                scene.settle()
                assertTrue(scene.nodes().any { node ->
                    node.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Закрыть фото") == true
                })
            }
        }
    }

    @Test
    fun singleSelectShowsTheCurrentSelectionAndUsesUpdatedServerOptions() {
        var current by mutableStateOf(field)
        val answers = mutableListOf<StartRegistrationStatementAnswer>()
        ImageComposeScene(width = 360, height = 500) {
            SauceTheme { AdditionalFieldSingleSelect(field = current, onFieldChanged = { answers += it; current = it }) }
        }.use { scene ->
            scene.settle(); scene.openSelector()
            val options = scene.nodes().filter { it.config.getOrNull(SemanticsProperties.Role) == Role.RadioButton }
            assertEquals(2, options.size)
            assertEquals(1, options.count { it.config[SemanticsProperties.Selected] })
            assertTrue(options[1].config[SemanticsProperties.Selected])
            assertTrue(options[0].config[SemanticsActions.OnClick].action!!.invoke()); scene.settle()
            assertEquals(51, answers.single().answer.singleSelect)
            current = current.copy(field = current.field.copy(options = listOf(Option(8, 777, null, "XL"))))
            scene.settle(); scene.openSelector()
            val updated = scene.nodes().single { it.config.getOrNull(SemanticsProperties.Role) == Role.RadioButton }
            assertTrue(updated.config[SemanticsProperties.Text].any { it.text == "XL" })
            assertTrue(updated.config[SemanticsActions.OnClick].action!!.invoke()); scene.settle()
            assertEquals(777, answers.last().answer.singleSelect)
        }
    }

    @Test
    fun submitRevealsAndFocusesMissingSelectorAndClearsItsError() {
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            var attempt by mutableIntStateOf(0)
            var current by mutableStateOf(field.field.copy(title = "Размер").emptyAnswer())
            ImageComposeScene(width = 320, height = 440, density = Density(1f, scale)) {
                CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                    SauceTheme(darkTheme = dark) {
                        RegistrationStageViewport {
                            Spacer(Modifier.height(680.dp))
                            val missing = attempt > 0 && current.answer.singleSelect == null
                            RenderAdditionalFields(
                                fields = listOf(current),
                                missingIds = if (missing) listOf(8) else emptyList(),
                                firstMissingId = if (missing) 8 else null,
                                validationAttemptTick = attempt,
                                onFieldChanged = { current = it },
                            )
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                attempt++
                scene.settle()
                assertTrue(scene.scrollNode().config[SemanticsProperties.VerticalScrollAxisRange].value() > 0f)
                assertTrue(scene.nodes().any { it.config.getOrNull(SemanticsProperties.Focused) == true })
                assertTrue(scene.nodes(true).any { it.config.getOrNull(SemanticsProperties.Error) == "Выберите размер" })
                current = current.copy(answer = current.answer.copy(singleSelect = 51))
                scene.settle()
                assertFalse(scene.nodes(true).any { it.config.contains(SemanticsProperties.Error) })
            }
        }
    }

    @Test
    fun overflowingNumericInputDoesNotClearThePreviousAnswer() {
        var current by mutableStateOf(field.copy(field = field.field.copy(type = StartRegistrationAdditionalField.Type.NUMBER),
            answer = field.answer.copy(number = 12, singleSelect = null)))
        var changes = 0
        ImageComposeScene(width = 320, height = 180) {
            SauceTheme { AdditionalFieldNumber(field = current, onFieldChanged = { current = it; changes++ }) }
        }.use { scene ->
            scene.settle()
            fun enter(text: String) {
                assertTrue(scene.nodes().single { it.config.contains(SemanticsActions.SetText) }
                    .config[SemanticsActions.SetText].action!!.invoke(AnnotatedString(text))); scene.settle()
            }
            enter("999999999999999999999")
            assertEquals(12, current.answer.number); assertEquals(0, changes)
            enter("24"); assertEquals(24, current.answer.number)
            enter(""); assertNull(current.answer.number)
        }
    }

    @Test
    fun distanceDetailsDoNotRegisterAndSoldOutDistanceHasNoActiveSelectionTarget() {
        val available = DistinctDistance(null, null, null, "6,7 км", detailedDescription = "<p>Описание дистанции</p>", format = "", id = 10,
            infiniteSlots = false, name = "Длинная дистанция для командного участия с дополнительными условиями",
            openSlots = 2, orderNumber = 0, slots = 10, stages = emptyList(), staticPrice = 300000)
        val soldOut = available.copy(id = 11, name = "Нет свободных мест", description = null, openSlots = 0)
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            var selected = 0
            ImageComposeScene(width = 320, height = 1800, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    StartDistancesContent(state = StartDistancesInput(1, "Тестовый старт", listOf(available, soldOut), emptyList(), false, "", StartRegType.Default),
                        onClickGoBack = {}, onClickSelectedDistance = { selected++ })
                }
            }.use { scene ->
                scene.settle()
                val toggles = scene.nodes().filter { it.config.getOrNull(SemanticsProperties.StateDescription) == "Свёрнуто" }
                assertEquals(2, toggles.size)
                assertTrue(toggles.all { it.size.height >= 48 })
                assertTrue(toggles.first().config[SemanticsActions.OnClick].action!!.invoke()); scene.settle()
                assertEquals(0, selected)
                val sold = scene.nodes().single {
                    it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == "Мест нет" } == true }
                assertFalse(sold.config.contains(SemanticsActions.OnClick))
                assertTrue(scene.nodes().any { node ->
                    node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == "6,7 км" }
                })
                val priceButton = scene.nodes().single { it.config.getOrNull(SemanticsProperties.Role) == Role.Button &&
                    it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == "Выбрать" } == true }
                assertTrue(priceButton.size.height >= 48)
                assertTrue(priceButton.size.width < 248, "Distance action must remain compact")
                assertFalse(priceButton.config[SemanticsProperties.Text].any { it.text.contains("₽") }, "Price is information, separate from the action")
                scene.click(priceButton.boundsInRoot.center)
                assertEquals(1, selected)
                scene.nodes().forEach { node ->
                    val layouts = mutableListOf<TextLayoutResult>()
                    node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.let { assertTrue(it(layouts)) }
                    layouts.filter { it.layoutInput.text.text.endsWith("₽") }.forEach {
                        assertEquals(1, it.lineCount, "The price must remain a single readable value")
                    }
                }
                scene.assertNoClippedText()
                scene.save("start-flow-distances-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
            }
        }
    }

    private fun ImageComposeScene.openSelector() {
        assertTrue(nodes().single { it.config.getOrNull(SemanticsProperties.Role) == Role.Button }
            .config[SemanticsActions.OnClick].action!!.invoke()); settle()
    }
    private fun ImageComposeScene.scrollNode() = nodes().single { it.config.contains(SemanticsProperties.VerticalScrollAxisRange) }
    private fun ImageComposeScene.assertNoClippedText() {
        for (node in nodes()) {
            if (node.config.contains(SemanticsProperties.EditableText)) continue
            val layouts = mutableListOf<TextLayoutResult>()
            node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.let { assertTrue(it(layouts)) }
            layouts.forEach { assertFalse(it.hasVisualOverflow, "Clipped: ${it.layoutInput.text}, size=${it.size}") }
        }
    }
    private fun ImageComposeScene.click(at: Offset) {
        sendPointerEvent(PointerEventType.Press, at); sendPointerEvent(PointerEventType.Release, at); settle()
    }
    private fun ImageComposeScene.settle() {
        val time = System.nanoTime(); repeat(12) { render(time + it * 100_000_000L).close() }
    }
    private fun ImageComposeScene.nodes(unmerged: Boolean = false): List<SemanticsNode> {
        fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
        return semanticsOwners.flatMap { owner -> walk(if (unmerged) owner.unmergedRootSemanticsNode else owner.rootSemanticsNode) }
    }
    private fun ImageComposeScene.save(name: String) {
        render(System.nanoTime() + 2_000_000_000L).use { img ->
            img.encodeToData()!!.use { data -> LocalFile("build/design-system/$name.png").apply { parentFile.mkdirs(); writeBytes(data.bytes) } }
        }
    }
}
