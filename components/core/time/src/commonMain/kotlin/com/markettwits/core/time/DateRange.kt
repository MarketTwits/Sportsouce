package com.markettwits.core.time

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Formats an inclusive calendar range. Date-only inputs already represent calendar dates. */
fun TimeMapper.mapDateRange(start: String, end: String? = null, timeZone: TimeZone = TimeZone.UTC): String {
    val first = start.toCalendarDateOrNull(timeZone) ?: return ""
    val last = end?.toCalendarDateOrNull(timeZone)?.takeIf { it > first } ?: first
    val firstLabel = mapTime(TimePattern.FullWithEmptySpace, first.toString())
    if (first == last) return firstLabel

    val lastLabel = mapTime(TimePattern.FullWithEmptySpace, last.toString())
    return when {
        first.year != last.year -> "$firstLabel — $lastLabel"
        first.month != last.month -> "${firstLabel.removeSuffix(" ${first.year}")} — $lastLabel"
        else -> "${first.day}–$lastLabel"
    }
}

fun String.toCalendarDateOrNull(timeZone: TimeZone): LocalDate? = runCatching {
    val value = trim()
    if (value.length == 10) LocalDate.parse(value)
    else Instant.parse(value).toLocalDateTime(timeZone).date
}.getOrNull()
