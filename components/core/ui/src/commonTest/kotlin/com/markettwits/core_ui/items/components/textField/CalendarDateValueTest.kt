package com.markettwits.core_ui.items.components.textField

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.toTextFieldBuffer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class CalendarDateValueTest {
    @Test
    fun datesRoundTripInDisplayAndIsoFormatsIncludingLeapDays() {
        for (text in listOf("29.02.2024", "01.01.1925", "31.12.2026")) {
            val millis = assertNotNull(calendarDateMillis(text, 1925..2026))
            assertEquals(text, calendarDateText(millis))
        }
        assertEquals(calendarDateMillis("29.02.2024", 1925..2026), calendarDateMillis("2024-02-29", 1925..2026))
    }

    @Test
    fun invalidDatesAndDatesOutsideTheExistingYearRangeAreRejected() {
        for (text in listOf("", "31.02.2024", "29.02.2023", "01.13.2024", "01.01.1924", "01.01.2027", "Дата")) {
            assertNull(calendarDateMillis(text, 1925..2026), text)
        }
    }

    @Test
    fun dateOutputAddsSeparatorsWithoutChangingTheStoredDigits() {
        val raw = "29022024"
        for (length in 0..8) {
            val digits = raw.take(length)
            val state = TextFieldState(digits)
            val buffer = state.toTextFieldBuffer()
            with(CalendarDateOutput) { buffer.transformOutput() }
            assertEquals(calendarInputText(digits), buffer.toString())
            assertEquals(digits, state.text.toString())
        }
    }
}
