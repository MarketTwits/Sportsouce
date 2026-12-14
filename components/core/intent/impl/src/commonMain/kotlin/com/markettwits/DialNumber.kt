package com.markettwits

/** Preserve the international prefix without passing punctuation or dialing commands to the OS. */
internal fun String.dialNumber(): String? {
    val digits = filter { it in '0'..'9' }
    if (digits.isEmpty()) return null
    return if (trimStart().startsWith('+')) "+$digits" else digits
}
