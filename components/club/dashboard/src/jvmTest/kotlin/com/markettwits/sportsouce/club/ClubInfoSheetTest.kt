package com.markettwits.sportsouce.club

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.use
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Density
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.club.info.domain.models.Question
import com.markettwits.sportsouce.club.info.domain.models.Training
import com.markettwits.sportsouce.club.info.presentation.components.questions.QuestionsContent
import com.markettwits.sportsouce.club.info.presentation.components.trainings.TrainingsContent
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class ClubInfoSheetTest {
    @Test fun compactDirectionsAndAnswersRemainIndependentlyActionableWithLargeType() {
        val publicGroup = Training(12, "Лыжные тренировки", "Лыжи · Взрослые", "", canRegister = false)
        val available = Training(31, "Беговые тренировки", "Группа для начинающих", "")
        val questions = listOf(Question("С шестнадцати лет", 42, "С какого возраста можно заниматься?"),
            Question("У тренера", 3, "Где взять инвентарь?"))
        for (palette in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            val showQuestions = mutableStateOf(false)
            var registration: Training? = null
            ImageComposeScene(320, 720, density = Density(1f, 1.5f)) {
                SauceTheme(colors = palette, darkTheme = palette != LightSauceColors) {
                    SauceEffectsProvider(SauceEffects.Minimal) {
                        if (showQuestions.value) QuestionsContent(questions = questions)
                        else TrainingsContent(trainings = listOf(publicGroup, available), selectedTrainingId = available.id) { registration = it }
                    }
                }
            }.use { scene ->
                var clock = System.nanoTime()
                fun settle() = repeat(6) { clock += 100_000_000L; scene.render(clock).close() }
                fun nodes(root: SemanticsNode): List<SemanticsNode> = listOf(root) + root.children.flatMap(::nodes)
                fun find(text: String) = scene.semanticsOwners.flatMap { nodes(it.unmergedRootSemanticsNode) }
                    .singleOrNull { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { value -> value.text == text } }
                fun activate(text: String) {
                    var node = assertNotNull(find(text))
                    while (!node.config.contains(SemanticsActions.OnClick)) node = assertNotNull(node.parent)
                    assertTrue(node.size.height >= 48)
                    assertTrue(node.config[SemanticsActions.RequestFocus].action!!.invoke())
                    assertTrue(node.config[SemanticsActions.OnClick].action!!.invoke())
                    settle()
                }
                settle()
                assertNotNull(find(publicGroup.type))
                assertTrue(assertNotNull(find(available.type)).config[SemanticsProperties.Selected])
                activate("Записаться")
                assertEquals(available, registration)
                showQuestions.value = true
                settle()
                activate(questions[0].question)
                activate(questions[1].question)
                assertNotNull(find(questions[0].answer))
                assertNotNull(find(questions[1].answer))
                activate(questions[0].question)
                assertNull(find(questions[0].answer))
                assertNotNull(find(questions[1].answer))
            }
        }
    }
}
