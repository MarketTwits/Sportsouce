package com.markettwits

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DialNumberTest {
    @Test
    fun preservesOnlyTheLeadingInternationalPrefix() {
        assertEquals("+79990000000", "  +7 (999) 000-00-00".dialNumber())
        assertEquals("+442012345678", "+44 20 1234 5678".dialNumber())
        assertEquals("89990000000", "8 (999) 000-00-00".dialNumber())
        assertEquals("112", "1+12".dialNumber())
        assertNull(" + ()-".dialNumber())
    }
}
