package com.markettwits.sportsouce.club

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.use
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Density
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.club.info.domain.models.Schedule
import com.markettwits.sportsouce.club.schedule.screen.ScheduleContent
import com.markettwits.sportsouce.club.schedule.store.ScheduleStore
import kotlinx.datetime.LocalDate
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class ScheduleLayoutTest {
    @Test
    fun datedSessionsKeepCalendarFocusAndShowPlaceholdersOnlyWithoutData() {
        val today = LocalDate(2026, 10, 20)
        val sessions = listOf(Schedule(
            id = 1, workoutId = 12, address = "Парк у набережной", description = "Вечерняя тренировка",
            kindOfSport = "Бег", startDate = "19:30", trainerFullName = "Анна Иванова",
            weekday = "", workoutTitle = "Бег для начинающих", date = today.toString(), canRegister = false,
        ))
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            val state = mutableStateOf(ScheduleStore.State(isLoading = true, hasDatedSchedule = true))
            val events = mutableListOf<ScheduleStore.Intent>()
            ImageComposeScene(320, 1000, density = Density(1f, 1.5f)) {
                SauceTheme(colors, darkTheme = colors != LightSauceColors) {
                    SauceEffectsProvider(SauceEffects.Minimal) {
                        ScheduleContent(state.value, { events += it }, today)
                    }
                }
            }.use { scene ->
                var time = 0L
                fun settle() = repeat(8) { time += 80_000_000L; scene.render(time).close() }
                fun nodes(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::nodes)
                fun all() = scene.semanticsOwners.flatMap { nodes(it.unmergedRootSemanticsNode) }
                fun description(label: String) = all().firstOrNull {
                    label in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
                }
                fun hasText(label: String) = all().any { node ->
                    node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == label }
                }

                settle()
                assertNotNull(description("Загрузка расписания"))
                state.value = state.value.copy(schedules = sessions, allSchedules = sessions)
                settle()
                assertNull(description("Загрузка расписания"))
                assertTrue(hasText("19:30"))
                assertFalse(hasText("Записаться"))
                val nextDay = assertNotNull(description("21 октября 2026"))
                assertTrue(nextDay.config[SemanticsActions.RequestFocus].action!!.invoke())
                assertTrue(nextDay.config[SemanticsActions.OnClick].action!!.invoke())
                settle()
                assertTrue(assertNotNull(description("21 октября 2026")).config[SemanticsProperties.Selected])
                assertTrue(hasText("Занятий нет"))
                assertFalse(hasText("19:30"))
                assertEquals(listOf<ScheduleStore.Intent>(ScheduleStore.Intent.ShowPeriod(LocalDate(2026, 10, 19), LocalDate(2026, 10, 25))), events)
            }
        }
    }
}
