package com.markettwits.sportsouce.start.search.filter

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.markettwits.core_ui.items.theme.SauceTheme
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.markettwits.sportsouce.start.search.filter.data.mapper.StartFilterDomainToRemoteMapper
import com.markettwits.sportsouce.start.search.filter.domain.StartFilter
import com.markettwits.sportsouce.start.search.filter.domain.StartFilterRepository
import com.markettwits.sportsouce.start.search.filter.presentation.component.StartFilterUi
import com.markettwits.sportsouce.start.search.filter.presentation.component.StartFilterUi.Key
import com.markettwits.sportsouce.start.search.filter.presentation.components.StartDatePreset
import com.markettwits.sportsouce.start.search.filter.presentation.components.StartFilterList
import com.markettwits.sportsouce.start.search.filter.presentation.store.StartFilerStoreFactory
import com.markettwits.sportsouce.start.search.filter.presentation.store.StartFilterStore.Intent
import com.markettwits.sportsouce.start.search.filter.presentation.store.StartFilterStore.Label
import com.markettwits.sportsouce.start.search.search.presentation.components.inner.summaryValues
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalComposeUiApi::class)
class StartSearchFiltersTest {
    private val from = LocalDate(2026, 10, 1)
    private val to = LocalDate(2026, 10, 31)

    @Test
    fun presetsIncludeTodayAndCrossMonthYearAndLeapDayBoundaries() {
        val today = LocalDate(2026, 12, 31)
        assertEquals(today..today, StartDatePreset.Today.period(today))
        assertEquals(today..LocalDate(2027, 1, 6), StartDatePreset.SevenDays.period(today))
        assertEquals(today..LocalDate(2027, 1, 29), StartDatePreset.ThirtyDays.period(today))
        val february = LocalDate(2028, 2, 1)
        assertEquals(february..LocalDate(2028, 3, 1), StartDatePreset.ThirtyDays.period(february))
        val saturday = LocalDate(2028, 1, 1)
        val sunday = LocalDate(2028, 1, 2)
        for (day in listOf(LocalDate(2027, 12, 31), saturday, sunday)) {
            assertEquals(saturday..sunday, StartDatePreset.Weekend.period(day))
        }
    }

    @Test
    fun summaryOmitsSortingAndKeepsYearsForDatesOutsideTheCurrentYear() {
        val sort = option(Key.Sort, "Сначала ранние")
        assertTrue(StartFilterUi(listOf(sort)).summaryValues(2026).isEmpty())
        val filter = StartFilterUi(listOf(option(Key.City, "Омск"), sort), from, to)
        assertEquals(listOf("1–31 октября", "Омск"), filter.summaryValues(2026))
        assertEquals("1–31 октября 2026", filter.summaryValues(2027).first())
        assertEquals("С 1 октября", filter.copy(toDate = null).summaryValues(2026).first())
        assertEquals("По 31 октября", filter.copy(fromDate = null).summaryValues(2026).first())
        assertEquals("1 октября", filter.copy(toDate = from).summaryValues(2026).first())
        val crossYear = filter.copy(fromDate = LocalDate(2026, 12, 31), toDate = LocalDate(2027, 1, 2))
        for (year in listOf(2026, 2027)) {
            assertEquals("31 декабря 2026 — 2 января 2027", crossYear.summaryValues(year).first())
        }
    }

    @Test
    fun reorderedFiltersAndOpenEndedPeriodReachTheSearchRequest() {
        val draft = StartFilterUi(
            items = listOf(
                option(Key.Organizer, "Спорт Союз"),
                option(Key.City, "Новосибирск"),
                option(Key.Status, "Прошедшие"),
                option(Key.Sport, "бег"),
                option(Key.Season, "Осень 2026", legacy = true),
            ),
            fromDate = from,
        )
        val mapper = StartFilterDomainToRemoteMapper.Base()
        val request = mapper.map(draft, "Трейл", StartFilter.Sorted.LastBefore)
        assertEquals("Спорт Союз", request["organizerName"])
        assertEquals("Новосибирск", request["city"])
        assertEquals("0,6", request["status"])
        assertEquals("бег", request["kindOfSports"])
        assertEquals("Осень 2026", request["name"])
        assertEquals("Трейл", request["filterText"])
        assertEquals("start_date DESC", request["sorting"])
        assertEquals("2026-10-01", request["fromDate"])
        assertFalse("toDate" in request)

        assertEquals("2026-10-31", mapper.map(draft.copy(toDate = to), "")["toDate"])
        val cleared = draft.cleared()
        assertTrue(cleared.filterIsEmpty())
        assertEquals(setOf("group", "maxResultCount", "sorting"), mapper.map(cleared, "").keys)
    }

    @Test
    fun invalidPeriodDoesNotApplyAndCorrectedPeriodKeepsOrganizerAndSort() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val repository = object : StartFilterRepository {
                override suspend fun filter() = flowOf(
                    StartFilter(emptyList(), emptyList(), emptyList(), emptyList(), StartFilter.Sorted.Popular),
                )
            }
            val initial = StartFilterUi(listOf(option(Key.Organizer, "Спорт Союз"), option(Key.Sort, "Сначала поздние")))
            val store = StartFilerStoreFactory(DefaultStoreFactory(), repository).create(initial)
            try {
                val labels = mutableListOf<Label>()
                backgroundScope.launch(dispatcher) { store.labels.collect { labels += it } }
                store.accept(Intent.SetFromDate(to))
                store.accept(Intent.SetToDate(from))
                assertTrue(store.state.filter.hasInvalidPeriod)
                store.accept(Intent.Apply)
                assertTrue(labels.isEmpty())

                store.accept(Intent.SetPeriod(from, to))
                store.accept(Intent.Apply)
                val applied = assertIs<Label.Apply>(labels.single())
                assertEquals(StartFilter.Sorted.LastBefore, applied.sorted)
                assertEquals("Спорт Союз", applied.item.item(Key.Organizer)?.selected?.single())
                assertEquals(from, applied.item.fromDate)
                assertEquals(to, applied.item.toDate)

                store.accept(Intent.SetPeriod(null, null))
                assertEquals(initial, store.state.filter)

                store.accept(Intent.Reset)
                assertTrue(store.state.filter.filterIsEmpty())
            } finally {
                store.dispose()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun storedSelectionsRestoreDatesAndSortingAgainstFreshOptions() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val repository = object : StartFilterRepository {
                override suspend fun filter() = flowOf(
                    StartFilter(emptyList(), emptyList(), emptyList(), listOf("Омск", "Томск"),
                        StartFilter.Sorted.Popular, organizers = listOf("Спорт Союз")),
                )
            }
            val saved = StartFilterUi(listOf(option(Key.Organizer, "Спорт Союз"),
                option(Key.City, "Омск"), option(Key.Sort, "Сначала ранние")), from, to).selections()
            val store = StartFilerStoreFactory(DefaultStoreFactory(), repository).create(saved)
            try {
                assertEquals(listOf("Омск", "Томск"), store.state.filter.item(Key.City)?.list)
                assertEquals(saved.items.associate { it.key to it.selected },
                    store.state.filter.selections().items.associate { it.key to it.selected })
                assertEquals(from, store.state.filter.fromDate)
                assertEquals(to, store.state.filter.toDate)
                store.accept(Intent.Reset)
                assertTrue(store.state.filter.filterIsEmpty())
                assertFalse(saved.filterIsEmpty())
            } finally { store.dispose() }
        } finally { Dispatchers.resetMain() }
    }

    @Test
    fun dateRangeEmitsOneRejectionWhenItBecomesInvalid() {
        var filter by mutableStateOf(StartFilterUi(emptyList(), fromDate = from, toDate = to))
        val feedback = mutableListOf<HapticFeedbackType>()
        val recorder = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                feedback += hapticFeedbackType
            }
        }
        ImageComposeScene(390, 650, density = Density(1f, 2f)) {
            SauceTheme(darkTheme = true) {
                CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                    StartFilterList(filter) {}
                }
            }
        }.use { scene ->
            var time = System.nanoTime()
            fun settle() {
                repeat(6) {
                    time += 50_000_000L
                    scene.render(time).close()
                }
            }
            settle()
            assertTrue(feedback.isEmpty())
            filter = filter.copy(fromDate = to, toDate = from)
            settle()
            filter = filter.copy(toDate = LocalDate(2026, 10, 2))
            settle()
            assertEquals(listOf(HapticFeedbackType.Reject), feedback)
            filter = filter.copy(fromDate = from)
            settle()
            filter = filter.copy(fromDate = to)
            settle()
            assertEquals(List(2) { HapticFeedbackType.Reject }, feedback)
        }
    }

    private fun option(key: Key, value: String, legacy: Boolean = false) = StartFilterUi.FilterGroupItemUi(
        label = key.label,
        type = StartFilterUi.FilterStartType.DropDown,
        selected = listOf(value),
        list = listOf(value),
        key = key.takeUnless { legacy },
    )
}
