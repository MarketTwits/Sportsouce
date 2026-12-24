package com.markettwits.core_ui.items.seasonal

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SeasonalEventTest {
    @Test fun holidayDatesRepeatAndIncludeBothEnds() {
        for (year in 2024..2028) {
            assertNull(seasonalEvent(LocalDate(year, 12, 19)))
            for (day in 20..31) assertEquals(SeasonalEvent.NewYear, seasonalEvent(LocalDate(year, 12, day)))
            for (day in 1..10) assertEquals(SeasonalEvent.NewYear, seasonalEvent(LocalDate(year + 1, 1, day)))
            assertNull(seasonalEvent(LocalDate(year + 1, 1, 11)))
            assertNull(seasonalEvent(LocalDate(year, 10, 24)))
            for (day in 25..31) assertEquals(SeasonalEvent.Halloween, seasonalEvent(LocalDate(year, 10, day)))
            assertNull(seasonalEvent(LocalDate(year, 11, 1)))
            assertNull(seasonalEvent(LocalDate(year, 6, 25)))
        }
    }

    @Test fun clockPausesWithoutReadersAndUntilLastOverlayIsClosed() {
        val clock = SeasonalClock()
        fun tick() = clock.advance(40_000_000L, 1f)
        tick()
        assertEquals(0f, clock.seconds)
        clock.readers = 2
        tick()
        clock.overlays = 2
        tick()
        clock.overlays--
        tick()
        assertEquals(.04f, clock.seconds)
        clock.overlays--
        clock.advance(40_000_000L, 0f)
        clock.advance(40_000_000L, 2f)
        clock.readers = 0
        tick()
        assertEquals(.06f, clock.seconds, .0001f)
        clock.readers = 1
        clock.touching = true
        tick()
        assertEquals(.06f, clock.seconds, .0001f)
        clock.touching = false
        tick()
        assertEquals(.10f, clock.seconds, .0001f)
    }

    @Test fun windChangesDirectionAndCandleStaysLit() {
        val times = (0..1800).map { it / 30f }
        val wind = times.map(::winterWind)
        val flame = times.map(::candleLight)
        assertTrue(wind.min() < 0f && wind.max() > 0f)
        assertTrue(wind.zipWithNext().all { (a, b) -> kotlin.math.abs(a - b) < 2f })
        assertTrue(flame.all { it in .43f..1f })
        assertTrue(flame.max() - flame.min() > .3f)
    }
}
