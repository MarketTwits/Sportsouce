package com.markettwits.sportsouce.profile.registrations.presentation.detail.components.tabs

import androidx.compose.runtime.Composable
import com.markettwits.core.time.toCalendarDateOrNull
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderInfo
import kotlinx.datetime.*
import kotlin.time.Clock

// The API provides calendar days, not a reliable gun time. Both calendar formats use an exclusive end.
internal data class RegistrationCalendar(val startId: Int, val title: String, val start: LocalDate, val end: LocalDate) {
    val filename get() = "sportsauce-$startId.ics"

    fun ics(): String {
        val stamp = Clock.System.now().toString().take(19).replace("-", "").replace(":", "") + "Z"
        val escaped = title.replace("\\", "\\\\").replace(",", "\\,").replace(";", "\\;")
            .replace("\r", "").replace("\n", "\\n")
        // Fold by UTF-8 bytes without cutting a multibyte character.
        val bytes = "SUMMARY:$escaped".encodeToByteArray()
        val summary = buildString {
            var length = 0
            bytes.forEachIndexed { index, byte ->
                if (length >= 71 && (byte.toInt() and 0xc0) != 0x80) {
                    append(bytes.decodeToString(index - length, index))
                    append("\r\n ")
                    length = 0
                }
                length++
            }
            append(bytes.decodeToString(bytes.size - length))
        }
        return listOf(
            "BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//SportSauce//Starts//RU", "BEGIN:VEVENT",
            "UID:start-$startId@sportsauce.ru", "DTSTAMP:$stamp",
            "DTSTART;VALUE=DATE:" + start.toString().replace("-", ""),
            "DTEND;VALUE=DATE:" + end.toString().replace("-", ""),
            summary, "END:VEVENT", "END:VCALENDAR",
        ).joinToString("\r\n", postfix = "\r\n")
    }
}

internal fun StartOrderInfo.calendarEvent(today: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())): RegistrationCalendar? {
    if (isRefunded || startId <= 0 || startStatusCode in setOf(1, 6, 7)) return null
    val start = dateStartCloud.toCalendarDateOrNull(TimeZone.UTC) ?: return null
    val last = dateEndCloud?.toCalendarDateOrNull(TimeZone.UTC)?.coerceAtLeast(start) ?: start
    if (last < today) return null
    return RegistrationCalendar(startId, name.ifBlank { startTitle }, start, last.plus(1, DateTimeUnit.DAY))
}

@Composable
internal expect fun rememberCalendarAction(event: RegistrationCalendar, onError: () -> Unit): () -> Unit
