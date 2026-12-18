package com.markettwits.sportsouce.notification.impl.presentation.screen

import kotlinx.datetime.*
import kotlin.time.Clock
import kotlin.time.Instant

internal data class NotificationStamp(val group: String, val label: String)

internal fun notificationStamp(
    value: String,
    today: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault()),
    zone: TimeZone = TimeZone.currentSystemDefault(),
): NotificationStamp {
    val date = try {
        Instant.parse(value).toLocalDateTime(zone)
    } catch (_: IllegalArgumentException) {
        return NotificationStamp("Ранее", "")
    }
    fun Int.twoDigits() = toString().padStart(2, '0')
    val time = "${date.hour.twoDigits()}:${date.minute.twoDigits()}"
    return when (date.date) {
        today -> NotificationStamp("Сегодня", time)
        today.minus(1, DateTimeUnit.DAY) -> NotificationStamp("Вчера", time)
        else -> NotificationStamp("Ранее", "${date.day.twoDigits()}.${date.month.number.twoDigits()}.${date.year} · $time")
    }
}
