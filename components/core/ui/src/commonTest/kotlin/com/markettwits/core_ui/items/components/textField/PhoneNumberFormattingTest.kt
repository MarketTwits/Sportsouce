package com.markettwits.core_ui.items.components.textField

import kotlin.test.Test
import kotlin.test.assertEquals

class PhoneNumberFormattingTest {
    @Test
    fun formattedTextPreservesTheStoreContractAtEveryLength() {
        val digits = "9134567890"
        val formatted = listOf(
            "", "+7 (9", "+7 (91", "+7 (913", "+7 (913) 4", "+7 (913) 45",
            "+7 (913) 456", "+7 (913) 456-7", "+7 (913) 456-78", "+7 (913) 456-78-9",
            "+7 (913) 456-78-90",
        )
        for ((length, expected) in formatted.withIndex()) {
            assertEquals(expected, formatRuPhoneInput(digits.take(length)))
        }
    }

    @Test
    fun fullAndFormattedRussianNumbersKeepTheirExistingNormalization() {
        for (input in listOf("9134567890", "+79134567890", "+7 (913) 456-78-90", "89134567890")) {
            assertEquals("9134567890", mapFullRuPhoneNumberToSimple(input))
        }
        assertEquals("913", mapFullRuPhoneNumberToSimple("913"))
        assertEquals("", mapFullRuPhoneNumberToSimple("+7"))
        assertEquals("", mapFullRuPhoneNumberToSimple(""))
    }
}
